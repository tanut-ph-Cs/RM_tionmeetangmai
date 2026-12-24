package com.example.subsscription.ui.screens.editservice

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.subsscription.R
import com.example.subsscription.domain.Currencies
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.money
import com.example.subsscription.ui.pretty
import com.example.subsscription.ui.theme.Ws
import java.time.LocalDate

enum class RateStatus { IDLE, LOADING, FAILED }

/** อัตราแลกเปลี่ยนและยอดบาทโดยประมาณ — แสดงเมื่อเลือกสกุลเงินที่ไม่ใช่บาท */
@Composable
internal fun RateFields(
    currency: String, amount: Double?, rate: String, rateDate: LocalDate?, status: RateStatus, onRate: (String) -> Unit,
) {
    if (currency == Currencies.BAHT) return
    WsTextField(rate, onRate, stringResource(R.string.fx_rate_label, currency), number = true)
    when {
        status == RateStatus.LOADING -> TinyLabel(stringResource(R.string.fx_loading))
        status == RateStatus.FAILED -> Text(stringResource(R.string.fx_failed), color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall)
        rateDate != null -> TinyLabel(stringResource(R.string.fx_source, rateDate.pretty()))
    }
    val r = rate.toDoubleOrNull()
    if (amount != null && r != null && r > 0) {
        Text(
            stringResource(R.string.fx_result, ForeignAmount(amount, currency).toBaht(r).money()),
            color = Ws.colors.accent, style = MaterialTheme.typography.titleMedium,
        )
    }
    Text(stringResource(R.string.fx_note), color = Ws.colors.warn, style = MaterialTheme.typography.bodySmall)
}
