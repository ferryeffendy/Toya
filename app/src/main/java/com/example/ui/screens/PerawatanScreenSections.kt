package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.PerawatanAnalyticsPanel
import com.example.ui.components.PerawatanBatchActionBanner
import com.example.ui.components.PerawatanHealthOverviewCard
import com.example.ui.components.PerawatanHistoryCard
import com.example.ui.components.PerawatanHistorySummaryBanner
import com.example.ui.components.PerawatanScheduleCard
import com.example.ui.components.PerawatanUrgencySectionHeader
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaSearchBar
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanHistoryPeriodFilter
import com.example.util.PerawatanHistorySummary
import com.example.util.PerawatanScheduleFilter
import com.example.util.PerawatanStatus
import com.example.viewmodel.PerawatanOverviewUiState

@Composable
internal fun PerawatanJadwalPageSection(
    isInitialDataLoaded: Boolean,
    overview: PerawatanOverviewUiState,
    evaluations: List<PerawatanEvaluation>,
    urgentEvaluations: List<PerawatanEvaluation>,
    filteredEvaluations: List<PerawatanEvaluation>,
    urgentFilteredEvaluations: List<PerawatanEvaluation>,
    safeFilteredEvaluations: List<PerawatanEvaluation>,
    jadwalFilter: PerawatanScheduleFilter,
    onSelectJadwalFilter: (PerawatanScheduleFilter) -> Unit,
    jadwalQuery: String,
    onJadwalQueryChange: (String) -> Unit,
    expandedScheduleIds: List<String>,
    onToggleScheduleExpand: (String) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenBatchSheet: () -> Unit,
    onJumpCekMembranSubTab: (Int) -> Unit,
    onRestoreDefaults: () -> Unit,
    onRetrySync: () -> Unit,
    onOpenAddSchedule: () -> Unit,
    onEditSchedule: (PerawatanItem) -> Unit,
    onCompleteSchedule: (PerawatanItem) -> Unit,
    onSnoozeSchedule: (PerawatanItem) -> Unit,
    onDeleteSchedule: (PerawatanItem) -> Unit
) {
    val scheduleStats = overview.scheduleStats
    val missingTemplateCount = overview.missingTemplateCount
    val componentMetricsMap = overview.componentMetricsMap

    SkeletonCrossfadeContainer(
        isLoading = !isInitialDataLoaded && evaluations.isEmpty(),
        skeletonContent = {
            ListCardSkeletonColumn(
                itemCount = 4,
                message = stringResource(R.string.skeleton_loading_perawatan),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = ToyaSpacing.md)
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val columns = when {
                maxWidth >= 960.dp -> 3
                maxWidth >= ToyaBreakpoint.compactMax -> 2
                else -> 1
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .testTag("perawatan_jadwal_grid"),
                contentPadding = PaddingValues(
                    start = ToyaSpacing.pageHorizontal,
                    end = ToyaSpacing.pageHorizontal,
                    top = ToyaSpacing.pageTop,
                    bottom = ToyaSpacing.listBottomWithFab
                ),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "health_overview") {
                    PerawatanHealthOverviewCard(
                        health = overview.healthSummary,
                        missingTemplateCount = missingTemplateCount,
                        pendingSyncCount = overview.pendingSyncCount,
                        onOpenGuide = onOpenGuide,
                        onFilterUrgentClick = {
                            onSelectJadwalFilter(
                                if (scheduleStats.overdueCount > 0) {
                                    PerawatanScheduleFilter.TERLAMBAT
                                } else if (scheduleStats.dueActionCount > 0) {
                                    PerawatanScheduleFilter.PERLU_TINDAKAN
                                } else {
                                    PerawatanScheduleFilter.SEMUA
                                }
                            )
                        },
                        onJumpCekMembran = { onJumpCekMembranSubTab(0) },
                        onRestoreDefaults = onRestoreDefaults,
                        onRetrySync = onRetrySync
                    )
                }

                if (urgentEvaluations.size >= 2) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "batch_banner") {
                        PerawatanBatchActionBanner(
                            urgentCount = urgentEvaluations.size,
                            onOpenBatchSheet = onOpenBatchSheet
                        )
                    }
                }

                if (evaluations.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "search_jadwal") {
                        ToyaSearchBar(
                            query = jadwalQuery,
                            onQueryChange = onJadwalQueryChange,
                            placeholder = stringResource(R.string.perawatan_search_jadwal_hint),
                            testTag = "search_jadwal_perawatan",
                            resultCount = if (jadwalQuery.isNotBlank()) filteredEvaluations.size else null
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }, key = "filters_jadwal") {
                        val filters = listOf(
                            PerawatanScheduleFilter.SEMUA to stringResource(
                                R.string.pelanggan_semua_filter_all,
                                scheduleStats.totalCount
                            ),
                            PerawatanScheduleFilter.PERLU_TINDAKAN to stringResource(
                                R.string.perawatan_filter_due,
                                scheduleStats.dueActionCount
                            ),
                            PerawatanScheduleFilter.TERLAMBAT to stringResource(
                                R.string.perawatan_filter_overdue,
                                scheduleStats.overdueCount
                            ),
                            PerawatanScheduleFilter.AMAN to stringResource(
                                R.string.perawatan_filter_safe,
                                scheduleStats.safeCount
                            )
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filters.forEach { (filterKey, label) ->
                                item(key = filterKey.name) {
                                    val isSelected = jadwalFilter == filterKey
                                    ToyaFilterPill(
                                        label = label,
                                        selected = isSelected,
                                        onClick = { onSelectJadwalFilter(filterKey) },
                                        leadingIcon = if (isSelected) IconixtoIcons.Linear.Check else null,
                                        modifier = Modifier.testTag("filter_jadwal_${filterKey.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    evaluations.isEmpty() -> {
                        item(key = "jadwal_empty", span = { GridItemSpan(maxLineSpan) }) {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.LAPORAN,
                                title = stringResource(R.string.perawatan_empty_jadwal_title),
                                subtitle = stringResource(R.string.perawatan_empty_jadwal_subtitle),
                                primaryActionLabel = stringResource(R.string.perawatan_empty_jadwal_cta),
                                primaryActionIcon = IconixtoIcons.Linear.Add,
                                onPrimaryAction = onOpenAddSchedule,
                                secondaryActionLabel = if (missingTemplateCount > 0) {
                                    stringResource(R.string.perawatan_empty_jadwal_restore_cta)
                                } else {
                                    null
                                },
                                secondaryActionIcon = IconixtoIcons.Linear.AutoFixHigh,
                                onSecondaryAction = if (missingTemplateCount > 0) onRestoreDefaults else null,
                                primaryActionTestTag = "btn_perawatan_empty_add",
                                secondaryActionTestTag = "btn_perawatan_empty_restore",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    filteredEvaluations.isEmpty() -> {
                        item(key = "jadwal_filter_empty", span = { GridItemSpan(maxLineSpan) }) {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.LAPORAN,
                                title = stringResource(R.string.perawatan_empty_filter_title),
                                subtitle = stringResource(R.string.perawatan_empty_filter_subtitle),
                                primaryActionLabel = stringResource(R.string.action_reset),
                                primaryActionIcon = IconixtoIcons.Linear.RestartAlt,
                                onPrimaryAction = {
                                    onSelectJadwalFilter(PerawatanScheduleFilter.SEMUA)
                                    onJadwalQueryChange("")
                                },
                                compact = true,
                                primaryActionTestTag = "btn_perawatan_jadwal_filter_reset",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    else -> {
                        val showUrgencyHeaders = jadwalFilter == PerawatanScheduleFilter.SEMUA &&
                            urgentFilteredEvaluations.isNotEmpty() &&
                            safeFilteredEvaluations.isNotEmpty()

                        val renderScheduleList: (List<PerawatanEvaluation>) -> Unit = { list ->
                            items(
                                list,
                                key = { it.item.syncId },
                                contentType = { "perawatan_schedule_card" }
                            ) { eval ->
                                val isCekTds = eval.item.syncId == "default_perawatan_cek_tds" ||
                                    eval.item.nama.contains("tds", ignoreCase = true)
                                val isMembranRo = eval.item.syncId == "default_perawatan_membran_ro" ||
                                    eval.item.nama.contains("membran", ignoreCase = true)
                                val quickLabel = when {
                                    isCekTds -> stringResource(R.string.perawatan_btn_quick_check_tds)
                                    isMembranRo -> stringResource(R.string.perawatan_btn_quick_cip)
                                    else -> null
                                }
                                val quickAction: (() -> Unit)? = when {
                                    isCekTds -> {
                                        { onJumpCekMembranSubTab(0) }
                                    }
                                    isMembranRo -> {
                                        { onJumpCekMembranSubTab(1) }
                                    }
                                    else -> null
                                }
                                val syncId = eval.item.syncId
                                val isExpanded = syncId in expandedScheduleIds
                                PerawatanScheduleCard(
                                    evaluation = eval,
                                    metrics = componentMetricsMap[syncId],
                                    searchQuery = jadwalQuery,
                                    onComplete = { onCompleteSchedule(eval.item) },
                                    onSnooze = { onSnoozeSchedule(eval.item) },
                                    onEdit = { onEditSchedule(eval.item) },
                                    onDelete = { onDeleteSchedule(eval.item) },
                                    isExpanded = isExpanded,
                                    onToggleExpand = { onToggleScheduleExpand(syncId) },
                                    quickToolLabel = quickLabel,
                                    onQuickToolClick = quickAction
                                )
                            }
                        }

                        if (showUrgencyHeaders) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "header_group_urgent"
                            ) {
                                val hasOverdue = urgentFilteredEvaluations.any {
                                    it.status == PerawatanStatus.TERLAMBAT
                                }
                                PerawatanUrgencySectionHeader(
                                    title = stringResource(R.string.perawatan_group_urgent_title),
                                    count = urgentFilteredEvaluations.size,
                                    accentColor = if (hasOverdue) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.toyaColors.warning
                                    },
                                    badgeContainerColor = if (hasOverdue) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.toyaColors.warningContainer
                                    },
                                    badgeContentColor = if (hasOverdue) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.toyaColors.onWarningContainer
                                    },
                                    testTag = "header_perawatan_group_urgent"
                                )
                            }
                            renderScheduleList(urgentFilteredEvaluations)

                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "header_group_safe"
                            ) {
                                PerawatanUrgencySectionHeader(
                                    title = stringResource(R.string.perawatan_group_safe_title),
                                    count = safeFilteredEvaluations.size,
                                    accentColor = MaterialTheme.toyaColors.success,
                                    badgeContainerColor = MaterialTheme.toyaColors.successContainer,
                                    badgeContentColor = MaterialTheme.toyaColors.onSuccessContainer,
                                    testTag = "header_perawatan_group_safe",
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            renderScheduleList(safeFilteredEvaluations)
                        } else {
                            renderScheduleList(filteredEvaluations)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PerawatanRiwayatPageSection(
    overview: PerawatanOverviewUiState,
    logs: List<PerawatanLog>,
    filteredLogs: List<PerawatanLog>,
    historySummary: PerawatanHistorySummary,
    riwayatQuery: String,
    onRiwayatQueryChange: (String) -> Unit,
    riwayatPeriod: PerawatanHistoryPeriodFilter,
    onSelectRiwayatPeriod: (PerawatanHistoryPeriodFilter) -> Unit,
    riwayatComponent: String?,
    onSelectRiwayatComponent: (String?) -> Unit,
    onJumpCekMembranSubTab: (Int) -> Unit,
    onEditLog: (PerawatanLog) -> Unit,
    onDeleteLog: (PerawatanLog) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= ToyaBreakpoint.compactMax -> 2
            else -> 1
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                .testTag("perawatan_riwayat_grid"),
            contentPadding = PaddingValues(
                start = ToyaSpacing.pageHorizontal,
                end = ToyaSpacing.pageHorizontal,
                top = ToyaSpacing.pageTop,
                bottom = ToyaSpacing.listBottom
            ),
            horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "analytics_panel") {
                PerawatanAnalyticsPanel(
                    tdsPoints = overview.tdsTrendPoints,
                    tdsDirection = overview.tdsTrendDirection,
                    monthlyCosts = overview.monthlyCostPoints,
                    componentBreakdown = overview.componentCostBreakdown,
                    onStartMeasureTds = { onJumpCekMembranSubTab(0) }
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "history_summary") {
                PerawatanHistorySummaryBanner(summary = historySummary)
            }

            if (logs.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "search_riwayat") {
                    ToyaSearchBar(
                        query = riwayatQuery,
                        onQueryChange = onRiwayatQueryChange,
                        placeholder = stringResource(R.string.perawatan_search_riwayat_hint),
                        testTag = "search_riwayat_perawatan",
                        resultCount = if (riwayatQuery.isNotBlank()) filteredLogs.size else null
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "period_filters") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val periods = listOf(
                            PerawatanHistoryPeriodFilter.SEMUA to R.string.filter_all,
                            PerawatanHistoryPeriodFilter.BULAN_INI to R.string.crm_ranking_period_bulan_ini,
                            PerawatanHistoryPeriodFilter.SEMBILAN_PULUH_HARI to R.string.perawatan_period_90d,
                            PerawatanHistoryPeriodFilter.TAHUN_INI to R.string.perawatan_period_year
                        )
                        periods.forEach { (periodKey, labelRes) ->
                            item(key = periodKey.name) {
                                val isSelected = riwayatPeriod == periodKey
                                ToyaFilterPill(
                                    label = stringResource(labelRes),
                                    selected = isSelected,
                                    onClick = { onSelectRiwayatPeriod(periodKey) },
                                    leadingIcon = if (isSelected) IconixtoIcons.Linear.Check else null,
                                    modifier = Modifier.testTag("filter_riwayat_${periodKey.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (overview.availableLogComponents.size > 1) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "component_filters") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item(key = "comp_all") {
                                val allSelected = riwayatComponent == null
                                ToyaFilterPill(
                                    label = stringResource(R.string.perawatan_history_component_all),
                                    selected = allSelected,
                                    onClick = { onSelectRiwayatComponent(null) },
                                    leadingIcon = if (allSelected) IconixtoIcons.Linear.Check else null,
                                    modifier = Modifier.testTag("filter_komponen_semua")
                                )
                            }
                            overview.availableLogComponents.forEachIndexed { idx, compName ->
                                item(key = "comp_$compName") {
                                    val isSelected = riwayatComponent == compName
                                    ToyaFilterPill(
                                        label = compName,
                                        selected = isSelected,
                                        onClick = {
                                            onSelectRiwayatComponent(if (isSelected) null else compName)
                                        },
                                        leadingIcon = if (isSelected) IconixtoIcons.Linear.Check else null,
                                        modifier = Modifier.testTag("filter_komponen_$idx")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when {
                logs.isEmpty() -> {
                    item(key = "riwayat_empty", span = { GridItemSpan(maxLineSpan) }) {
                        ToyaEmptyState(
                            emptyType = ToyaEmptyType.LAPORAN,
                            title = stringResource(R.string.perawatan_empty_riwayat_title),
                            subtitle = stringResource(R.string.perawatan_empty_riwayat_subtitle),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                filteredLogs.isEmpty() -> {
                    item(key = "riwayat_filter_empty", span = { GridItemSpan(maxLineSpan) }) {
                        ToyaEmptyState(
                            emptyType = ToyaEmptyType.LAPORAN,
                            title = stringResource(R.string.perawatan_empty_filter_title),
                            subtitle = stringResource(R.string.perawatan_empty_filter_subtitle),
                            primaryActionLabel = stringResource(R.string.action_reset),
                            primaryActionIcon = IconixtoIcons.Linear.RestartAlt,
                            onPrimaryAction = {
                                onSelectRiwayatPeriod(PerawatanHistoryPeriodFilter.SEMUA)
                                onSelectRiwayatComponent(null)
                                onRiwayatQueryChange("")
                            },
                            compact = true,
                            primaryActionTestTag = "btn_perawatan_riwayat_filter_reset",
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                else -> {
                    items(
                        filteredLogs,
                        key = { it.syncId },
                        contentType = { "perawatan_history_card" }
                    ) { log ->
                        PerawatanHistoryCard(
                            log = log,
                            searchQuery = riwayatQuery,
                            onEdit = { onEditLog(log) },
                            onDelete = { onDeleteLog(log) }
                        )
                    }
                }
            }
        }
    }
}
