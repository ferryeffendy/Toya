package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PaymentMethodHelper
import kotlin.math.roundToLong

@Composable
internal fun PosKasbonDpPanel(
    uangMuka: Long,
    dpChannel: String,
    totalHargaProvider: () -> Double,
    onApplyPartialPayment: (Long, String) -> Unit,
    onSelectDpChannel: (String) -> Unit,
    onResetFullKasbon: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    val totalBelanjaLong = totalHargaProvider().roundToLong().coerceAtLeast(0L)
    val sisaKasbonPreview = (totalBelanjaLong - uangMuka).coerceAtLeast(0L)
    var posDpInput by remember {
        mutableStateOf(if (uangMuka > 0L) uangMuka.toString() else "")
    }

    LaunchedEffect(uangMuka) {
        val parsedInput = posDpInput.toLongOrNull() ?: 0L
        if (uangMuka == 0L && posDpInput.isNotEmpty()) {
            posDpInput = ""
        } else if (uangMuka > 0L && parsedInput != uangMuka) {
            posDpInput = uangMuka.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tx_dp_section_title),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (uangMuka > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.tx_dp_remaining_preview,
                        FormatUtils.formatRupiah(sisaKasbonPreview.toDouble())
                    ),
                    style = ToyaNumericTypography.badgeCounter.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = toyaColors.warning,
                    maxLines = 1
                )
            }
        }

        val labelFullKasbon = stringResource(R.string.tx_payment_full_kasbon)
        val labelHalfDp = stringResource(R.string.tx_dp_preset_50_label)
        val label10kDp = stringResource(R.string.tx_dp_preset_10k_label)
        val dpPresetOptions = remember(totalBelanjaLong, labelFullKasbon, labelHalfDp, label10kDp) {
            buildList {
                add(0L to labelFullKasbon)
                if (totalBelanjaLong > 1L) {
                    val half = totalBelanjaLong / 2L
                    if (half in 1L until totalBelanjaLong) {
                        add(half to labelHalfDp)
                    }
                    if (10_000L in 1L until totalBelanjaLong && 10_000L != half) {
                        add(10_000L to label10kDp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.itemGap)
        ) {
            dpPresetOptions.forEach { (dpVal, label) ->
                val isCurrent = uangMuka == dpVal
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (isCurrent) toyaColors.warningContainer else toyaColors.surfaceContainerLow,
                    border = BorderStroke(
                        ToyaCardDefaults.borderWidth,
                        if (isCurrent) toyaColors.warning else borderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .semantics { selected = isCurrent }
                        .clickable(role = Role.RadioButton) {
                            if (dpVal > 0L) {
                                posDpInput = dpVal.toString()
                                onApplyPartialPayment(dpVal, dpChannel)
                            } else {
                                posDpInput = ""
                                onResetFullKasbon()
                            }
                        }
                        .testTag("chip_pos_dp_$dpVal")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) {
                                toyaColors.onWarningContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val isDpExceedingTotal = uangMuka > totalBelanjaLong
        OutlinedTextField(
            value = posDpInput,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }
                posDpInput = digits
                val parsed = digits.toLongOrNull() ?: 0L
                if (parsed > 0L) {
                    onApplyPartialPayment(parsed, dpChannel)
                } else {
                    onResetFullKasbon()
                }
            },
            label = { Text(stringResource(R.string.tx_uang_muka_label)) },
            placeholder = { Text(stringResource(R.string.tx_dp_placeholder)) },
            prefix = {
                Text(
                    text = stringResource(R.string.currency_rp_prefix),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            textStyle = ToyaNumericTypography.transactionAmount.copy(
                fontWeight = FontWeight.SemiBold
            ),
            isError = isDpExceedingTotal,
            supportingText = if (isDpExceedingTotal) {
                {
                    Text(
                        text = stringResource(
                            R.string.tx_dp_exceeds_inline,
                            FormatUtils.formatRupiah(totalBelanjaLong.toDouble())
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                null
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
                .testTag("input_pos_dp"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        AnimatedVisibility(visible = uangMuka > 0L) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.tx_dp_method_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val dpChannels = listOf(
                    PaymentMethodHelper.METHOD_CASH to stringResource(R.string.payment_method_tunai),
                    PaymentMethodHelper.METHOD_QRIS to stringResource(R.string.tx_method_qris),
                    PaymentMethodHelper.METHOD_TRANSFER to stringResource(R.string.tx_method_transfer)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dpChannels.forEach { (rawChannel, label) ->
                        val isSelected = dpChannel.equals(rawChannel, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .semantics { selected = isSelected }
                                .clickable(role = Role.RadioButton) {
                                    onSelectDpChannel(rawChannel)
                                }
                                .testTag("chip_pos_dp_method_${rawChannel.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
