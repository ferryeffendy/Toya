package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.BentoHorizontalTdsMeterCard
import com.example.ui.components.BentoKasirActionCard
import com.example.ui.components.BentoOperationalSection
import com.example.ui.components.BentoPiutangAndJadwalRow
import com.example.ui.components.BentoTodayFinancialHeroCard
import com.example.ui.components.DashboardDepotReminderCard
import com.example.ui.components.DashboardSkeletonContent
import com.example.ui.components.DepotProfileEditSheet
import com.example.ui.components.QuickTdsInputDialog
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaSyncInfoBottomSheet
import com.example.ui.components.WaveHeader
import com.example.ui.components.resolveDashboardTdsSnapshot
import com.example.ui.icons.Block
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Logout
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.DepotRole
import com.example.util.FormatUtils
import com.example.util.GoogleSignInHelper
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.RoMembraneCalculator
import com.example.util.SyncConnectionStatus
import com.example.viewmodel.DashboardSummaryUiState
import com.example.viewmodel.LaporanPeriode
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.RoMembraneUiState
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

/**
 * Layar Beranda TOYA — Tata Letak Bento 1 Layar Penuh Tanpa Scroll (Single-Screen Bento Dashboard):
 * 1. WaveHeader (identitas depot + tanggal + status Sync + Pengaturan)
 * 2. Kartu Ringkasan Hari Ini (Laba Bersih + Omzet Masuk + Pil Galon/Margin + Tren 7h)
 * 3. Kartu Kasir Penjualan (Info transaksi hari ini + estimasi gln/bln + CTA Catat Nota Baru)
 * 4. Pasangan Kartu Metrik Sekunder 2 Kolom (Piutang Aktif & Jadwal Isi Ulang Follow-Up CRM)
 * 5. Horizontal TDS Meter Bar 3-Zona + Tombol Update Cepat "Catat TDS"
 * 6. Baris Operasional Depot 3 Kolom (Produk, Kurir, Rawat RO dengan konsolidasi lencana pengingat)
 */
