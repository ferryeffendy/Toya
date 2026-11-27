package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.DepotQuickFillDialog
import com.example.ui.components.LaporanAgingCard
import com.example.ui.components.LaporanExportCard
import com.example.ui.components.LaporanFinancialOverviewSection
import com.example.ui.components.LaporanHeroProfitCard
import com.example.ui.components.LaporanMonthlyProjectionCard
import com.example.ui.components.LaporanPaymentReconciliationCard
import com.example.ui.components.LaporanPeriodFilterCard
import com.example.ui.components.LaporanProductBreakdownCard
import com.example.ui.components.LaporanSalesRankingCard
import com.example.ui.components.LaporanTrendChartCard
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.laporanDetailTabsSection
import com.example.ui.icons.Add
import com.example.ui.icons.Analytics
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.ReceiptLong
import com.example.ui.icons.Timeline
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanDetailFilterHelper
import com.example.util.LaporanTxStatusFilter
import com.example.util.RankingSortMode
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.LaporanPeriode
import com.example.viewmodel.LaporanUiComputedState
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Calendar

private enum class LaporanSectionTab {
    RINGKASAN,
    ANALITIK,
    RINCIAN
}

/**
 * Layar Laporan Keuangan pemilik depot TOYA bertema Pure Azure & Leaf dengan struktur
 * Ringkasan Bento + Sub-Tab (Ringkasan, Analitik, Rincian):
 * - Header persisten: Filter Periode ringkas & Kartu Hero Laba Bersih putih Pure Azure
 * - Tab Ringkasan: Bento kas masuk/beban, rekap tunai/transfer, proyeksi akhir bulan, & panel ekspor
 * - Tab Analitik: Grafik tren kas, penjualan per produk, umur piutang kasbon, & peringkat wilayah/kurir
 * - Tab Rincian: Daftar transaksi, pelunasan kasbon, & pengeluaran lengkap dengan pencarian & filter
 */
