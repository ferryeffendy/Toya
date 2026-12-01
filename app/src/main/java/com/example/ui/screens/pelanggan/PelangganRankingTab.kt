package com.example.ui.screens.pelanggan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.CompactPelangganSearchBar
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganRankingFilterSheet
import com.example.ui.components.ToyaFilterPill
import com.example.ui.icons.EmojiEvents
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Sort
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmLoyaltyTier
import com.example.util.CrmRankingPeriod
import com.example.util.CrmRankingSegmentFilter
import com.example.util.CrmRankingSort
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.SearchField
import com.example.util.SearchMatcher

/**
 * Tab Ranking Pelanggan Loyal (Desain Hemat Tempat):
 * - 1 baris kontrol utama: tombol Filter ber-badge + 3 pil waktu (Semua, Bln Ini, 30 Hr) + toggle Urut (Galon/Omzet).
 * - 1 baris ringkasan metrik kompak & chip kontribusi Top 3 singkat adaptif (Galon vs Omzet) tanpa terpotong.
 * - Bottom sheet filter segmen loyalitas (Semua, Utama/VIP, Rutin) & Kurir Langganan (khusus Pemilik) + chip aktif 1-ketuk.
 */
@Composable
internal fun PelangganRankingTab(
    pelangganList: List<Pelanggan>,
    transaksiList: List<TransaksiDetail>,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    isKaryawan: Boolean = false,
    onOpenDetail: (Pelanggan) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val toyaColors = MaterialTheme.toyaColors
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedPeriodName by rememberSaveable { mutableStateOf(CrmRankingPeriod.SEMUA.name) }
    var selectedSortName by rememberSaveable { mutableStateOf(CrmRankingSort.GALON.name) }
    var selectedSegmentFilterName by rememberSaveable { mutableStateOf(CrmRankingSegmentFilter.SEMUA.name) }
    var selectedKurirId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val selectedPeriod = remember(selectedPeriodName) {
        runCatching { CrmRankingPeriod.valueOf(selectedPeriodName) }
            .getOrDefault(CrmRankingPeriod.SEMUA)
    }
    val selectedSort = remember(selectedSortName) {
        runCatching { CrmRankingSort.valueOf(selectedSortName) }
            .getOrDefault(CrmRankingSort.GALON)
    }
    val selectedSegmentFilter = remember(selectedSegmentFilterName) {
        runCatching { CrmRankingSegmentFilter.valueOf(selectedSegmentFilterName) }
            .getOrDefault(CrmRankingSegmentFilter.SEMUA)
    }

    LaunchedEffect(isKaryawan, kurirList) {
        if (isKaryawan || (selectedKurirId != null && kurirList.none { it.id == selectedKurirId })) {
            selectedKurirId = null
        }
    }
    val effectiveKurirId = if (isKaryawan) null else selectedKurirId

    val allPeriodRanking = remember(pelangganList, transaksiList, selectedPeriod, selectedSort, effectiveKurirId) {
        CrmFollowUpHelper.buildRankedCustomerEntries(
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            period = selectedPeriod,
            sort = selectedSort,
            segmentFilter = CrmRankingSegmentFilter.SEMUA,
            kurirIdFilter = effectiveKurirId
        )
    }
    val periodSegmentSummary = remember(allPeriodRanking, selectedSort) {
        CrmFollowUpHelper.buildRankingSummary(allPeriodRanking, selectedSort)
    }
    val ranking = remember(allPeriodRanking, selectedSegmentFilter) {
        when (selectedSegmentFilter) {
            CrmRankingSegmentFilter.SEMUA -> allPeriodRanking
            CrmRankingSegmentFilter.VIP -> allPeriodRanking
                .filter { it.loyaltyTier == CrmLoyaltyTier.VIP }
                .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
            CrmRankingSegmentFilter.RUTIN -> allPeriodRanking
                .filter { it.loyaltyTier == CrmLoyaltyTier.RUTIN }
                .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
        }
    }
    val activeRankingSummary = remember(ranking, selectedSort) {
        CrmFollowUpHelper.buildRankingSummary(ranking, selectedSort)
    }

    val filteredRanking = remember(ranking, searchQuery, kurirById) {
        if (searchQuery.isBlank()) {
            ranking
        } else {
            SearchMatcher.rankAndFilter(ranking, searchQuery) { entry ->
                val cust = entry.pelanggan
                val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
                val kurirName = cust.id_kurir_langganan?.let { kurirById[it].orEmpty() }.orEmpty()
                listOf(
                    SearchField(cust.nama, weight = 24, isPrimaryName = true),
                    SearchField(cleanAlamat, weight = 10),
                    SearchField(cust.no_hp, weight = 14, isPhone = true),
                    SearchField(kurirName, weight = 8),
                    SearchField("${entry.totalGalon} galon", weight = 6),
                    SearchField("${entry.totalGalon} gln", weight = 6)
                )
            }
        }
    }

    val activeFilterCount = remember(selectedSegmentFilter, effectiveKurirId) {
        var count = 0
        if (selectedSegmentFilter != CrmRankingSegmentFilter.SEMUA) count++
        if (effectiveKurirId != null) count++
        count
    }

    val resetAllFilters: () -> Unit = {
        searchQuery = ""
        selectedSegmentFilterName = CrmRankingSegmentFilter.SEMUA.name
        selectedKurirId = null
        focusManager.clearFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactPelangganSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.pelanggan_search_ranking_hint),
            testTag = "input_search_ranking",
            resultCount = if (searchQuery.isNotBlank() || activeFilterCount > 0) {
                filteredRanking.size
            } else null
        )

        PelangganFilterSortBarContainer {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useShortPeriodLabels = maxWidth < 430.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PelangganFilterTriggerChip(
                        activeCount = activeFilterCount,
                        onClick = { showFilterSheet = true },
                        testTag = "btn_open_filter_ranking"
                    )

                    ToyaFilterPill(
                        label = stringResource(
                            if (useShortPeriodLabels) R.string.filter_all
                            else R.string.crm_ranking_period_semua
                        ),
                        selected = selectedPeriod == CrmRankingPeriod.SEMUA,
                        onClick = { selectedPeriodName = CrmRankingPeriod.SEMUA.name },
                        centerContent = true,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ranking_period_semua")
                    )
                    ToyaFilterPill(
                        label = stringResource(
                            if (useShortPeriodLabels) R.string.crm_ranking_period_bulan_ini_short
                            else R.string.crm_ranking_period_bulan_ini
                        ),
                        selected = selectedPeriod == CrmRankingPeriod.BULAN_INI,
                        onClick = { selectedPeriodName = CrmRankingPeriod.BULAN_INI.name },
                        centerContent = true,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ranking_period_bulan_ini")
                    )
                    ToyaFilterPill(
                        label = stringResource(
                            if (useShortPeriodLabels) R.string.crm_ranking_period_30_hari_short
                            else R.string.crm_ranking_period_30_hari
                        ),
                        selected = selectedPeriod == CrmRankingPeriod.TIGA_PULUH_HARI,
                        onClick = { selectedPeriodName = CrmRankingPeriod.TIGA_PULUH_HARI.name },
                        centerContent = true,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
                        modifier = Modifier
                            .weight(0.92f)
                            .testTag("ranking_period_30_hari")
                    )

                    Box(
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(onClick = {
                                val next = if (selectedSort == CrmRankingSort.GALON) {
                                    CrmRankingSort.OMZET
                                } else {
                                    CrmRankingSort.GALON
                                }
                                selectedSortName = next.name
                            })
                            .testTag("btn_toggle_ranking_sort"),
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Sort,
                                    contentDescription = null,
                                    tint = toyaColors.onPastelCard,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (selectedSort == CrmRankingSort.GALON) {
                                        stringResource(R.string.laporan_sort_galon)
                                    } else {
                                        stringResource(R.string.crm_ranking_sort_omzet)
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

            if (activeRankingSummary.totalGalon > 0 || activeRankingSummary.totalOmzet > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ranking_summary_banner"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.crm_ranking_summary_metrics_compact,
                            activeRankingSummary.totalCustomers,
                            activeRankingSummary.totalGalon,
                            FormatUtils.formatRupiah(activeRankingSummary.totalOmzet)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (activeRankingSummary.top3SharePercent > 0 && activeRankingSummary.totalCustomers >= 2) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.pastelBlueCard,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.testTag("ranking_top3_share_badge")
                        ) {
                            Text(
                                text = if (selectedSort == CrmRankingSort.OMZET) {
                                    stringResource(
                                        R.string.crm_ranking_summary_top3_omzet_short,
                                        activeRankingSummary.top3SharePercent
                                    )
                                } else {
                                    stringResource(
                                        R.string.crm_ranking_summary_top3_galon_short,
                                        activeRankingSummary.top3SharePercent
                                    )
                                },
                                style = ToyaNumericTypography.badgeCounter,
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onPastelCard,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        val vipChipLabel = stringResource(R.string.crm_ranking_segment_vip, periodSegmentSummary.vipCount)
        val rutinChipLabel = stringResource(R.string.crm_ranking_segment_rutin, periodSegmentSummary.rutinCount)
        val kurirAllLabel = stringResource(R.string.pelanggan_filter_kurir_all)
        val kurirFilterName = effectiveKurirId?.let { kid ->
            kurirById[kid] ?: kurirList.find { it.id == kid }?.nama ?: kurirAllLabel
        }.orEmpty()
        val kurirChipText = if (effectiveKurirId != null) {
            stringResource(R.string.pelanggan_kurir_short, kurirFilterName)
        } else ""

        val activeChips = remember(
            selectedSegmentFilter,
            effectiveKurirId,
            vipChipLabel,
            rutinChipLabel,
            kurirChipText
        ) {
            buildList {
                if (selectedSegmentFilter != CrmRankingSegmentFilter.SEMUA) {
                    val segLabel = when (selectedSegmentFilter) {
                        CrmRankingSegmentFilter.VIP -> vipChipLabel
                        CrmRankingSegmentFilter.RUTIN -> rutinChipLabel
                        CrmRankingSegmentFilter.SEMUA -> ""
                    }
                    add(
                        PelangganActiveFilterChip(
                            label = segLabel,
                            testTag = "active_chip_ranking_segment",
                            onRemove = { selectedSegmentFilterName = CrmRankingSegmentFilter.SEMUA.name }
                        )
                    )
                }
                if (effectiveKurirId != null && kurirChipText.isNotBlank()) {
                    add(
                        PelangganActiveFilterChip(
                            label = kurirChipText,
                            testTag = "active_chip_ranking_kurir",
                            onRemove = { selectedKurirId = null }
                        )
                    )
                }
            }
        }
        PelangganActiveFilterChipsRow(
            chips = activeChips,
            onResetAll = resetAllFilters
        )

        if (allPeriodRanking.isEmpty() && effectiveKurirId == null) {
            PelangganEmptyListState(
                icon = IconixtoIcons.Linear.EmojiEvents,
                title = stringResource(R.string.crm_ranking_empty_title),
                secondaryActionTestTag = "btn_empty_reset_ranking",
                onResetSearch = if (selectedPeriod != CrmRankingPeriod.SEMUA) {
                    { selectedPeriodName = CrmRankingPeriod.SEMUA.name }
                } else null
            )
        } else if (filteredRanking.isEmpty()) {
            PelangganEmptyListState(
                icon = IconixtoIcons.Linear.EmojiEvents,
                title = if (searchQuery.isNotBlank()) {
                    stringResource(R.string.pelanggan_empty_not_found_title)
                } else {
                    stringResource(R.string.pelanggan_empty_filter_title)
                },
                subtitle = if (searchQuery.isNotBlank()) {
                    stringResource(R.string.pelanggan_empty_search_subtitle, searchQuery.trim())
                } else null,
                secondaryActionTestTag = "btn_empty_reset_ranking",
                onResetSearch = resetAllFilters
            )
        } else {
            val fallbackAddress = stringResource(R.string.crm_ranking_fallback_address)
            val leaderMetric = remember(filteredRanking, selectedSort) {
                val first = filteredRanking.firstOrNull()
                if (selectedSort == CrmRankingSort.OMZET) {
                    first?.totalOmzet?.coerceAtLeast(1.0) ?: 1.0
                } else {
                    first?.totalGalon?.toDouble()?.coerceAtLeast(1.0) ?: 1.0
                }
            }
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
                    if (filteredRanking.size >= 3 && searchQuery.isBlank()) {
                        item(key = "ranking_podium_hero", span = { GridItemSpan(maxLineSpan) }) {
                            PelangganRankingPodiumHeroCard(
                                topThree = filteredRanking.take(3),
                                selectedSort = selectedSort,
                                vipCount = activeRankingSummary.vipCount,
                                onOpenDetail = onOpenDetail
                            )
                        }
                    }
                    items(filteredRanking, key = { it.pelanggan.syncId }, contentType = { "ranking_customer_card" }) { entry ->
                        val ratio = if (selectedSort == CrmRankingSort.OMZET) {
                            (entry.totalOmzet / leaderMetric).toFloat().coerceIn(0.06f, 1f)
                        } else {
                            (entry.totalGalon.toDouble() / leaderMetric).toFloat().coerceIn(0.06f, 1f)
                        }
                        PelangganRankingItemCard(
                            entry = entry,
                            selectedSort = selectedSort,
                            searchQuery = searchQuery,
                            kurirById = kurirById,
                            fallbackAddress = fallbackAddress,
                            relativeScoreRatio = ratio,
                            onOpenDetail = onOpenDetail
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        PelangganRankingFilterSheet(
            initialPeriod = selectedPeriod,
            initialSegment = selectedSegmentFilter,
            initialSort = selectedSort,
            initialKurirId = effectiveKurirId,
            vipCount = periodSegmentSummary.vipCount,
            rutinCount = periodSegmentSummary.rutinCount,
            kurirList = kurirList,
            isKaryawan = isKaryawan,
            onDismiss = { showFilterSheet = false },
            onApply = { newPeriod, newSegment, newSort, newKurirId ->
                selectedPeriodName = newPeriod.name
                selectedSegmentFilterName = newSegment.name
                selectedSortName = newSort.name
                selectedKurirId = newKurirId
                showFilterSheet = false
            }
        )
    }
}
