package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.DeletePelangganConfirmDialog
import com.example.ui.components.DepotQuickFillDialog
import com.example.ui.components.PelangganFormDialog
import com.example.ui.components.PelunasanKasbonDialog
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.rememberContactPhonePicker
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.ui.screens.pelanggan.PelangganDetailScreen
import com.example.ui.screens.pelanggan.PelangganJadwalTab
import com.example.ui.screens.pelanggan.PelangganKasbonTab
import com.example.ui.screens.pelanggan.PelangganPasifTab
import com.example.ui.screens.pelanggan.PelangganRankingTab
import com.example.ui.screens.pelanggan.PelangganSemuaTab
import com.example.util.CrmFollowUpContext
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.PelangganAuditHelper
import com.example.util.ToyaReceiptHelper
import com.example.util.rememberHapticFeedback
import com.example.viewmodel.ActiveReceiptDialog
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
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
                            isKaryawan = effectiveIsKaryawan,
                            isInitialDataLoaded = isInitialDataLoaded,
                            depotProfile = depotProfile,
                            isOwner = isOwnerProfile,
                            onRequireQuickFill = { quickFillPendingAction = it },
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

    val receiptTitlePattern = stringResource(R.string.pelanggan_kasbon_receipt_title, "%s")
    val settlementReceiptTitle = stringResource(R.string.pelanggan_kasbon_settlement_title)

    detailPelangganId?.let { targetId ->
        val detailUiModel = remember(effectivePelangganUiModels, targetId) {
            effectivePelangganUiModels.find { it.pelanggan.id == targetId }
        }
        LaunchedEffect(detailUiModel) {
            if (detailUiModel == null) {
                detailPelangganId = null
            }
        }
        if (detailUiModel != null) {
            val detailPelanggan = detailUiModel.pelanggan
            val detailStats = customerSpendStats[targetId]
            val isFromPassiveTab = pagerState.currentPage == 3
            val customerTransactions = remember(effectiveTransaksiList, targetId) {
                effectiveTransaksiList.filter {
                    it.transaksi.id_pelanggan == targetId &&
                        !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi)
                }
            }
            val kasbonLogs by remember(targetId) {
                pelangganViewModel.getKasbonLogsByPelanggan(targetId)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            PelangganDetailScreen(
                pelangganUiModel = detailUiModel,
                customerTransactions = customerTransactions,
                kasbonLogs = kasbonLogs,
                stats = detailStats,
                kurirList = kurirList,
                kurirById = kurirById,
                onDismiss = { detailPelangganId = null },
                onPesanGalon = {
                    detailPelangganId = null
                    transaksiViewModel.openTransaksiForPelanggan(targetId)
                },
                onBayarKasbon = {
                    detailPelangganId = null
                    payingKasbonPelanggan = detailPelanggan
                },
                onEdit = {
                    detailPelangganId = null
                    editingPelanggan = detailPelanggan
                },
                onPrintTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, depotProfile)
                    transaksiViewModel.showReceiptDialog(
                        ActiveReceiptDialog(
                            title = receiptTitlePattern.format(detailPelanggan.nama),
                            receiptText = receipt,
                            customerPhone = detailPelanggan.no_hp,
                            data = Pair(detailPelanggan, unpaid),
                            receiptBuilder = { profile ->
                                ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, profile)
                            }
                        )
                    )
                },
                onShareTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val action: (DepotProfile) -> Unit = { activeProfile ->
                        val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, activeProfile)
                        ToyaReceiptHelper.shareReceiptText(
                            context = context,
                            text = receipt,
                            phoneNumber = detailPelanggan.no_hp,
                            depotName = activeProfile.effectiveDepotName()
                        )
                    }
                    if (isOwnerProfile && !depotProfile.hasConfiguredDepotName()) {
                        quickFillPendingAction = action
                    } else {
                        action(depotProfile)
                    }
                },
                onWhatsAppFollowUp = {
                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(
                        prediction = detailUiModel.crmPrediction,
                        isPassiveTab = isFromPassiveTab
                    )
                    val passiveDays = if (isFromPassiveTab || CrmFollowUpHelper.isChurnRiskPrediction(detailUiModel.crmPrediction)) {
                        CrmFollowUpHelper.calculatePassiveDays(detailStats?.lastOrderMillis)
                    } else null
                    launchDepotAwareWhatsApp(detailPelanggan, detailUiModel.crmPrediction, ctx, passiveDays)
                },
                onAddContactPhone = { startContactPickFor(detailPelanggan) },
                lastContactedMillis = crmContactedTimestamps[targetId],
                isPassiveContext = isFromPassiveTab,
                onMarkContacted = { pelangganViewModel.markCrmCustomerContacted(it) },
                onClearContacted = { pelangganViewModel.clearCrmCustomerContacted(it) },
                depotName = depotProfile.depotName.trim().takeIf { it.isNotBlank() }
            )
        }
    }

    if (showAddDialog) {
        PelangganFormDialog(
            title = stringResource(R.string.pelanggan_form_add_title),
            pelanggan = null,
            existingPelanggan = activePelangganList,
            kurirList = kurirList,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawan = effectiveActiveKaryawan,
            onDismiss = { showAddDialog = false },
            onConfirm = { nama, alamat, noHp, hargaKhusus, idKurirLangganan ->
                pelangganViewModel.addPelanggan(
                    nama = nama,
                    alamat = alamat,
                    noHp = noHp,
                    hargaKhusus = hargaKhusus,
                    idKurirLangganan = idKurirLangganan
                )
                showAddDialog = false
            }
        )
    }

    editingPelanggan?.let { target ->
        PelangganFormDialog(
            title = stringResource(R.string.pelanggan_form_edit_title),
            pelanggan = target,
            existingPelanggan = activePelangganList,
            kurirList = kurirList,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawan = effectiveActiveKaryawan,
            onDismiss = { editingPelanggan = null },
            onConfirm = { nama, alamat, noHp, hargaKhusus, idKurirLangganan ->
                pelangganViewModel.updatePelanggan(
                    target.copy(
                        nama = nama,
                        alamat = alamat,
                        no_hp = noHp,
                        harga_khusus = hargaKhusus,
                        id_kurir_langganan = idKurirLangganan
                    )
                )
                editingPelanggan = null
            }
        )
    }

    payingKasbonPelanggan?.let { target ->
        val unpaidTargetList = remember(effectiveTransaksiList, target.id) {
            PelangganAuditHelper.filterActiveUnpaidKasbonNotes(target.id, effectiveTransaksiList)
        }
        PelunasanKasbonDialog(
            pelanggan = target,
            unpaidList = unpaidTargetList,
            onDismiss = { payingKasbonPelanggan = null },
            onConfirmBayar = { breakdown, metodeBayar ->
                pelangganViewModel.bayarKasbon(target.id, breakdown.receivedAmount, metodeBayar)
                val receipt = ToyaReceiptHelper.generatePelunasanReceipt(
                    pelanggan = target,
                    nominalBayar = breakdown.effectivePaid,
                    sisaKasbon = breakdown.remainingAfterPay,
                    uangDiterima = breakdown.receivedAmount,
                    kembalian = breakdown.kembalian,
                    depotProfile = depotProfile
                )
                transaksiViewModel.showReceiptDialog(
                    ActiveReceiptDialog(
                        title = settlementReceiptTitle,
                        receiptText = receipt,
                        customerPhone = target.no_hp,
                        data = Triple(target, breakdown.effectivePaid, breakdown.remainingAfterPay),
                        receiptBuilder = { profile ->
                            ToyaReceiptHelper.generatePelunasanReceipt(
                                pelanggan = target,
                                nominalBayar = breakdown.effectivePaid,
                                sisaKasbon = breakdown.remainingAfterPay,
                                uangDiterima = breakdown.receivedAmount,
                                kembalian = breakdown.kembalian,
                                depotProfile = profile
                            )
                        }
                    )
                )
                payingKasbonPelanggan = null
            }
        )
    }

    pelangganToDelete?.let { target ->
        DeletePelangganConfirmDialog(
            pelanggan = target,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawanNama = effectiveActiveKaryawan?.nama,
            onDismiss = { pelangganToDelete = null },
            onConfirm = { isPermanentDelete ->
                if (isPermanentDelete) {
                    pelangganViewModel.permanentDeletePelanggan(target)
                } else {
                    pelangganViewModel.deletePelanggan(target)
                }
                pelangganToDelete = null
            }
        )
    }

    duplicatePhoneConfirm?.let { (target, normalizedPhone, existingOwner) ->
        ToyaConfirmDialog(
            title = stringResource(R.string.pelanggan_contact_duplicate_title),
            message = stringResource(
                R.string.pelanggan_contact_duplicate_body,
                normalizedPhone,
                existingOwner.nama,
                target.nama
            ),
            confirmLabel = stringResource(R.string.pelanggan_contact_duplicate_confirm),
            icon = IconixtoIcons.Linear.ContactPhone,
            confirmTestTag = "btn_confirm_duplicate_phone",
            onDismiss = { duplicatePhoneConfirm = null },
            onConfirm = {
                pelangganViewModel.updatePelangganNoHp(target, normalizedPhone)
                duplicatePhoneConfirm = null
            }
        )
    }

    if (quickFillPendingAction != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = { quickFillPendingAction = null },
            onSaveAndContinue = { name, addr, phone ->
                val action = quickFillPendingAction
                quickFillPendingAction = null
                viewModel.quickSaveDepotProfile(name, addr, phone) { updated ->
                    action?.invoke(updated)
                }
            },
            onSkip = {
                val action = quickFillPendingAction
                quickFillPendingAction = null
                action?.invoke(depotProfile)
            }
        )
    }
}
