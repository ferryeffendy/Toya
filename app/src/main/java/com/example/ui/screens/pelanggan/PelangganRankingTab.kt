package com.example.ui.screens.pelanggan

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.CompactPelangganSearchBar
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganRankingFilterSheet
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaIconBadge
import com.example.ui.theme.OnRankBronze
import com.example.ui.theme.OnRankGold
import com.example.ui.theme.OnRankSilver
import com.example.ui.theme.RankBronzeContainer
import com.example.ui.theme.RankGoldContainer
import com.example.ui.theme.RankSilverContainer
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmLoyaltyTier
import com.example.util.CrmOrderTrend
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
@OptIn(ExperimentalLayoutApi::class)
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
                            .clip(RoundedCornerShape(ToyaRadius.sm))
                            .clickable {
                                val next = if (selectedSort == CrmRankingSort.GALON) {
                                    CrmRankingSort.OMZET
                                } else {
                                    CrmRankingSort.GALON
                                }
                                selectedSortName = next.name
                            }
                            .testTag("btn_toggle_ranking_sort"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            color = toyaColors.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.heightIn(min = 34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Sort,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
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
                                    color = MaterialTheme.colorScheme.primary,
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
                            shape = RoundedCornerShape(ToyaRadius.xs),
                            color = toyaColors.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                subtitle = stringResource(R.string.crm_ranking_empty_subtitle),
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
                } else {
                    stringResource(R.string.pelanggan_empty_filter_subtitle)
                },
                secondaryActionTestTag = "btn_empty_reset_ranking",
                onResetSearch = resetAllFilters
            )
        } else {
            val fallbackAddress = stringResource(R.string.crm_ranking_fallback_address)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = 2.dp,
                        bottom = ToyaSpacing.listBottomWithFab
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filteredRanking, key = { it.pelanggan.syncId }, contentType = { "ranking_customer_card" }) { entry ->
                        val rank = entry.rank
                        val cust = entry.pelanggan
                        val galonCount = entry.totalGalon
                        val kurirName = cust.id_kurir_langganan?.let { kurirById[it] }
                        val cleanAddr = remember(cust.alamat) {
                            KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
                        }
                        val subtitleLine = remember(cleanAddr, kurirName, fallbackAddress) {
                            val baseAddr = cleanAddr.ifBlank { fallbackAddress }
                            if (!kurirName.isNullOrBlank()) "$baseAddr • $kurirName" else baseAddr
                        }

                        val rankColor = when (rank) {
                            1 -> toyaColors.rankGold
                            2 -> toyaColors.rankSilver
                            3 -> toyaColors.rankBronze
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = toyaColors.surfaceContainerLowest,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clip(RoundedCornerShape(ToyaRadius.lg))
                                .clickable { onOpenDetail(cust) }
                                .testTag("ranking_card_${cust.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (rank <= 3) {
                                        val medalContainerColor = if (toyaColors.isDark) {
                                            rankColor
                                        } else {
                                            when (rank) {
                                                1 -> RankGoldContainer
                                                2 -> RankSilverContainer
                                                else -> RankBronzeContainer
                                            }
                                        }
                                        val medalTextColor = when (rank) {
                                            1 -> OnRankGold
                                            2 -> OnRankSilver
                                            else -> OnRankBronze
                                        }
                                        ToyaIconBadge(
                                            containerColor = medalContainerColor,
                                            borderColor = rankColor.copy(alpha = 0.55f),
                                            size = 36.dp,
                                            cornerRadius = ToyaRadius.sm
                                        ) {
                                            Text(
                                                text = "#$rank",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = medalTextColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    } else {
                                        ToyaIconBadge(
                                            containerColor = toyaColors.surfaceContainerLow,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                                            size = 36.dp,
                                            cornerRadius = ToyaRadius.sm
                                        ) {
                                            Text(
                                                text = "#$rank",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        HighlightedSearchText(
                                            text = cust.nama,
                                            query = searchQuery,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        HighlightedSearchText(
                                            text = subtitleLine,
                                            query = searchQuery,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (selectedSort == CrmRankingSort.OMZET) {
                                                    stringResource(
                                                        R.string.crm_ranking_order_galon_meta,
                                                        entry.totalOrder,
                                                        galonCount
                                                    )
                                                } else {
                                                    stringResource(
                                                        R.string.crm_ranking_order_omzet,
                                                        entry.totalOrder,
                                                        FormatUtils.formatRupiah(entry.totalOmzet)
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (entry.loyaltyTier == CrmLoyaltyTier.VIP) {
                                                Surface(
                                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                                    color = toyaColors.warningContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = IconixtoIcons.Linear.WorkspacePremium,
                                                            contentDescription = null,
                                                            tint = toyaColors.onWarningContainer,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.crm_loyalty_tier_vip),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = toyaColors.onWarningContainer,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            } else if (entry.loyaltyTier == CrmLoyaltyTier.RUTIN) {
                                                Surface(
                                                    shape = RoundedCornerShape(ToyaRadius.xs),
                                                    color = toyaColors.successContainer
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.crm_loyalty_tier_rutin),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = toyaColors.onSuccessContainer,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            entry.averageIntervalDays?.let { avgDays ->
                                                Surface(
                                                    shape = RoundedCornerShape(ToyaRadius.xs),
                                                    color = toyaColors.surfaceContainerLow,
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.crm_ranking_cycle_badge, avgDays),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (entry.orderTrend != CrmOrderTrend.STABLE) {
                                                val isUp = entry.orderTrend == CrmOrderTrend.UP
                                                Surface(
                                                    shape = RoundedCornerShape(ToyaRadius.xs),
                                                    color = if (isUp) {
                                                        toyaColors.successContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.errorContainer
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isUp) {
                                                                IconixtoIcons.Linear.TrendingUp
                                                            } else {
                                                                IconixtoIcons.Linear.TrendingDown
                                                            },
                                                            contentDescription = null,
                                                            tint = if (isUp) {
                                                                toyaColors.onSuccessContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onErrorContainer
                                                            },
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Text(
                                                            text = if (isUp) {
                                                                stringResource(R.string.crm_trend_up)
                                                            } else {
                                                                stringResource(R.string.crm_trend_down)
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isUp) {
                                                                toyaColors.onSuccessContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onErrorContainer
                                                            },
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.sm),
                                    color = toyaColors.surfaceContainerLow,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.wrapContentWidth()
                                ) {
                                    if (selectedSort == CrmRankingSort.OMZET) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            ToyaAdaptiveCurrencyText(
                                                amount = entry.totalOmzet,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                minFontSize = 11.sp
                                            )
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            HydroGalonIcon(
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.crm_ranking_galon_badge, galonCount),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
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
