package com.example.ui.screens.transaksi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaIconBadge
import com.example.ui.icons.Check
import com.example.ui.icons.Delete
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.TransaksiViewModel

internal enum class RiwayatFilterOption(@androidx.annotation.StringRes val labelRes: Int) {
    SEMUA(R.string.filter_all),
    HARI_INI(R.string.tx_filter_today),
    LUNAS(R.string.tx_filter_paid),
    KASBON(R.string.tx_filter_kasbon),
    DIHAPUS(R.string.tx_filter_deleted)
}

@Composable
internal fun RiwayatTransaksiSummaryBanner(
    selectedFilter: RiwayatFilterOption,
    filteredSize: Int,
    activeFilteredSize: Int,
    totalGalonFiltered: Int,
    totalNominalFiltered: Double,
    totalLunasFiltered: Double,
    totalKasbonFiltered: Double
) {
    val toyaColors = MaterialTheme.toyaColors
    if (selectedFilter == RiwayatFilterOption.DIHAPUS) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.xl),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tx_history_deleted_banner_title, filteredSize),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = stringResource(R.string.tx_history_deleted_banner_sub),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.lg),
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToyaIconBadge(
                            containerColor = toyaColors.surfaceContainerLow,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            size = ToyaIconSize.badgeSm,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            HydroGalonIcon(
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.tx_history_summary_line, activeFilteredSize, totalGalonFiltered),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    ToyaAdaptiveCurrencyText(
                        amount = totalNominalFiltered,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 13.sp
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(toyaColors.surfaceContainerLow),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.tx_filter_paid),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ToyaAdaptiveCurrencyText(
                            amount = totalLunasFiltered,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = toyaColors.success,
                            minFontSize = 12.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.tx_filter_kasbon),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ToyaAdaptiveCurrencyText(
                            amount = totalKasbonFiltered,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = toyaColors.warning,
                            minFontSize = 12.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RiwayatMarkLunasDialog(
    target: TransaksiDetail,
    transaksiViewModel: TransaksiViewModel,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedMetodePelunasan by remember(target) { mutableStateOf("Cash") }
    ToyaConfirmDialog(
        title = stringResource(R.string.tx_mark_paid_title),
        message = stringResource(
            R.string.tx_mark_paid_confirm_msg,
            target.pelanggan?.nama ?: stringResource(R.string.tx_history_general_customer),
            FormatUtils.formatRupiah(target.transaksi.remainingKasbonAmount()),
            target.transaksi.jumlah
        ),
        confirmLabel = stringResource(R.string.tx_mark_paid_confirm_btn),
        icon = IconixtoIcons.Linear.Check,
        confirmTestTag = "btn_confirm_mark_lunas",
        dismissTestTag = "btn_cancel_mark_lunas",
        onDismiss = onDismiss,
        onConfirm = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            transaksiViewModel.markTransaksiLunas(target.transaksi.id, selectedMetodePelunasan)
            onDismiss()
        }
    ) {
        Text(
            text = stringResource(R.string.tx_mark_paid_method_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.payment_method_tunai),
                selected = selectedMetodePelunasan == "Cash",
                onClick = { selectedMetodePelunasan = "Cash" },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pill_lunas_cash")
            )
            ToyaFilterPill(
                label = stringResource(R.string.tx_method_qris),
                selected = selectedMetodePelunasan == "QRIS",
                onClick = { selectedMetodePelunasan = "QRIS" },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pill_lunas_qris")
            )
            ToyaFilterPill(
                label = stringResource(R.string.payment_method_transfer),
                selected = selectedMetodePelunasan == "Transfer",
                onClick = { selectedMetodePelunasan = "Transfer" },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pill_lunas_transfer")
            )
        }
    }
}

@Composable
internal fun RiwayatDeleteTransaksiDialog(
    target: TransaksiDetail,
    isKaryawan: Boolean,
    activeKaryawan: Kurir?,
    transaksiViewModel: TransaksiViewModel,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isAuditDeleted = KaryawanScopeHelper.isDeletedTransaksi(target.transaksi)
    val staffFallback = stringResource(R.string.action_role_staff_fallback)
    val deletedBy = KaryawanScopeHelper.extractDeletedByTransaksi(target.transaksi) ?: staffFallback
    val namaPelanggan = target.pelanggan?.nama ?: stringResource(R.string.tx_history_general_customer)
    val nominalFormatted = FormatUtils.formatRupiah(target.transaksi.total_harga)
    val messageText = when {
        isAuditDeleted -> stringResource(
            R.string.transaksi_delete_msg_perm,
            namaPelanggan,
            nominalFormatted,
            deletedBy
        )
        isKaryawan -> stringResource(
            R.string.transaksi_delete_msg_staff,
            namaPelanggan,
            nominalFormatted,
            activeKaryawan?.nama ?: staffFallback
        )
        else -> stringResource(
            R.string.transaksi_delete_msg_owner,
            namaPelanggan,
            nominalFormatted
        )
    }
    ToyaConfirmDialog(
        title = stringResource(
            if (isAuditDeleted) R.string.transaksi_delete_title_perm
            else R.string.transaksi_delete_title
        ),
        message = messageText,
        confirmLabel = stringResource(
            if (isAuditDeleted) R.string.action_delete_permanent
            else R.string.action_delete
        ),
        isDestructive = true,
        icon = IconixtoIcons.Linear.Delete,
        confirmTestTag = "btn_confirm_delete_tx",
        dismissTestTag = "btn_cancel_delete_tx",
        onDismiss = onDismiss,
        onConfirm = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (isAuditDeleted) {
                transaksiViewModel.permanentDeleteTransaksi(target.transaksi)
            } else {
                transaksiViewModel.deleteTransaksi(target.transaksi)
            }
            onDismiss()
        }
    )
}
