package com.example.subsscription.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.example.subsscription.domain.ForegroundEvent
import com.example.subsscription.domain.ForegroundTime

/**
 * อ่านเวลาใช้งานจาก UsageStatsManager เฉพาะ package ใน whitelist (ข้อ 7)
 * - Android 15+ (API 35) ส่งรายชื่อ package ให้ระบบกรองตั้งแต่ต้นทาง
 * - เวอร์ชันต่ำกว่า ระบบคืนเหตุการณ์ทุกแอป → ทิ้งเหตุการณ์นอก whitelist ทันทีระหว่างวนอ่าน ไม่เก็บ
 * เก็บเพียง package + เวลา ไม่มีชื่อเรื่องหรือเนื้อหา
 */
class UsageStatsReader(private val context: Context) {

    fun hasAccess(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * เวลาของเหตุการณ์เก่าสุดที่ระบบยังเก็บไว้ในช่วงนี้ — ใช้แยก "ไม่ได้ใช้" ออกจาก "ระบบลบข้อมูลไปแล้ว"
     * Android 15+ ขอเฉพาะเหตุการณ์เปิด/ปิดจอ เวอร์ชันต่ำกว่าอ่านแค่เวลาของเหตุการณ์แรก ไม่อ่านและไม่เก็บว่าเป็นแอปไหน
     */
    fun earliestEventMillis(start: Long, end: Long): Long? {
        if (end <= start || !hasAccess()) return null
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val events: UsageEvents? = if (Build.VERSION.SDK_INT >= 35) {
            usm.queryEvents(
                UsageEventsQuery.Builder(start, end)
                    .setEventTypes(UsageEvents.Event.SCREEN_INTERACTIVE, UsageEvents.Event.SCREEN_NON_INTERACTIVE)
                    .build()
            )
        } else {
            usm.queryEvents(start, end)
        }
        val e = UsageEvents.Event()
        return if (events != null && events.getNextEvent(e)) e.timeStamp else null
    }

    /** เวลา foreground (มิลลิวินาที) ต่อ package ในช่วง [start, end) */
    fun foregroundMillis(whitelist: Set<String>, start: Long, end: Long): Map<String, Long> {
        if (whitelist.isEmpty() || end <= start || !hasAccess()) return emptyMap()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyMap()

        val events: UsageEvents? = if (Build.VERSION.SDK_INT >= 35) {
            val query = UsageEventsQuery.Builder(start, end)
                .setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED, UsageEvents.Event.ACTIVITY_PAUSED)
                .setPackageNames(*whitelist.toTypedArray())
                .build()
            usm.queryEvents(query)
        } else {
            usm.queryEvents(start, end)
        }
        events ?: return emptyMap()

        val kept = ArrayList<ForegroundEvent>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            val pkg = e.packageName ?: continue
            if (pkg !in whitelist) continue // ไม่เก็บการใช้งานของแอปนอกรายการ
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> kept += ForegroundEvent(pkg, true, e.timeStamp)
                UsageEvents.Event.ACTIVITY_PAUSED -> kept += ForegroundEvent(pkg, false, e.timeStamp)
            }
        }
        return ForegroundTime.compute(kept, whitelist, start, end)
    }
}
