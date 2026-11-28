package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.example.ui.icons.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.ui.components.BatchCompletePerawatanBottomSheet
import com.example.ui.components.CipCalculatorTab
import com.example.ui.components.CompletePerawatanBottomSheet
import com.example.ui.components.DeletePerawatanLogDialog
import com.example.ui.components.DeletePerawatanScheduleDialog
import com.example.ui.components.EditPerawatanLogBottomSheet
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.PerawatanAnalyticsPanel
import com.example.ui.components.PerawatanBatchActionBanner
import com.example.ui.components.PerawatanFormBottomSheet
import com.example.ui.components.PerawatanHealthOverviewCard
import com.example.ui.components.PerawatanHistoryCard
import com.example.ui.components.PerawatanHistorySummaryBanner
import com.example.ui.components.PerawatanQuickGuideDialog
import com.example.ui.components.PerawatanScheduleCard
import com.example.ui.components.PerawatanUrgencySectionHeader
import com.example.ui.components.ReschedulePerawatanBottomSheet
import com.example.ui.components.RoMembraneHealthTab
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaSearchBar
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanHistoryPeriodFilter
import com.example.util.PerawatanScheduleFilter
import com.example.util.PerawatanScheduler
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

private enum class PerawatanTabKind {
    JADWAL,
    RIWAYAT,
    CEK_MEMBRAN
}

/**
 * Halaman Menu Perawatan khusus Pemilik Depot Air RO,
 * dilengkapi Skor Kesehatan Terpadu, panduan singkat 1-ketukan, aksi selesai massal + SOP checklist,
 * grafik analitik tren TDS & biaya 6 bulan, filter komponen riwayat, serta integrasi lintas tab.
 */
