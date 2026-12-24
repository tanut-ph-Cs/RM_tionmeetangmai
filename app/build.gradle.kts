import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * ค่าเชื่อมต่อ Firebase อ่านจาก firebase.properties ที่ root โปรเจกต์ (ไม่ commit ดู firebase.properties.example)
 * ไม่มีไฟล์ = แอปทำงานโหมดออฟไลน์ ไม่มีระบบบัญชี
 */
val firebaseProps = Properties().apply {
    val f = rootProject.file("firebase.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun fb(key: String) = "\"" + (firebaseProps.getProperty(key) ?: "") + "\""

android {
    namespace = "com.example.subsscription"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.subsscription"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        // ไม่รวม x86 32-bit (ไม่มีมือถือ Android 10+ ที่ใช้) เพื่อลดขนาดไฟล์จากตัวอ่านภาพ
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        versionName = "0.1.0-prototype"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // ค่าเริ่มต้นของโหมดวิจัย (ข้อ 10) — ช่วงเก็บข้อมูลหลักต้องซ่อนคะแนน
        buildConfigField("String", "DEFAULT_RESEARCH_MODE", "\"HIDE_SCORE\"")
        buildConfigField("String", "FIREBASE_API_KEY", fb("apiKey"))
        buildConfigField("String", "FIREBASE_APP_ID", fb("appId"))
        buildConfigField("String", "FIREBASE_PROJECT_ID", fb("projectId"))
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // บีบอัด native library ใน APK (แจกเป็นไฟล์ APK ขนาดดาวน์โหลดสำคัญกว่า)
    packaging { jniLibs { useLegacyPackaging = true } }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.mlkit.text.recognition) // อ่านตัวหนังสือในภาพ (โมเดลอยู่ในแอป ทำงานในเครื่อง)
    implementation(libs.play.services.auth) // ขอสิทธิ์อ่าน Gmail
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