@Composable
fun DashboardScreen(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    laporanViewModel: LaporanViewModel,
    perawatanViewModel: PerawatanViewModel,
    transaksiList: List<TransaksiDetail>? = null,
    pelangganList: List<Pelanggan>? = null,
    pengeluaranList: List<Pengeluaran>? = null,
    pelangganUiModels: List<PelangganUiModel>? = null,
    onNavigateToTransaksi: () -> Unit = { viewModel.navigateTo(ToyaScreen.TRANSAKSI) },
    onNavigateToPelanggan: () -> Unit = { viewModel.navigateTo(ToyaScreen.PELANGGAN) },
    onNavigateToLaporan: () -> Unit = { viewModel.navigateTo(ToyaScreen.LAPORAN) },
    onNavigateToSettings: () -> Unit = { viewModel.navigateTo(ToyaScreen.SETTINGS) },
    onNavigateToPerawatan: () -> Unit = { viewModel.navigateTo(ToyaScreen.PERAWATAN) },
    onNavigateToProduk: () -> Unit = { viewModel.navigateTo(ToyaScreen.PRODUK) },
    onNavigateToKurir: () -> Unit = { viewModel.navigateTo(ToyaScreen.KURIR) },
    onSignOut: (() -> Unit)? = null,
    onGoogleLinked: () -> Unit = {},
    onOpenSyncInfoSheet: (() -> Unit)? = null,
    isOfflineMode: Boolean = false,
    isKaryawan: Boolean = false,
    activeKaryawan: Kurir? = null,
    credentialManager: CredentialManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val effectiveCredentialManager = remember(context, credentialManager) {
        credentialManager ?: CredentialManager.create(context)
    }
    val coroutineScope = rememberCoroutineScope()

    val perawatanRemindersFromVm by perawatanViewModel.perawatanReminders.collectAsStateWithLifecycle()
    val perawatanOverview by perawatanViewModel.perawatanOverviewState.collectAsStateWithLifecycle()
    val crmContactedTimestamps by pelangganViewModel.crmContactedTimestamps.collectAsStateWithLifecycle()
    val scopedPelangganUiModelsFromVm by pelangganViewModel.scopedPelangganUiModels.collectAsStateWithLifecycle()
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val isBusyAction by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val currentDateTick by viewModel.currentDateTick.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        viewModel.refreshDateIfNeeded()
    }
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDateIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val hasOverrides = transaksiList != null ||
        pelangganList != null ||
        pengeluaranList != null ||
        pelangganUiModels != null

    val summaryState: DashboardSummaryUiState = if (!hasOverrides) {
        val precomputed by viewModel.dashboardSummaryUiState.collectAsStateWithLifecycle()
        precomputed
    } else {
        val scopedTransactionsFromVm by transaksiViewModel.scopedTransaksi.collectAsStateWithLifecycle()
        val scopedPelangganFromVm by pelangganViewModel.scopedPelanggan.collectAsStateWithLifecycle()
        val allKasbonLogsFromVm by pelangganViewModel.allKasbonLogs.collectAsStateWithLifecycle()
        val scopedPengeluaranFromVm by laporanViewModel.scopedPengeluaran.collectAsStateWithLifecycle()
        val allProdukFromVm by viewModel.allProduk.collectAsStateWithLifecycle()
        val allKurirFromVm by viewModel.allKurir.collectAsStateWithLifecycle()
        val activeKaryawanFromVm by viewModel.activeKaryawan.collectAsStateWithLifecycle()

        val effectiveActiveKaryawan = activeKaryawan ?: activeKaryawanFromVm
        val rawTransaksiList = transaksiList ?: scopedTransactionsFromVm
        val rawPelangganList = pelangganList ?: scopedPelangganFromVm
        val roleScopedTransaksiList = remember(rawTransaksiList, isKaryawan, effectiveActiveKaryawan) {
            KaryawanScopeHelper.filterTransaksiForRole(rawTransaksiList, isKaryawan, effectiveActiveKaryawan)
        }
        val roleScopedPelangganList = remember(rawPelangganList, isKaryawan, effectiveActiveKaryawan) {
            KaryawanScopeHelper.filterPelangganForRole(rawPelangganList, isKaryawan, effectiveActiveKaryawan)
        }
        val effectiveTransaksiList = remember(roleScopedTransaksiList) {
            roleScopedTransaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        }
        val effectivePelangganList = remember(roleScopedPelangganList) {
            roleScopedPelangganList.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
        }
        val effectivePengeluaranList = if (isKaryawan) emptyList() else (pengeluaranList ?: scopedPengeluaranFromVm)

        val todayStart = remember(currentDateTick) { FormatUtils.getStartOfDay() }
        val todayEnd = remember(todayStart) { FormatUtils.getEndOfDay(todayStart) }

        val todayTransactions = remember(effectiveTransaksiList, todayStart, todayEnd) {
            effectiveTransaksiList.filter { it.transaksi.tanggal in todayStart..todayEnd }
        }
        val ownedPelangganIds = remember(effectivePelangganList) {
            effectivePelangganList.mapTo(hashSetOf()) { it.id }
        }
        val karyawanMetrics = remember(
            rawTransaksiList,
            effectiveActiveKaryawan,
            currentDateTick,
            allKasbonLogsFromVm,
            ownedPelangganIds,
            isKaryawan
        ) {
            KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
                transaksiList = rawTransaksiList,
                activeKurir = effectiveActiveKaryawan,
                kasbonLogs = allKasbonLogsFromVm,
                ownedPelangganIds = ownedPelangganIds,
                isKaryawan = isKaryawan
            )
        }
        val todaySummary = remember(
            roleScopedTransaksiList,
            effectivePengeluaranList,
            allKasbonLogsFromVm,
            effectivePelangganList,
            todayStart,
            todayEnd
        ) {
            LaporanFinanceCalculator.summarizePeriod(
                allTransaksi = roleScopedTransaksiList,
                allPengeluaran = effectivePengeluaranList,
                allKasbonLogs = allKasbonLogsFromVm,
                allPelanggan = effectivePelangganList,
                startTime = todayStart,
                endTime = todayEnd
            )
        }
        val effectiveUiModels = remember(
            pelangganUiModels,
            scopedPelangganUiModelsFromVm,
            effectivePelangganList,
            effectiveTransaksiList
        ) {
            pelangganUiModels
                ?: if (pelangganList == null && transaksiList == null) {
                    scopedPelangganUiModelsFromVm
                } else {
                    pelangganViewModel.getPelangganUiModels(effectivePelangganList, effectiveTransaksiList)
                }
        }
        remember(
            todaySummary,
            todayTransactions,
            effectiveUiModels,
            effectivePelangganList,
            roleScopedTransaksiList,
            allKurirFromVm,
            allProdukFromVm,
            karyawanMetrics,
            allKasbonLogsFromVm,
            isKaryawan
        ) {
            val ownerMarginInt = if (todaySummary.totalKasMasuk > 0.0) {
                todaySummary.marginLabaPersen.roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            val marginPercentText = LaporanFinanceCalculator.formatDashboardMarginPercent(
                totalKasMasuk = todaySummary.totalKasMasuk,
                marginLabaPersen = todaySummary.marginLabaPersen
            )
            val (overrideMonthGalon, overrideProjectedGalon) = LaporanFinanceCalculator.calculateMonthlyGallonProjection(
                allTransaksi = effectiveTransaksiList
            )
            val overrideSevenDayTrend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
                allTransaksi = roleScopedTransaksiList,
                allKasbonLogs = if (isKaryawan) emptyList() else allKasbonLogsFromVm
            )
            DashboardSummaryUiState(
                todayKasMasuk = todaySummary.totalKasMasuk,
                todayLabaBersih = todaySummary.labaBersih,
                todayPengeluaran = todaySummary.totalPengeluaran,
                ownerMarginPercent = ownerMarginInt,
                marginPercentText = marginPercentText,
                todayGallons = todayTransactions.sumOf { it.transaksi.jumlah },
                todayOrderCount = todayTransactions.size,
                monthGallons = overrideMonthGalon,
                projectedMonthGallons = overrideProjectedGalon,
                totalPiutangAktif = effectiveUiModels
                    .asSequence()
                    .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it.pelanggan) }
                    .sumOf { it.pelanggan.sisa_kasbon.coerceAtLeast(0.0) },
                customerCountText = FormatUtils.formatNumber(effectivePelangganList.size),
                activeKurirCount = allKurirFromVm.count { !it.isDeleted && it.akses_aktif },
                produkCount = allProdukFromVm.size,
                activeTransaksiCount = effectiveTransaksiList.size,
                activePelangganCount = effectivePelangganList.size,
                karyawanMetrics = karyawanMetrics,
                sevenDayTrend = overrideSevenDayTrend
            )
        }
    }

    var showKaryawanSignOutDialog by remember { mutableStateOf(false) }
    var showSyncInfoSheet by remember { mutableStateOf(false) }
    var showDepotProfileSheet by remember { mutableStateOf(false) }
    var showQuickTdsDialog by remember { mutableStateOf(false) }

    val defaultBrandHeader = stringResource(R.string.dashboard_default_brand_header)
    val defaultStaffName = stringResource(R.string.dashboard_chip_kurir)
    val staffSubtitleText = stringResource(
        R.string.dashboard_staff_role_label,
        activeKaryawan?.nama ?: defaultStaffName
    )

    val topBarTitle = remember(depotProfile, defaultBrandHeader) {
        if (depotProfile.hasConfiguredDepotName()) {
            depotProfile.effectiveDepotName()
        } else {
            defaultBrandHeader
        }
    }
    val topBarSubtitle = remember(isKaryawan, staffSubtitleText) {
        if (isKaryawan) staffSubtitleText else ""
    }

    val isInitialDashboardLoading = !isOfflineMode &&
        (syncState.isSwitchingOwner ||
            (syncState.status == SyncConnectionStatus.CONNECTING &&
                summaryState.activeTransaksiCount == 0 &&
                summaryState.activePelangganCount == 0))

    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val karyawanMetrics = summaryState.karyawanMetrics

    val activeUiModelsForJadwal = pelangganUiModels ?: scopedPelangganUiModelsFromVm
    val kasbonCustomerCount = remember(
        pelangganUiModels,
        pelangganList,
        transaksiList,
        scopedPelangganUiModelsFromVm,
        isKaryawan,
        activeKaryawan
    ) {
        when {
            pelangganUiModels != null -> pelangganUiModels.count { model ->
                !KaryawanScopeHelper.isSoftDeletedPelanggan(model.pelanggan) &&
                    model.pelanggan.sisa_kasbon > KasbonReconcileHelper.KASBON_EPSILON
            }
            pelangganList != null -> {
                val scopedList = KaryawanScopeHelper.filterPelangganForRole(pelangganList, isKaryawan, activeKaryawan)
                val scopedTxs = KaryawanScopeHelper.filterTransaksiForRole(transaksiList.orEmpty(), isKaryawan, activeKaryawan)
                    .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
                    .groupBy { it.transaksi.id_pelanggan }
                scopedList.count { p ->
                    !KaryawanScopeHelper.isSoftDeletedPelanggan(p) &&
                        KasbonReconcileHelper.resolveEffectiveCustomerKasbon(p, scopedTxs[p.id].orEmpty()) >
                        KasbonReconcileHelper.KASBON_EPSILON
                }
            }
            else -> scopedPelangganUiModelsFromVm.count { model ->
                !KaryawanScopeHelper.isSoftDeletedPelanggan(model.pelanggan) &&
                    model.pelanggan.sisa_kasbon > KasbonReconcileHelper.KASBON_EPSILON
            }
        }
    }
    val jadwalSummary = remember(activeUiModelsForJadwal, crmContactedTimestamps, isKaryawan, activeKaryawan) {
        val candidates = activeUiModelsForJadwal.filter { model ->
            !KaryawanScopeHelper.isSoftDeletedPelanggan(model.pelanggan) &&
                CrmFollowUpHelper.isActiveJadwalCandidate(model.crmPrediction)
        }
        CrmFollowUpHelper.buildJadwalDailySummary(
            jadwalUiModels = candidates,
            contactedTimestamps = crmContactedTimestamps,
            kurirIdFilter = if (isKaryawan) activeKaryawan?.id else null
        )
    }

    // Snapshot TDS terbaru untuk Horizontal TDS Meter Bar (terisolasi dari state input kalkulator RO)
    val tdsSnapshot = remember(perawatanOverview.healthSummary.latestTdsPoint) {
        resolveDashboardTdsSnapshot(
            latestTdsPoint = perawatanOverview.healthSummary.latestTdsPoint,
            roState = RoMembraneUiState()
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fontScale = density.fontScale
        val isUltraCompact = maxHeight < 540.dp
        val isCompactScreen = isUltraCompact || maxHeight < 700.dp || maxWidth < 360.dp || fontScale >= 1.15f
        val sectionGap = when {
            isUltraCompact -> 6.dp
            isCompactScreen -> ToyaCardDefaults.itemGap
            else -> ToyaCardDefaults.sectionGap
        }

        val todayDateText = remember(currentDateTick) { FormatUtils.formatHeaderDate() }
        val hasHeaderMaintenanceDot = !isKaryawan && perawatanRemindersFromVm.isNotEmpty()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("dashboard_screen")
        ) {
            WaveHeader(
                title = topBarTitle,
                subtitle = topBarSubtitle,
                syncState = syncState,
                isKaryawan = isKaryawan,
                onSyncClick = {
                    if (onOpenSyncInfoSheet != null) {
                        onOpenSyncInfoSheet()
                    } else {
                        showSyncInfoSheet = true
                    }
                },
                onSettingsClick = onNavigateToSettings,
                onSignOutClick = if (onSignOut != null) {
                    { showKaryawanSignOutDialog = true }
                } else {
                    null
                },
                isCompact = isCompactScreen,
                dateText = todayDateText,
                hasMaintenanceReminder = hasHeaderMaintenanceDot,
                onIdentityClick = if (!isKaryawan && depotProfile.isOwnerRole()) {
                    { showDepotProfileSheet = true }
                } else {
                    null
                }
            )

            SkeletonCrossfadeContainer(
                isLoading = isInitialDashboardLoading,
                skeletonContent = {
                    DashboardSkeletonContent(
                        message = stringResource(R.string.skeleton_loading_dashboard)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val scrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .widthIn(max = ToyaBreakpoint.sheetMaxWidth)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = if (isCompactScreen) 4.dp else 8.dp,
                                bottom = if (isCompactScreen) 8.dp else 14.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(sectionGap)
                    ) {
                        // Peringatan Kritis: Akses Dicabut atau Profil Depot Belum Diisi
                        val hasRevokedBanner = syncState.status == SyncConnectionStatus.REVOKED
                        val hasDepotReminder = !isKaryawan && depotProfile.isOwnerRole() && !depotProfile.hasConfiguredDepotName()
                        val hasTopAlerts = hasRevokedBanner || hasDepotReminder

                        AnimatedVisibility(
                            visible = hasTopAlerts,
                            enter = fadeIn(tween(200)) + expandVertically(),
                            exit = fadeOut(tween(160)) + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasRevokedBanner) {
                                    Surface(
                                        shape = cardShape,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                        shadowElevation = ToyaCardDefaults.elevation,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = IconixtoIcons.Linear.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(ToyaIconSize.md)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.dashboard_revoked_banner),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                if (hasDepotReminder) {
                                    DashboardDepotReminderCard(
                                        onSetupClick = { showDepotProfileSheet = true }
                                    )
                                }
                            }
                        }

                        // 1. Kartu Ringkasan Hari Ini (Laba Bersih + Omzet Masuk + Pil Galon/Margin + Tren 7h)
                        val netProfitAmount = if (isKaryawan) karyawanMetrics.komisiHariIni else summaryState.todayLabaBersih
                        val revenueAmount = if (isKaryawan) karyawanMetrics.setoranTunaiHariIni else summaryState.todayKasMasuk
                        val todayGallons = if (isKaryawan) karyawanMetrics.galonHariIni else summaryState.todayGallons
                        val ordersCount = if (isKaryawan) karyawanMetrics.pesananHariIni else summaryState.todayOrderCount
                        val isProfitNegative = !isKaryawan && netProfitAmount < 0.0

                        BentoTodayFinancialHeroCard(
                            isKaryawan = isKaryawan,
                            netProfitAmount = netProfitAmount,
                            revenueAmount = revenueAmount,
                            todayGallons = todayGallons,
                            todayOrderCount = ordersCount,
                            marginPercentText = summaryState.marginPercentText,
                            isProfitNegative = isProfitNegative,
                            trendDeltaPercent = summaryState.sevenDayTrend.deltaPercent?.roundToInt(),
                            hasTrendHistory = summaryState.sevenDayTrend.totalGalon7d > 0 ||
                                summaryState.sevenDayTrend.totalKasMasuk7d > 0.0 ||
                                summaryState.sevenDayTrend.previous7dKasMasuk >= 1.0,
                            isCompact = isCompactScreen,
                            onClick = {
                                if (isKaryawan) {
                                    transaksiViewModel.openRiwayatHariIni()
                                    onNavigateToTransaksi()
                                } else {
                                    laporanViewModel.setLaporanPeriode(LaporanPeriode.HARI_INI)
                                    onNavigateToLaporan()
                                }
                            }
                        )

                        // 2. Kartu Aksi Utama Kasir Penjualan + Tombol Catat Nota Baru (prioritas utama di viewport pertama)
                        val effectiveMonthlyGallonEstimate = if (summaryState.projectedMonthGallons > 0) {
                            summaryState.projectedMonthGallons
                        } else {
                            summaryState.monthGallons
                        }
                        BentoKasirActionCard(
                            todayOrderCount = ordersCount,
                            monthlyGallonEstimate = effectiveMonthlyGallonEstimate,
                            isCompact = isCompactScreen,
                            onRecordSaleClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                transaksiViewModel.setTransaksiTab(0)
                                onNavigateToTransaksi()
                            }
                        )

                        // 3. Pasangan Kartu Metrik Sekunder (Piutang Aktif & Jadwal Isi Ulang Follow-Up CRM)
                        BentoPiutangAndJadwalRow(
                            totalPiutangAktif = summaryState.totalPiutangAktif,
                            kasbonCustomerCount = kasbonCustomerCount,
                            jadwalSummary = jadwalSummary,
                            isCompact = isCompactScreen,
                            onPiutangCardClick = {
                                pelangganViewModel.setPelangganTab(if (kasbonCustomerCount > 0) 1 else 0)
                                onNavigateToPelanggan()
                            },
                            onJadwalCardClick = {
                                pelangganViewModel.setPelangganTab(2)
                                onNavigateToPelanggan()
                            }
                        )

                        // 4. Horizontal TDS Meter Bar 3-Zona + Tombol Update Cepat "Catat TDS"
                        BentoHorizontalTdsMeterCard(
                            snapshot = tdsSnapshot,
                            isKaryawan = isKaryawan,
                            isCompact = isCompactScreen,
                            onBarClick = {
                                if (!isKaryawan) {
                                    perawatanViewModel.openPerawatanCekMembran()
                                }
                            },
                            onQuickInputClick = {
                                showQuickTdsDialog = true
                            }
                        )

                        // 5. Operasional Depot 3 Kolom (Produk, Kurir, Rawat RO)
                        if (!isKaryawan) {
                            BentoOperationalSection(
                                produkCount = summaryState.produkCount,
                                activeKurirCount = summaryState.activeKurirCount,
                                perawatanReminders = perawatanRemindersFromVm,
                                isCompact = isCompactScreen,
                                onProdukClick = onNavigateToProduk,
                                onKurirClick = onNavigateToKurir,
                                onPerawatanClick = onNavigateToPerawatan
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickTdsDialog && !isKaryawan) {
        val roSnapshot = remember { perawatanViewModel.roMembraneUiState.value }
        val initialBaku = tdsSnapshot.tdsBakuPpm?.let { RoMembraneCalculator.formatDecimalId(it, 0) }
            ?: roSnapshot.tdsBakuInput
        val initialJadi = tdsSnapshot.tdsJadiPpm?.let { RoMembraneCalculator.formatDecimalId(it, 1) }
            ?: roSnapshot.tdsJadiInput
        QuickTdsInputDialog(
            initialTdsBaku = initialBaku,
            initialTdsJadi = initialJadi,
            onDismiss = { showQuickTdsDialog = false },
            onSaveQuickTds = { bakuRaw, jadiRaw ->
                perawatanViewModel.recordQuickTdsFromDashboard(
                    tdsBakuRaw = bakuRaw,
                    tdsJadiRaw = jadiRaw,
                    onSuccess = { showQuickTdsDialog = false }
                )
            },
            onOpenFullCalculator = {
                showQuickTdsDialog = false
                perawatanViewModel.openPerawatanCekMembran()
            }
        )
    }

    if (showKaryawanSignOutDialog && onSignOut != null) {
        val pendingCount = syncState.pendingCount
        var isFlushingBeforeExit by remember { mutableStateOf(false) }
        ToyaConfirmDialog(
            title = if (pendingCount > 0) {
                stringResource(R.string.sign_out_pending_warning_title, pendingCount)
            } else {
                stringResource(R.string.dashboard_staff_sign_out_title)
            },
            message = if (pendingCount > 0) {
                stringResource(R.string.sign_out_pending_warning_msg, pendingCount)
            } else {
                stringResource(R.string.dashboard_staff_sign_out_message)
            },
            confirmLabel = if (pendingCount > 0) {
                stringResource(R.string.sign_out_btn_force_exit)
            } else {
                stringResource(R.string.action_sign_out)
            },
            isDestructive = true,
            confirmEnabled = !isFlushingBeforeExit,
            icon = IconixtoIcons.Linear.Logout,
            onDismiss = {
                if (!isFlushingBeforeExit) {
                    showKaryawanSignOutDialog = false
                }
            },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showKaryawanSignOutDialog = false
                onSignOut()
            },
            bodyContent = if (pendingCount > 0) {
                {
                    OutlinedButton(
                        onClick = { viewModel.exportEmergencyBackupJson(context) },
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_staff_sign_out_backup_json")
                    ) {
                        Text(
                            text = stringResource(R.string.sign_out_btn_backup_json),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            isFlushingBeforeExit = true
                            viewModel.flushPendingBeforeSignOut { remaining ->
                                isFlushingBeforeExit = false
                                if (remaining == 0) {
                                    showKaryawanSignOutDialog = false
                                    onSignOut()
                                } else {
                                    viewModel.showSnackbar(
                                        context.getString(R.string.sign_out_flush_failed_snackbar, remaining)
                                    )
                                }
                            }
                        },
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_staff_sign_out_sync_first")
                    ) {
                        if (isFlushingBeforeExit) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_out_flushing_pending_msg))
                        } else {
                            Text(
                                text = stringResource(R.string.sign_out_btn_sync_and_exit),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else null
        )
    }

    if (showSyncInfoSheet && onOpenSyncInfoSheet == null) {
        val currentUser = Firebase.auth.currentUser
        val currentUserId = currentUser?.uid
        val isConfirmedOwner = !isKaryawan &&
            syncState.role == DepotRole.OWNER &&
            depotProfile.hasConfiguredDepotName()
        val canSwitchToStaffWaiting = !isOfflineMode && currentUser != null && !isConfirmedOwner
        ToyaSyncInfoBottomSheet(
            syncState = syncState,
            isOfflineLocalMode = isOfflineMode,
            onDismiss = { showSyncInfoSheet = false },
            onSyncNow = {
                currentUserId?.let { uid ->
                    viewModel.syncToCloud(context, uid)
                }
            },
            onForcePushAll = if (!isOfflineMode && currentUserId != null) {
                {
                    viewModel.forcePushAllLocalToCloud(context, currentUserId)
                }
            } else {
                null
            },
            onConnectGoogleAccount = if (isOfflineMode) {
                {
                    GoogleSignInHelper.signIn(
                        context = context,
                        credentialManager = effectiveCredentialManager,
                        coroutineScope = coroutineScope,
                        onLoadingChange = {},
                        onSuccess = onGoogleLinked,
                        onError = { msg -> viewModel.showSnackbar(msg) }
                    )
                }
            } else {
                null
            },
            onNavigateToSettings = if (!isKaryawan) {
                {
                    showSyncInfoSheet = false
                    onNavigateToSettings()
                }
            } else {
                null
            },
            onSwitchToStaffWaiting = if (canSwitchToStaffWaiting) {
                {
                    showSyncInfoSheet = false
                    viewModel.switchToStaffWaitingMode()
                }
            } else {
                null
            }
        )
    }

    if (showDepotProfileSheet) {
        val isOwnerProfile = !isKaryawan && depotProfile.isOwnerRole()
        DepotProfileEditSheet(
            profile = depotProfile,
            isOwner = isOwnerProfile,
            isSaving = isBusyAction,
            onDismiss = { showDepotProfileSheet = false },
            onSave = { owner, depot, phone, addr, footer ->
                viewModel.saveDepotProfile(
                    ownerName = owner,
                    depotName = depot,
                    phoneNumber = phone,
                    address = addr,
                    receiptFooter = footer,
                    onComplete = { ok ->
                        if (ok) {
                            showDepotProfileSheet = false
                        }
                    }
                )
            }
        )
    }
}
