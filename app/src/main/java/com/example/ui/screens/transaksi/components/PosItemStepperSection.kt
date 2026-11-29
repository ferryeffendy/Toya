package com.example.ui.screens.transaksi.components

import androidx.compose.animation.animateColorAsState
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
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils

/**
 * Blok 2 POS (Stateless): Pilihan produk galon + stepper jumlah `+`/`-` ramah ibu jari
 * yang terhubung dengan [PosQuickQtyPresetRow] di `PosQuickControls.kt`.
 *
 * Menggunakan state hoisting berbasis lambda ([jumlahProvider], [hargaSatuanProvider])
 * sehingga mengetuk stepper atau preset hanya merekomposisi baris stepper & preset,
 * tanpa merekomposisi daftar produk ataupun kartu pelanggan.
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
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest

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
            // Baris Judul Blok 2 & Tarif Satuan (harga dibaca di sub-scope terisolasi)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tx_block_produk_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                PosUnitPriceLabel(hargaSatuanProvider = hargaSatuanProvider)
            }

            // Grid Pilihan Produk (tidak membaca jumlahProvider -> tidak ikut rekomposisi saat stepper diketuk)
            PosProductSelectionGrid(
                produkList = produkList,
                selectedProdukId = selectedProdukId,
                onSelectProduk = onSelectProduk
            )

            // Stepper Besar Jumlah Galon (terisolasi pada scope pembacaan jumlahProvider)
            PosGallonStepperControl(
                jumlahProvider = jumlahProvider,
                onIncrement = onIncrementJumlah,
                onDecrement = onDecrementJumlah,
                onSetJumlah = onSetJumlah
            )

            // Preset Jumlah Cepat (1, 2, 4, 10, 20) terhubung ke PosQuickControls.kt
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
private fun PosUnitPriceLabel(
    hargaSatuanProvider: () -> Double
) {
    Text(
        text = stringResource(
            R.string.tx_unit_price_per_galon,
            FormatUtils.formatRupiah(hargaSatuanProvider())
        ),
        style = ToyaNumericTypography.badgeCounter.copy(
            fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1
    )
}

@Composable
private fun PosProductSelectionGrid(
    produkList: List<Produk>,
    selectedProdukId: Int?,
    onSelectProduk: (Produk) -> Unit
) {
    if (produkList.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val chunkedProducts = remember(produkList) { produkList.chunked(2) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chunkedProducts.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { prod ->
                    val isSelected = prod.id == selectedProdukId
                    val tileBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerLow,
                        animationSpec = tween(160),
                        label = "pos_produk_bg_${prod.id}"
                    )
                    val tileBorder by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else borderColor,
                        animationSpec = tween(160),
                        label = "pos_produk_border_${prod.id}"
                    )
                    val tileContent by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(160),
                        label = "pos_produk_fg_${prod.id}"
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = tileBg,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            tileBorder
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
                                onSelectProduk(prod)
                            }
                            .testTag("tile_pos_produk_${prod.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProdukCategoryIcon(
                                namaProduk = prod.nama_produk,
                                tint = tileContent,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = prod.nama_produk,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tileContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PosGallonStepperControl(
    jumlahProvider: () -> Int,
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
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tombol Minus Besar (Ramah Ibu Jari, 52dp >= 48dp, jarak 12dp >= 8dp)
            Surface(
                shape = CircleShape,
                color = cardBg,
                border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier
                    .size(52.dp)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(CircleShape)
                    .clickable(enabled = jumlah > 1, role = Role.Button) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDecrement()
                    }
                    .testTag("btn_minus_galon")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Remove,
                        contentDescription = stringResource(R.string.cd_qty_decrease),
                        tint = if (jumlah > 1) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(ToyaIconSize.xl)
                    )
                }
            }

            // Nilai Jumlah & Label Satuan
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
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
                Text(
                    text = stringResource(R.string.unit_galon),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Tombol Plus Besar (Ramah Ibu Jari, 52dp >= 48dp, jarak 12dp >= 8dp)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier
                    .size(52.dp)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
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
