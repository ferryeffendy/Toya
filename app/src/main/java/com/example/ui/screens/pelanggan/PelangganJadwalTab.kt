package com.example.ui.screens.pelanggan

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.ui.components.CompactPelangganSearchBar
import com.example.ui.components.CrmCompactActionPill
import com.example.ui.components.CrmContactedBadge
import com.example.ui.components.CrmOrderPredictionPill
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganJadwalKurirFilterSheet
import com.example.ui.components.ToyaFilterPill
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmJadwalFilter
import com.example.util.CrmJadwalSort
import com.example.util.CrmOrderStatus
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel

/**
 * Tab Jadwal CRM: menampilkan pelanggan jatuh tempo dan terlambat aktif (sudah dipisahkan dari pelanggan pasif >30 hari / >3x siklus)
 * dengan 4 filter intuitif (Semua, Belum WA, Terlambat, Hari Ini), filter Kurir Langganan (khusus Pemilik),
 * ringkasan target harian & potensi galon, serta toggle urut ringkas (Prioritas / Terlama).
 * Seluruh ketukan pada kartu membuka lembar Detail Pelanggan untuk aksi kontak lengkap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PelangganJadwalTab(
    pelangganViewModel: PelangganViewModel,
    jadwalUiModels: List<PelangganUiModel>,
    kurirList: List<Kurir>,
    kurirById: Map<Int, String>,
    contactedTimestamps: Map<Int, Long>,
    isKaryawan: Boolean = false,
    onOpenDetail: (Pelanggan) -> Unit,
    onLaunchWhatsApp: (PelangganUiModel) -> Unit = {},
    onAddContactPhone: (Pelanggan) -> Unit = {},
    onClearContacted: (Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val toyaColors = MaterialTheme.toyaColors
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterName by rememberSaveable { mutableStateOf(CrmJadwalFilter.SEMUA.name) }
    var selectedSortName by rememberSaveable { mutableStateOf(CrmJadwalSort.PRIORITAS.name) }
    var selectedKurirId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showKurirFilterSheet by remember { mutableStateOf(false) }

    val selectedFilter = remember(selectedFilterName) {
        runCatching { CrmJadwalFilter.valueOf(selectedFilterName) }
            .getOrDefault(CrmJadwalFilter.SEMUA)
    }
    val selectedSort = remember(selectedSortName) {
        runCatching { CrmJadwalSort.valueOf(selectedSortName) }
            .getOrDefault(CrmJadwalSort.PRIORITAS)
    }

    val effectiveKurirId = if (isKaryawan) null else selectedKurirId
    val dailySummary = remember(jadwalUiModels, contactedTimestamps, effectiveKurirId) {
        CrmFollowUpHelper.buildJadwalDailySummary(
            jadwalUiModels = jadwalUiModels,
            contactedTimestamps = contactedTimestamps,
            kurirIdFilter = effectiveKurirId
        )
    }

    val filteredBySearch = remember(searchQuery, jadwalUiModels, kurirList) {
        pelangganViewModel.getFilteredPelangganUiModels(searchQuery, jadwalUiModels, kurirList)
    }
    val displayedModels = remember(filteredBySearch, selectedFilter, selectedSort, contactedTimestamps, effectiveKurirId) {
        CrmFollowUpHelper.filterAndSortJadwal(
            jadwalUiModels = filteredBySearch,
            filter = selectedFilter,
            sort = selectedSort,
            contactedTimestamps = contactedTimestamps,
            kurirIdFilter = effectiveKurirId
        )
    }

    if (jadwalUiModels.isEmpty()) {
        PelangganEmptyListState(
            icon = IconixtoIcons.Linear.Schedule,
            title = stringResource(R.string.crm_jadwal_empty_title)
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            CompactPelangganSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.pelanggan_search_jadwal_hint),
                testTag = "input_search_jadwal_pelanggan",
                resultCount = if (searchQuery.isNotBlank() || selectedFilter != CrmJadwalFilter.SEMUA || effectiveKurirId != null) {
                    displayedModels.size
                } else null
            )

            PelangganFilterSortBarContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isKaryawan && kurirList.isNotEmpty()) {
                        PelangganFilterTriggerChip(
                            activeCount = if (effectiveKurirId != null) 1 else 0,
                            onClick = { showKurirFilterSheet = true },
                            testTag = "btn_open_filter_jadwal_kurir"
                        )
                    }
                    ToyaFilterPill(
                        label = stringResource(R.string.pelanggan_semua_filter_all, dailySummary.totalJadwalCount),
                        selected = selectedFilter == CrmJadwalFilter.SEMUA,
                        onClick = { selectedFilterName = CrmJadwalFilter.SEMUA.name },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("filter_jadwal_semua")
                    )
                    ToyaFilterPill(
                        label = stringResource(R.string.crm_jadwal_filter_belum_wa, dailySummary.uncontactedCount),
                        selected = selectedFilter == CrmJadwalFilter.BELUM_DIHUBUNGI,
                        onClick = { selectedFilterName = CrmJadwalFilter.BELUM_DIHUBUNGI.name },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("filter_jadwal_belum_wa")
                    )
                    ToyaFilterPill(
                        label = stringResource(R.string.crm_jadwal_filter_terlambat, dailySummary.overdueCount),
                        selected = selectedFilter == CrmJadwalFilter.TERLAMBAT,
                        onClick = { selectedFilterName = CrmJadwalFilter.TERLAMBAT.name },
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        selectedBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("filter_jadwal_terlambat")
                    )
                    ToyaFilterPill(
                        label = stringResource(R.string.crm_jadwal_filter_hari_ini, dailySummary.dueSoonCount),
                        selected = selectedFilter == CrmJadwalFilter.HARI_INI_BESOK,
                        onClick = { selectedFilterName = CrmJadwalFilter.HARI_INI_BESOK.name },
                        selectedContainerColor = toyaColors.warningContainer,
                        selectedContentColor = toyaColors.onWarningContainer,
                        selectedBorderColor = toyaColors.warning.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("filter_jadwal_hari_ini")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (dailySummary.uncontactedCount > 0) {
                            stringResource(
                                R.string.crm_jadwal_summary_pending,
                                dailySummary.uncontactedCount,
                                dailySummary.totalJadwalCount
                            )
                        } else {
                            stringResource(
                                R.string.crm_jadwal_summary_done,
                                dailySummary.totalJadwalCount
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dailySummary.uncontactedCount > 0) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            toyaColors.success
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(onClick = {
                                val next = if (selectedSort == CrmJadwalSort.PRIORITAS) {
                                    CrmJadwalSort.TERLAMBAT_LAMA
                                } else {
                                    CrmJadwalSort.PRIORITAS
                                }
                                selectedSortName = next.name
                            })
                            .testTag("btn_toggle_jadwal_sort"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.pastelBlueCard,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.heightIn(min = 34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Sort,
                                    contentDescription = null,
                                    tint = toyaColors.onPastelCard,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (selectedSort == CrmJadwalSort.PRIORITAS) {
                                        stringResource(R.string.crm_jadwal_sort_prioritas)
                                    } else {
                                        stringResource(R.string.crm_jadwal_sort_terlama)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = toyaColors.onPastelCard,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (effectiveKurirId != null) {
                val kurirLabel = kurirById[effectiveKurirId]
                    ?: kurirList.find { it.id == effectiveKurirId }?.nama
                    ?: stringResource(R.string.pelanggan_filter_kurir_all)
                PelangganActiveFilterChipsRow(
                    chips = listOf(
                        PelangganActiveFilterChip(
                            label = stringResource(R.string.pelanggan_kurir_short, kurirLabel),
                            testTag = "active_chip_jadwal_kurir",
                            onRemove = { selectedKurirId = null }
                        )
                    ),
                    onResetAll = { selectedKurirId = null }
                )
            }

            if (displayedModels.isEmpty()) {
                val hasActiveSearch = searchQuery.isNotBlank()
                PelangganEmptyListState(
                    icon = IconixtoIcons.Linear.Schedule,
                    title = if (hasActiveSearch) {
                        stringResource(R.string.pelanggan_empty_not_found_title)
                    } else {
                        stringResource(R.string.crm_jadwal_empty_filter_title)
                    },
                    subtitle = if (hasActiveSearch) {
                        stringResource(R.string.pelanggan_empty_search_subtitle, searchQuery.trim())
                    } else null,
                    secondaryActionTestTag = "btn_empty_reset_jadwal",
                    onResetSearch = {
                        searchQuery = ""
                        selectedFilterName = CrmJadwalFilter.SEMUA.name
                        selectedKurirId = null
                        focusManager.clearFocus()
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ToyaSpacing.pageHorizontal,
                            end = ToyaSpacing.pageHorizontal,
                            top = ToyaSpacing.xs,
                            bottom = ToyaSpacing.listBottomWithFab
                        ),
                        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                        verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                    ) {
                        item(key = "jadwal_progress_hero", span = { GridItemSpan(maxLineSpan) }) {
                            PelangganJadwalHeroCard(
                                summary = dailySummary,
                                onSelectOverdue = { selectedFilterName = CrmJadwalFilter.TERLAMBAT.name },
                                onSelectDueSoon = { selectedFilterName = CrmJadwalFilter.HARI_INI_BESOK.name }
                            )
                        }
                        items(displayedModels, key = { it.pelanggan.syncId }, contentType = { "crm_followup_card" }) { item ->
                            val cust = item.pelanggan
                            val prediction = item.crmPrediction
                            val lastContactedMillis = contactedTimestamps[cust.id]
                            val isContacted = CrmFollowUpHelper.isContactedInCurrentCycle(
                                lastContactedMillis = lastContactedMillis,
                                lastOrderMillis = prediction.lastOrderMillis
                            )
                            val isOverdue = prediction.status == CrmOrderStatus.OVERDUE
                            val cleanAddr = remember(cust.alamat) {
                                KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
                            }
                            val kurirName = cust.id_kurir_langganan?.let { kurirById[it] }
                            val subtitleText = remember(cleanAddr, cust.no_hp) {
                                when {
                                    cleanAddr.isNotBlank() && cust.no_hp.isNotBlank() -> "$cleanAddr • ${cust.no_hp}"
                                    cleanAddr.isNotBlank() -> cleanAddr
                                    cust.no_hp.isNotBlank() -> cust.no_hp
                                    else -> ""
                                }
                            }
                            val initials = remember(cust.nama) { customerInitials(cust.nama) }
                            val hasPhone = cust.no_hp.isNotBlank()
                            val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)

                            val avatarContainer = when {
                                isContacted -> toyaColors.successContainer
                                isOverdue -> MaterialTheme.colorScheme.errorContainer
                                else -> toyaColors.warningContainer
                            }
                            val avatarContent = when {
                                isContacted -> toyaColors.onSuccessContainer
                                isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                                else -> toyaColors.onWarningContainer
                            }
                            val cardBorderColor = when {
                                isContacted -> toyaColors.success.copy(alpha = 0.35f)
                                isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.26f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }

                            Surface(
                                shape = cardShape,
                                color = toyaColors.surfaceContainerLowest,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = ToyaCardDefaults.borderWidth,
                                    color = cardBorderColor
                                ),
                                shadowElevation = ToyaCardDefaults.elevation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .clip(cardShape)
                                    .pressClickEffect(onClick = { onOpenDetail(cust) })
                                    .animateContentSize()
                                    .testTag("jadwal_card_${cust.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = avatarContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initials,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = avatarContent
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            HighlightedSearchText(
                                                text = cust.nama,
                                                query = searchQuery,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (subtitleText.isNotBlank()) {
                                                HighlightedSearchText(
                                                    text = subtitleText,
                                                    query = searchQuery,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        CrmCompactActionPill(
                                            hasPhone = hasPhone,
                                            isContacted = isContacted,
                                            accentColor = toyaColors.success,
                                            filledContentColor = toyaColors.onSuccess,
                                            onClick = {
                                                if (hasPhone) {
                                                    onLaunchWhatsApp(item)
                                                } else {
                                                    onAddContactPhone(cust)
                                                }
                                            },
                                            testTag = "btn_jadwal_action_${cust.id}"
                                        )
                                    }

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CrmOrderPredictionPill(
                                            prediction = prediction,
                                            pelanggan = cust,
                                            isContacted = isContacted,
                                            interactive = false
                                        )
                                        val avgDays = prediction.averageIntervalDays
                                        val avgGal = prediction.avgGallonsPerOrder
                                        if (avgDays != null) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.pill),
                                                color = toyaColors.surfaceContainerLow
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .heightIn(min = 26.dp)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    if (prediction.isReliableCycle) {
                                                        Icon(
                                                            imageVector = IconixtoIcons.Linear.Verified,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = if (avgGal != null) {
                                                            stringResource(R.string.crm_jadwal_cycle_galon, avgDays, avgGal)
                                                        } else {
                                                            stringResource(R.string.pelanggan_detail_cycle_days, avgDays)
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        if (kurirName != null) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.pill),
                                                color = toyaColors.surfaceContainerLow,
                                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .heightIn(min = 26.dp)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = kurirName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (isContacted && lastContactedMillis != null) {
                                            CrmContactedBadge(
                                                lastContactedMillis = lastContactedMillis,
                                                onClearContacted = { onClearContacted(cust.id) },
                                                testTag = "badge_jadwal_contacted_${cust.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showKurirFilterSheet) {
        PelangganJadwalKurirFilterSheet(
            initialKurirId = selectedKurirId,
            kurirList = kurirList,
            onDismiss = { showKurirFilterSheet = false },
            onApply = { newKurirId ->
                selectedKurirId = newKurirId
                showKurirFilterSheet = false
            }
        )
    }
}
