package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.Calculate
import com.example.ui.icons.Check
import com.example.ui.icons.Close
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Payments
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import kotlin.math.roundToLong

/**
 * Kalkulator Kembalian Tunai (Pure Azure & Leaf BottomSheet):
 * Membantu kasir menghitung kembalian uang tunai dalam 1 ketukan pecahan uang
 * (Uang Pas, 10rb, 20rb, 50rb, 100rb) dan langsung menyimpan transaksi.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PosCashChangeSheet(
    totalHarga: Double,
    jumlahGalon: Int,
    isBusyAction: Boolean,
    onDismiss: () -> Unit,
    onSaveTransaksi: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val totalLong = totalHarga.roundToLong().coerceAtLeast(0L)
    var cashInput by remember(totalLong) { mutableStateOf(totalLong.toString()) }
    val receivedLong = cashInput.toLongOrNull() ?: 0L
    val diffLong = receivedLong - totalLong
    val isSufficient = receivedLong >= totalLong

    val exactLabel = stringResource(R.string.pos_calc_exact_btn)
    val billPresets = remember(totalLong, exactLabel) {
        buildList {
            add(totalLong to exactLabel)
            listOf(10_000L to "10rb", 20_000L to "20rb", 50_000L to "50rb", 100_000L to "100rb")
                .forEach { (amount, label) ->
                    if (amount != totalLong && amount >= totalLong) {
                        add(amount to label)
                    }
                }
            if (size == 1 && totalLong > 0L) {
                val roundedUp50k = ((totalLong / 50_000L) + 1L) * 50_000L
                val roundedUp100k = ((totalLong / 100_000L) + 1L) * 100_000L
                add(roundedUp50k to FormatUtils.formatRupiah(roundedUp50k.toDouble()))
                if (roundedUp100k != roundedUp50k) {
                    add(roundedUp100k to FormatUtils.formatRupiah(roundedUp100k.toDouble()))
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = toyaColors.sheetSurface,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
                .testTag("pos_cash_change_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        size = ToyaIconSize.badgeSm,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.pos_calc_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.tx_total_summary_galon, jumlahGalon),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_close_cash_calc")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pure Azure Wave Total & Kembalian Hero
            val resultAccent by animateColorAsState(
                targetValue = if (isSufficient) toyaColors.success else MaterialTheme.colorScheme.error,
                animationSpec = tween(180),
                label = "pos_calc_result_accent"
            )
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = toyaColors.heroCardSurface,
                border = BorderStroke(
                    ToyaCardDefaults.borderWidth,
                    resultAccent.copy(alpha = 0.26f)
                ),
                shadowElevation = ToyaCardDefaults.heroElevation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pureAzureHeroWaves(resultAccent)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.pos_calc_total_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ToyaAdaptiveCurrencyText(
                            amount = totalHarga,
                            style = ToyaNumericTypography.transactionTotal.copy(fontWeight = FontWeight.Bold),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(
                                if (isSufficient) R.string.pos_calc_change_label else R.string.pos_calc_short_label
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = resultAccent
                        )
                        AnimatedContent(
                            targetState = kotlin.math.abs(diffLong),
                            transitionSpec = {
                                fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(100, easing = FastOutSlowInEasing))
                            },
                            label = "pos_calc_change_ticker"
                        ) { amount ->
                            ToyaAdaptiveCurrencyText(
                                amount = amount.toDouble(),
                                style = ToyaNumericTypography.transactionTotal.copy(fontWeight = FontWeight.ExtraBold),
                                fontWeight = FontWeight.ExtraBold,
                                color = resultAccent,
                                minFontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // Input Uang Diterima
            OutlinedTextField(
                value = cashInput,
                onValueChange = { raw -> cashInput = raw.filter { it.isDigit() }.take(9) },
                label = { Text(stringResource(R.string.pos_calc_received_label)) },
                placeholder = { Text(stringResource(R.string.pos_calc_received_placeholder)) },
                prefix = {
                    Text(
                        text = stringResource(R.string.currency_rp_prefix),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                },
                textStyle = ToyaNumericTypography.transactionTotal.copy(fontWeight = FontWeight.Bold),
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
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = ToyaFieldDefaults.softOutlinedColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_pos_cash_received")
            )

            // 1-Tap Rupiah Presets
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                billPresets.forEach { (nominal, label) ->
                    val isSelected = receivedLong == nominal
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerLow,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                cashInput = nominal.toString()
                            }
                            .testTag("chip_pos_cash_preset_$nominal")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Primary CTA Simpan & Selesai
            val ctaShape = RoundedCornerShape(ToyaRadius.pill)
            val ctaBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isSufficient, isBusyAction) {
                if (isSufficient && !isBusyAction) {
                    Brush.horizontalGradient(listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            toyaColors.oceanHeroStart.copy(alpha = 0.45f),
                            toyaColors.oceanHeroEnd.copy(alpha = 0.45f)
                        )
                    )
                }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onDismiss()
                    onSaveTransaksi()
                },
                enabled = isSufficient && !isBusyAction,
                shape = ctaShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    contentColor = toyaColors.onHero,
                    disabledContentColor = toyaColors.onHero.copy(alpha = 0.8f)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = ToyaElevation.none,
                    pressedElevation = ToyaElevation.none
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(ctaShape)
                    .background(ctaBrush)
                    .testTag("btn_pos_calc_save")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pos_calc_save_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Sheet Owner-only untuk mengubah harga satuan sementara pada nota POS aktif
 * (misalnya diskon grosir / promo khusus) tanpa mengubah harga master produk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PosQuickPriceEditDialog(
    currentPrice: Double,
    defaultProductPrice: Double,
    onDismiss: () -> Unit,
    onApplyPrice: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val toyaColors = MaterialTheme.toyaColors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var priceInput by remember(currentPrice) {
        mutableStateOf(currentPrice.roundToLong().coerceAtLeast(0L).toString())
    }
    val parsedPrice = priceInput.toDoubleOrNull()
    val isValid = parsedPrice != null && parsedPrice > 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = toyaColors.sheetSurface,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
                .testTag("pos_quick_price_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        size = ToyaIconSize.badgeSm,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                    Text(
                        text = stringResource(R.string.pos_price_edit_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_close_quick_price")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = priceInput,
                onValueChange = { raw -> priceInput = raw.filter { it.isDigit() }.take(8) },
                label = { Text(stringResource(R.string.pos_price_edit_label)) },
                prefix = {
                    Text(
                        text = stringResource(R.string.currency_rp_prefix),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = ToyaNumericTypography.transactionTotal.copy(fontWeight = FontWeight.Bold),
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
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = ToyaFieldDefaults.softOutlinedColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_pos_quick_price")
            )

            if (defaultProductPrice > 0.0 && currentPrice.roundToLong() != defaultProductPrice.roundToLong()) {
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onApplyPrice(defaultProductPrice)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_pos_reset_normal_price")
                ) {
                    Text(
                        text = "${stringResource(R.string.pos_price_edit_reset)} (${FormatUtils.formatRupiah(defaultProductPrice)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val applyShape = RoundedCornerShape(ToyaRadius.pill)
            val applyBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isValid) {
                if (isValid) {
                    Brush.horizontalGradient(listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            toyaColors.oceanHeroStart.copy(alpha = 0.45f),
                            toyaColors.oceanHeroEnd.copy(alpha = 0.45f)
                        )
                    )
                }
            }
            Button(
                onClick = {
                    if (parsedPrice != null && parsedPrice > 0.0) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onApplyPrice(parsedPrice)
                        onDismiss()
                    }
                },
                enabled = isValid,
                shape = applyShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    contentColor = toyaColors.onHero,
                    disabledContentColor = toyaColors.onHero.copy(alpha = 0.8f)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = ToyaElevation.none,
                    pressedElevation = ToyaElevation.none
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(applyShape)
                    .background(applyBrush)
                    .testTag("btn_pos_apply_price")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pos_price_edit_apply),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
