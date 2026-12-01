package com.example.ui.screens.transaksi

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Kurir
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PaymentMethodHelper
import com.example.util.TransactionCommissionBreakdown

@Composable
internal fun TransaksiEditTotalAndCommissionCard(
    previewTotalHarga: Double,
    editSelectedKurir: Kurir?,
    editKomisiBreakdown: TransactionCommissionBreakdown
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tx_edit_new_total),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatRupiah(previewTotalHarga),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (editSelectedKurir != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.tx_edit_commission_fmt,
                            editSelectedKurir.nama,
                            FormatUtils.formatRupiah(editKomisiBreakdown.perGalonRate)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(
                            editKomisiBreakdown.totalKomisi.coerceIn(0.0, previewTotalHarga.coerceAtLeast(0.0))
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun TransaksiEditPartialDpSection(
    editDpChannel: String,
    previewTotalLong: Long,
    parsedEditDp: Long,
    editUangMuka: String,
    onSelectDpChannel: (String) -> Unit,
    onEditUangMukaChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors

    Text(
        text = stringResource(R.string.tx_dp_method_label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val dpChannels = listOf(
            PaymentMethodHelper.METHOD_CASH to stringResource(R.string.payment_method_tunai),
            PaymentMethodHelper.METHOD_QRIS to stringResource(R.string.tx_method_qris),
            PaymentMethodHelper.METHOD_TRANSFER to stringResource(R.string.tx_method_transfer)
        )
        dpChannels.forEach { (rawChannel, label) ->
            ToyaFilterPill(
                label = label,
                selected = editDpChannel.equals(rawChannel, ignoreCase = true),
                onClick = { onSelectDpChannel(rawChannel) },
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chip_edit_tx_dp_method_${rawChannel.lowercase()}")
            )
        }
    }
    val label25 = stringResource(R.string.tx_dp_preset_25)
    val label50 = stringResource(R.string.tx_dp_preset_50)
    val label10k = stringResource(R.string.tx_dp_preset_10k)
    val label20k = stringResource(R.string.tx_dp_preset_20k)
    val editDpPresets = remember(previewTotalLong, label25, label50, label10k, label20k) {
        if (previewTotalLong <= 1L) emptyList()
        else listOfNotNull(
            ((previewTotalLong * 25) / 100).takeIf { it in 1L until previewTotalLong }?.let { label25 to it },
            ((previewTotalLong * 50) / 100).takeIf { it in 1L until previewTotalLong }?.let { label50 to it },
            10_000L.takeIf { it in 1L until previewTotalLong }?.let { label10k to it },
            20_000L.takeIf { it in 1L until previewTotalLong }?.let { label20k to it }
        ).distinctBy { it.second }
    }
    if (editDpPresets.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            editDpPresets.forEach { (label, presetAmount) ->
                val isSelected = parsedEditDp == presetAmount
                ToyaFilterPill(
                    label = stringResource(
                        R.string.tx_dp_preset_amount_fmt,
                        label,
                        FormatUtils.formatRupiah(presetAmount.toDouble())
                    ),
                    selected = isSelected,
                    onClick = { onEditUangMukaChange(presetAmount.toString()) },
                    modifier = Modifier.testTag("chip_edit_tx_dp_$presetAmount")
                )
            }
        }
    }

    val editSisaPreview = (previewTotalLong - parsedEditDp).coerceAtLeast(0L)
    val isEditDpOutOfRange = parsedEditDp <= 0L || parsedEditDp > previewTotalLong
    val isEditDpTooHigh = parsedEditDp > previewTotalLong && previewTotalLong > 0L
    val isEditDpZero = parsedEditDp <= 0L
    OutlinedTextField(
        value = editUangMuka,
        onValueChange = { onEditUangMukaChange(it.filter { c -> c.isDigit() }) },
        prefix = {
            Text(
                text = stringResource(R.string.currency_rp_prefix),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold
        ),
        label = { Text(stringResource(R.string.tx_uang_muka_label)) },
        isError = isEditDpOutOfRange,
        supportingText = when {
            isEditDpTooHigh -> {
                {
                    Text(
                        text = stringResource(
                            R.string.tx_dp_exceeds_inline,
                            FormatUtils.formatRupiah(previewTotalLong.toDouble())
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            isEditDpZero -> {
                {
                    Text(
                        text = stringResource(R.string.msg_dp_zero_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewOnFocus()
            .testTag("input_edit_tx_dp"),
        shape = RoundedCornerShape(ToyaRadius.lg),
        colors = ToyaFieldDefaults.softOutlinedColors()
    )
    Text(
        text = stringResource(R.string.tx_dp_remaining_preview, FormatUtils.formatRupiah(editSisaPreview.toDouble())),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = toyaColors.warning
    )
}
