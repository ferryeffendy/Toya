package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.AccountBalance
import com.example.ui.icons.AccountBalanceWallet
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Payments
import com.example.ui.icons.Schedule
import com.example.ui.icons.WarningAmber
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.PaymentMethodHelper

/**
 * Blok 3 POS (Pure Azure & Leaf Settlement Console):
 * Fokus tajam pada Status Pelunasan (Lunas Leaf Green vs Kasbon Amber),
 * Metode Bayar (Tunai / QRIS / Transfer) dengan ikon semantik,
 * serta panel DP / Uang Muka ([PosKasbonDpPanel]) yang mengembang halus saat Kasbon dipilih.
 */
@Composable
fun PosPaymentOptionsSection(
    metodeBayar: String,
    status: String,
    uangMuka: Long,
    hasSelectedCustomer: Boolean = true,
    isCompactHeight: Boolean = false,
    totalHargaProvider: () -> Double,
    onSelectMetodeBayar: (String) -> Unit,
    onSelectStatus: (String) -> Unit,
    onSetUangMuka: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest

    val isKasbon = status.equals("Kasbon", ignoreCase = true)
    val isLunas = status.equals("Lunas", ignoreCase = true)
    val isBayarSebagian = PaymentMethodHelper.isPartialPayment(metodeBayar)

    val cardBorder by animateColorAsState(
        targetValue = if (isKasbon || isBayarSebagian) {
            toyaColors.warning.copy(alpha = 0.42f)
        } else {
            borderColor
        },
        animationSpec = tween(180),
        label = "pos_payment_card_border"
    )

    val verticalPad = if (isCompactHeight) 8.dp else 10.dp
    val innerGap = if (isCompactHeight) 6.dp else 8.dp

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = cardBg,
        border = BorderStroke(ToyaCardDefaults.borderWidth, cardBorder),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_payment_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPad),
            verticalArrangement = Arrangement.spacedBy(innerGap)
        ) {
            // Baris 1: Status Pelunasan (Lunas Leaf Green vs Kasbon Amber — kontras tinggi)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isLunasSelected = isLunas && !isBayarSebagian
                val lunasBg by animateColorAsState(
                    targetValue = if (isLunasSelected) toyaColors.success else toyaColors.surfaceContainerLow,
                    animationSpec = tween(180),
                    label = "pos_status_lunas_bg"
                )
                val lunasBorder by animateColorAsState(
                    targetValue = if (isLunasSelected) toyaColors.success else borderColor,
                    animationSpec = tween(180),
                    label = "pos_status_lunas_border"
                )
                val lunasFg by animateColorAsState(
                    targetValue = if (isLunasSelected) toyaColors.onSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "pos_status_lunas_fg"
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = lunasBg,
                    border = BorderStroke(
                        if (isLunasSelected) 1.5.dp else ToyaCardDefaults.borderWidth,
                        lunasBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .semantics { selected = isLunasSelected }
                        .pressClickEffect(
                            pressedScale = 0.96f,
                            role = Role.RadioButton
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectStatus("Lunas")
                        }
                        .testTag("chip_status_lunas")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLunasSelected) {
                                IconixtoIcons.Bulk.CheckCircle
                            } else {
                                IconixtoIcons.Linear.CheckCircle
                            },
                            contentDescription = null,
                            tint = lunasFg,
                            modifier = Modifier.size(ToyaIconSize.sm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tx_status_lunas_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isLunasSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = lunasFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val isKasbonSelected = isKasbon || isBayarSebagian
                val kasbonBg by animateColorAsState(
                    targetValue = if (isKasbonSelected) toyaColors.warning else toyaColors.surfaceContainerLow,
                    animationSpec = tween(180),
                    label = "pos_status_kasbon_bg"
                )
                val kasbonBorder by animateColorAsState(
                    targetValue = if (isKasbonSelected) toyaColors.warning else borderColor,
                    animationSpec = tween(180),
                    label = "pos_status_kasbon_border"
                )
                val kasbonFg by animateColorAsState(
                    targetValue = if (isKasbonSelected) toyaColors.onWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "pos_status_kasbon_fg"
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = kasbonBg,
                    border = BorderStroke(
                        if (isKasbonSelected) 1.5.dp else ToyaCardDefaults.borderWidth,
                        kasbonBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .semantics { selected = isKasbonSelected }
                        .pressClickEffect(
                            pressedScale = 0.96f,
                            role = Role.RadioButton
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectStatus("Kasbon")
                        }
                        .testTag("chip_status_kasbon")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isKasbonSelected) {
                                IconixtoIcons.Bulk.Schedule
                            } else {
                                IconixtoIcons.Linear.Schedule
                            },
                            contentDescription = null,
                            tint = kasbonFg,
                            modifier = Modifier.size(ToyaIconSize.sm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tx_status_kasbon_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isKasbonSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = kasbonFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Baris 2: Cara Bayar (Tunai, QRIS, Transfer) dengan ikon semantik Pure Azure
            val paymentMethods: List<Triple<String, String, ImageVector>> = listOf(
                Triple("Cash", stringResource(R.string.payment_method_tunai), IconixtoIcons.Linear.Payments),
                Triple("QRIS", stringResource(R.string.tx_method_qris), IconixtoIcons.Linear.AccountBalanceWallet),
                Triple("Transfer", stringResource(R.string.tx_method_transfer), IconixtoIcons.Linear.AccountBalance)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { (rawMethod, label, icon) ->
                    val isSelected = !isBayarSebagian && metodeBayar.equals(rawMethod, ignoreCase = true)
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerLow,
                        animationSpec = tween(160),
                        label = "pos_method_bg_$rawMethod"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else borderColor,
                        animationSpec = tween(160),
                        label = "pos_method_border_$rawMethod"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(160),
                        label = "pos_method_fg_$rawMethod"
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = chipBg,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            chipBorder
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .semantics { selected = isSelected }
                            .pressClickEffect(
                                pressedScale = 0.96f,
                                role = Role.RadioButton
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMetodeBayar(rawMethod)
                                if (isKasbon) {
                                    onSelectStatus("Lunas")
                                }
                            }
                            .testTag("chip_metode_${rawMethod.lowercase()}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = chipFg,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = chipFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Peringatan lembut bila Kasbon dipilih namun pelanggan belum dipilih
            AnimatedVisibility(
                visible = isKasbon && !hasSelectedCustomer,
                enter = fadeIn(tween(150)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = toyaColors.warningContainer,
                    border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Bulk.WarningAmber,
                            contentDescription = null,
                            tint = toyaColors.warning,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.tx_kasbon_need_customer_hint),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onWarningContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bagian DP / Uang Muka (hanya membaca totalHargaProvider saat Kasbon aktif)
            AnimatedVisibility(visible = isKasbon) {
                val activeDpChannel = PaymentMethodHelper.extractChannel(metodeBayar)
                PosKasbonDpPanel(
                    uangMuka = uangMuka,
                    dpChannel = activeDpChannel,
                    totalHargaProvider = totalHargaProvider,
                    onApplyPartialPayment = { dpVal, channel ->
                        onSelectMetodeBayar(PaymentMethodHelper.formatPartialStorageValue(channel))
                        onSetUangMuka(dpVal)
                    },
                    onSelectDpChannel = { channel ->
                        if (uangMuka > 0L || isBayarSebagian) {
                            onSelectMetodeBayar(PaymentMethodHelper.formatPartialStorageValue(channel))
                        }
                    },
                    onResetFullKasbon = {
                        onSelectStatus("Kasbon")
                    }
                )
            }
        }
    }
}
