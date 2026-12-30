package com.example.subsscription.data

import com.example.subsscription.domain.Nickname
import android.net.Uri
import android.graphics.Bitmap
import com.example.subsscription.domain.ProfileKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface ProfileState {
    data object Loading : ProfileState
    data object SignedOut : ProfileState
    data class Active(val key: String) : ProfileState
}

/** ชื่อเล่นและรูปที่แสดงในแอป — แยกจากฐานข้อมูลวิจัย */
data class UserCard(val nickname: String = "", val photo: Bitmap? = null)

/** ผู้ใช้ปัจจุบัน และการตั้งค่าที่แยกตามผู้ใช้ (ผ่านขั้นเริ่มต้นหรือยัง, บริการที่เลือกไว้, ที่แจ้งเตือนแล้ว) */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSession(auth: AuthService, private val settings: SettingsStore, private val photos: ProfilePhotos, appScope: CoroutineScope) {

    val state: StateFlow<ProfileState> = combine(auth.uid, settings.guest) { uid, guest ->
        ProfileKey.of(uid, guest)?.let { ProfileState.Active(it) } ?: ProfileState.SignedOut
    }.stateIn(appScope, SharingStarted.Eagerly, ProfileState.Loading)

    /** สลับแหล่งข้อมูลตามผู้ใช้ปัจจุบัน — ออกจากระบบแล้วได้ค่าว่าง ไม่ใช่ข้อมูลของคนก่อน */
    fun <T> observe(empty: T, source: (String) -> Flow<T>): Flow<T> =
        state.map { (it as? ProfileState.Active)?.key }.distinctUntilChanged()
            .flatMapLatest { key -> if (key == null) flowOf(empty) else source(key) }

    suspend fun currentKeyOrNull(): String? =
        (state.first { it != ProfileState.Loading } as? ProfileState.Active)?.key

    /** ไม่มีผู้ใช้ = ยกเลิกงานเงียบ ๆ ไม่เขียนลงชุดข้อมูลของใคร */
    suspend fun requireKey(): String = currentKeyOrNull() ?: throw CancellationException("no active profile")

    suspend fun awaitLeft(key: String) { state.first { it != ProfileState.Active(key) } }

    val pendingPicks: Flow<Set<String>> = observe(emptySet()) { settings.pendingPicks(it) }
    val userCard: Flow<UserCard> = observe(UserCard()) { key ->
        val photo = settings.photoAt(key).distinctUntilChanged().map { at -> if (at == null) null else photos.load(key) }
        combine(settings.nickname(key).distinctUntilChanged(), photo) { name, bmp -> UserCard(name, bmp) }
    }

    suspend fun setNickname(raw: String) = settings.setNickname(requireKey(), Nickname.clean(raw))
    suspend fun setPhoto(uri: Uri) {
        val key = requireKey()
        photos.save(key, uri)
        settings.setPhotoAt(key, System.currentTimeMillis())
    }
    suspend fun removePhoto() {
        val key = requireKey()
        settings.setPhotoAt(key, null)
        photos.delete(key)
    }

    val readAlerts: Flow<Set<String>> = observe(emptySet()) { settings.readAlerts(it) }
    fun onboarded(key: String): Flow<Boolean> = settings.onboarded(key)

    suspend fun setOnboarded(done: Boolean) = settings.setOnboarded(requireKey(), done)
    suspend fun setPendingPicks(ids: Set<String>) = settings.setPendingPicks(requireKey(), ids)
    suspend fun setReadAlerts(keys: Set<String>) = settings.setReadAlerts(requireKey(), keys)
    suspend fun removePendingPick(id: String) = settings.removePendingPick(requireKey(), id)
}
