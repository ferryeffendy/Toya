package com.example.ui.screens.transaksi.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.entity.Pelanggan
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.icons.*
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper

/**
 * Blok 1 POS (Stateless): Pencarian cepat pelanggan, pemilihan pelanggan,
 * tombol buat pelanggan baru langsung, chip harga default/khusus & kurir langganan,
 * serta spanduk saldo kasbon aktif.
 *
 * Terisolasi dari state jumlah galon sehingga mengetuk stepper `+`/`-` tidak
 * memicu rekomposisi kartu pelanggan ini.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onSearchQueryChange: (String) -> Unit,
    onDropdownExpandedChange: (Boolean) -> Unit,
    onShowAllDropdownMatches: () -> Unit,
    onSelectPelanggan: (Pelanggan) -> Unit,
    onClearPelanggan: () -> Unit,
    onOpenAddCustomerDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = toyaColors.surfaceContainerLowest

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Baris Judul Blok 1 & Aksi Pelanggan Baru
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tx_block_pelanggan_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .clickable(role = Role.Button) {
                            onDropdownExpandedChange(false)
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onOpenAddCustomerDialog()
                        }
                        .testTag("btn_quick_add_pelanggan")
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.tx_btn_pelanggan_baru),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Input Pencarian Pelanggan (Autocomplete)
            ExposedDropdownMenuBox(
                expanded = isDropdownExpanded,
                onExpandedChange = onDropdownExpandedChange,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.tx_input_search_pelanggan),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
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
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded)
                        }
                    },
                    singleLine = true,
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
                    shape = RoundedCornerShape(ToyaRadius.md),
                    colors = ToyaFieldDefaults.softOutlinedColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus()
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .testTag("input_cari_pelanggan")
                )

                ExposedDropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { onDropdownExpandedChange(false) },
                    modifier = Modifier.heightIn(max = 280.dp)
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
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
                                                        toyaColors.onWarningContainer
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
                                                contentDescription = null,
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

            // Info Otomatis Pelanggan Terpilih (Harga Khusus/Normal & Kurir Langganan)
            if (selectedPelanggan != null) {
                val hasSpecialPrice = selectedPelanggan.harga_khusus != null && selectedPelanggan.harga_khusus > 0
                val autoKurirName = selectedPelanggan.id_kurir_langganan?.let { kurirNameById[it] }
                val cleanCustAlamat = KaryawanScopeHelper.cleanPelangganAlamat(selectedPelanggan.alamat)

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PosCustomerPriceChip(
                                specialPrice = if (hasSpecialPrice) selectedPelanggan.harga_khusus else null,
                                hargaSatuanProvider = hargaSatuanProvider
                            )
                            if (autoKurirName != null) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.xs),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.pelanggan_kurir_short, autoKurirName),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        if (cleanCustAlamat.isNotBlank()) {
                            Text(
                                text = cleanCustAlamat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Spanduk Kasbon Aktif (jika ada)
            val customerKasbon = selectedPelanggan?.let {
                effectiveKasbonByCustomer[it.id] ?: it.sisa_kasbon
            } ?: 0.0
            if (customerKasbon > 0) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.warningContainer,
                    border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.tx_kasbon_prev_balance),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = toyaColors.onWarningContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = FormatUtils.formatRupiah(customerKasbon),
                            style = MaterialTheme.typography.labelMedium.copy(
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
        }
    }
}

@Composable
private fun PosCustomerPriceChip(
    specialPrice: Double?,
    hargaSatuanProvider: () -> Double
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasSpecialPrice = specialPrice != null && specialPrice > 0.0
    Surface(
        shape = RoundedCornerShape(ToyaRadius.xs),
        color = if (hasSpecialPrice) MaterialTheme.colorScheme.primaryContainer else toyaColors.surfaceContainerHigh
    ) {
        Text(
            text = if (hasSpecialPrice) {
                stringResource(
                    R.string.tx_special_price_badge,
                    FormatUtils.formatRupiah(specialPrice!!)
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
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
