package com.example.ui.screens.pelanggan

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.CrmCompactActionPill
import com.example.ui.components.CrmContactedBadge
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganPasifFilterSheet
import com.example.ui.components.ToyaFilterPill
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmPasifSegment
import com.example.util.CrmPasifSort
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.PasifPelangganEntry
import com.example.util.SearchField
import com.example.util.SearchMatcher

/**
 * Tab Pelanggan Pasif: 1 baris rentang hari + tombol Filter ringkas untuk memilih segmen
 * (Berisiko Churn, Pernah Rutin, Belum Order), Kurir Langganan (khusus Pemilik), & kriteria urut.
 * Seluruh ketukan pada kartu membuka lembar Detail Pelanggan untuk aksi kontak lengkap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PelangganPasifTab(
    pelangganList: List<Pelanggan>,
    transaksiList: List<TransaksiDetail>,
    contactedTimestamps: Map<Int, Long>,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    isKaryawan: Boolean = false,
    onOpenDetail: (Pelanggan) -> Unit,
    onLaunchWhatsApp: (PasifPelangganEntry) -> Unit = {},
    onAddContactPhone: (Pelanggan) -> Unit = {},
    onClearContacted: (Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val toyaColors = MaterialTheme.toyaColors
    var selectedDaysFilter by rememberSaveable { mutableLongStateOf(7L) }
    var selectedSegmentName by rememberSaveable { mutableStateOf(CrmPasifSegment.SEMUA.name) }
    var selectedSortName by rememberSaveable { mutableStateOf(CrmPasifSort.TERLAMA_PASIF.name) }
    var selectedKurirId by rememberSaveable { mutableStateOf<Int?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }

    val selectedSegment = remember(selectedSegmentName) {
        runCatching { CrmPasifSegment.valueOf(selectedSegmentName) }
            .getOrDefault(CrmPasifSegment.SEMUA)
    }
    val selectedSort = remember(selectedSortName) {
        runCatching { CrmPasifSort.valueOf(selectedSortName) }
            .getOrDefault(CrmPasifSort.TERLAMA_PASIF)
    }
    val effectiveKurirId = if (isKaryawan) null else selectedKurirId

    val pasifList = remember(
        pelangganList,
        transaksiList,
        selectedDaysFilter,
        selectedSegment,
        selectedSort,
        effectiveKurirId
    ) {
        CrmFollowUpHelper.buildPassiveCustomerEntries(
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            minDays = selectedDaysFilter,
            segment = selectedSegment,
            sort = selectedSort,
            kurirIdFilter = effectiveKurirId
        )
    }
    val filteredPasif = remember(pasifList, searchQuery) {
        if (searchQuery.isBlank()) {
            pasifList
        } else {
            SearchMatcher.rankAndFilter(pasifList, searchQuery) { entry ->
                val cust = entry.pelanggan
                val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
                listOf(
                    SearchField(cust.nama, weight = 24, isPrimaryName = true),
                    SearchField(cleanAlamat, weight = 10),
                    SearchField(cust.no_hp, weight = 14, isPhone = true)
                )
            }
        }
    }
    val pasifHeroCounts = remember(filteredPasif, contactedTimestamps) {
        var churnCount = 0
        var contactedCount = 0
        filteredPasif.forEach { entry ->
            if (entry.isChurnRisk) churnCount++
            if (CrmFollowUpHelper.isContactedInCurrentCycle(
                    lastContactedMillis = contactedTimestamps[entry.pelanggan.id],
                    lastOrderMillis = entry.lastOrderMillis
                )
            ) {
                contactedCount++
            }
        }
        churnCount to contactedCount
    }

    val activeFilterCount = remember(selectedSegment, selectedSort, effectiveKurirId) {
        var count = 0
        if (selectedSegment != CrmPasifSegment.SEMUA) count++
        if (selectedSort != CrmPasifSort.TERLAMA_PASIF) count++
        if (effectiveKurirId != null) count++
        count
    }

    val resetFilters: () -> Unit = {
        searchQuery = ""
        selectedSegmentName = CrmPasifSegment.SEMUA.name
        selectedSortName = CrmPasifSort.TERLAMA_PASIF.name
        selectedKurirId = null
        focusManager.clearFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactPelangganSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.pelanggan_search_pasif_hint),
            testTag = "input_search_pasif",
            resultCount = if (searchQuery.isNotBlank() || activeFilterCount > 0) filteredPasif.size else null
        )

        PelangganFilterSortBarContainer {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useShortUnit = maxWidth < 380.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PelangganFilterTriggerChip(
                        activeCount = activeFilterCount,
                        onClick = { showFilterSheet = true },
                        testTag = "btn_open_filter_pasif"
                    )
                    listOf(7L, 14L, 30L, 60L).forEach { days ->
                        val label = if (useShortUnit) {
                            stringResource(R.string.crm_pasif_days_short, days)
                        } else {
                            stringResource(R.string.crm_pasif_days_long, days)
                        }
                        ToyaFilterPill(
                            label = label,
                            selected = selectedDaysFilter == days,
                            onClick = { selectedDaysFilter = days },
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                            selectedBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                            centerContent = true,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pasif_days_$days")
                        )
                    }
                }
            }
        }

        val segChurnLabel = stringResource(R.string.crm_pasif_segment_churn_risk)
        val segRutinLabel = stringResource(R.string.crm_pasif_segment_pernah_rutin)
        val segBelumOrderLabel = stringResource(R.string.crm_pasif_segment_belum_order)
        val kurirAllLabel = stringResource(R.string.pelanggan_filter_kurir_all)
        val kurirFilterName = effectiveKurirId?.let { kid ->
            kurirById[kid] ?: kurirList.find { it.id == kid }?.nama ?: kurirAllLabel
        }.orEmpty()
        val kurirChipText = if (effectiveKurirId != null) {
            stringResource(R.string.pelanggan_kurir_short, kurirFilterName)
        } else ""
        val sortGalonLabel = stringResource(R.string.pelanggan_kasbon_sort_terbanyak)
        val sortNamaLabel = stringResource(R.string.pelanggan_semua_sort_nama)

        val activeChips = remember(
            selectedSegment,
            effectiveKurirId,
            kurirChipText,
            selectedSort,
            segChurnLabel,
            segRutinLabel,
            segBelumOrderLabel,
            sortGalonLabel,
            sortNamaLabel
        ) {
            buildList {
                if (selectedSegment != CrmPasifSegment.SEMUA) {
                    val segLabel = when (selectedSegment) {
                        CrmPasifSegment.BERISIKO_CHURN -> segChurnLabel
                        CrmPasifSegment.PERNAH_RUTIN -> segRutinLabel
                        CrmPasifSegment.BELUM_PERNAH_ORDER -> segBelumOrderLabel
                        CrmPasifSegment.SEMUA -> ""
                    }
                    add(
                        PelangganActiveFilterChip(
                            label = segLabel,
                            testTag = "active_chip_pasif_segment",
                            onRemove = { selectedSegmentName = CrmPasifSegment.SEMUA.name }
                        )
                    )
                }
                if (effectiveKurirId != null && kurirChipText.isNotBlank()) {
                    add(
                        PelangganActiveFilterChip(
                            label = kurirChipText,
                            testTag = "active_chip_pasif_kurir",
                            onRemove = { selectedKurirId = null }
                        )
                    )
                }
                if (selectedSort != CrmPasifSort.TERLAMA_PASIF) {
                    val sortLabel = if (selectedSort == CrmPasifSort.GALON_TERBANYAK) {
                        sortGalonLabel
                    } else {
                        sortNamaLabel
                    }
                    add(
                        PelangganActiveFilterChip(
                            label = sortLabel,
                            testTag = "active_chip_pasif_sort",
                            onRemove = { selectedSortName = CrmPasifSort.TERLAMA_PASIF.name }
                        )
                    )
                }
            }
        }
        PelangganActiveFilterChipsRow(
            chips = activeChips,
            onResetAll = resetFilters
        )

        if (filteredPasif.isEmpty()) {
            val hasFilters = searchQuery.isNotBlank() || activeFilterCount > 0
            PelangganEmptyListState(
                icon = IconixtoIcons.Linear.PersonOff,
                title = when {
                    searchQuery.isNotBlank() -> stringResource(R.string.pelanggan_empty_not_found_title)
                    activeFilterCount > 0 -> stringResource(R.string.pelanggan_empty_filter_title)
                    else -> stringResource(R.string.crm_pasif_empty_title)
                },
                subtitle = if (searchQuery.isNotBlank()) {
                    stringResource(R.string.pelanggan_empty_search_subtitle, searchQuery.trim())
                } else null,
                secondaryActionTestTag = "btn_empty_reset_pasif",
                onResetSearch = if (hasFilters) resetFilters else null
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
                    item(key = "pasif_summary_hero", span = { GridItemSpan(maxLineSpan) }) {
                        PelangganPasifHeroCard(
                            daysThreshold = selectedDaysFilter,
                            totalPasif = filteredPasif.size,
                            churnRiskCount = pasifHeroCounts.first,
                            contactedCount = pasifHeroCounts.second,
                            onSelectChurnRisk = {
                                selectedSegmentName = CrmPasifSegment.BERISIKO_CHURN.name
                            }
                        )
                    }
                    items(filteredPasif, key = { it.pelanggan.syncId }, contentType = { "pasif_customer_card" }) { entry ->
                        val cust = entry.pelanggan
                        val days = entry.daysPassive
                        val lastOrderMillis = entry.lastOrderMillis
                        val lastContactedMillis = contactedTimestamps[cust.id]
                        val isContacted = CrmFollowUpHelper.isContactedInCurrentCycle(
                            lastContactedMillis = lastContactedMillis,
                            lastOrderMillis = lastOrderMillis
                        )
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
                            entry.isChurnRisk -> toyaColors.warningContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        val avatarContent = when {
                            isContacted -> toyaColors.onSuccessContainer
                            entry.isChurnRisk -> toyaColors.onWarningContainer
                            else -> MaterialTheme.colorScheme.onErrorContainer
                        }

                        Surface(
                            shape = cardShape,
                            color = toyaColors.surfaceContainerLowest,
                            border = androidx.compose.foundation.BorderStroke(
                                width = ToyaCardDefaults.borderWidth,
                                color = if (isContacted) {
                                    toyaColors.success.copy(alpha = 0.35f)
                                } else if (entry.isChurnRisk) {
                                    toyaColors.warning.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            shadowElevation = ToyaCardDefaults.elevation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clip(cardShape)
                                .pressClickEffect(onClick = { onOpenDetail(cust) })
                                .animateContentSize()
                                .testTag("pasif_card_${cust.id}")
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
                                                onLaunchWhatsApp(entry)
                                            } else {
                                                onAddContactPhone(cust)
                                            }
                                        },
                                        testTag = "btn_pasif_action_${cust.id}"
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.pill),
                                        color = if (isContacted) {
                                            toyaColors.successContainer
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer
                                        }
                                    ) {
                                        Text(
                                            text = if (days >= 999L || lastOrderMillis == null) {
                                                stringResource(R.string.pelanggan_detail_never_ordered)
                                            } else {
                                                stringResource(
                                                    R.string.crm_pasif_days_last,
                                                    days,
                                                    FormatUtils.formatDateUi(lastOrderMillis)
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (isContacted) {
                                                toyaColors.onSuccessContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (entry.isChurnRisk && !isContacted) {
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = toyaColors.warningContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.WarningAmber,
                                                    contentDescription = null,
                                                    tint = toyaColors.onWarningContainer,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.crm_pasif_segment_churn_risk),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = toyaColors.onWarningContainer
                                                )
                                            }
                                        }
                                    }
                                    if (entry.totalOrder > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = toyaColors.surfaceContainerLow
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.crm_pasif_stats_summary,
                                                    entry.totalOrder,
                                                    entry.totalGalon
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    entry.prediction.averageIntervalDays?.let { avgCycle ->
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = toyaColors.surfaceContainerLow
                                        ) {
                                            Text(
                                                text = stringResource(R.string.crm_ranking_cycle_badge, avgCycle),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (kurirName != null) {
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = toyaColors.surfaceContainerLow,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = kurirName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (isContacted && lastContactedMillis != null) {
                                        CrmContactedBadge(
                                            lastContactedMillis = lastContactedMillis,
                                            onClearContacted = { onClearContacted(cust.id) },
                                            testTag = "badge_pasif_contacted_${cust.id}"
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

    if (showFilterSheet) {
        PelangganPasifFilterSheet(
            initialSegment = selectedSegment,
            initialSort = selectedSort,
            initialKurirId = selectedKurirId,
            kurirList = kurirList,
            isKaryawan = isKaryawan,
            onDismiss = { showFilterSheet = false },
            onApply = { newSegment, newSort, newKurirId ->
                selectedSegmentName = newSegment.name
                selectedSortName = newSort.name
                selectedKurirId = newKurirId
                showFilterSheet = false
            }
        )
    }
}
