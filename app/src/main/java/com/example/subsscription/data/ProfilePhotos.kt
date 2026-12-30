package com.example.subsscription.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * รูปโปรไฟล์ของผู้ใช้แต่ละคน เก็บในพื้นที่ส่วนตัวของแอปในเครื่องเท่านั้น
 * เก็บเป็นสำเนาย่อที่เข้ารหัสใหม่ จึงไม่มีข้อมูลแฝงจากภาพต้นฉบับ เช่น พิกัดที่ถ่าย
 */
class ProfilePhotos(private val context: Context) {
    private fun file(key: String) = File(File(context.filesDir, "profile_photos"), "$key.jpg")

    suspend fun save(key: String, uri: Uri) = withContext(Dispatchers.IO) {
        val src = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val shortest = minOf(info.size.width, info.size.height)
            if (shortest > SIDE) d.setTargetSampleSize(shortest / SIDE)
        }
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val target = file(key).apply { parentFile?.mkdirs() }
        // เขียนไฟล์ชั่วคราวก่อน — ถ้าล้มกลางทาง รูปเดิมยังอยู่
        val tmp = File(target.path + ".tmp")
        tmp.outputStream().use { Bitmap.createScaledBitmap(square, SIDE, SIDE, true).compress(Bitmap.CompressFormat.JPEG, 88, it) }
        if (!tmp.renameTo(target)) throw IOException("rename failed")
    }

    suspend fun load(key: String): Bitmap? = withContext(Dispatchers.IO) {
        file(key).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    }

    fun delete(key: String) { file(key).delete() }

    private companion object { const val SIDE = 512 }
}
