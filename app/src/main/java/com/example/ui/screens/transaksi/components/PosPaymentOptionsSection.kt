package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.data.entity.Kurir
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PaymentMethodHelper
import kotlin.math.roundToLong

/**
 * Blok 3 POS (Stateless): Pilihan tanggal transaksi (termasuk mundur/backdate),
 * kurir pengantar, metode pembayaran (Tunai / QRIS / Transfer), status (Lunas / Kasbon),
 * serta panel DP / Uang Muka yang terisolasi.
 *
 * Saat status = Lunas, komponen ini tidak membaca [totalHargaProvider] sehingga
 * ketukan stepper `+`/`-` tidak memicu rekomposisi blok pembayaran.
 */
@Composable
fun PosPaymentOptionsSection(
    tanggal: Long,
    isToday: Boolean,
    isKaryawan: Boolean,
    activeKaryawan: Kurir?,
    selectedKurir: Kurir?,
    kurirList: List<Kurir>,
    metodeBayar: String,
    status: String,
    uangMuka: Long,
    totalHargaProvider: () -> Double,
    onOpenDatePicker: () -> Unit,
    onSelectKurir: (Int?) -> Unit,
    onSelectMetodeBayar: (String) -> Unit,
    onSelectStatus: (String) -> Unit,
    onSetUangMuka: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest
    var showCourierDropdown by remember { mutableStateOf(false) }
    val courierChevronRotation by animateFloatAsState(
        targetValue = if (showCourierDropdown) 180f else 0f,
        animationSpec = tween(180),
        label = "pos_courier_chevron_rotation"
    )

    val isKasbon = status.equals("Kasbon", ignoreCase = true)
    val isLunas = status.equals("Lunas", ignoreCase = true)
    val isBayarSebagian = PaymentMethodHelper.isPartialPayment(metodeBayar)

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = cardBg,
        border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ToyaCardDefaults.contentPaddingHorizontal,
                    vertical = ToyaCardDefaults.contentPaddingVertical
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.tx_block_bayar_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Baris 2 Kolom: Pemilih Tanggal Transaksi (Backdate) & Kurir Pengantar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .clickable(role = Role.Button) { onOpenDatePicker() }
                        .testTag("btn_pos_date_picker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isToday) {
                                    stringResource(
                                        R.string.tx_form_today_date_fmt,
                                        FormatUtils.formatDateShort(tanggal)
                                    )
                                } else {
                                    FormatUtils.formatDateShort(tanggal)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .clickable(enabled = !isKaryawan, role = Role.Button) {
                                showCourierDropdown = true
                            }
                            .testTag("btn_pos_courier_dropdown")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val courierLabel = if (isKaryawan && activeKaryawan != null) {
                                    stringResource(R.string.pelanggan_kurir_short, activeKaryawan.nama)
                                } else if (selectedKurir != null) {
                                    stringResource(R.string.pelanggan_kurir_short, selectedKurir.nama)
                                } else {
                                    stringResource(R.string.tx_kurir_none)
                                }
                                Text(
                                    text = courierLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isKaryawan) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(courierChevronRotation)
                                )
                            }
                        }
                    }

                    if (!isKaryawan) {
                        DropdownMenu(
                            expanded = showCourierDropdown,
                            onDismissRequest = { showCourierDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.tx_kurir_none)) },
                                onClick = {
                                    onSelectKurir(null)
                                    showCourierDropdown = false
                                }
                            )
                            kurirList.filter { !it.isDeleted && it.akses_aktif }.forEach { k ->
                                DropdownMenuItem(
                                    text = { Text(k.nama) },
                                    onClick = {
                                        onSelectKurir(k.id)
                                        showCourierDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Pilihan Cara Bayar (Tunai, QRIS, Transfer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val paymentMethods = listOf(
                    "Cash" to stringResource(R.string.payment_method_tunai),
                    "QRIS" to stringResource(R.string.tx_method_qris),
                    "Transfer" to stringResource(R.string.tx_method_transfer)
                )
                paymentMethods.forEach { (rawMethod, label) ->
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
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

            // Pilihan Status Pelunasan (Lunas vs Kasbon — kontras tinggi agar langsung terbaca)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.itemGap)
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
                    shadowElevation = ToyaCardDefaults.elevation,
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
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CheckCircle,
                            contentDescription = null,
                            tint = lunasFg,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tx_status_lunas_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isLunasSelected) FontWeight.Bold else FontWeight.Medium,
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
                    shadowElevation = ToyaCardDefaults.elevation,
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
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Schedule,
                            contentDescription = null,
                            tint = kasbonFg,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tx_status_kasbon_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isKasbonSelected) FontWeight.Bold else FontWeight.Medium,
                            color = kasbonFg,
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

@Composable
private fun PosKasbonDpPanel(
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
                    color = toyaColors.onWarningContainer,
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
