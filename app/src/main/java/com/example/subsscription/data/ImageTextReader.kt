package com.example.subsscription.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** ภาพที่ผู้ใช้เลือกกับตัวหนังสือในภาพ — อยู่ในหน่วยความจำเท่านั้น ไม่บันทึกลงเครื่อง */
class ImageText(val bitmap: Bitmap, val text: String)

/**
 * อ่านตัวหนังสือจากภาพที่ผู้ใช้เลือกเอง ด้วย ML Kit แบบโมเดลอยู่ในแอป (ภาพไม่ถูกส่งออกนอกเครื่อง)
 * โมเดลนี้อ่านอักษรละตินและตัวเลข ไม่รองรับภาษาไทย
 */
class ImageTextReader(private val context: Context) {

    suspend fun read(uri: Uri): ImageText {
        val bitmap = withContext(Dispatchers.IO) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SIDE) d.setTargetSampleSize((longest + MAX_SIDE - 1) / MAX_SIDE)
            }
        }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            // เรียงจากบนลงล่าง ให้ป้ายกับตัวเลขในแถวเดียวกันอยู่บรรทัดเดียวกัน
            val lines = result.textBlocks.flatMap { it.lines }.filter { it.boundingBox != null }.sortedBy { it.boundingBox!!.centerY() }
            val rows = mutableListOf<MutableList<com.google.mlkit.vision.text.Text.Line>>()
            for (l in lines) {
                val row = rows.lastOrNull()
                if (row != null && l.boundingBox!!.centerY() - row.first().boundingBox!!.centerY() < l.boundingBox!!.height() / 2) row += l
                else rows += mutableListOf(l)
            }
            ImageText(bitmap, rows.joinToString("\n") { r -> r.sortedBy { it.boundingBox!!.left }.joinToString(" ") { it.text } })
        } finally {
            recognizer.close()
        }
    }

    private companion object { const val MAX_SIDE = 3000 }
}
