package com.example.subsscription

import com.example.subsscription.data.DriveQuotaReader
import com.example.subsscription.data.ProfilePhotos
import android.app.Application
import com.example.subsscription.data.AuthService
import com.example.subsscription.data.ExchangeRates
import com.example.subsscription.data.FirebaseAuthService
import com.example.subsscription.data.GmailReader
import com.example.subsscription.data.GoogleGmailReader
import com.example.subsscription.data.ImageTextReader
import com.example.subsscription.data.ModelLoader
import com.example.subsscription.usage.InstalledServices
import com.example.subsscription.data.ProfileSession
import com.example.subsscription.data.ProfileState
import com.example.subsscription.data.Repository
import com.example.subsscription.data.SettingsStore
import com.example.subsscription.data.db.AppDatabase
import com.example.subsscription.domain.ProfileKey
import com.example.subsscription.usage.UsageStatsReader
import com.example.subsscription.work.DailyWorker
import com.example.subsscription.work.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** จุดรวม dependency แบบเรียบง่าย (manual DI) */
class AppContainer(app: Application) {
    /** scope อายุเท่าแอป สำหรับงานบันทึกข้อมูลที่ต้องทำให้จบแม้ผู้ใช้ออกจากหน้านั้นไปแล้ว */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsStore(app)
    val usageReader = UsageStatsReader(app)
    val auth: AuthService = FirebaseAuthService(app)
    val installed = InstalledServices(app)
    val images = ImageTextReader(app)
    val rates = ExchangeRates()
    val gmail: GmailReader = GoogleGmailReader(app)
    private val photos = ProfilePhotos(app)
    val driveQuota = DriveQuotaReader(app)
    val profile = ProfileSession(auth, settings, photos, appScope)
    private val databases = ConcurrentHashMap<String, AppDatabase>()
    val repository = Repository(
        profile = profile,
        dbFor = { key -> databases.computeIfAbsent(key) { AppDatabase.build(app, ProfileKey.databaseName(key)) } },
        deleteDbFile = { key ->
            databases.remove(key)?.close()
            app.deleteDatabase(ProfileKey.databaseName(key))
        },
        deletePhoto = photos::delete,
        settings = settings,
        usageReader = usageReader,
        model = ModelLoader.load(app),
    )
}

class WorthScoreApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannel(this)
        DailyWorker.schedule(this)
        // เปลี่ยนผู้ใช้ → เอาแจ้งเตือนของคนก่อนออก (ชื่อบริการของคนอื่นไม่ควรค้างอยู่)
        container.appScope.launch {
            container.profile.state.filter { it != ProfileState.Loading }.drop(1).collect { Notifications.cancelAll(this@WorthScoreApp) }
        }
    }
}
