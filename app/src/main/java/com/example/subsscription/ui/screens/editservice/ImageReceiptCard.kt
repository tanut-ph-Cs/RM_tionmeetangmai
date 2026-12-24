package com.example.subsscription.ui.screens.editservice

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.domain.ImageReceipt
import com.example.subsscription.ui.components.CardShape
import com.example.subsscription.ui.components.ChoiceChips
import com.example.subsscription.ui.components.FieldLabel
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsBox
import com.example.subsscription.ui.money
import com.example.subsscription.ui.theme.Ws
import kotlinx.coroutines.launch

/** เลือกภาพหน้าจอรายการจ่ายเงิน → อ่านในเครื่อง → กรอกให้ และแสดงภาพไว้เทียบก่อนบันทึก */
@Composable
internal fun ImageReceiptCard(vm: EditServiceViewModel, onRead: (ImageReceipt) -> Unit, onAmount: (Double) -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<Bitmap, ImageReceipt>?>(null) }
    var chosen by remember { mutableStateOf<Double?>(null) }
    // ตัวเลือกภาพของระบบ: แอปเห็นเฉพาะภาพที่เลือก ไม่ต้องขอสิทธิ์ดูรูปทั้งเครื่อง
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true; failed = false; chosen = null
            result = vm.readImage(uri)
            failed = result == null
            result?.second?.let { r -> chosen = r.amounts.singleOrNull(); onRead(r) }
            busy = false
        }
    }
    WsBox(spacing = 12.dp) {
        FieldLabel(stringResource(R.string.img_title))
        TinyLabel(stringResource(R.string.img_note))
        GhostButton(
            stringResource(if (busy) R.string.img_busy else R.string.img_button),
            { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy,
        )
        if (failed) Text(stringResource(R.string.img_failed), color = Ws.colors.bad, style = MaterialTheme.typography.bodySmall)
        result?.let { (bitmap, r) ->
            Image(bitmap.asImageBitmap(), stringResource(R.string.img_desc), Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(CardShape), contentScale = ContentScale.Fit)
            if (r.amounts.size > 1) {
                FieldLabel(stringResource(R.string.img_many_amounts))
                ChoiceChips(r.amounts, chosen, { stringResource(R.string.baht_format, it.money()) }, { chosen = it; onAmount(it) })
            }
            Text(
                stringResource(when {
                    r.isEmpty -> R.string.img_nothing
                    r.foreign != null -> R.string.img_foreign
                    r.amounts.isEmpty() -> R.string.img_no_amount
                    else -> R.string.img_check
                }),
                color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall,
            )
            if (!r.isEmpty && r.date == null) {
                Text(stringResource(R.string.img_no_date), color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
