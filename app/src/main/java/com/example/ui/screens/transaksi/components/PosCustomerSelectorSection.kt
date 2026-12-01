package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.icons.CalendarToday
import com.example.ui.icons.Check
import com.example.ui.icons.Clear
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.PersonAdd
import com.example.ui.icons.Search
import com.example.ui.icons.WarningAmber
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper

private fun posCustomerInitials(name: String): String {
    val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "P"
    }
}

/**
 * Blok 1 POS (Single-Screen Pure Azure Cockpit):
 * Menggabungkan pencarian cepat pelanggan + tombol `+ Baru` dalam 1 baris ramping 48dp,
 * strip konteks pelanggan terpilih (harga khusus, saldo kasbon aktif, alamat),
 * serta baris pilih Tanggal Nota & Kurir Pengantar agar seluruh formulir muat 1 layar tanpa scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosCustomerSelectorSection(
    searchQuery: String,
    activeFilterQuery: String,
    isDropdownExpanded: Boolean,
    showAllDropdownMatches: Boolean,
    selectedPelangganId: Int?,
    selectedPelanggan: Pelanggan?,
    filteredPelanggan: List<Pelanggan>,
    effectiveKasbonByCustomer: Map<Int, Double>,
    kurirNameById: Map<Int, String>,
    hargaSatuanProvider: () -> Double,
    tanggal: Long,
    isToday: Boolean,
    isKaryawan: Boolean,
    activeKaryawan: Kurir?,
    selectedKurir: Kurir?,
    kurirList: List<Kurir>,
    isCompactHeight: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onDropdownExpandedChange: (Boolean) -> Unit,
    onShowAllDropdownMatches: () -> Unit,
    onSelectPelanggan: (Pelanggan) -> Unit,
    onClearPelanggan: () -> Unit,
    onOpenAddCustomerDialog: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onSelectKurir: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest

    var isSearchFocused by remember { mutableStateOf(false) }
    var showCourierDropdown by remember { mutableStateOf(false) }
    val courierChevronRotation by animateFloatAsState(
        targetValue = if (showCourierDropdown) 180f else 0f,
        animationSpec = tween(180),
        label = "pos_courier_chevron_rotation"
    )

    val customerKasbon = selectedPelanggan?.let {
        effectiveKasbonByCustomer[it.id] ?: it.sisa_kasbon
    } ?: 0.0

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            customerKasbon > 0.0 -> toyaColors.warning.copy(alpha = 0.42f)
            selectedPelanggan != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            else -> borderColor
        },
        animationSpec = tween(180),
        label = "pos_customer_card_border"
    )

    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearchFocused || isDropdownExpanded) {
            MaterialTheme.colorScheme.primary
        } else {
            borderColor
        },
        animationSpec = tween(160),
        label = "pos_search_field_border"
    )

    val verticalPad = if (isCompactHeight) 8.dp else 10.dp
    val innerGap = if (isCompactHeight) 6.dp else 8.dp

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = cardBg,
        border = BorderStroke(ToyaCardDefaults.borderWidth, cardBorderColor),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pos_customer_dispatch_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPad),
            verticalArrangement = Arrangement.spacedBy(innerGap)
        ) {
            // Baris 1: Pencarian Pelanggan (Autocomplete Pill 48dp) + Aksi Cepat "+ Baru"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = isDropdownExpanded,
                    onExpandedChange = onDropdownExpandedChange,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isSearchFocused) toyaColors.surfaceContainerLowest else toyaColors.softInputSurface,
                        border = BorderStroke(if (isSearchFocused) 1.5.dp else 1.dp, searchBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .padding(start = 10.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedPelanggan != null) {
                                val avatarBg = if (customerKasbon > 0.0) {
                                    toyaColors.warningContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                                val avatarFg = if (customerKasbon > 0.0) {
                                    toyaColors.onWarningContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(avatarBg)
                                ) {
                                    Text(
                                        text = posCustomerInitials(selectedPelanggan.nama),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = avatarFg,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Search,
                                    contentDescription = null,
                                    tint = if (isSearchFocused) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selectedPelanggan != null) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val trimmed = searchQuery.trim()
                                        val singleOrExact = when {
                                            filteredPelanggan.size == 1 -> filteredPelanggan.first()
                                            trimmed.isNotEmpty() -> filteredPelanggan.firstOrNull {
                                                it.nama.equals(trimmed, ignoreCase = true)
                                            }
                                            else -> null
                                        }
                                        if (singleOrExact != null) {
                                            onSelectPelanggan(singleOrExact)
                                        }
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = ToyaSize.touchTarget)
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.tx_input_search_pelanggan_compact),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .bringIntoViewOnFocus()
                                    .onFocusChanged { focusState ->
                                        isSearchFocused = focusState.isFocused
                                    }
                                    .testTag("input_cari_pelanggan")
                            )

                            if (searchQuery.isNotBlank() || selectedPelangganId != null) {
                                IconButton(
                                    onClick = onClearPelanggan,
                                    modifier = Modifier
                                        .size(ToyaSize.touchTarget)
                                        .testTag("btn_clear_pelanggan")
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Clear,
                                        contentDescription = stringResource(R.string.cd_clear_selection),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = { onDropdownExpandedChange(!isDropdownExpanded) },
                                    modifier = Modifier.size(ToyaSize.touchTarget)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    ExposedDropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { onDropdownExpandedChange(false) },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        if (filteredPelanggan.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.tx_dropdown_add_missing, searchQuery),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    onDropdownExpandedChange(false)
                                    onOpenAddCustomerDialog()
                                }
                            )
                        } else {
                            val dropdownCap = 20
                            val isTruncated = !showAllDropdownMatches && filteredPelanggan.size > dropdownCap
                            val displayedCustomers = if (isTruncated) filteredPelanggan.take(dropdownCap) else filteredPelanggan

                            displayedCustomers.forEach { cust ->
                                val isSelected = cust.id == selectedPelangganId
                                val custEffectiveKasbon = effectiveKasbonByCustomer[cust.id] ?: cust.sisa_kasbon
                                val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)

                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (custEffectiveKasbon > 0) {
                                                            toyaColors.warningContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        }
                                                    )
                                            ) {
                                                Text(
                                                    text = posCustomerInitials(cust.nama),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (custEffectiveKasbon > 0) {
                                                        toyaColors.onWarningContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    }
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                HighlightedSearchText(
                                                    text = cust.nama,
                                                    query = activeFilterQuery,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subDetails = mutableListOf<String>()
                                                if (cleanAlamat.isNotBlank()) subDetails.add(cleanAlamat)
                                                if (cust.no_hp.isNotBlank()) subDetails.add(cust.no_hp)
                                                if (custEffectiveKasbon > 0) {
                                                    subDetails.add(
                                                        stringResource(
                                                            R.string.tx_dropdown_kasbon,
                                                            FormatUtils.formatRupiah(custEffectiveKasbon)
                                                        )
                                                    )
                                                }
                                                if (subDetails.isNotEmpty()) {
                                                    HighlightedSearchText(
                                                        text = subDetails.joinToString(" • "),
                                                        query = activeFilterQuery,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (custEffectiveKasbon > 0) {
                                                            toyaColors.warning
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.Check,
                                                    contentDescription = stringResource(R.string.a11y_state_selected),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectPelanggan(cust)
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                )
                            }

                            if (isTruncated) {
                                HorizontalDivider(color = borderColor)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(
                                                R.string.tx_form_view_all_customers,
                                                filteredPelanggan.size
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = onShowAllDropdownMatches,
                                    modifier = Modifier.testTag("btn_dropdown_view_all_customers")
                                )
                            }
                        }
                    }
                }

                // Tombol "+ Baru" sejajar dengan input pencarian (>= 48dp touch target)
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .pressClickEffect(
                            pressedScale = 0.95f,
                            role = Role.Button
                        ) {
                            onDropdownExpandedChange(false)
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onOpenAddCustomerDialog()
                        }
                        .testTag("btn_quick_add_pelanggan")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.PersonAdd,
                            contentDescription = stringResource(R.string.tx_btn_pelanggan_baru),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.tx_btn_pelanggan_baru_short),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            // Strip Konteks Pelanggan Terpilih (1 baris pil horisontal agar hemat ruang vertikal)
            AnimatedVisibility(
                visible = selectedPelanggan != null,
                enter = fadeIn(tween(160)) + expandVertically(),
                exit = fadeOut(tween(120)) + shrinkVertically()
            ) {
                selectedPelanggan?.let { cust ->
                    val hasSpecialPrice = cust.harga_khusus != null && cust.harga_khusus > 0
                    val autoKurirName = cust.id_kurir_langganan?.let { kurirNameById[it] }
                    val cleanCustAlamat = KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (customerKasbon > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.warningContainer,
                                border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Bulk.WarningAmber,
                                        contentDescription = null,
                                        tint = toyaColors.warning,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.tx_kasbon_chip_short,
                                            FormatUtils.formatRupiah(customerKasbon)
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = toyaColors.onWarningContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        PosCustomerPriceChip(
                            specialPrice = if (hasSpecialPrice) cust.harga_khusus else null,
                            hargaSatuanProvider = hargaSatuanProvider
                        )

                        if (autoKurirName != null) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.pastelBlueCard,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = stringResource(R.string.pelanggan_kurir_short, autoKurirName),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (cleanCustAlamat.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.surfaceContainerLow,
                                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = cleanCustAlamat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Baris 2: Pemilih Tanggal Nota & Kurir Pengantar (2 kolom pil 48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (isToday) toyaColors.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.dp,
                        if (isToday) borderColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .pressClickEffect(pressedScale = 0.97f, role = Role.Button) {
                            onOpenDatePicker()
                        }
                        .testTag("btn_pos_date_picker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.sm)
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    val hasCourier = (isKaryawan && activeKaryawan != null) || selectedKurir != null
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (hasCourier) toyaColors.pastelBlueCard.copy(alpha = 0.72f) else toyaColors.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (hasCourier) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else borderColor
                        ),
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
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (hasCourier) {
                                        IconixtoIcons.Bulk.LocalShipping
                                    } else {
                                        IconixtoIcons.Linear.LocalShipping
                                    },
                                    contentDescription = null,
                                    tint = if (hasCourier) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(ToyaIconSize.sm)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val courierLabel = if (isKaryawan && activeKaryawan != null) {
                                    activeKaryawan.nama
                                } else if (selectedKurir != null) {
                                    selectedKurir.nama
                                } else {
                                    stringResource(R.string.tx_kurir_none)
                                }
                                Text(
                                    text = courierLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (hasCourier) FontWeight.Bold else FontWeight.Medium,
                                    color = if (hasCourier) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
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
        }
    }
}

@Composable
private fun PosCustomerPriceChip(
    specialPrice: Double?,
    hargaSatuanProvider: () -> Double
) {
    val toyaColors = MaterialTheme.toyaColors
    val activeSpecialPrice = specialPrice?.takeIf { it > 0.0 }
    val hasSpecialPrice = activeSpecialPrice != null
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = if (hasSpecialPrice) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerHigh
    ) {
        Text(
            text = if (activeSpecialPrice != null) {
                stringResource(
                    R.string.tx_special_price_badge,
                    FormatUtils.formatRupiah(activeSpecialPrice)
                )
            } else {
                stringResource(
                    R.string.tx_normal_price_badge,
                    FormatUtils.formatRupiah(hargaSatuanProvider())
                )
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = ToyaNumericFontFamily,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Bold,
            color = if (hasSpecialPrice) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
