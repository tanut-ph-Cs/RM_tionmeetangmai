package com.example.subsscription.data

import android.content.Context
import android.util.Log
import com.example.subsscription.BuildConfig
import com.example.subsscription.domain.AuthValidation
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class AuthError {
    NOT_CONFIGURED, INVALID_EMAIL, WEAK_PASSWORD, PASSWORD_MISMATCH, WRONG_CREDENTIALS, EMAIL_IN_USE,
    NETWORK, TOO_MANY_REQUESTS, RECENT_LOGIN, UNKNOWN,
}

sealed interface AuthResult {
    data object Ok : AuthResult
    data class Error(val error: AuthError) : AuthResult
}

/**
 * ระบบบัญชี (อีเมล + รหัสผ่าน) — ผู้ใช้เลือกแบบมีเซิร์ฟเวอร์ (ตัดสินใจ 1 ธ.ค. 2569 ดู สรุปเค้าโครง)
 * - บัญชีใช้เพื่อเข้าสู่ระบบเท่านั้น อีเมลอยู่ที่ Firebase Auth ไม่เก็บในฐานข้อมูลวิจัย
 * - ข้อมูลวิจัยยังอยู่ในเครื่อง และผูกกับรหัสผู้เข้าร่วม (ข้อ 6.5) ไม่ส่งขึ้นเซิร์ฟเวอร์
 */
interface AuthService {
    /** false = ยังไม่ได้ใส่ค่า firebase.properties → ใช้ได้เฉพาะโหมดไม่ล็อกอิน */
    val available: Boolean
    val email: Flow<String?>
    /** รหัสบัญชี ใช้แยกชุดข้อมูลในเครื่อง (null = ยังไม่ล็อกอิน) */
    val uid: Flow<String?>
    suspend fun signIn(email: String, password: String): AuthResult
    suspend fun signUp(email: String, password: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun deleteAccount(): AuthResult
    fun signOut()
}

class FirebaseAuthService(context: Context) : AuthService {

    private val auth: FirebaseAuth? = runCatching {
        if (BuildConfig.FIREBASE_API_KEY.isBlank() || BuildConfig.FIREBASE_APP_ID.isBlank()) return@runCatching null
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .build(),
        )
        FirebaseAuth.getInstance(app)
    }.getOrNull()

    override val available: Boolean get() = auth != null

    override val email: Flow<String?> = observeUser { it?.email }
    override val uid: Flow<String?> = observeUser { it?.uid }

    private fun observeUser(field: (FirebaseUser?) -> String?): Flow<String?> = auth?.let { a ->
        callbackFlow {
            val l = FirebaseAuth.AuthStateListener { trySend(field(it.currentUser)) }
            a.addAuthStateListener(l)
            awaitClose { a.removeAuthStateListener(l) }
        }
    } ?: flowOf(null)

    override suspend fun signIn(email: String, password: String) =
        run("signIn") { it.signInWithEmailAndPassword(AuthValidation.normalizeEmail(email), password).await() }

    override suspend fun signUp(email: String, password: String) =
        run("signUp") { it.createUserWithEmailAndPassword(AuthValidation.normalizeEmail(email), password).await() }

    override suspend fun sendPasswordReset(email: String) =
        run("reset") { it.sendPasswordResetEmail(AuthValidation.normalizeEmail(email)).await() }

    override suspend fun deleteAccount() =
        run("delete") { a -> a.currentUser?.delete()?.await() }

    override fun signOut() {
        auth?.signOut()
    }

    /**
     * เรียก Firebase พร้อม timeout — ถ้าเน็ตช้า/ค้าง จะคืน NETWORK แทนการรอไม่สิ้นสุด
     * (ปุ่มบนหน้าจอจะกลับมากดได้เสมอ)
     */
    private suspend fun run(op: String, block: suspend (FirebaseAuth) -> Unit): AuthResult {
        val a = auth ?: return AuthResult.Error(AuthError.NOT_CONFIGURED)
        return try {
            withTimeout(TIMEOUT_MS) { block(a) }
            AuthResult.Ok
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "$op timed out")
            AuthResult.Error(AuthError.NETWORK)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ไม่ log อีเมล/รหัสผ่าน — เฉพาะชนิดข้อผิดพลาด
            Log.w(TAG, "$op failed: ${e.javaClass.simpleName} ${(e as? FirebaseAuthException)?.errorCode.orEmpty()}")
            AuthResult.Error(map(e))
        }
    }

    private fun map(e: Exception): AuthError = when (e) {
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthUserCollisionException -> AuthError.EMAIL_IN_USE
        is FirebaseAuthRecentLoginRequiredException -> AuthError.RECENT_LOGIN
        is FirebaseAuthInvalidUserException -> AuthError.WRONG_CREDENTIALS
        is FirebaseAuthInvalidCredentialsException ->
            if (e.errorCode == "ERROR_INVALID_EMAIL") AuthError.INVALID_EMAIL else AuthError.WRONG_CREDENTIALS
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
        is FirebaseNetworkException -> AuthError.NETWORK
        // เช่น ยังไม่ได้เปิดผู้ให้บริการ Email/Password ใน Firebase console (ERROR_OPERATION_NOT_ALLOWED)
        else -> AuthError.UNKNOWN
    }

    private companion object {
        const val TAG = "WorthAuth"
        const val TIMEOUT_MS = 20_000L
    }
}

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { t ->
        when {
            t.isCanceled -> cont.cancel()
            t.exception != null -> cont.resumeWithException(t.exception!!)
            else -> cont.resume(t.result)
        }
    }
}
