package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KasbonPaymentBreakdown
import com.example.util.KaryawanScopeHelper
import com.example.util.PelangganAuditHelper

/**
 * Bottom sheet form Tambah / Edit Pelanggan dengan validasi harga khusus
 * dan pengingat lembut anti-duplikasi data pelanggan.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelangganFormDialog(
    title: String,
    pelanggan: Pelanggan?,
    existingPelanggan: List<Pelanggan> = emptyList(),
    kurirList: List<Kurir> = emptyList(),
    isKaryawan: Boolean = false,
    activeKaryawan: Kurir? = null,
    initialNama: String = "",
    onDismiss: () -> Unit,
    onConfirm: (nama: String, alamat: String, noHp: String, hargaKhusus: Double?, idKurirLangganan: Int?) -> Unit
) {
    var nama by rememberSaveable(pelanggan?.id, initialNama) {
        mutableStateOf(pelanggan?.nama ?: initialNama)
    }
    var alamat by rememberSaveable(pelanggan?.id) {
        mutableStateOf(KaryawanScopeHelper.cleanPelangganAlamat(pelanggan?.alamat ?: ""))
    }
    var noHp by rememberSaveable(pelanggan?.id) { mutableStateOf(pelanggan?.no_hp ?: "") }
    var hargaKhususStr by rememberSaveable(pelanggan?.id) {
        mutableStateOf(
            pelanggan?.harga_khusus?.takeIf { it > 0.0 }?.toLong()?.toString() ?: ""
        )
    }
    val lockedKurirId = if (isKaryawan && activeKaryawan != null) activeKaryawan.id else null
    var selectedKurirId by rememberSaveable(lockedKurirId, pelanggan?.id) {
        mutableStateOf<Int?>(lockedKurirId ?: pelanggan?.id_kurir_langganan)
    }
    val hasExistingOptionalData = remember(pelanggan?.id) {
        pelanggan != null && (
            KaryawanScopeHelper.cleanPelangganAlamat(pelanggan.alamat).isNotBlank() ||
                (pelanggan.harga_khusus != null && pelanggan.harga_khusus > 0.0) ||
                pelanggan.id_kurir_langganan != null
            )
    }
    var showOptionalFields by rememberSaveable(pelanggan?.id) { mutableStateOf(hasExistingOptionalData) }
    var errorMessage by rememberSaveable(pelanggan?.id) { mutableStateOf<String?>(null) }

    val duplicateCandidate = remember(nama, noHp, existingPelanggan, pelanggan?.id) {
        PelangganAuditHelper.findPotentialDuplicatePelanggan(
            nama = nama,
            noHp = noHp,
            existingList = existingPelanggan,
            excludeId = pelanggan?.id
        )
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val namaFocus = remember { FocusRequester() }
    val alamatFocus = remember { FocusRequester() }
    val hpFocus = remember { FocusRequester() }
    val hargaFocus = remember { FocusRequester() }
    val errorNameRequired = stringResource(R.string.pelanggan_form_error_name)

    LaunchedEffect(pelanggan?.id) {
        if (pelanggan == null && initialNama.isBlank()) {
            runCatching { namaFocus.requestFocus() }
        }
    }

    val submitForm = {
        if (nama.isBlank()) {
            errorMessage = errorNameRequired
        } else {
            val hKhusus = PelangganAuditHelper.normalizeSpecialPrice(hargaKhususStr.toDoubleOrNull())
            focusManager.clearFocus()
            keyboardController?.hide()
            onConfirm(nama.trim(), alamat.trim(), noHp.trim(), hKhusus, selectedKurirId)
        }
    }

    ToyaFormBottomSheet(
        title = title,
        subtitle = stringResource(R.string.pelanggan_form_subtitle_simple),
        headerIconContent = {
            HydroCustomerDropIcon(
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        },
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.action_save),
        confirmTestTag = "btn_save_pelanggan",
        onConfirm = submitForm
    ) {
        OutlinedTextField(
            value = nama,
            onValueChange = {
                nama = it
                errorMessage = null
            },
            label = { Text(stringResource(R.string.pelanggan_form_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { hpFocus.requestFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(namaFocus)
                .bringIntoViewOnFocus()
                .testTag("input_pelanggan_nama"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        if (duplicateCandidate != null) {
            val toyaColors = MaterialTheme.toyaColors
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.warningContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Info,
                        contentDescription = null,
                        tint = toyaColors.onWarningContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.pelanggan_duplicate_warning, duplicateCandidate.nama),
                        style = MaterialTheme.typography.labelSmall,
                        color = toyaColors.onWarningContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        val launchContactPicker = rememberContactPhonePicker(
            onPhonePicked = { normalizedPhone, contactName ->
                noHp = normalizedPhone
                if (nama.isBlank() && !contactName.isNullOrBlank()) {
                    nama = contactName
                }
                errorMessage = null
            },
            onError = { msg -> errorMessage = msg }
        )

        OutlinedTextField(
            value = noHp,
            onValueChange = { noHp = it.filter { c -> c.isDigit() || c == '+' } },
            label = { Text(stringResource(R.string.pelanggan_form_phone_label)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = if (showOptionalFields) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    if (showOptionalFields) {
                        alamatFocus.requestFocus()
                    }
                },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ),
            singleLine = true,
            trailingIcon = {
                IconButton(
                    onClick = launchContactPicker,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_form_pick_contact")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContactPhone,
                        contentDescription = stringResource(R.string.pelanggan_add_contact_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(hpFocus)
                .bringIntoViewOnFocus()
                .testTag("input_pelanggan_hp"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        FilledTonalButton(
            onClick = { showOptionalFields = !showOptionalFields },
            shape = RoundedCornerShape(ToyaRadius.pill),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ToyaSize.touchTarget)
                .testTag("btn_toggle_pelanggan_optional")
        ) {
            Text(
                text = if (showOptionalFields) {
                    stringResource(R.string.pelanggan_form_optional_hide)
                } else {
                    stringResource(R.string.pelanggan_form_optional_show)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        androidx.compose.animation.AnimatedVisibility(visible = showOptionalFields) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = alamat,
                    onValueChange = { alamat = it },
                    label = { Text(stringResource(R.string.pelanggan_form_address_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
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
                        .focusRequester(alamatFocus)
                        .bringIntoViewOnFocus()
                        .testTag("input_pelanggan_alamat"),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = ToyaFieldDefaults.softOutlinedColors()
                )

                Text(
                    text = stringResource(R.string.pelanggan_form_section_langganan),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )

                if (isKaryawan) {
                    val lockedHargaKhusus = pelanggan?.harga_khusus?.takeIf { it > 0.0 }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        color = MaterialTheme.toyaColors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = if (lockedHargaKhusus != null) {
                                        stringResource(
                                            R.string.pelanggan_special_price_short,
                                            FormatUtils.formatRupiah(lockedHargaKhusus)
                                        )
                                    } else {
                                        stringResource(R.string.pelanggan_price_normal)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.pelanggan_price_owner_managed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = hargaKhususStr,
                        onValueChange = { hargaKhususStr = it.filter { c -> c.isDigit() } },
                        label = { Text(stringResource(R.string.pelanggan_form_price_label)) },
                        placeholder = { Text(stringResource(R.string.pelanggan_form_price_placeholder)) },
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
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(hargaFocus)
                            .bringIntoViewOnFocus()
                            .testTag("input_pelanggan_harga"),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = ToyaFieldDefaults.softOutlinedColors()
                    )
                    Text(
                        text = stringResource(R.string.pelanggan_form_price_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = stringResource(R.string.pelanggan_form_kurir_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (isKaryawan && activeKaryawan != null) {
                    val toyaColors = MaterialTheme.toyaColors
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        color = toyaColors.pastelBlueCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.staff_auto_courier_prefix, activeKaryawan.nama),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onPastelCard
                            )
                            Text(
                                text = stringResource(R.string.staff_auto_customer_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onPastelCardMuted
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.pelanggan_form_kurir_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToyaFilterPill(
                            label = stringResource(R.string.tx_kurir_none),
                            selected = selectedKurirId == null,
                            onClick = { selectedKurirId = null },
                            modifier = Modifier.testTag("form_kurir_none")
                        )
                        kurirList.forEach { kurir ->
                            ToyaFilterPill(
                                label = kurir.nama,
                                selected = selectedKurirId == kurir.id,
                                onClick = { selectedKurirId = kurir.id },
                                modifier = Modifier.testTag("form_kurir_${kurir.id}")
                            )
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bottom sheet Pelunasan Kasbon dengan rincian Masuk Kas (maksimal sebesar sisa kasbon)
 * dan Kembalian otomatis bila nominal diterima melebihi tagihan.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelunasanKasbonDialog(
    pelanggan: Pelanggan,
    unpaidList: List<TransaksiDetail> = emptyList(),
    onDismiss: () -> Unit,
    onConfirmBayar: (breakdown: KasbonPaymentBreakdown, metodeBayar: String) -> Unit
) {
    var nominalStr by rememberSaveable(pelanggan.id) { mutableStateOf(pelanggan.sisa_kasbon.toLong().toString()) }
    var selectedMetode by rememberSaveable(pelanggan.id) { mutableStateOf("Cash") }
    var errorMessage by rememberSaveable(pelanggan.id) { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputNominal = nominalStr.toDoubleOrNull() ?: 0.0
    val breakdown = remember(pelanggan.sisa_kasbon, inputNominal) {
        PelangganAuditHelper.calculateKasbonPaymentBreakdown(
            sisaKasbon = pelanggan.sisa_kasbon,
            inputNominal = inputNominal
        )
    }

    val invalidAmountError = stringResource(R.string.pelanggan_kasbon_invalid_amount)
    val submitPelunasan = {
        val nominal = nominalStr.toDoubleOrNull()
        when {
            nominal == null || nominal <= 0 -> {
                errorMessage = invalidAmountError
            }
            else -> {
                focusManager.clearFocus()
                keyboardController?.hide()
                val finalBreakdown = PelangganAuditHelper.calculateKasbonPaymentBreakdown(
                    sisaKasbon = pelanggan.sisa_kasbon,
                    inputNominal = nominal
                )
                onConfirmBayar(finalBreakdown, selectedMetode)
            }
        }
    }

    ToyaFormBottomSheet(
        title = stringResource(R.string.kasbon_dialog_title),
        subtitle = stringResource(R.string.pelanggan_kasbon_subtitle, pelanggan.nama),
        headerIcon = IconixtoIcons.Linear.Payments,
        headerAccent = MaterialTheme.colorScheme.error,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.action_confirm),
        confirmTestTag = "btn_confirm_pelunasan_kasbon",
        onConfirm = submitPelunasan
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.lg),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(
                    R.string.pelanggan_kasbon_total_now,
                    FormatUtils.formatRupiah(pelanggan.sisa_kasbon)
                ),
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        if (unpaidList.isNotEmpty()) {
            Surface(
                color = MaterialTheme.toyaColors.surfaceContainerLow,
                shape = RoundedCornerShape(ToyaRadius.lg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pelanggan_kasbon_unpaid_notes, unpaidList.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    unpaidList.take(4).forEach { t ->
                        val noteSisaKasbon = t.transaksi.remainingKasbonAmount()
                        val dpPaid = t.transaksi.uangMuka
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (dpPaid > 0L) {
                                    stringResource(
                                        R.string.pelanggan_kasbon_note_with_uang_muka,
                                        FormatUtils.formatDateUi(t.transaksi.tanggal),
                                        t.transaksi.jumlah,
                                        FormatUtils.formatRupiah(dpPaid.toDouble())
                                    )
                                } else {
                                    stringResource(
                                        R.string.pelanggan_kasbon_note_line,
                                        FormatUtils.formatDateUi(t.transaksi.tanggal),
                                        t.transaksi.jumlah
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = FormatUtils.formatRupiah(noteSisaKasbon),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (unpaidList.size > 4) {
                        Text(
                            text = stringResource(R.string.pelanggan_kasbon_more_notes, unpaidList.size - 4),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val labelPresetFull = stringResource(R.string.pelanggan_kasbon_preset_full)
        val labelPresetHalf = stringResource(R.string.pelanggan_kasbon_preset_half)
        val labelPreset10k = stringResource(R.string.pelanggan_kasbon_preset_10k)
        val labelPreset20k = stringResource(R.string.pelanggan_kasbon_preset_20k)
        val quickPresets = remember(pelanggan.sisa_kasbon, labelPresetFull, labelPresetHalf, labelPreset10k, labelPreset20k) {
            val total = pelanggan.sisa_kasbon.toLong()
            listOfNotNull(
                labelPresetFull to total,
                (total / 2).takeIf { it > 0 && total > 10_000 }?.let { labelPresetHalf to it },
                10_000L.takeIf { it < total }?.let { labelPreset10k to it },
                20_000L.takeIf { it < total }?.let { labelPreset20k to it }
            ).distinctBy { it.second }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPresets.forEach { (label, amount) ->
                val isSelected = nominalStr == amount.toString()
                ToyaFilterPill(
                    label = label,
                    selected = isSelected,
                    onClick = {
                        nominalStr = amount.toString()
                        errorMessage = null
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("preset_kasbon_${amount}")
                )
            }
        }

        OutlinedTextField(
            value = nominalStr,
            onValueChange = {
                nominalStr = it.filter { c -> c.isDigit() }
                errorMessage = null
            },
            label = { Text(stringResource(R.string.pelanggan_kasbon_nominal_label)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submitPelunasan() }
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus()
                .testTag("input_pelunasan_nominal"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        Text(
            text = stringResource(R.string.pelanggan_kasbon_method_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Cash", "Transfer").forEach { metode ->
                ToyaFilterPill(
                    label = FormatUtils.formatMetodeBayarLabel(metode),
                    selected = selectedMetode == metode,
                    onClick = { selectedMetode = metode },
                    centerContent = true,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("method_kasbon_${metode.lowercase()}")
                )
            }
        }

        val toyaColors = MaterialTheme.toyaColors
        Surface(
            shape = RoundedCornerShape(ToyaRadius.xl),
            color = if (breakdown.isLunas) {
                toyaColors.pastelGreenCard
            } else {
                toyaColors.surfaceContainerLow
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (breakdown.kembalian > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_kasbon_recorded_cash),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onSuccessContainer
                        )
                        Text(
                            text = FormatUtils.formatRupiah(breakdown.effectivePaid),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = toyaColors.onSuccessContainer
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.pelanggan_kasbon_remaining_after),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (breakdown.isLunas) toyaColors.onPastelCard else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (breakdown.isLunas) {
                            stringResource(R.string.pelanggan_kasbon_lunas_badge)
                        } else {
                            FormatUtils.formatRupiah(breakdown.remainingAfterPay)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (breakdown.isLunas) toyaColors.onSuccessContainer else toyaColors.danger
                    )
                }
                if (breakdown.kembalian > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_kasbon_kembalian),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.onSuccessContainer
                        )
                        Text(
                            text = FormatUtils.formatRupiah(breakdown.kembalian),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = toyaColors.onSuccessContainer
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Dialog konfirmasi hapus atau hapus permanen pelanggan dengan peringatan kasbon aktif.
 */
