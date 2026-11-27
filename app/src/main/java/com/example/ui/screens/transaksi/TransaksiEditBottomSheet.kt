package com.example.ui.screens.transaksi

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaFormBottomSheet
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Lock
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.KomisiCalculator
import com.example.viewmodel.TransaksiViewModel
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
internal fun TransaksiEditBottomSheet(
    detail: TransaksiDetail,
    produkList: List<Produk>,
    kurirList: List<Kurir>,
    depotProfile: DepotProfile,
    isKaryawan: Boolean,
    activeKaryawan: Kurir?,
    transaksiViewModel: TransaksiViewModel,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors

    var editJumlah by rememberSaveable(detail) { mutableStateOf(detail.transaksi.jumlah.toString()) }
    var editHarga by rememberSaveable(detail) { mutableStateOf(detail.transaksi.harga_satuan.roundToInt().toString()) }
    var editMetode by rememberSaveable(detail) { mutableStateOf(detail.transaksi.metode_bayar) }
    var editStatus by rememberSaveable(detail) { mutableStateOf(detail.transaksi.status) }
    var editUangMuka by rememberSaveable(detail) { mutableStateOf(if (detail.transaksi.uangMuka > 0L) detail.transaksi.uangMuka.toString() else "") }
    val lockedEditKurirId = if (isKaryawan && activeKaryawan != null) activeKaryawan.id else null
    var editKurirId by rememberSaveable(detail, lockedEditKurirId) {
        mutableStateOf(lockedEditKurirId ?: detail.transaksi.id_kurir)
    }
    var editProdukId by rememberSaveable(detail) { mutableStateOf(detail.transaksi.id_produk) }
    var editWaterType by rememberSaveable(detail) { mutableStateOf(detail.transaksi.waterType) }

    val parsedJumlah = editJumlah.toIntOrNull() ?: 0
    val parsedHarga = editHarga.toDoubleOrNull() ?: 0.0
    val previewTotalHarga = parsedJumlah * parsedHarga
    val previewTotalLong = previewTotalHarga.roundToLong().coerceAtLeast(0L)
    val isEditBayarSebagian = editMetode.equals("Bayar Sebagian", ignoreCase = true)
    val parsedEditDp = editUangMuka.toLongOrNull() ?: 0L
    val isValidEdit = parsedJumlah > 0 && parsedHarga > 0.0 &&
        (!isEditBayarSebagian || (parsedEditDp > 0L && parsedEditDp < previewTotalLong))

    val jumlahFocus = remember { FocusRequester() }
    val hargaFocus = remember { FocusRequester() }

    ToyaFormBottomSheet(
        title = stringResource(R.string.tx_edit_dialog_title),
        subtitle = stringResource(
            R.string.tx_edit_dialog_subtitle,
            detail.pelanggan?.nama ?: stringResource(R.string.receipt_default_customer_umum)
        ),
        headerIcon = IconixtoIcons.Linear.Edit,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.pengeluaran_btn_save_changes),
        confirmEnabled = isValidEdit,
        confirmTestTag = "btn_submit_edit_tx",
        onConfirm = {
            if (isValidEdit) {
                val isFullPaidByDp = isEditBayarSebagian && parsedEditDp >= previewTotalLong
                val finalStatus = when {
                    isFullPaidByDp -> "Lunas"
                    isEditBayarSebagian -> "Kasbon"
                    else -> editStatus
                }
                val finalMetode = when {
                    isFullPaidByDp -> "Cash"
                    isEditBayarSebagian -> "Bayar Sebagian"
                    finalStatus.equals("Kasbon", ignoreCase = true) -> "-"
                    else -> editMetode.ifBlank { "Cash" }
                }
                val finalUangMuka = when {
                    isFullPaidByDp -> previewTotalLong
                    isEditBayarSebagian -> parsedEditDp
                    else -> 0L
                }
                focusManager.clearFocus()
                keyboardController?.hide()
                transaksiViewModel.updateTransaksi(
                    id = detail.transaksi.id,
                    tanggal = detail.transaksi.tanggal,
                    idPelanggan = detail.transaksi.id_pelanggan,
                    idKurir = editKurirId,
                    idProduk = editProdukId,
                    jumlah = parsedJumlah,
                    hargaSatuan = parsedHarga,
                    metodeBayar = finalMetode,
                    status = finalStatus,
                    uangMuka = finalUangMuka,
                    waterType = editWaterType,
                    onSuccess = onDismiss
                )
            }
        }
    ) {
        if (depotProfile.isBothType()) {
            Text(
                stringResource(R.string.pos_water_type_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.pos_water_type_ro),
                    selected = editWaterType == Transaksi.WATER_TYPE_RO,
                    onClick = { editWaterType = Transaksi.WATER_TYPE_RO },
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_edit_tx_water_ro")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.pos_water_type_mineral),
                    selected = editWaterType == Transaksi.WATER_TYPE_MINERAL,
                    onClick = { editWaterType = Transaksi.WATER_TYPE_MINERAL },
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_edit_tx_water_mineral")
                )
            }
        }
        if (produkList.isNotEmpty()) {
            Text(
                stringResource(R.string.pos_water_type_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                produkList.forEach { prod ->
                    val isSelected = editProdukId == prod.id
                    ToyaFilterPill(
                        label = prod.nama_produk,
                        selected = isSelected,
                        onClick = {
                            editProdukId = prod.id
                            if (prod.nama_produk.contains("mineral", ignoreCase = true)) {
                                editWaterType = Transaksi.WATER_TYPE_MINERAL
                            } else if (prod.nama_produk.contains("ro", ignoreCase = true)) {
                                editWaterType = Transaksi.WATER_TYPE_RO
                            }
                            editHarga = if (isKaryawan) {
                                KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
                                    pelanggan = detail.pelanggan,
                                    produk = prod,
                                    fallbackPrice = prod.harga
                                ).roundToInt().toString()
                            } else {
                                prod.harga.roundToInt().toString()
                            }
                        },
                        modifier = Modifier.testTag("chip_edit_tx_produk_${prod.id}")
                    )
                }
            }
        }

        OutlinedTextField(
            value = editJumlah,
            onValueChange = { editJumlah = it.filter { c -> c.isDigit() } },
            textStyle = MaterialTheme.typography.bodyLarge,
            label = {
                Text(
                    stringResource(R.string.tx_edit_qty_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            isError = parsedJumlah <= 0,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = if (isKaryawan) ImeAction.Done else ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { if (!isKaryawan) hargaFocus.requestFocus() },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(jumlahFocus)
                .bringIntoViewOnFocus()
                .testTag("input_edit_tx_jumlah"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        OutlinedTextField(
            value = editHarga,
            onValueChange = { if (!isKaryawan) editHarga = it.filter { c -> c.isDigit() } },
            readOnly = isKaryawan,
            prefix = {
                Text(
                    text = stringResource(R.string.currency_rp_prefix),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold,
                color = if (isKaryawan) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            ),
            label = {
                Text(
                    stringResource(R.string.produk_price_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = if (isKaryawan) {
                {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Lock,
                        contentDescription = stringResource(R.string.tx_price_locked_owner),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else null,
            supportingText = if (isKaryawan) {
                {
                    Text(
                        text = stringResource(R.string.tx_price_locked_owner),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else null,
            colors = ToyaFieldDefaults.softOutlinedColors(
                focusedContainerColor = if (isKaryawan) {
                    toyaColors.softInputSurface.copy(alpha = 0.6f)
                } else {
                    toyaColors.softInputSurface
                },
                unfocusedContainerColor = if (isKaryawan) {
                    toyaColors.softInputSurface.copy(alpha = 0.6f)
                } else {
                    toyaColors.softInputSurface
                },
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            isError = parsedHarga <= 0.0,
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
                .focusRequester(hargaFocus)
                .bringIntoViewOnFocus()
                .testTag("input_edit_tx_harga"),
            shape = RoundedCornerShape(ToyaRadius.lg)
        )

        val editSelectedKurir = remember(kurirList, editKurirId) {
            kurirList.find { it.id == editKurirId }
        }
        val editKomisiBreakdown = remember(editSelectedKurir, parsedJumlah) {
            KomisiCalculator.calculateTransactionCommission(
                kurir = editSelectedKurir,
                jumlah = parsedJumlah
            )
        }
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
                        color = toyaColors.onPastelCardMuted
                    )
                    Text(
                        text = FormatUtils.formatRupiah(previewTotalHarga),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = toyaColors.onPastelCard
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
                            color = toyaColors.onPastelCardMuted
                        )
                        Text(
                            text = FormatUtils.formatRupiah(editKomisiBreakdown.totalKomisi),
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

        Text(
            stringResource(R.string.tx_edit_payment_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        val isEditKasbon = editStatus.equals("Kasbon", ignoreCase = true)
        val isEditLunas = editStatus.equals("Lunas", ignoreCase = true)
        val isEditKasbonPenuh = isEditKasbon && !isEditBayarSebagian
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isCash = isEditLunas && !isEditBayarSebagian && editMetode.equals("Cash", ignoreCase = true)
            ToyaFilterPill(
                label = stringResource(R.string.tx_payment_cash_lunas),
                selected = isCash,
                onClick = {
                    editMetode = "Cash"
                    editStatus = "Lunas"
                    editUangMuka = ""
                },
                modifier = Modifier.testTag("chip_edit_tx_cash")
            )
            val isQris = isEditLunas && !isEditBayarSebagian && editMetode.equals("QRIS", ignoreCase = true)
            ToyaFilterPill(
                label = stringResource(R.string.tx_payment_qris_lunas),
                selected = isQris,
                onClick = {
                    editMetode = "QRIS"
                    editStatus = "Lunas"
                    editUangMuka = ""
                },
                modifier = Modifier.testTag("chip_edit_tx_qris")
            )
            val isTransfer = isEditLunas && !isEditBayarSebagian && editMetode.equals("Transfer", ignoreCase = true)
            ToyaFilterPill(
                label = stringResource(R.string.tx_payment_transfer_lunas),
                selected = isTransfer,
                onClick = {
                    editMetode = "Transfer"
                    editStatus = "Lunas"
                    editUangMuka = ""
                },
                modifier = Modifier.testTag("chip_edit_tx_transfer")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.tx_payment_partial_kasbon),
                selected = isEditBayarSebagian,
                onClick = {
                    editMetode = "Bayar Sebagian"
                    editStatus = "Kasbon"
                },
                selectedContainerColor = toyaColors.warningContainer,
                selectedContentColor = toyaColors.onWarningContainer,
                selectedBorderColor = toyaColors.warning,
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chip_edit_tx_partial")
            )
            ToyaFilterPill(
                label = stringResource(R.string.tx_payment_full_kasbon),
                selected = isEditKasbonPenuh,
                onClick = {
                    editStatus = "Kasbon"
                    editMetode = ""
                    editUangMuka = ""
                },
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedBorderColor = MaterialTheme.colorScheme.error,
                centerContent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chip_edit_tx_kasbon")
            )
        }

        if (detail.transaksi.uangMuka > 0L && isEditKasbonPenuh) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.chip),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        R.string.tx_edit_cancel_uang_muka_warning,
                        FormatUtils.formatRupiah(detail.transaksi.uangMuka.toDouble())
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        if (isEditBayarSebagian) {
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
                            onClick = { editUangMuka = presetAmount.toString() },
                            modifier = Modifier.testTag("chip_edit_tx_dp_${presetAmount}")
                        )
                    }
                }
            }

            val editSisaPreview = (previewTotalLong - parsedEditDp).coerceAtLeast(0L)
            val isEditDpOutOfRange = parsedEditDp <= 0L || parsedEditDp >= previewTotalLong
            val isEditDpTooHigh = parsedEditDp >= previewTotalLong && previewTotalLong > 0L
            OutlinedTextField(
                value = editUangMuka,
                onValueChange = { editUangMuka = it.filter { c -> c.isDigit() } },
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
                supportingText = if (isEditDpTooHigh) {
                    {
                        Text(
                            text = stringResource(
                                R.string.tx_dp_must_be_less_than_total,
                                FormatUtils.formatRupiah(previewTotalLong.toDouble())
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else null,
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
                color = toyaColors.onWarningContainer
            )
        }

        Text(
            stringResource(R.string.tx_edit_courier_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (isKaryawan && activeKaryawan != null) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeKaryawan.nama,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.onPastelCard
                    )
                    Text(
                        text = stringResource(R.string.staff_auto_courier_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.tx_kurir_none),
                    selected = editKurirId == null,
                    onClick = { editKurirId = null },
                    modifier = Modifier.testTag("chip_edit_tx_kurir_none")
                )
                kurirList.forEach { kurir ->
                    val isSelected = editKurirId == kurir.id
                    ToyaFilterPill(
                        label = kurir.nama,
                        selected = isSelected,
                        onClick = { editKurirId = kurir.id },
                        modifier = Modifier.testTag("chip_edit_tx_kurir_${kurir.id}")
                    )
                }
            }
        }
    }
}
