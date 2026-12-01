package com.example.ui.screens.transaksi.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Produk
import com.example.ui.components.PosQuickQtyPresetRow
import com.example.ui.components.ProdukCategoryIcon
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.Add
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Remove
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils

/**
 * Blok 2 POS (Pure Azure Wave Hero Console):
 * 1. Pemilih produk 1 baris (2 produk terbagi rata, >=3 produk horizontal scroll — tidak pernah melipat vertikal)
 * 2. Stepper jumlah galon taktil (`-` / angka tabular + pil harga satuan yang bisa diedit Owner / `+`)
 * 3. Preset cepat 1-ketuk (1, 2, 4, 10, 20)
 *
 * State `jumlahProvider` & `hargaSatuanProvider` dibaca hanya di sub-scope terkait
 * agar ketukan stepper tetap super responsif tanpa merekomposisi daftar produk.
 */
@Composable
fun PosItemStepperSection(
    produkList: List<Produk>,
    selectedProdukId: Int?,
    hargaSatuanProvider: () -> Double,
    jumlahProvider: () -> Int,
    onSelectProduk: (Produk) -> Unit,
    onIncrementJumlah: () -> Unit,
    onDecrementJumlah: () -> Unit,
    onSetJumlah: (Int) -> Unit,
    canEditUnitPrice: Boolean = false,
    onOpenEditPrice: (() -> Unit)? = null,
    isCompactHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val verticalPad = if (isCompactHeight) 8.dp else 12.dp
    val innerGap = if (isCompactHeight) 6.dp else 9.dp

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_hero_stepper_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 12.dp, vertical = verticalPad),
            verticalArrangement = Arrangement.spacedBy(innerGap)
        ) {
            // Baris 1: Pilihan Produk 1 Baris (tidak pernah membengkak vertikal meski >2 produk)
            PosProductSelectionStrip(
                produkList = produkList,
                selectedProdukId = selectedProdukId,
                onSelectProduk = onSelectProduk
            )

            // Baris 2: Stepper Besar Jumlah Galon + Pil Harga Satuan Interaktif
            PosGallonStepperControl(
                jumlahProvider = jumlahProvider,
                hargaSatuanProvider = hargaSatuanProvider,
                canEditUnitPrice = canEditUnitPrice,
                onOpenEditPrice = onOpenEditPrice,
                isCompactHeight = isCompactHeight,
                onIncrement = onIncrementJumlah,
                onDecrement = onDecrementJumlah,
                onSetJumlah = onSetJumlah
            )

            // Baris 3: Preset Jumlah Cepat (1, 2, 4, 10, 20)
            PosQuickQtyPresetRow(
                currentQtyProvider = jumlahProvider,
                onSelectQty = onSetJumlah,
                presets = remember { listOf(1, 2, 4, 10, 20) },
                tagPrefix = "preset_qty_"
            )
        }
    }
}