@Composable
fun PerawatanScreen(
    viewModel: ToyaViewModel,
    perawatanViewModel: PerawatanViewModel,
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    LaunchedEffect(Unit) {
        perawatanViewModel.refreshPerawatanDateIfNeeded()
    }

    val haptic = LocalHapticFeedback.current
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    val overview by perawatanViewModel.perawatanOverviewState.collectAsStateWithLifecycle()
    val logs by perawatanViewModel.allPerawatanLogs.collectAsStateWithLifecycle()
    val roMembraneState by perawatanViewModel.roMembraneUiState.collectAsStateWithLifecycle()
    val cipCalculatorState by perawatanViewModel.cipCalculatorUiState.collectAsStateWithLifecycle()
    val roMembraneSubTab by perawatanViewModel.roMembraneSubTab.collectAsStateWithLifecycle()
    val isImeVisible = rememberIsImeVisible()

    val evaluations = overview.evaluations
    val scheduleStats = overview.scheduleStats
    val missingTemplateCount = overview.missingTemplateCount
    val componentMetricsMap = overview.componentMetricsMap

    val availableTabs = remember {
        listOf(
            PerawatanTabKind.JADWAL,
            PerawatanTabKind.RIWAYAT,
            PerawatanTabKind.CEK_MEMBRAN
        )
    }

    val requestedPerawatanTab by perawatanViewModel.requestedPerawatanTab.collectAsStateWithLifecycle()
    var activeTabKind by rememberSaveable { mutableStateOf(PerawatanTabKind.JADWAL) }
    LaunchedEffect(requestedPerawatanTab) {
        val target = requestedPerawatanTab ?: return@LaunchedEffect
        val targetKind = when (target) {
            0 -> PerawatanTabKind.JADWAL
            1 -> PerawatanTabKind.RIWAYAT
            2 -> PerawatanTabKind.CEK_MEMBRAN
            else -> PerawatanTabKind.JADWAL
        }
        activeTabKind = targetKind
        perawatanViewModel.consumeRequestedPerawatanTab()
    }
    val selectedTabIndex = availableTabs.indexOf(activeTabKind).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = selectedTabIndex,
        pageCount = { availableTabs.size }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(selectedTabIndex, availableTabs.size) {
        if (selectedTabIndex in availableTabs.indices && pagerState.currentPage != selectedTabIndex) {
            pagerState.animateScrollToPage(selectedTabIndex)
        }
    }
    LaunchedEffect(pagerState.settledPage, availableTabs) {
        val settledKind = availableTabs.getOrNull(pagerState.settledPage)
        if (settledKind != null && settledKind != activeTabKind) {
            activeTabKind = settledKind
        }
    }

    var jadwalFilter by rememberSaveable { mutableStateOf(PerawatanScheduleFilter.SEMUA) }
    var jadwalQuery by rememberSaveable { mutableStateOf("") }
    var expandedScheduleIds by rememberSaveable { mutableStateOf(listOf<String>()) }

    var riwayatPeriod by rememberSaveable { mutableStateOf(PerawatanHistoryPeriodFilter.SEMUA) }
    var riwayatComponent by rememberSaveable { mutableStateOf<String?>(null) }
    var riwayatQuery by rememberSaveable { mutableStateOf("") }

    var showAddEditSheet by remember { mutableStateOf(false) }
    var showQuickGuideDialog by remember { mutableStateOf(false) }
    var showBatchCompleteSheet by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<PerawatanItem?>(null) }
    var itemToComplete by remember { mutableStateOf<PerawatanItem?>(null) }
    var itemToSnooze by remember { mutableStateOf<PerawatanItem?>(null) }
    var itemToDelete by remember { mutableStateOf<PerawatanItem?>(null) }
    var logToEdit by remember { mutableStateOf<PerawatanLog?>(null) }
    var logToDelete by remember { mutableStateOf<PerawatanLog?>(null) }

    val urgentEvaluations = remember(evaluations) {
        evaluations.filter { it.isReminderDue }
    }
    val filteredEvaluations = remember(evaluations, jadwalFilter, jadwalQuery) {
        PerawatanScheduler.filterEvaluations(evaluations, jadwalFilter, jadwalQuery)
    }
    val urgentFilteredEvaluations = remember(filteredEvaluations) {
        filteredEvaluations.filter { it.isReminderDue }
    }
    val safeFilteredEvaluations = remember(filteredEvaluations) {
        filteredEvaluations.filterNot { it.isReminderDue }
    }

    LaunchedEffect(overview.availableLogComponents) {
        if (riwayatComponent != null && riwayatComponent !in overview.availableLogComponents) {
            riwayatComponent = null
        }
    }

    val filteredLogs = remember(logs, riwayatPeriod, riwayatComponent, riwayatQuery) {
        PerawatanScheduler.filterHistoryLogs(
            logs = logs,
            period = riwayatPeriod,
            query = riwayatQuery,
            componentName = riwayatComponent
        )
    }
    val historySummary = remember(filteredLogs) {
        PerawatanScheduler.summarizeHistory(filteredLogs)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("perawatan_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            val jadwalTitle = stringResource(R.string.perawatan_tab_jadwal, evaluations.size)
            val riwayatTitle = stringResource(R.string.tx_tab_riwayat_count, logs.size)
            val membranTitle = stringResource(R.string.perawatan_tab_cek_membran)

            val perawatanTabItems = remember(
                availableTabs,
                jadwalTitle,
                riwayatTitle,
                membranTitle,
                scheduleStats.dueActionCount,
                scheduleStats.overdueCount
            ) {
                availableTabs.map { tabKind ->
                    when (tabKind) {
                        PerawatanTabKind.JADWAL -> ToyaTabPillItem(
                            label = jadwalTitle,
                            badgeCount = scheduleStats.dueActionCount.takeIf { it > 0 }?.coerceAtMost(99),
                            isUrgentBadge = scheduleStats.overdueCount > 0,
                            testTag = "tab_jadwal_perawatan",
                            icon = IconixtoIcons.Linear.Schedule,
                            selectedIcon = IconixtoIcons.Bulk.Schedule
                        )
                        PerawatanTabKind.RIWAYAT -> ToyaTabPillItem(
                            label = riwayatTitle,
                            testTag = "tab_riwayat_perawatan",
                            icon = IconixtoIcons.Linear.FactCheck,
                            selectedIcon = IconixtoIcons.Bulk.FactCheck
                        )
                        PerawatanTabKind.CEK_MEMBRAN -> ToyaTabPillItem(
                            label = membranTitle,
                            testTag = "tab_cek_membran_perawatan",
                            icon = IconixtoIcons.Linear.Science,
                            selectedIcon = IconixtoIcons.Bulk.Science
                        )
                    }
                }
            }

            ToyaAdaptiveTabPillRow(
                items = perawatanTabItems,
                selectedIndex = pagerState.currentPage.coerceIn(0, (availableTabs.size - 1).coerceAtLeast(0)),
                onSelect = { idx ->
                    availableTabs.getOrNull(idx)?.let { tab ->
                        activeTabKind = tab
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(idx)
                        }
                    }
                }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val currentTab = availableTabs.getOrElse(pageIndex) { PerawatanTabKind.JADWAL }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                            alpha = (1f - (pageOffset.absoluteValue * 0.35f)).coerceIn(0.5f, 1f)
                            val pageScale = (1f - (pageOffset.absoluteValue * 0.04f)).coerceIn(0.96f, 1f)
                            scaleX = pageScale
                            scaleY = pageScale
                        }
                ) {
            when (currentTab) {
                PerawatanTabKind.JADWAL -> {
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
                                    top = 10.dp,
                                    bottom = ToyaSpacing.listBottomWithFab
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "health_overview") {
                                    PerawatanHealthOverviewCard(
                                        health = overview.healthSummary,
                                        missingTemplateCount = missingTemplateCount,
                                        pendingSyncCount = overview.pendingSyncCount,
                                        onOpenGuide = { showQuickGuideDialog = true },
                                        onFilterUrgentClick = {
                                            jadwalFilter = if (scheduleStats.overdueCount > 0) {
                                                PerawatanScheduleFilter.TERLAMBAT
                                            } else if (scheduleStats.dueActionCount > 0) {
                                                PerawatanScheduleFilter.PERLU_TINDAKAN
                                            } else {
                                                PerawatanScheduleFilter.SEMUA
                                            }
                                        },
                                        onJumpCekMembran = {
                                            perawatanViewModel.setRoMembraneSubTab(0)
                                            activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                                        },
                                        onRestoreDefaults = { perawatanViewModel.restoreMissingDefaultPerawatan() },
                                        onRetrySync = { viewModel.retryPendingSyncNow() }
                                    )
                                }

                                if (urgentEvaluations.size >= 2) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "batch_banner") {
                                        PerawatanBatchActionBanner(
                                            urgentCount = urgentEvaluations.size,
                                            onOpenBatchSheet = { showBatchCompleteSheet = true }
                                        )
                                    }
                                }

                                if (evaluations.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "search_jadwal") {
                                        ToyaSearchBar(
                                            query = jadwalQuery,
                                            onQueryChange = { jadwalQuery = it },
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
                                                        onClick = { jadwalFilter = filterKey },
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
                                                onPrimaryAction = {
                                                    itemToEdit = null
                                                    showAddEditSheet = true
                                                },
                                                secondaryActionLabel = if (missingTemplateCount > 0) {
                                                    stringResource(R.string.perawatan_empty_jadwal_restore_cta)
                                                } else {
                                                    null
                                                },
                                                secondaryActionIcon = IconixtoIcons.Linear.AutoFixHigh,
                                                onSecondaryAction = if (missingTemplateCount > 0) {
                                                    { perawatanViewModel.restoreMissingDefaultPerawatan() }
                                                } else {
                                                    null
                                                },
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
                                                    jadwalFilter = PerawatanScheduleFilter.SEMUA
                                                    jadwalQuery = ""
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

                                        val renderScheduleList: (List<com.example.util.PerawatanEvaluation>) -> Unit = { list ->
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
                                                        {
                                                            perawatanViewModel.setRoMembraneSubTab(0)
                                                            activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                                                        }
                                                    }
                                                    isMembranRo -> {
                                                        {
                                                            perawatanViewModel.setRoMembraneSubTab(1)
                                                            activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                                                        }
                                                    }
                                                    else -> null
                                                }
                                                val syncId = eval.item.syncId
                                                val isExpanded = syncId in expandedScheduleIds
                                                PerawatanScheduleCard(
                                                    evaluation = eval,
                                                    metrics = componentMetricsMap[syncId],
                                                    searchQuery = jadwalQuery,
                                                    onComplete = { itemToComplete = eval.item },
                                                    onSnooze = { itemToSnooze = eval.item },
                                                    onEdit = {
                                                        itemToEdit = eval.item
                                                        showAddEditSheet = true
                                                    },
                                                    onDelete = { itemToDelete = eval.item },
                                                    isExpanded = isExpanded,
                                                    onToggleExpand = {
                                                        expandedScheduleIds = if (isExpanded) {
                                                            expandedScheduleIds - syncId
                                                        } else {
                                                            expandedScheduleIds + syncId
                                                        }
                                                    },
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
                                                    it.status == com.example.util.PerawatanStatus.TERLAMBAT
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
                PerawatanTabKind.RIWAYAT -> {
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
                                top = 10.dp,
                                bottom = ToyaSpacing.listBottom
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "analytics_panel") {
                                PerawatanAnalyticsPanel(
                                    tdsPoints = overview.tdsTrendPoints,
                                    tdsDirection = overview.tdsTrendDirection,
                                    monthlyCosts = overview.monthlyCostPoints,
                                    componentBreakdown = overview.componentCostBreakdown,
                                    onStartMeasureTds = {
                                        perawatanViewModel.setRoMembraneSubTab(0)
                                        activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                                    }
                                )
                            }

                            item(span = { GridItemSpan(maxLineSpan) }, key = "history_summary") {
                                PerawatanHistorySummaryBanner(summary = historySummary)
                            }

                            if (logs.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "search_riwayat") {
                                    ToyaSearchBar(
                                        query = riwayatQuery,
                                        onQueryChange = { riwayatQuery = it },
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
                                                    onClick = { riwayatPeriod = periodKey },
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
                                                    onClick = { riwayatComponent = null },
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
                                                            riwayatComponent = if (isSelected) null else compName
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
                                                riwayatPeriod = PerawatanHistoryPeriodFilter.SEMUA
                                                riwayatComponent = null
                                                riwayatQuery = ""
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
                                            onEdit = { logToEdit = log },
                                            onDelete = { logToDelete = log }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                PerawatanTabKind.CEK_MEMBRAN -> {
                    val copiedRoMsg = stringResource(R.string.ro_calc_copied_snackbar)
                    val copiedCipMsg = stringResource(R.string.cip_calc_copied_snackbar)
                    Column(modifier = Modifier.fillMaxSize()) {
                        val healthSubTabLabel = stringResource(R.string.ro_calc_subtab_health)
                        val cipSubTabLabel = stringResource(R.string.ro_calc_subtab_cip)
                        val roSubTabItems = remember(healthSubTabLabel, cipSubTabLabel) {
                            listOf(
                                ToyaTabPillItem(
                                    label = healthSubTabLabel,
                                    testTag = "subtab_ro_health",
                                    icon = IconixtoIcons.Linear.HealthAndSafety,
                                    selectedIcon = IconixtoIcons.Bulk.HealthAndSafety
                                ),
                                ToyaTabPillItem(
                                    label = cipSubTabLabel,
                                    testTag = "subtab_ro_cip",
                                    icon = IconixtoIcons.Linear.CleaningServices,
                                    selectedIcon = IconixtoIcons.Bulk.CleaningServices
                                )
                            )
                        }
                        ToyaAdaptiveTabPillRow(
                            items = roSubTabItems,
                            selectedIndex = roMembraneSubTab.coerceIn(0, 1),
                            onSelect = { perawatanViewModel.setRoMembraneSubTab(it) }
                        )

                        AnimatedContent(
                            targetState = roMembraneSubTab,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            },
                            label = "ro_subtab_transition",
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) { subTab ->
                        if (subTab == 0) {
                            RoMembraneHealthTab(
                                state = roMembraneState,
                                latestMembraneCheckLog = overview.latestMembraneCheckLog,
                                linkedCekTdsSchedule = overview.linkedCekTdsSchedule,
                                onTdsBakuChange = perawatanViewModel::updateRoTdsBaku,
                                onTdsJadiChange = perawatanViewModel::updateRoTdsJadi,
                                onSelectCategory = perawatanViewModel::selectRoCategory,
                                onParallelCountChange = perawatanViewModel::updateRoParallelCount,
                                onTogglePreset = perawatanViewModel::toggleRoPreset,
                                onBrandQueryChange = perawatanViewModel::updateRoBrandQuery,
                                onSelectBrand = perawatanViewModel::selectRoBrand,
                                onTypeQueryChange = perawatanViewModel::updateRoTypeQuery,
                                onSelectModelSpec = perawatanViewModel::selectRoModelSpec,
                                onGpdChange = perawatanViewModel::updateRoGpdPerUnit,
                                onActualFlowChange = perawatanViewModel::updateRoActualFlowLpm,
                                onOperatingPsiChange = perawatanViewModel::updateRoOperatingPsi,
                                onFeedTempChange = perawatanViewModel::updateRoFeedTempCelsius,
                                onCalculate = perawatanViewModel::calculateRoMembraneHealth,
                                onReset = perawatanViewModel::resetRoMembraneCalculator,
                                onSaveToHistory = { nama, status, diag, linkToSchedule ->
                                    perawatanViewModel.saveRoMembraneCheckToHistory(
                                        namaPerawatan = nama,
                                        statusLabel = status,
                                        diagnosisText = diag,
                                        linkToSchedule = linkToSchedule
                                    )
                                },
                                onOpenCipFromDiagnosis = perawatanViewModel::openCipFromDiagnosis,
                                onCopiedResult = { viewModel.showSnackbar(copiedRoMsg) },
                                onResetGpdToSpec = perawatanViewModel::resetRoGpdToActiveSpec,
                                onSaveCustomSpec = perawatanViewModel::saveCustomRoSpec,
                                onDeleteCustomSpec = perawatanViewModel::deleteCustomRoSpec,
                                onToggleCompareSpec = perawatanViewModel::toggleCompareRoSpec,
                                onClearCompareSpecs = perawatanViewModel::clearCompareRoSpecs,
                                onShowMessage = viewModel::showSnackbar,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CipCalculatorTab(
                                state = cipCalculatorState,
                                linkedMembranSchedule = overview.linkedMembranSchedule,
                                onSelectMode = perawatanViewModel::selectCipMode,
                                onSelectHousing = perawatanViewModel::selectCipHousing,
                                onUpdateTubeCount = perawatanViewModel::updateCipTubeCount,
                                onUpdateWaterVolume = perawatanViewModel::updateCipWaterVolume,
                                onApplySuggestedVolume = perawatanViewModel::applyCipSuggestedWaterVolume,
                                onUpdateConcentration = perawatanViewModel::updateCipConcentration,
                                onUpdateBiaya = perawatanViewModel::updateCipBiayaInput,
                                onUpdateExtraNote = perawatanViewModel::updateCipExtraNote,
                                onCalculate = perawatanViewModel::calculateCipDosage,
                                onReset = perawatanViewModel::resetCipCalculator,
                                onSaveToHistory = { nama, modeLabel, housingLabel, linkToSchedule ->
                                    perawatanViewModel.saveCipDosageToHistory(
                                        namaPerawatan = nama,
                                        modeShortLabel = modeLabel,
                                        housingLabel = housingLabel,
                                        linkToSchedule = linkToSchedule
                                    )
                                },
                                onCopiedRecipe = { viewModel.showSnackbar(copiedCipMsg) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        }
                    }
                }
            }
                }
            }
        }

        AnimatedVisibility(
            visible = activeTabKind == PerawatanTabKind.JADWAL && !isImeVisible,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(ToyaSpacing.pageHorizontal)
        ) {
            ToyaKeycapFab(
                onClick = {
                    itemToEdit = null
                    showAddEditSheet = true
                },
                icon = IconixtoIcons.Linear.Add,
                contentDescription = stringResource(R.string.perawatan_form_add_title),
                modifier = Modifier.testTag("tambah_perawatan_fab")
            )
        }
    }

    if (showQuickGuideDialog) {
        PerawatanQuickGuideDialog(onDismiss = { showQuickGuideDialog = false })
    }

    if (showBatchCompleteSheet && urgentEvaluations.isNotEmpty()) {
        BatchCompletePerawatanBottomSheet(
            urgentEvaluations = urgentEvaluations,
            onDismiss = { showBatchCompleteSheet = false },
            onConfirm = { selectedItems, catatan ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                perawatanViewModel.completePerawatanBatch(
                    items = selectedItems,
                    tanggalSelesai = System.currentTimeMillis(),
                    catatan = catatan
                )
                showBatchCompleteSheet = false
            }
        )
    }

    if (showAddEditSheet) {
        PerawatanFormBottomSheet(
            initialItem = itemToEdit,
            onDismiss = { showAddEditSheet = false },
            onSave = { nama, intervalHari, jadwalBerikutnya ->
                val editing = itemToEdit
                if (editing == null) {
                    perawatanViewModel.addPerawatan(nama = nama, intervalHari = intervalHari, jadwalPertama = jadwalBerikutnya)
                } else {
                    perawatanViewModel.updatePerawatan(
                        item = editing,
                        namaBaru = nama,
                        intervalHariBaru = intervalHari,
                        jadwalBerikutnyaBaru = jadwalBerikutnya
                    )
                }
                showAddEditSheet = false
            }
        )
    }

    itemToComplete?.let { target ->
        CompletePerawatanBottomSheet(
            item = target,
            onDismiss = { itemToComplete = null },
            onConfirm = { tanggalSelesai, biaya, catatan ->
                perawatanViewModel.completePerawatan(
                    item = target,
                    tanggalSelesai = tanggalSelesai,
                    biaya = biaya,
                    catatan = catatan
                )
                itemToComplete = null
            }
        )
    }

    itemToSnooze?.let { target ->
        ReschedulePerawatanBottomSheet(
            item = target,
            onDismiss = { itemToSnooze = null },
            onConfirm = { newDueMillis ->
                perawatanViewModel.reschedulePerawatan(item = target, newDueMillis = newDueMillis)
                itemToSnooze = null
            }
        )
    }

    logToEdit?.let { targetLog ->
        EditPerawatanLogBottomSheet(
            log = targetLog,
            onDismiss = { logToEdit = null },
            onConfirm = { tanggalSelesaiBaru, biayaBaru, catatanBaru ->
                perawatanViewModel.updatePerawatanLog(
                    log = targetLog,
                    tanggalSelesaiBaru = tanggalSelesaiBaru,
                    biayaBaru = biayaBaru,
                    catatanBaru = catatanBaru
                )
                logToEdit = null
            }
        )
    }

    itemToDelete?.let { target ->
        DeletePerawatanScheduleDialog(
            item = target,
            onDismiss = { itemToDelete = null },
            onConfirmDelete = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                perawatanViewModel.deletePerawatan(target)
                itemToDelete = null
            }
        )
    }

    logToDelete?.let { targetLog ->
        DeletePerawatanLogDialog(
            log = targetLog,
            onDismiss = { logToDelete = null },
            onConfirmDelete = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                perawatanViewModel.deletePerawatanLog(targetLog)
                logToDelete = null
            }
        )
    }
}
