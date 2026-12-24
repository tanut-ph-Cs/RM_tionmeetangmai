package com.example.subsscription.data

import android.content.Context
import com.example.subsscription.domain.LinearWorthModel
import com.example.subsscription.domain.WorthModel
import org.json.JSONObject

/**
 * โหลดโมเดลจาก assets/model_v1.json (ฝึกนอกแอปด้วย Python/scikit-learn)
 * รูปแบบ: {"version": "...", "type": "linear", "intercept": β0, "coef_cost": β1, "coef_hours": β2}
 * ไม่มีไฟล์ / อ่านไม่ได้ → null = สถานะ NO_MODEL
 *
 * build debug มีไฟล์ตัวอย่างใน src/debug/assets เพื่อทดลองหน้าจอเท่านั้น (ไม่ใช่โมเดลจริง)
 */
object ModelLoader {
    const val ASSET_NAME = "model_v1.json"

    fun load(context: Context): WorthModel? = runCatching {
        val json = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val o = JSONObject(json)
        when (o.optString("type", "linear")) {
            "linear" -> LinearWorthModel(
                version = o.getString("version"),
                intercept = o.getDouble("intercept"),
                coefCost = o.getDouble("coef_cost"),
                coefHours = o.getDouble("coef_hours"),
            )
            else -> null // สูตรอื่น (ไม่เชิงเส้น) เพิ่ม implementation ของ WorthModel แล้วแยกที่นี่
        }
    }.getOrNull()
}