@Composable
fun LaporanScreen(
    viewModel: ToyaViewModel,
    laporanViewModel: LaporanViewModel,
    pelangganViewModel: PelangganViewModel,
    transaksiViewModel: TransaksiViewModel,
    transaksiList: List<TransaksiDetail> = emptyList(),
    pengeluaranList: List<Pengeluaran> = emptyList(),
    onBack: () -> Unit = { viewModel.navigateTo(ToyaScreen.DASHBOARD) },
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    val allTransactionsFromVm by laporanViewModel.allTransaksi.collectAsStateWithLifecycle()
    val allPengeluaranFromVm by laporanViewModel.scopedPengeluaran.collectAsStateWithLifecycle()
    val allKasbonLogs by laporanViewModel.allKasbonLogs.collectAsStateWithLifecycle()
    val allPelanggan by laporanViewModel.allPelanggan.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    var showQuickFillForPdf by remember { mutableStateOf(false) }

    val rawTransaksiList = if (transaksiList.isNotEmpty()) transaksiList else allTransactionsFromVm
    val effectiveTransaksiList = remember(rawTransaksiList) {
        rawTransaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }
    val effectivePengeluaranList = if (pengeluaranList.isNotEmpty()) pengeluaranList else allPengeluaranFromVm

    val selectedPeriode by laporanViewModel.laporanPeriode.collectAsStateWithLifecycle()
    var isCustomDateRange by remember { mutableStateOf(false) }
    var customStartMillis by remember { mutableLongStateOf(FormatUtils.getStartOfMonth()) }
    var customEndMillis by remember { mutableLongStateOf(FormatUtils.getEndOfDay()) }

    var activeSectionTab by rememberSaveable { mutableStateOf(LaporanSectionTab.RINGKASAN) }
    var isSummaryMode by remember { mutableStateOf(false) }
    var detailTabIndex by remember { mutableIntStateOf(0) }
    var rankingTabIndex by remember { mutableIntStateOf(0) }
    var showAllRanking by remember { mutableStateOf(false) }
    var rankingSortMode by remember { mutableStateOf(RankingSortMode.GALON) }
    var showAllDetails by remember { mutableStateOf(false) }

    var txSearchQuery by remember { mutableStateOf("") }
    var txStatusFilter by remember { mutableStateOf(LaporanTxStatusFilter.SEMUA) }
    var pelunasanSearchQuery by remember { mutableStateOf("") }
    var expSearchQuery by remember { mutableStateOf("") }
    var expCategoryFilter by remember { mutableStateOf("Semua") }

    val zoneId = remember { ZoneId.systemDefault() }
    val currentLocalDate = remember(zoneId) { LocalDate.now(zoneId) }
    val nowMillis = remember(currentLocalDate) { System.currentTimeMillis() }
    val todayEnd = remember(currentLocalDate) { FormatUtils.getEndOfDay(nowMillis) }

    val (startTime, endTime) = remember(
        isCustomDateRange,
        customStartMillis,
        customEndMillis,
        selectedPeriode,
        currentLocalDate
    ) {
        if (isCustomDateRange) {
            Pair(customStartMillis, customEndMillis)
        } else {
            when (selectedPeriode) {
                LaporanPeriode.HARI_INI -> Pair(FormatUtils.getStartOfDay(nowMillis), todayEnd)
                LaporanPeriode.MINGGU_INI -> Pair(FormatUtils.getStartOfWeek(nowMillis), todayEnd)
                LaporanPeriode.BULAN_INI -> Pair(FormatUtils.getStartOfMonth(nowMillis), todayEnd)
                LaporanPeriode.TAHUN_INI -> Pair(FormatUtils.getStartOfYear(nowMillis), todayEnd)
                LaporanPeriode.SEMUA -> Pair(0L, todayEnd + 86_400_000L)
            }
        }
    }

    // Agregasi seluruh metrik keuangan di Dispatchers.Default agar UI bebas frame drop,
    // sembari mempertahankan hasil sebelumnya selama pergantian periode agar tidak berkedip.
    val computedState by produceState<LaporanUiComputedState?>(
        initialValue = null,
        effectiveTransaksiList,
        effectivePengeluaranList,
        allKasbonLogs,
        allPelanggan,
        startTime,
        endTime,
        selectedPeriode,
        isCustomDateRange,
        rankingSortMode,
        currentLocalDate
    ) {
        value = laporanViewModel.computeReportState(
            effectiveTransaksiList = effectiveTransaksiList,
            effectivePengeluaranList = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogs,
            allPelanggan = allPelanggan,
            startTime = startTime,
            endTime = endTime,
            selectedPeriode = selectedPeriode,
            isCustomDateRange = isCustomDateRange,
            rankingSortMode = rankingSortMode,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
    }

    val currentYm = YearMonth.from(currentLocalDate)
    val daysInMonth = currentYm.lengthOfMonth().coerceAtLeast(1)
    val currentDay = currentLocalDate.dayOfMonth.coerceIn(1, daysInMonth)
    val showMonthlyComparison = !isCustomDateRange && selectedPeriode == LaporanPeriode.BULAN_INI

    val toyaColors = MaterialTheme.toyaColors
    val profitColor = toyaColors.success
    val lossColor = toyaColors.danger

    val periodRangeLabel = if (!isCustomDateRange && selectedPeriode == LaporanPeriode.SEMUA) {
        stringResource(R.string.laporan_all_time)
    } else {
        stringResource(
            R.string.pengeluaran_date_range_fmt,
            FormatUtils.formatDateUi(startTime),
            FormatUtils.formatDateUi(endTime)
        )
    }

    fun openCustomDateRangePicker() {
        val startCal = Calendar.getInstance().apply { timeInMillis = customStartMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedStartCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val pickedStart = pickedStartCal.timeInMillis
                val endCal = Calendar.getInstance().apply { timeInMillis = customEndMillis }
                DatePickerDialog(
                    context,
                    { _, endYear, endMonth, endDay ->
                        val pickedEndCal = Calendar.getInstance().apply {
                            set(endYear, endMonth, endDay, 23, 59, 59)
                            set(Calendar.MILLISECOND, 999)
                        }
                        val pickedEnd = pickedEndCal.timeInMillis
                        val rawMin = minOf(pickedStart, pickedEnd)
                        val rawMax = maxOf(pickedStart, pickedEnd)
                        customStartMillis = FormatUtils.getStartOfDay(rawMin)
                        customEndMillis = FormatUtils.getEndOfDay(rawMax)
                        isCustomDateRange = true
                        showAllDetails = false
                    },
                    endCal.get(Calendar.YEAR),
                    endCal.get(Calendar.MONTH),
                    endCal.get(Calendar.DAY_OF_MONTH)
                ).apply {
                    setTitle(context.getString(R.string.date_picker_end_title))
                    show()
                }
            },
            startCal.get(Calendar.YEAR),
            startCal.get(Calendar.MONTH),
            startCal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            setTitle(context.getString(R.string.date_picker_start_title))
            show()
        }
    }

    fun launchPdfExport(activeProfile: DepotProfile, state: LaporanUiComputedState) {
        laporanViewModel.exportLaporanPdf(
            context = context,
            activeProfile = activeProfile,
            state = state,
            effectiveTransaksiList = effectiveTransaksiList,
            allKasbonLogs = allKasbonLogs,
            periodRangeLabel = periodRangeLabel,
            isSummaryMode = isSummaryMode
        )
    }

    fun shareSummaryAsText(state: LaporanUiComputedState) {
        laporanViewModel.shareLaporanSummaryText(
            context = context,
            depotProfile = depotProfile,
            state = state,
            periodRangeLabel = periodRangeLabel
        )
    }

    val isWaitingInitialLoad = computedState == null ||
        (!isInitialDataLoaded && rawTransaksiList.isEmpty() && effectivePengeluaranList.isEmpty() && allKasbonLogs.isEmpty())

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= ToyaBreakpoint.compactMax
        SkeletonCrossfadeContainer(
            isLoading = isWaitingInitialLoad,
            skeletonContent = {
                ListCardSkeletonColumn(
                    itemCount = 4,
                    message = stringResource(R.string.laporan_loading),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                        .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = ToyaSpacing.md)
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
        ) {
            val activeState = computedState ?: return@SkeletonCrossfadeContainer
            val summary = activeState.summary
            val filteredTxResult = remember(summary.filteredTx, txStatusFilter, txSearchQuery) {
                LaporanDetailFilterHelper.filterTransaksiDetails(
                    items = summary.filteredTx,
                    statusFilter = txStatusFilter,
                    query = txSearchQuery
                )
            }
            val filteredLogsResult = remember(summary.filteredKasbonLogs, pelunasanSearchQuery) {
                LaporanDetailFilterHelper.filterKasbonLogs(
                    items = summary.filteredKasbonLogs,
                    query = pelunasanSearchQuery
                )
            }
            val filteredExpResult = remember(summary.filteredExp, expCategoryFilter, expSearchQuery) {
                LaporanDetailFilterHelper.filterPengeluaran(
                    items = summary.filteredExp,
                    selectedCategory = expCategoryFilter,
                    query = expSearchQuery
                )
            }
            val hasProductCard = summary.productBreakdown.isNotEmpty()
            val hasTrendCard = summary.trendPoints.size >= 2
            val hasAgingCard = activeState.kasbonAgingSummary.totalActiveReceivable > 0.0 ||
                activeState.kasbonAgingSummary.totalActiveNotes > 0
            val hasProjectionCard = showMonthlyComparison && summary.hasPeriodActivity
            val totalDetailRecords = summary.filteredTx.size + summary.filteredKasbonLogs.size + summary.filteredExp.size

            fun tapFilterTransactions(query: String) {
                activeSectionTab = LaporanSectionTab.RINCIAN
                detailTabIndex = 0
                txSearchQuery = query
                txStatusFilter = LaporanTxStatusFilter.SEMUA
                showAllDetails = false
                coroutineScope.launch {
                    // Indeks 3 = laporan_detail_tabs_header di bawah Filter, Hero, & Sub-Tab Utama
                    gridState.animateScrollToItem(3)
                }
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(if (isWide) 2 else 1),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("laporan_screen"),
                contentPadding = PaddingValues(
                    start = ToyaSpacing.pageHorizontal,
                    end = ToyaSpacing.pageHorizontal,
                    top = ToyaSpacing.sm,
                    bottom = ToyaSpacing.listBottom
                ),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Bar Filter Periode Laporan (Ringkas Above-the-Fold)
                item(key = "laporan_period_filter", span = { GridItemSpan(maxLineSpan) }) {
                    LaporanPeriodFilterCard(
                        selectedPeriode = selectedPeriode,
                        isCustomDateRange = isCustomDateRange,
                        periodRangeLabel = periodRangeLabel,
                        summary = summary,
                        depotProfile = depotProfile,
                        onSelectPeriode = { filter ->
                            isCustomDateRange = false
                            laporanViewModel.setLaporanPeriode(filter)
                            showAllDetails = false
                        },
                        onOpenCustomCalendar = { openCustomDateRangePicker() }
                    )
                }

                if (!summary.hasPeriodActivity) {
                    item(key = "laporan_empty_state", span = { GridItemSpan(maxLineSpan) }) {
                        ToyaEmptyState(
                            emptyType = ToyaEmptyType.LAPORAN,
                            title = stringResource(R.string.laporan_empty_title),
                            subtitle = stringResource(R.string.laporan_empty_subtitle),
                            primaryActionLabel = stringResource(R.string.tx_history_cta_record),
                            primaryActionIcon = IconixtoIcons.Linear.Add,
                            primaryActionTestTag = "btn_laporan_empty_catat_transaksi",
                            onPrimaryAction = {
                                transaksiViewModel.setTransaksiTab(0)
                                viewModel.navigateTo(ToyaScreen.TRANSAKSI)
                            }
                        )
                    }
                } else {
                    // 2. Hero Card Laba Bersih Putih Pure Azure + Pintasan Bagikan
                    item(key = "laporan_hero_profit", span = { GridItemSpan(maxLineSpan) }) {
                        LaporanHeroProfitCard(
                            summary = summary,
                            prevComparison = activeState.prevComparison,
                            profitColor = profitColor,
                            lossColor = lossColor,
                            onQuickShare = { shareSummaryAsText(activeState) }
                        )
                    }

                    // 3. Sub-Tab Utama Laporan: Ringkasan | Analitik | Rincian
                    item(key = "laporan_section_tabs", span = { GridItemSpan(maxLineSpan) }) {
                        val ringkasanLabel = stringResource(R.string.laporan_section_ringkasan)
                        val analitikLabel = stringResource(R.string.laporan_section_analitik)
                        val rincianLabel = stringResource(R.string.laporan_section_rincian)
                        val sectionTabs = remember(ringkasanLabel, analitikLabel, rincianLabel, totalDetailRecords) {
                            listOf(
                                ToyaTabPillItem(
                                    label = ringkasanLabel,
                                    testTag = "tab_laporan_section_ringkasan",
                                    icon = IconixtoIcons.Linear.Analytics,
                                    selectedIcon = IconixtoIcons.Linear.Analytics
                                ),
                                ToyaTabPillItem(
                                    label = analitikLabel,
                                    testTag = "tab_laporan_section_analitik",
                                    icon = IconixtoIcons.Linear.Timeline,
                                    selectedIcon = IconixtoIcons.Linear.Timeline
                                ),
                                ToyaTabPillItem(
                                    label = rincianLabel,
                                    badgeCount = if (totalDetailRecords > 0) totalDetailRecords else null,
                                    testTag = "tab_laporan_section_rincian",
                                    icon = IconixtoIcons.Linear.ReceiptLong,
                                    selectedIcon = IconixtoIcons.Linear.ReceiptLong
                                )
                            )
                        }
                        ToyaAdaptiveTabPillRow(
                            items = sectionTabs,
                            selectedIndex = activeSectionTab.ordinal,
                            onSelect = { idx ->
                                activeSectionTab = LaporanSectionTab.entries.getOrElse(idx) { LaporanSectionTab.RINGKASAN }
                            },
                            horizontalPadding = 0.dp
                        )
                    }

                    when (activeSectionTab) {
                        LaporanSectionTab.RINGKASAN -> {
                            // Bento Grid & Rincian Beban/Kasbon
                            item(
                                key = "laporan_financial_overview",
                                span = { GridItemSpan(if (isWide) 1 else maxLineSpan) }
                            ) {
                                LaporanFinancialOverviewSection(
                                    summary = summary,
                                    monthlyComparison = activeState.monthlyComparison,
                                    showMonthlyComparison = showMonthlyComparison,
                                    profitColor = profitColor,
                                    lossColor = lossColor
                                )
                            }

                            // Rekonsiliasi Tunai/Transfer & Proporsi Kategori Pengeluaran
                            item(
                                key = "laporan_payment_reconciliation",
                                span = { GridItemSpan(if (isWide) 1 else maxLineSpan) }
                            ) {
                                LaporanPaymentReconciliationCard(
                                    summary = summary,
                                    profitColor = profitColor,
                                    lossColor = lossColor
                                )
                            }

                            // Proyeksi Akhir Bulan (Mode Bulanan)
                            if (hasProjectionCard) {
                                item(
                                    key = "laporan_monthly_projection",
                                    span = { GridItemSpan(if (isWide) 1 else maxLineSpan) }
                                ) {
                                    LaporanMonthlyProjectionCard(
                                        monthlyProjection = activeState.monthlyProjection,
                                        currentDay = currentDay,
                                        daysInMonth = daysInMonth,
                                        profitColor = profitColor,
                                        lossColor = lossColor
                                    )
                                }
                            }

                            // Panel Ekspor PDF, Excel/CSV, & Bagikan Ringkasan Teks
                            item(
                                key = "laporan_export_panel",
                                span = { GridItemSpan(if (isWide && hasProjectionCard) 1 else maxLineSpan) }
                            ) {
                                LaporanExportCard(
                                    isSummaryMode = isSummaryMode,
                                    onSummaryModeChange = { isSummaryMode = it },
                                    onExportPdf = {
                                        if (!isKaryawan && depotProfile.isOwnerRole() && !depotProfile.hasConfiguredDepotName()) {
                                            showQuickFillForPdf = true
                                        } else {
                                            launchPdfExport(depotProfile, activeState)
                                        }
                                    },
                                    onExportCsv = {
                                        laporanViewModel.exportLaporanCsv(
                                            context = context,
                                            state = activeState,
                                            effectiveTransaksiList = effectiveTransaksiList,
                                            effectivePengeluaranList = effectivePengeluaranList,
                                            allKasbonLogs = allKasbonLogs,
                                            allPelanggan = allPelanggan,
                                            startTime = startTime,
                                            endTime = endTime,
                                            periodRangeLabel = periodRangeLabel
                                        )
                                    },
                                    onShareSummaryText = { shareSummaryAsText(activeState) }
                                )
                            }
                        }

                        LaporanSectionTab.ANALITIK -> {
                            // Grafik Tren Arus Kas Harian/Bulanan
                            if (hasTrendCard) {
                                item(
                                    key = "laporan_trend_chart",
                                    span = { GridItemSpan(if (isWide && hasProductCard) 1 else maxLineSpan) }
                                ) {
                                    LaporanTrendChartCard(
                                        trendPoints = summary.trendPoints,
                                        isMonthly = summary.isMonthlyTrendGranularity,
                                        profitColor = profitColor,
                                        lossColor = lossColor
                                    )
                                }
                            }

                            // Volume & Omzet per Produk (Tap-to-Filter ke Tab Rincian -> Transaksi)
                            if (hasProductCard) {
                                item(
                                    key = "laporan_product_breakdown",
                                    span = { GridItemSpan(if (isWide && hasTrendCard) 1 else maxLineSpan) }
                                ) {
                                    LaporanProductBreakdownCard(
                                        products = summary.productBreakdown,
                                        onProductClick = { product -> tapFilterTransactions(product.namaProduk) }
                                    )
                                }
                            }

                            // Kesehatan Umur Piutang Kasbon Aktif
                            if (hasAgingCard) {
                                item(
                                    key = "laporan_kasbon_aging",
                                    span = { GridItemSpan(if (isWide) 1 else maxLineSpan) }
                                ) {
                                    LaporanAgingCard(
                                        agingSummary = activeState.kasbonAgingSummary,
                                        onOpenKasbonCustomers = {
                                            pelangganViewModel.setPelangganTab(1)
                                            viewModel.navigateTo(ToyaScreen.PELANGGAN)
                                        }
                                    )
                                }
                            }

                            // Peringkat Penjualan per Wilayah & Kurir (Tap-to-Filter ke Tab Rincian -> Transaksi)
                            val hasRankingEntries = activeState.rankedDesaEntries.isNotEmpty() || activeState.rankedKurirEntries.isNotEmpty()
                            if (hasRankingEntries) {
                                item(
                                    key = "laporan_sales_ranking",
                                    span = { GridItemSpan(if (isWide && hasAgingCard) 1 else maxLineSpan) }
                                ) {
                                    LaporanSalesRankingCard(
                                        rankingTabIndex = rankingTabIndex,
                                        onSelectRankingTab = { tab ->
                                            rankingTabIndex = tab
                                            showAllRanking = false
                                        },
                                        rankingSortMode = rankingSortMode,
                                        onSelectSortMode = { rankingSortMode = it },
                                        showAllRanking = showAllRanking,
                                        onToggleShowAll = { showAllRanking = !showAllRanking },
                                        rankedDesaEntries = activeState.rankedDesaEntries,
                                        rankedKurirEntries = activeState.rankedKurirEntries,
                                        onEntryClick = { entry -> tapFilterTransactions(entry.title) }
                                    )
                                }
                            }

                            if (!hasTrendCard && !hasProductCard && !hasAgingCard && !hasRankingEntries) {
                                item(key = "laporan_analitik_empty", span = { GridItemSpan(maxLineSpan) }) {
                                    ToyaEmptyState(
                                        emptyType = ToyaEmptyType.LAPORAN,
                                        compact = true,
                                        title = stringResource(R.string.laporan_analitik_empty_title),
                                        subtitle = stringResource(R.string.laporan_analitik_empty_subtitle)
                                    )
                                }
                            }
                        }

                        LaporanSectionTab.RINCIAN -> {
                            // Rincian Transaksi, Pelunasan Kasbon, & Pengeluaran (3 Tab + Filter & Search)
                            val receiptTitle = context.getString(R.string.receipt_sale_title)
                            laporanDetailTabsSection(
                                summary = summary,
                                detailTabIndex = detailTabIndex,
                                onSelectDetailTab = { idx ->
                                    detailTabIndex = idx
                                    showAllDetails = false
                                },
                                txSearchQuery = txSearchQuery,
                                onTxSearchChange = {
                                    txSearchQuery = it
                                    showAllDetails = false
                                },
                                txStatusFilter = txStatusFilter,
                                onTxStatusFilterChange = {
                                    txStatusFilter = it
                                    showAllDetails = false
                                },
                                pelunasanSearchQuery = pelunasanSearchQuery,
                                onPelunasanSearchChange = {
                                    pelunasanSearchQuery = it
                                    showAllDetails = false
                                },
                                expSearchQuery = expSearchQuery,
                                onExpSearchChange = {
                                    expSearchQuery = it
                                    showAllDetails = false
                                },
                                expCategoryFilter = expCategoryFilter,
                                onExpCategoryFilterChange = {
                                    expCategoryFilter = it
                                    showAllDetails = false
                                },
                                showAllDetails = showAllDetails,
                                onToggleShowAllDetails = { showAllDetails = !showAllDetails },
                                profitColor = profitColor,
                                lossColor = lossColor,
                                precomputedFilteredTx = filteredTxResult,
                                precomputedFilteredLogs = filteredLogsResult,
                                precomputedFilteredExp = filteredExpResult,
                                onOpenTxReceipt = { item ->
                                    val cKasbon = item.pelanggan?.sisa_kasbon ?: item.transaksi.remainingKasbonAmount()
                                    val receiptText = ToyaReceiptHelper.generateSaleReceipt(item, cKasbon, depotProfile)
                                    transaksiViewModel.showReceiptDialog(
                                        ActiveReceiptDialog(
                                            title = receiptTitle,
                                            receiptText = receiptText,
                                            customerPhone = item.pelanggan?.no_hp,
                                            data = item,
                                            receiptBuilder = { profile ->
                                                ToyaReceiptHelper.generateSaleReceipt(item, cKasbon, profile)
                                            }
                                        )
                                    )
                                },
                                onShareTxWhatsApp = { item ->
                                    val cKasbon = item.pelanggan?.sisa_kasbon ?: item.transaksi.remainingKasbonAmount()
                                    val receiptText = ToyaReceiptHelper.generateSaleReceipt(item, cKasbon, depotProfile)
                                    ToyaReceiptHelper.shareReceiptText(
                                        context = context,
                                        text = receiptText,
                                        phoneNumber = item.pelanggan?.no_hp,
                                        depotName = depotProfile.effectiveDepotName()
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val currentState = computedState
    if (showQuickFillForPdf && currentState != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = { showQuickFillForPdf = false },
            onSaveAndContinue = { name, addr, phone ->
                showQuickFillForPdf = false
                viewModel.quickSaveDepotProfile(name, addr, phone) { updated ->
                    launchPdfExport(updated, currentState)
                }
            },
            onSkip = {
                showQuickFillForPdf = false
                launchPdfExport(depotProfile, currentState)
            }
        )
    }
}
