package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import com.example.ui.icons.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.rememberContactPhonePicker
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.components.toyaAmbientWaterGlow
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.ui.screens.pelanggan.PelangganJadwalTab
import com.example.ui.screens.pelanggan.PelangganKasbonTab
import com.example.ui.screens.pelanggan.PelangganPasifTab
import com.example.ui.screens.pelanggan.PelangganRankingTab
import com.example.ui.screens.pelanggan.PelangganSemuaTab
import com.example.util.CrmFollowUpContext
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderPrediction
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.PelangganAuditHelper
import com.example.util.rememberHapticFeedback
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Koordinator layar manajemen Pelanggan dengan 5 tab modular (Semua, Kasbon, Jadwal, Pasif, Ranking),
 * bottom sheet Detail Pelanggan 1-ketuk, personalisasi WhatsApp berbasis profil depot,
 * dan dialog pelunasan kasbon dengan perhitungan kembalian otomatis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PelangganScreen(
    viewModel: ToyaViewModel,
    pelangganViewModel: PelangganViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganUiModels: List<PelangganUiModel>? = null,
    transaksiList: List<TransaksiDetail>? = null,
    isKaryawan: Boolean? = null,
    activeKaryawan: Kurir? = null,
    onBack: () -> Unit = { viewModel.navigateTo(ToyaScreen.DASHBOARD) },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val kurirList by viewModel.allKurir.collectAsStateWithLifecycle()
    val kurirById by viewModel.kurirByIdMap.collectAsStateWithLifecycle()
    val vmPelangganUiModels by pelangganViewModel.scopedPelangganUiModels.collectAsStateWithLifecycle()
    val vmTransaksiList by pelangganViewModel.scopedPelangganTransaksi.collectAsStateWithLifecycle()
    val vmSpendStats by pelangganViewModel.scopedCustomerSpendStats.collectAsStateWithLifecycle()
    val vmUnpaidKasbonMap by pelangganViewModel.scopedUnpaidKasbonMap.collectAsStateWithLifecycle()
    val vmIsKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    val vmActiveKaryawan by viewModel.activeKaryawan.collectAsStateWithLifecycle()
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    val crmContactedTimestamps by pelangganViewModel.crmContactedTimestamps.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()

    val effectiveIsKaryawan = isKaryawan ?: vmIsKaryawan
    val effectiveActiveKaryawan = activeKaryawan ?: vmActiveKaryawan
    val isOwnerProfile = !effectiveIsKaryawan && depotProfile.isOwnerRole()
    var quickFillPendingAction by remember { mutableStateOf<((DepotProfile) -> Unit)?>(null) }
    val effectiveTransaksiList = transaksiList ?: vmTransaksiList
    val effectivePelangganUiModels = pelangganUiModels ?: vmPelangganUiModels

    val customerSpendStats = if (transaksiList != null) {
        remember(transaksiList) { PelangganAuditHelper.buildCustomerSpendStats(transaksiList) }
    } else {
        vmSpendStats
    }
    val unpaidKasbonMap = if (transaksiList != null) {
        remember(transaksiList) {
            transaksiList
                .asSequence()
                .filter {
                    !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) &&
                        it.transaksi.status.equals("Kasbon", ignoreCase = true)
                }
                .mapNotNull { detail -> detail.transaksi.id_pelanggan?.let { pid -> pid to detail } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, list) -> list.sortedByDescending { it.transaksi.tanggal } }
        }
    } else {
        vmUnpaidKasbonMap
    }

    val selectedTab by pelangganViewModel.pelangganTab.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = selectedTab.coerceIn(0, 4), pageCount = { 5 })
    val haptic = rememberHapticFeedback()

    LaunchedEffect(selectedTab) {
        if (pagerState.settledPage != selectedTab && pagerState.targetPage != selectedTab) {
            pagerState.animateScrollToPage(selectedTab)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (selectedTab != settled) {
                    pelangganViewModel.setPelangganTab(settled)
                }
            }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPelanggan by remember { mutableStateOf<Pelanggan?>(null) }
    var payingKasbonPelanggan by remember { mutableStateOf<Pelanggan?>(null) }
    var pelangganToDelete by remember { mutableStateOf<Pelanggan?>(null) }
    var detailPelangganId by remember { mutableStateOf<Int?>(null) }
    var pendingContactCustomerId by rememberSaveable { mutableStateOf<Int?>(null) }
    var duplicatePhoneConfirm by remember { mutableStateOf<Triple<Pelanggan, String, Pelanggan>?>(null) }
    val isImeVisible = rememberIsImeVisible()

    val activePelangganUiModels = remember(effectivePelangganUiModels) {
        effectivePelangganUiModels.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it.pelanggan) }
    }
    val activePelangganList = remember(activePelangganUiModels) {
        activePelangganUiModels.map { it.pelanggan }
    }

    val launchContactPicker = rememberContactPhonePicker(
        onPhonePicked = { normalizedPhone, _ ->
            val targetId = pendingContactCustomerId
            pendingContactCustomerId = null
            val target = targetId?.let { id ->
                activePelangganList.find { it.id == id }
                    ?: effectivePelangganUiModels.find { it.pelanggan.id == id }?.pelanggan
            }
            if (target != null && !KaryawanScopeHelper.isSoftDeletedPelanggan(target)) {
                val duplicateOwner = PelangganAuditHelper.findDuplicatePhoneOwner(
                    noHp = normalizedPhone,
                    existingList = activePelangganList,
                    excludeId = target.id
                )
                if (duplicateOwner != null) {
                    duplicatePhoneConfirm = Triple(target, normalizedPhone, duplicateOwner)
                } else {
                    pelangganViewModel.updatePelangganNoHp(target, normalizedPhone)
                }
            }
        },
        onError = { errMsg ->
            pendingContactCustomerId = null
            viewModel.showSnackbar(errMsg)
        }
    )

    val startContactPickFor: (Pelanggan) -> Unit = { pelanggan ->
        pendingContactCustomerId = pelanggan.id
        launchContactPicker()
    }

    val launchDepotAwareWhatsApp: (
        pelanggan: Pelanggan,
        prediction: CrmOrderPrediction,
        followUpContext: CrmFollowUpContext,
        passiveDays: Long?
    ) -> Unit = { target, prediction, followUpContext, passiveDays ->
        val dispatch: (DepotProfile) -> Unit = { activeProfile ->
            val configuredName = activeProfile.depotName.trim().takeIf { it.isNotBlank() }
            val msg = CrmFollowUpHelper.buildContextualWhatsAppMessage(
                customerName = target.nama,
                prediction = prediction,
                followUpContext = followUpContext,
                passiveDays = passiveDays,
                depotName = configuredName,
                sisaKasbon = target.sisa_kasbon
            )
            CrmFollowUpHelper.launchWhatsAppFollowUp(
                context = context,
                pelanggan = target,
                message = msg,
                onMarkContacted = { pelangganViewModel.markCrmCustomerContacted(target.id) }
            )
        }
        if (isOwnerProfile && !depotProfile.hasConfiguredDepotName()) {
            quickFillPendingAction = dispatch
        } else {
            dispatch(depotProfile)
        }
    }

    val jadwalList = remember(activePelangganUiModels) {
        activePelangganUiModels
            .filter { CrmFollowUpHelper.isActiveJadwalCandidate(it.crmPrediction) }
            .sortedWith(
                compareByDescending<PelangganUiModel> { it.crmPrediction.priorityScore }
                    .thenBy { it.crmPrediction.daysUntilExpected ?: Int.MAX_VALUE }
            )
    }
    val uncontactedJadwalCount = remember(jadwalList, crmContactedTimestamps) {
        jadwalList.count { model ->
            !CrmFollowUpHelper.isContactedInCurrentCycle(
                lastContactedMillis = crmContactedTimestamps[model.pelanggan.id],
                lastOrderMillis = model.crmPrediction.lastOrderMillis
            )
        }
    }
    val kasbonCount = remember(activePelangganUiModels) {
        activePelangganUiModels.count { it.pelanggan.sisa_kasbon > KasbonReconcileHelper.KASBON_EPSILON }
    }

    val tabLabelSemua = stringResource(R.string.pelanggan_tab_semua)
    val tabLabelKasbon = stringResource(R.string.pelanggan_tab_kasbon)
    val tabLabelJadwal = stringResource(R.string.pelanggan_tab_jadwal)
    val tabLabelPasif = stringResource(R.string.pelanggan_tab_pasif)
    val tabLabelRanking = stringResource(R.string.pelanggan_tab_ranking)

    val receiptTitlePattern = stringResource(R.string.pelanggan_kasbon_receipt_title, "%s")
    val settlementReceiptTitle = stringResource(R.string.pelanggan_kasbon_settlement_title)

    val selectedDetailUiModel = remember(effectivePelangganUiModels, detailPelangganId) {
        detailPelangganId?.let { id -> effectivePelangganUiModels.find { it.pelanggan.id == id } }
    }
    LaunchedEffect(detailPelangganId, selectedDetailUiModel) {
        if (detailPelangganId != null && selectedDetailUiModel == null) {
            detailPelangganId = null
        }
    }

    val listPaneContent: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                val tabItems = remember(
                    kasbonCount,
                    uncontactedJadwalCount,
                    tabLabelSemua,
                    tabLabelKasbon,
                    tabLabelJadwal,
                    tabLabelPasif,
                    tabLabelRanking
                ) {
                    listOf(
                        ToyaTabPillItem(
                            label = tabLabelSemua,
                            testTag = "tab_pelanggan_semua",
                            icon = IconixtoIcons.Linear.People,
                            selectedIcon = IconixtoIcons.Bulk.People
                        ),
                        ToyaTabPillItem(
                            label = tabLabelKasbon,
                            badgeCount = if (kasbonCount > 0) kasbonCount else null,
                            isUrgentBadge = true,
                            testTag = "tab_pelanggan_kasbon",
                            icon = IconixtoIcons.Linear.Payments,
                            selectedIcon = IconixtoIcons.Bulk.Payments
                        ),
                        ToyaTabPillItem(
                            label = tabLabelJadwal,
                            badgeCount = if (uncontactedJadwalCount > 0) uncontactedJadwalCount else null,
                            testTag = "tab_pelanggan_jadwal",
                            icon = IconixtoIcons.Linear.Schedule,
                            selectedIcon = IconixtoIcons.Bulk.Schedule
                        ),
                        ToyaTabPillItem(
                            label = tabLabelPasif,
                            testTag = "tab_pelanggan_pasif",
                            icon = IconixtoIcons.Linear.HourglassEmpty,
                            selectedIcon = IconixtoIcons.Bulk.HourglassEmpty
                        ),
                        ToyaTabPillItem(
                            label = tabLabelRanking,
                            testTag = "tab_pelanggan_ranking",
                            icon = IconixtoIcons.Linear.TrendingUp,
                            selectedIcon = IconixtoIcons.Bulk.TrendingUp
                        )
                    )
                }

                ToyaAdaptiveTabPillRow(
                    items = tabItems,
                    selectedIndex = pagerState.currentPage,
                    onSelect = { idx ->
                        haptic(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(idx)
                        }
                    }
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                val pageAlpha = (1f - (pageOffset.absoluteValue * 0.35f)).coerceIn(0.5f, 1f)
                                val pageScale = (1f - (pageOffset.absoluteValue * 0.04f)).coerceIn(0.96f, 1f)
                                alpha = pageAlpha
                                scaleX = pageScale
                                scaleY = pageScale
                            }
                    ) {
                        when (page) {
                            0 -> PelangganSemuaTab(
                                pelangganViewModel = pelangganViewModel,
                                onShowReceiptDialog = transaksiViewModel::showReceiptDialog,
                                pelangganUiModels = effectivePelangganUiModels,
                                unpaidKasbonMap = unpaidKasbonMap,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                contactedTimestamps = crmContactedTimestamps,
                                pendingJadwalCount = uncontactedJadwalCount,
                                isKaryawan = effectiveIsKaryawan,
                                isInitialDataLoaded = isInitialDataLoaded,
                                depotProfile = depotProfile,
                                isOwner = isOwnerProfile,
                                onRequireQuickFill = { quickFillPendingAction = it },
                                onJumpToKasbon = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                },
                                onJumpToJadwal = {
                                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                                },
                                onLaunchWhatsApp = { model ->
                                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(model.crmPrediction)
                                    val passiveDays = if (CrmFollowUpHelper.isChurnRiskPrediction(model.crmPrediction)) {
                                        CrmFollowUpHelper.calculatePassiveDays(model.crmPrediction.lastOrderMillis)
                                    } else null
                                    launchDepotAwareWhatsApp(model.pelanggan, model.crmPrediction, ctx, passiveDays)
                                },
                                onOpenDetail = { detailPelangganId = it.id },
                                onQuickOrder = { transaksiViewModel.openTransaksiForPelanggan(it.id) },
                                onEdit = { editingPelanggan = it },
                                onBayarKasbon = { payingKasbonPelanggan = it },
                                onDelete = { pelangganToDelete = it },
                                onRestore = { pelangganViewModel.restorePelanggan(it) },
                                onMarkContacted = { pelangganViewModel.markCrmCustomerContacted(it) },
                                onAddContactPhone = startContactPickFor
                            )
                            1 -> PelangganKasbonTab(
                                pelangganViewModel = pelangganViewModel,
                                onShowReceiptDialog = transaksiViewModel::showReceiptDialog,
                                pelangganList = activePelangganList,
                                transaksiList = effectiveTransaksiList,
                                unpaidKasbonMap = unpaidKasbonMap,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                isKaryawan = effectiveIsKaryawan,
                                isInitialDataLoaded = isInitialDataLoaded,
                                depotProfile = depotProfile,
                                isOwner = isOwnerProfile,
                                onRequireQuickFill = { quickFillPendingAction = it },
                                onOpenDetail = { detailPelangganId = it.id },
                                onBayarKasbon = { payingKasbonPelanggan = it },
                                onAddContactPhone = startContactPickFor
                            )
                            2 -> PelangganJadwalTab(
                                pelangganViewModel = pelangganViewModel,
                                jadwalUiModels = jadwalList,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                contactedTimestamps = crmContactedTimestamps,
                                isKaryawan = effectiveIsKaryawan,
                                onOpenDetail = { detailPelangganId = it.id },
                                onLaunchWhatsApp = { model ->
                                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(model.crmPrediction)
                                    launchDepotAwareWhatsApp(model.pelanggan, model.crmPrediction, ctx, null)
                                },
                                onAddContactPhone = startContactPickFor,
                                onClearContacted = { pelangganViewModel.clearCrmCustomerContacted(it) }
                            )
                            3 -> PelangganPasifTab(
                                pelangganList = activePelangganList,
                                transaksiList = effectiveTransaksiList,
                                contactedTimestamps = crmContactedTimestamps,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                isKaryawan = effectiveIsKaryawan,
                                onOpenDetail = { detailPelangganId = it.id },
                                onLaunchWhatsApp = { entry ->
                                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(
                                        prediction = entry.prediction,
                                        isPassiveTab = true
                                    )
                                    launchDepotAwareWhatsApp(
                                        entry.pelanggan,
                                        entry.prediction,
                                        ctx,
                                        entry.daysPassive
                                    )
                                },
                                onAddContactPhone = startContactPickFor,
                                onClearContacted = { pelangganViewModel.clearCrmCustomerContacted(it) }
                            )
                            4 -> PelangganRankingTab(
                                pelangganList = activePelangganList,
                                transaksiList = effectiveTransaksiList,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                isKaryawan = effectiveIsKaryawan,
                                onOpenDetail = { detailPelangganId = it.id }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isImeVisible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(ToyaSpacing.pageHorizontal)
            ) {
                ToyaKeycapFab(
                    onClick = { showAddDialog = true },
                    icon = IconixtoIcons.Linear.Add,
                    contentDescription = stringResource(R.string.pelanggan_form_add_title),
                    modifier = Modifier.testTag("tambah_pelanggan_fab")
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .toyaAmbientWaterGlow()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isSplitDetailPane = maxWidth >= ToyaBreakpoint.listDetailMin

        BackHandler(enabled = isSplitDetailPane && detailPelangganId != null) {
            detailPelangganId = null
        }

        if (isSplitDetailPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.splitPaneMaxWidth)
                    .testTag("pelanggan_list_detail_layout")
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    listPaneContent()
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .testTag("pelanggan_split_detail_pane"),
                    contentAlignment = Alignment.Center
                ) {
                    PelangganDetailPaneHost(
                        selectedDetailUiModel = selectedDetailUiModel,
                        isExpandedSplitPane = true,
                        currentPage = pagerState.currentPage,
                        effectiveTransaksiList = effectiveTransaksiList,
                        customerSpendStats = customerSpendStats,
                        kurirList = kurirList,
                        kurirById = kurirById,
                        depotProfile = depotProfile,
                        isOwnerProfile = isOwnerProfile,
                        receiptTitlePattern = receiptTitlePattern,
                        crmContactedTimestamps = crmContactedTimestamps,
                        context = context,
                        pelangganViewModel = pelangganViewModel,
                        transaksiViewModel = transaksiViewModel,
                        onDismissDetail = { detailPelangganId = null },
                        onSelectPayingKasbon = { payingKasbonPelanggan = it },
                        onSelectEditingPelanggan = { editingPelanggan = it },
                        onRequestQuickFill = { quickFillPendingAction = it },
                        onLaunchDepotAwareWhatsApp = { p, pred, ctx, days ->
                            launchDepotAwareWhatsApp(p, pred, ctx, days)
                        },
                        onStartContactPickFor = { startContactPickFor(it) }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
            ) {
                listPaneContent()
            }

            PelangganDetailPaneHost(
                selectedDetailUiModel = selectedDetailUiModel,
                isExpandedSplitPane = false,
                currentPage = pagerState.currentPage,
                effectiveTransaksiList = effectiveTransaksiList,
                customerSpendStats = customerSpendStats,
                kurirList = kurirList,
                kurirById = kurirById,
                depotProfile = depotProfile,
                isOwnerProfile = isOwnerProfile,
                receiptTitlePattern = receiptTitlePattern,
                crmContactedTimestamps = crmContactedTimestamps,
                context = context,
                pelangganViewModel = pelangganViewModel,
                transaksiViewModel = transaksiViewModel,
                onDismissDetail = { detailPelangganId = null },
                onSelectPayingKasbon = { payingKasbonPelanggan = it },
                onSelectEditingPelanggan = { editingPelanggan = it },
                onRequestQuickFill = { quickFillPendingAction = it },
                onLaunchDepotAwareWhatsApp = { p, pred, ctx, days ->
                    launchDepotAwareWhatsApp(p, pred, ctx, days)
                },
                onStartContactPickFor = { startContactPickFor(it) }
            )
        }
    }

    PelangganScreenDialogsHost(
        showAddDialog = showAddDialog,
        onDismissAddDialog = { showAddDialog = false },
        editingPelanggan = editingPelanggan,
        onDismissEditingPelanggan = { editingPelanggan = null },
        payingKasbonPelanggan = payingKasbonPelanggan,
        onDismissPayingKasbon = { payingKasbonPelanggan = null },
        pelangganToDelete = pelangganToDelete,
        onDismissPelangganToDelete = { pelangganToDelete = null },
        duplicatePhoneConfirm = duplicatePhoneConfirm,
        onDismissDuplicatePhoneConfirm = { duplicatePhoneConfirm = null },
        quickFillPendingAction = quickFillPendingAction,
        onClearQuickFillPendingAction = { quickFillPendingAction = null },
        activePelangganList = activePelangganList,
        effectiveTransaksiList = effectiveTransaksiList,
        kurirList = kurirList,
        effectiveIsKaryawan = effectiveIsKaryawan,
        effectiveActiveKaryawan = effectiveActiveKaryawan,
        depotProfile = depotProfile,
        settlementReceiptTitle = settlementReceiptTitle,
        viewModel = viewModel,
        pelangganViewModel = pelangganViewModel,
        transaksiViewModel = transaksiViewModel
    )
}

