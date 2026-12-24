package com.example.subsscription.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.subsscription.MainActivity
import com.example.subsscription.R
import com.example.subsscription.WorthScoreApp
import com.example.subsscription.data.Reminder
import com.example.subsscription.domain.ReminderRules
import com.example.subsscription.domain.ReminderType
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** งานรายวัน (ราว 9 โมง) และทุกครั้งที่เปิดแอป: ดึงเวลาใช้งาน + แจ้งเตือนใกล้จ่าย/วันจ่าย/บันทึกผล */
class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as WorthScoreApp).container
        if (container.profile.currentKeyOrNull() == null) return Result.success() // ไม่มีผู้ใช้ล็อกอินอยู่
        val repo = container.repository
        runCatching { repo.syncUsage() }
        // ยังแจ้งไม่ได้ → ห้ามจดว่าแจ้งแล้ว จะได้แจ้งทันทีที่ผู้ใช้เปิดสิทธิ์
        if (!Notifications.canPost(applicationContext)) return Result.success()
        for (r in repo.dueReminders()) {
            if (repo.markNotifiedIfNew(r)) Notifications.show(applicationContext, r)
        }
        return Result.success()
    }

    companion object {
        private const val OLD_NAME = "daily_sync"
        private const val NAME = "daily_morning"
        private const val NOW = "check_now"

        fun schedule(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(OLD_NAME) // เวอร์ชันก่อนรันตามเวลาที่ติดตั้งแอป ไม่ใช่ตอนเช้า
            val req = PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(ReminderRules.minutesUntilMorning(LocalDateTime.now()), TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        /** ตอนเปิดแอป — กันพลาดในเครื่องที่ประหยัดแบตจนงานตอนเช้าไม่ได้รัน */
        fun checkNow(context: Context) {
            WorkManager.getInstance(context)
                .enqueueUniqueWork(NOW, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<DailyWorker>().build())
        }
    }
}

object Notifications {
    /** บันทึกผลหลังครบกำหนด */
    private const val CHANNEL = "billing"
    /** ใกล้จ่าย/วันจ่าย — ความสำคัญสูงเพื่อให้เด้งบนจอ (ผู้ใช้ปรับได้ในตั้งค่าเครื่อง) */
    private const val PAY_CHANNEL = "payment"
    private const val TEST_ID = 9_000_001

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_DEFAULT),
        )
        nm.createNotificationChannel(
            NotificationChannel(PAY_CHANNEL, context.getString(R.string.notif_channel_pay), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    fun cancelAll(context: Context) = NotificationManagerCompat.from(context).cancelAll()

    /** รวมทั้งสิทธิ์บน Android 13+ และกรณีปิดแจ้งเตือนของแอปในตั้งค่าเครื่อง */
    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, r: Reminder) {
        val amount = r.amount.money()
        val title = when (r.type) {
            ReminderType.PAY_SOON ->
                if (r.daysLeft == 1) context.getString(R.string.notif_tomorrow_title, r.serviceName, amount)
                else context.getString(R.string.notif_soon_title, r.daysLeft, r.serviceName, amount)
            ReminderType.PAY_DAY -> context.getString(R.string.notif_today_title, r.serviceName, amount)
            ReminderType.FOLLOW_UP -> context.getString(R.string.notif_followup_title, r.serviceName)
        }
        val body = when {
            r.type == ReminderType.FOLLOW_UP -> context.getString(R.string.notif_followup_body)
            r.surveyPending -> context.getString(R.string.notif_pay_body_survey, r.renewalDate.pretty())
            else -> context.getString(R.string.notif_pay_body, r.renewalDate.pretty())
        }
        // รอบบิลเดียวกันใช้ id เดียว: แจ้งเตือนใหม่แทนที่อันเก่า ไม่ค้าง "อีก 3 วัน" ไว้ในวันจ่าย
        post(context, if (r.type == ReminderType.FOLLOW_UP) CHANNEL else PAY_CHANNEL, r.cycleId.toInt(), title, body, r.serviceId)
    }

    /** ปุ่ม "ลองส่งแจ้งเตือน" ในหน้าตั้งค่า — บอกชัดว่าเป็นตัวอย่าง */
    fun showTest(context: Context, type: ReminderType) {
        val soon = type == ReminderType.PAY_SOON
        val date = LocalDate.now().plusDays(if (soon) StudyConfig.SURVEY_DAYS_BEFORE_RENEWAL else 0)
        post(
            context, PAY_CHANNEL, if (soon) TEST_ID + 1 else TEST_ID,
            if (soon) context.getString(R.string.notif_test_soon_title, StudyConfig.SURVEY_DAYS_BEFORE_RENEWAL.toInt())
            else context.getString(R.string.notif_test_title),
            context.getString(R.string.notif_test_body, date.pretty()), null,
        )
    }

    private fun post(context: Context, channel: String, id: Int, title: String, body: String, serviceId: Long?) {
        if (!canPost(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            serviceId?.let { putExtra(MainActivity.EXTRA_SERVICE_ID, it) }
        }
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (channel == PAY_CHANNEL) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // สิทธิ์ถูกเพิกถอนระหว่างทาง — ข้าม
        }
    }
}