@Composable
fun DeletePelangganConfirmDialog(
    pelanggan: Pelanggan,
    isKaryawan: Boolean,
    activeKaryawanNama: String?,
    onDismiss: () -> Unit,
    onConfirm: (isPermanentDelete: Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val fallbackStaff = stringResource(R.string.action_role_staff_fallback)
    val isAuditDeleted = KaryawanScopeHelper.isSoftDeletedPelanggan(pelanggan)
    val deletedBy = KaryawanScopeHelper.extractDeletedByPelanggan(pelanggan) ?: fallbackStaff
    val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(pelanggan.alamat)
    val hasBlockingKasbon = !isAuditDeleted && pelanggan.sisa_kasbon > 0.0

    val toyaColors = MaterialTheme.toyaColors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.md
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Warning,
                    contentDescription = stringResource(R.string.cd_warning),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(
                    if (isAuditDeleted) R.string.pelanggan_delete_title_perm
                    else R.string.pelanggan_delete_title
                ),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        isAuditDeleted -> {
                            stringResource(R.string.pelanggan_delete_msg_perm, deletedBy)
                        }
                        isKaryawan -> {
                            stringResource(
                                R.string.pelanggan_delete_msg_staff,
                                activeKaryawanNama ?: fallbackStaff
                            )
                        }
                        else -> {
                            stringResource(R.string.pelanggan_delete_msg_owner)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = pelanggan.nama,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pelanggan.no_hp.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.pelanggan_phone_prefix, pelanggan.no_hp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (cleanAlamat.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.pelanggan_delete_address_line, cleanAlamat),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (pelanggan.sisa_kasbon > 0) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.md),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.HourglassEmpty,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.pelanggan_delete_kasbon_block,
                                    FormatUtils.formatRupiah(pelanggan.sisa_kasbon)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else if (!isAuditDeleted) {
                    Text(
                        text = stringResource(R.string.pelanggan_delete_history_safe),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(isAuditDeleted)
                },
                enabled = !hasBlockingKasbon,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_confirm_delete_pelanggan")
            ) {
                Icon(
                    imageVector = if (isAuditDeleted) IconixtoIcons.Linear.DeleteForever else IconixtoIcons.Linear.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(
                        if (isAuditDeleted) R.string.action_delete_permanent
                        else R.string.action_delete
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_cancel_delete_pelanggan")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
