package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.components.BentoOperationalSection
import com.example.ui.components.BentoPiutangAndJadwalRow
import com.example.ui.components.BentoTodayFinancialHeroCard
import com.example.ui.components.DashboardDepotReminderCard
import com.example.ui.components.DashboardSkeletonContent
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaGlobalSyncErrorBanner
import com.example.ui.components.WaveHeader
import com.example.ui.components.resolveDashboardTdsSnapshot
import com.example.ui.components.toyaAmbientWaterGlow
import com.example.ui.icons.Block
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.SyncConnectionStatus
import com.example.viewmodel.DashboardSummaryUiState
import com.example.viewmodel.LaporanPeriode
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

/**
 * Layar Beranda TOYA — Tata Letak 4 Seksi Bersih (Single-Screen Dashboard):
 * 1. WaveHeader (kartu kapsul putih mengambang: logo + nama depot + tanggal + status Sync + Bantuan + Pengaturan)
 * 2. Kartu Ringkasan Hari Ini (Laba Bersih + Kas Masuk + Pil Tren 7 Hari + Sparkline Bezier Interaktif)
 * 3. Seksi Perlu Perhatian 2 Kolom Seimbang (Kasbon Aktif & Isi Ulang)
 * 4. Seksi Kondisi Air (Meteran TDS + Status & Rejeksi + Tombol Cepat Catat TDS + Bilah Kualitas Air)
 * 5. Seksi Operasional Depot 3 Kolom Horizontal (Produk, Kurir, Rawat RO)
 * Aksi Kasir utama kini terpusat pada tombol bundar biru menonjol di tengah FloatingBottomNav.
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
    onNavigateToHelp: () -> Unit = { viewModel.navigateTo(ToyaScreen.HELP_CENTER) },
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
    val latestTdsPoint by perawatanViewModel.latestTdsPoint.collectAsStateWithLifecycle()
    val crmContactedTimestamps by pelangganViewModel.crmContactedTimestamps.collectAsStateWithLifecycle()
    val scopedPelangganUiModelsFromVm by pelangganViewModel.scopedPelangganUiModels.collectAsStateWithLifecycle()
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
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
        rememberDashboardOverrideSummaryState(
            viewModel = viewModel,
            transaksiViewModel = transaksiViewModel,
            pelangganViewModel = pelangganViewModel,
            laporanViewModel = laporanViewModel,
            transaksiList = transaksiList,
            pelangganList = pelangganList,
            pengeluaranList = pengeluaranList,
            pelangganUiModels = pelangganUiModels,
            scopedPelangganUiModelsFromVm = scopedPelangganUiModelsFromVm,
            isKaryawan = isKaryawan,
            activeKaryawan = activeKaryawan,
            currentDateTick = currentDateTick
        )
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

    // Snapshot TDS terbaru untuk Horizontal TDS Meter Bar
    val tdsSnapshot = remember(latestTdsPoint) {
        resolveDashboardTdsSnapshot(latestTdsPoint = latestTdsPoint)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fontScale = density.fontScale
        val isTwoColumnDashboard = maxWidth >= ToyaBreakpoint.mediumMax
        val dashboardMaxWidth = if (isTwoColumnDashboard) {
            ToyaBreakpoint.contentMaxWidth
        } else {
            ToyaBreakpoint.sheetMaxWidth
        }
        val isUltraCompact = maxHeight < 540.dp
        val isCompactScreen = !isTwoColumnDashboard &&
            (isUltraCompact || maxHeight < 600.dp || maxWidth < 360.dp || fontScale >= 1.15f)

        val currentFirebaseUser = remember(syncState.status, syncState.failedCount, isOfflineMode) {
            runCatching { Firebase.auth.currentUser }.getOrNull()
        }
        val hasRevokedBanner = syncState.status == SyncConnectionStatus.REVOKED
        val hasSyncErrorBanner = !isOfflineMode &&
            (syncState.status == SyncConnectionStatus.ERROR || syncState.failedCount > 0) &&
            currentFirebaseUser != null
        val hasDepotReminder = !isKaryawan && depotProfile.isOwnerRole() && !depotProfile.hasConfiguredDepotName()
        val hasTopAlerts = hasRevokedBanner || hasSyncErrorBanner || hasDepotReminder

        val todayDateText = remember(currentDateTick) { FormatUtils.formatHeaderDate() }
        val hasHeaderMaintenanceDot = !isKaryawan && perawatanRemindersFromVm.isNotEmpty()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .toyaAmbientWaterGlow(
                    topYFraction = 0.06f,
                    primaryLightAlpha = 0.08f,
                    primaryDarkAlpha = 0.14f,
                    cyanLightAlpha = 0.055f,
                    cyanDarkAlpha = 0.09f
                )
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
                maxContentWidth = dashboardMaxWidth,
                dateText = todayDateText,
                hasMaintenanceReminder = hasHeaderMaintenanceDot,
                onIdentityClick = if (!isKaryawan && depotProfile.isOwnerRole()) {
                    { showDepotProfileSheet = true }
                } else {
                    null
                },
                onHelpClick = onNavigateToHelp,
                showHelpBadge = !appPreferences.hasCompletedFirstRunTour
            )

            SkeletonCrossfadeContainer(
                isLoading = isInitialDashboardLoading,
                skeletonContent = {
                    DashboardSkeletonContent(
                        message = stringResource(R.string.skeleton_loading_dashboard),
                        isTwoColumn = isTwoColumnDashboard,
                        maxContentWidth = dashboardMaxWidth
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BoxWithConstraints(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val bodyHeight = maxHeight
                    val isCompactBody = isCompactScreen || (!isTwoColumnDashboard && bodyHeight < 525.dp)
                    val needsEmergencyScroll = hasTopAlerts ||
                        fontScale >= 1.15f ||
                        (!isTwoColumnDashboard && bodyHeight < 540.dp)
                    val isSpaciousVertical = !isCompactBody && !hasTopAlerts &&
                        (isTwoColumnDashboard || bodyHeight >= 615.dp || isKaryawan)
                    val sectionGap = when {
                        isCompactBody || hasTopAlerts -> 7.dp
                        bodyHeight >= 630.dp -> 14.dp
                        bodyHeight >= 605.dp -> 11.dp
                        else -> 7.dp
                    }

                    val scrollState = rememberScrollState()

                    val netProfitAmount = if (isKaryawan) karyawanMetrics.komisiHariIni else summaryState.todayLabaBersih
                    val revenueAmount = if (isKaryawan) karyawanMetrics.setoranTunaiHariIni else summaryState.todayKasMasuk
                    val todayGallons = if (isKaryawan) karyawanMetrics.galonHariIni else summaryState.todayGallons
                    val ordersCount = if (isKaryawan) karyawanMetrics.pesananHariIni else summaryState.todayOrderCount
                    val isProfitNegative = !isKaryawan && netProfitAmount < 0.0

                    val todayHeroSection: @Composable () -> Unit = {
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
                            isCompact = isCompactBody,
                            sevenDayTrend = summaryState.sevenDayTrend,
                            showSevenDayTray = !isKaryawan && !isUltraCompact && bodyHeight >= 460.dp,
                            isSpaciousVertical = isSpaciousVertical,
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
                    }

                    val piutangAndJadwalSection: @Composable () -> Unit = {
                        BentoPiutangAndJadwalRow(
                            totalPiutangAktif = summaryState.totalPiutangAktif,
                            kasbonCustomerCount = kasbonCustomerCount,
                            jadwalSummary = jadwalSummary,
                            isCompact = isCompactBody,
                            isSpaciousVertical = isSpaciousVertical,
                            onPiutangCardClick = {
                                pelangganViewModel.setPelangganTab(if (kasbonCustomerCount > 0) 1 else 0)
                                onNavigateToPelanggan()
                            },
                            onJadwalCardClick = {
                                pelangganViewModel.setPelangganTab(2)
                                onNavigateToPelanggan()
                            }
                        )
                    }

                    val tdsMeterSection: @Composable () -> Unit = {
                        if (!isKaryawan) {
                            BentoHorizontalTdsMeterCard(
                                snapshot = tdsSnapshot,
                                isKaryawan = false,
                                isCompact = isCompactBody,
                                isSpaciousVertical = isSpaciousVertical,
                                onBarClick = {
                                    perawatanViewModel.openPerawatanCekMembran()
                                },
                                onQuickInputClick = {
                                    showQuickTdsDialog = true
                                }
                            )
                        }
                    }

                    val operationalSection: @Composable () -> Unit = {
                        if (!isKaryawan) {
                            BentoOperationalSection(
                                produkCount = summaryState.produkCount,
                                activeKurirCount = summaryState.activeKurirCount,
                                perawatanReminders = perawatanRemindersFromVm,
                                isCompact = isCompactBody,
                                isSpaciousVertical = isSpaciousVertical,
                                onProdukClick = onNavigateToProduk,
                                onKurirClick = onNavigateToKurir,
                                onPerawatanClick = onNavigateToPerawatan
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = dashboardMaxWidth)
                            .fillMaxWidth()
                            .let { base ->
                                if (needsEmergencyScroll) base.verticalScroll(scrollState) else base
                            }
                            .padding(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = if (isCompactBody) 4.dp else if (isSpaciousVertical) 8.dp else 4.dp,
                                bottom = when {
                                    needsEmergencyScroll -> ToyaSpacing.listBottom
                                    isSpaciousVertical -> 10.dp
                                    else -> 4.dp
                                }
                            ),
                        verticalArrangement = Arrangement.spacedBy(sectionGap)
                    ) {
                        // Peringatan Kritis: Akses Dicabut, Sinkronisasi Gagal, atau Profil Depot Belum Diisi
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics { liveRegion = LiveRegionMode.Assertive }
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

                                if (hasSyncErrorBanner) {
                                    ToyaGlobalSyncErrorBanner(
                                        pendingCount = syncState.pendingCount,
                                        failedCount = syncState.failedCount,
                                        outerPadding = PaddingValues(0.dp),
                                        onRetry = {
                                            if (syncState.failedCount > 0) {
                                                viewModel.retryFailedSyncItems()
                                            } else {
                                                currentFirebaseUser?.uid?.let { uid ->
                                                    viewModel.syncToCloud(context, uid)
                                                }
                                            }
                                        },
                                        onOpenDetails = {
                                            if (onOpenSyncInfoSheet != null) {
                                                onOpenSyncInfoSheet()
                                            } else {
                                                showSyncInfoSheet = true
                                            }
                                        }
                                    )
                                }

                                if (hasDepotReminder) {
                                    DashboardDepotReminderCard(
                                        onSetupClick = { showDepotProfileSheet = true }
                                    )
                                }
                            }
                        }

                        if (isTwoColumnDashboard) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_bento_two_column"),
                                verticalArrangement = Arrangement.spacedBy(sectionGap)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (isKaryawan) {
                                        Column(
                                            modifier = Modifier.weight(1.05f),
                                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                                        ) {
                                            todayHeroSection()
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                                        ) {
                                            piutangAndJadwalSection()
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.weight(1.06f),
                                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                                        ) {
                                            todayHeroSection()
                                            piutangAndJadwalSection()
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                                        ) {
                                            tdsMeterSection()
                                            operationalSection()
                                        }
                                    }
                                }
                            }
                        } else {
                            // 1. Kartu Ringkasan Hari Ini (Laba Bersih + Kas Masuk + Pil Tren + Sparkline 7 Hari)
                            todayHeroSection()

                            // 2. Seksi Perlu Perhatian (Kasbon Aktif & Isi Ulang)
                            piutangAndJadwalSection()

                            // 3. Seksi Kondisi Air (Meteran TDS + Tombol Cepat Catat TDS + Bilah Kualitas Air)
                            tdsMeterSection()

                            // 4. Seksi Operasional Depot 3 Kolom Horizontal (Produk, Kurir, Rawat RO)
                            operationalSection()
                        }
                    }
                }
            }
        }
    }

    DashboardDialogsAndSheetsHost(
        showQuickTdsDialog = showQuickTdsDialog,
        onDismissQuickTdsDialog = { showQuickTdsDialog = false },
        showKaryawanSignOutDialog = showKaryawanSignOutDialog,
        onDismissKaryawanSignOutDialog = { showKaryawanSignOutDialog = false },
        showSyncInfoSheet = showSyncInfoSheet,
        onDismissSyncInfoSheet = { showSyncInfoSheet = false },
        showDepotProfileSheet = showDepotProfileSheet,
        onDismissDepotProfileSheet = { showDepotProfileSheet = false },
        isKaryawan = isKaryawan,
        isOfflineMode = isOfflineMode,
        isBusyAction = isBusyAction,
        tdsSnapshot = tdsSnapshot,
        syncState = syncState,
        depotProfile = depotProfile,
        onSignOut = onSignOut,
        onOpenSyncInfoSheet = onOpenSyncInfoSheet,
        onNavigateToSettings = onNavigateToSettings,
        onGoogleLinked = onGoogleLinked,
        context = context,
        haptic = haptic,
        effectiveCredentialManager = effectiveCredentialManager,
        coroutineScope = coroutineScope,
        viewModel = viewModel,
        perawatanViewModel = perawatanViewModel
    )
}
