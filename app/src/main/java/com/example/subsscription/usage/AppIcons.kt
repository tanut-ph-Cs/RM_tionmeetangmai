package com.example.subsscription.usage

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.subsscription.domain.ServiceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * ไอคอนจริงของแอปบริการที่ติดตั้งอยู่ในเครื่อง — เฉพาะ package ใน ServiceCatalog (ประกาศไว้ใน <queries>)
 * อ่านจากเครื่องตอนแสดงผลเท่านั้น ไม่ดาวน์โหลดและไม่บันทึก
 */
object AppIcons {
    private const val SIZE_PX = 192
    private val cache = ConcurrentHashMap<String, Bitmap>()

    fun cached(catalogId: String): Bitmap? = cache[catalogId]

    /** null = ไม่ได้ติดตั้ง หรือเป็นบริการที่พิมพ์ชื่อเอง (ไม่จำผล เผื่อผู้ใช้ติดตั้งทีหลัง) */
    suspend fun load(context: Context, catalogId: String): Bitmap? {
        cache[catalogId]?.let { return it }
        val pkg = ServiceCatalog.all.firstOrNull { it.id == catalogId }?.packageName ?: return null
        return withContext(Dispatchers.IO) {
            try {
                context.packageManager.getApplicationIcon(pkg).toBitmap(SIZE_PX, SIZE_PX).also { cache[catalogId] = it }
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }
}
