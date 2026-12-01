package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import com.example.ui.components.toyaAmbientWaterGlow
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
            .toyaAmbientWaterGlow()
            .testTag("perawatan_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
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
                    PerawatanJadwalPageSection(
                        isInitialDataLoaded = isInitialDataLoaded,
                        overview = overview,
                        evaluations = evaluations,
                        urgentEvaluations = urgentEvaluations,
                        filteredEvaluations = filteredEvaluations,
                        urgentFilteredEvaluations = urgentFilteredEvaluations,
                        safeFilteredEvaluations = safeFilteredEvaluations,
                        jadwalFilter = jadwalFilter,
                        onSelectJadwalFilter = { jadwalFilter = it },
                        jadwalQuery = jadwalQuery,
                        onJadwalQueryChange = { jadwalQuery = it },
                        expandedScheduleIds = expandedScheduleIds,
                        onToggleScheduleExpand = { syncId ->
                            expandedScheduleIds = if (syncId in expandedScheduleIds) {
                                expandedScheduleIds - syncId
                            } else {
                                expandedScheduleIds + syncId
                            }
                        },
                        onOpenGuide = { showQuickGuideDialog = true },
                        onOpenBatchSheet = { showBatchCompleteSheet = true },
                        onJumpCekMembranSubTab = { subTab ->
                            perawatanViewModel.setRoMembraneSubTab(subTab)
                            activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                        },
                        onRestoreDefaults = { perawatanViewModel.restoreMissingDefaultPerawatan() },
                        onRetrySync = { viewModel.retryPendingSyncNow() },
                        onOpenAddSchedule = {
                            itemToEdit = null
                            showAddEditSheet = true
                        },
                        onEditSchedule = {
                            itemToEdit = it
                            showAddEditSheet = true
                        },
                        onCompleteSchedule = { itemToComplete = it },
                        onSnoozeSchedule = { itemToSnooze = it },
                        onDeleteSchedule = { itemToDelete = it }
                    )
                }
                PerawatanTabKind.RIWAYAT -> {
                    PerawatanRiwayatPageSection(
                        overview = overview,
                        logs = logs,
                        filteredLogs = filteredLogs,
                        historySummary = historySummary,
                        riwayatQuery = riwayatQuery,
                        onRiwayatQueryChange = { riwayatQuery = it },
                        riwayatPeriod = riwayatPeriod,
                        onSelectRiwayatPeriod = { riwayatPeriod = it },
                        riwayatComponent = riwayatComponent,
                        onSelectRiwayatComponent = { riwayatComponent = it },
                        onJumpCekMembranSubTab = { subTab ->
                            perawatanViewModel.setRoMembraneSubTab(subTab)
                            activeTabKind = PerawatanTabKind.CEK_MEMBRAN
                        },
                        onEditLog = { logToEdit = it },
                        onDeleteLog = { logToDelete = it }
                    )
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
                            onSelect = { perawatanViewModel.setRoMembraneSubTab(it) },
                            verticalPadding = 2.dp,
                            tonalSecondary = true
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