@Composable
private fun PosProductSelectionStrip(
    produkList: List<Produk>,
    selectedProdukId: Int?,
    onSelectProduk: (Produk) -> Unit
) {
    if (produkList.isEmpty()) return

    val useEqualWeight = produkList.size <= 2
    if (useEqualWeight) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            produkList.forEach { prod ->
                PosProductPill(
                    produk = prod,
                    isSelected = prod.id == selectedProdukId,
                    onClick = { onSelectProduk(prod) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            produkList.forEach { prod ->
                PosProductPill(
                    produk = prod,
                    isSelected = prod.id == selectedProdukId,
                    onClick = { onSelectProduk(prod) }
                )
            }
        }
    }
}

@Composable
private fun PosProductPill(
    produk: Produk,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    val tileBg by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            toyaColors.surfaceContainerLowest.copy(alpha = 0.90f)
        },
        animationSpec = tween(160),
        label = "pos_produk_bg_${produk.id}"
    )
    val tileBorder by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else borderColor,
        animationSpec = tween(160),
        label = "pos_produk_border_${produk.id}"
    )
    val tileContent by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(160),
        label = "pos_produk_fg_${produk.id}"
    )

    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = tileBg,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            tileBorder
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = ToyaSize.touchTarget)
            .clip(RoundedCornerShape(ToyaRadius.pill))
            .semantics { selected = isSelected }
            .pressClickEffect(
                pressedScale = 0.96f,
                role = Role.RadioButton
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("tile_pos_produk_${produk.id}")
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ToyaSize.touchTarget)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProdukCategoryIcon(
                namaProduk = produk.nama_produk,
                tint = tileContent,
                modifier = Modifier.size(ToyaIconSize.sm)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = produk.nama_produk,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = tileContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PosGallonStepperControl(
    jumlahProvider: () -> Int,
    hargaSatuanProvider: () -> Double,
    canEditUnitPrice: Boolean,
    onOpenEditPrice: (() -> Unit)?,
    isCompactHeight: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onSetJumlah: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest

    val jumlah = jumlahProvider()
    val buttonSize = if (isCompactHeight) 48.dp else 52.dp

    var jumlahField by remember {
        mutableStateOf(
            TextFieldValue(
                text = jumlah.toString(),
                selection = TextRange(jumlah.toString().length)
            )
        )
    }
    var isJumlahFocused by remember { mutableStateOf(false) }

    LaunchedEffect(jumlah) {
        val parsed = jumlahField.text.toIntOrNull()
        if (parsed != jumlah && !(isJumlahFocused && jumlahField.text.isEmpty())) {
            val synced = jumlah.toString()
            jumlahField = TextFieldValue(text = synced, selection = TextRange(synced.length))
        }
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.xl),
        color = toyaColors.surfaceContainerLowest.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (isCompactHeight) 3.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tombol Minus (>= 48dp touch target)
            val isMinusEnabled = jumlah > 1
            Surface(
                shape = CircleShape,
                color = if (isMinusEnabled) toyaColors.surfaceContainerLow else toyaColors.surfaceContainerLow.copy(alpha = 0.45f),
                border = BorderStroke(
                    ToyaCardDefaults.borderWidth,
                    if (isMinusEnabled) borderColor else borderColor.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .size(buttonSize)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(CircleShape)
                    .pressClickEffect(
                        pressedScale = 0.92f,
                        enabled = isMinusEnabled,
                        role = Role.Button
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDecrement()
                    }
                    .testTag("btn_minus_galon")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Remove,
                        contentDescription = stringResource(R.string.cd_qty_decrease),
                        tint = if (isMinusEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)
                        },
                        modifier = Modifier.size(ToyaIconSize.xl)
                    )
                }
            }

            // Nilai Jumlah Galon + Pil Harga Satuan Terintegrasi
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.weight(1f)
            ) {
                BasicTextField(
                    value = jumlahField,
                    onValueChange = { incoming ->
                        val digits = incoming.text.filter { it.isDigit() }.take(4)
                        jumlahField = incoming.copy(
                            text = digits,
                            selection = if (digits.length != incoming.text.length) {
                                TextRange(digits.length)
                            } else {
                                incoming.selection
                            }
                        )
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed >= 1) {
                            onSetJumlah(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = ToyaNumericTypography.kpiHero.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val validQty = jumlahField.text.toIntOrNull()?.takeIf { it >= 1 }
                                ?: jumlah.coerceAtLeast(1)
                            onSetJumlah(validQty)
                            val synced = validQty.toString()
                            jumlahField = TextFieldValue(synced, TextRange(synced.length))
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (jumlahField.text.isEmpty()) {
                                Text(
                                    text = "$jumlah",
                                    style = ToyaNumericTypography.kpiHero.copy(
                                        textAlign = TextAlign.Center
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus()
                        .onFocusChanged { focusState ->
                            isJumlahFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                jumlahField = jumlahField.copy(
                                    selection = TextRange(0, jumlahField.text.length)
                                )
                            } else {
                                val validQty = jumlahField.text.toIntOrNull()?.takeIf { it >= 1 }
                                    ?: jumlah.coerceAtLeast(1)
                                onSetJumlah(validQty)
                                val synced = validQty.toString()
                                jumlahField = TextFieldValue(synced, TextRange(synced.length))
                            }
                        }
                        .testTag("input_jumlah_galon")
                )

                PosInlineUnitPriceBadge(
                    hargaSatuanProvider = hargaSatuanProvider,
                    canEditUnitPrice = canEditUnitPrice,
                    onOpenEditPrice = onOpenEditPrice
                )
            }

            // Tombol Plus Pure Azure (>= 48dp touch target)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = ToyaCardDefaults.heroElevation,
                modifier = Modifier
                    .size(buttonSize)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(CircleShape)
                    .pressClickEffect(
                        pressedScale = 0.92f,
                        role = Role.Button
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrement()
                    }
                    .testTag("btn_plus_galon")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Add,
                        contentDescription = stringResource(R.string.cd_qty_increase),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(ToyaIconSize.xl)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosInlineUnitPriceBadge(
    hargaSatuanProvider: () -> Double,
    canEditUnitPrice: Boolean,
    onOpenEditPrice: (() -> Unit)?
) {
    val editable = canEditUnitPrice && onOpenEditPrice != null
    val formatted = FormatUtils.formatRupiah(hargaSatuanProvider())
    val pillShape = RoundedCornerShape(ToyaRadius.pill)
    val badgeSurface: @Composable (Modifier) -> Unit = { surfaceMod ->
        Surface(
            shape = pillShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (editable) 0.78f else 0.50f),
            border = if (editable) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            } else {
                null
            },
            modifier = surfaceMod
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.tx_unit_price_inline, formatted),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                if (editable) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Edit,
                        contentDescription = stringResource(R.string.cd_pos_edit_price),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }

    if (editable) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = ToyaSize.touchTarget)
                .clip(pillShape)
                .clickable(role = Role.Button) { onOpenEditPrice?.invoke() }
                .testTag("btn_pos_edit_price")
        ) {
            badgeSurface(Modifier)
        }
    } else {
        badgeSurface(Modifier.clip(pillShape))
    }
}
