package com.example.ui.screens

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.ui.components.DepotQuickFillDialog
import com.example.ui.components.LaporanAgingCard
import com.example.ui.components.LaporanExportCard
import com.example.ui.components.LaporanFinancialInsightCard
import com.example.ui.components.LaporanFinancialOverviewSection
import com.example.ui.components.LaporanMonthlyProjectionCard
import com.example.ui.components.LaporanPaymentReconciliationCard
import com.example.ui.components.LaporanProductBreakdownCard
import com.example.ui.components.LaporanSalesRankingCard
import com.example.ui.components.LaporanTrendChartCard
import com.example.ui.components.ToyaDateRangePickerDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.util.FormatUtils
import com.example.util.RankingSortMode
import com.example.viewmodel.LaporanUiComputedState

internal enum class LaporanSectionTab {
    RINGKASAN,
    ANALITIK,
    RINCIAN
}

internal fun LazyGridScope.laporanRingkasanSectionItems(
    isWide: Boolean,
    activeState: LaporanUiComputedState,
    periodRangeLabel: String,
    showMonthlyComparison: Boolean,
    hasProjectionCard: Boolean,
    currentDay: Int,
    daysInMonth: Int,
    profitColor: Color,
    lossColor: Color,
    isSummaryMode: Boolean,
    onSummaryModeChange: (Boolean) -> Unit,
    onOpenOperationalExpenses: () -> Unit,
    onOpenKasbonReceivables: () -> Unit,
    onOpenKasbonPayments: () -> Unit,
    onOpenKasbonCustomers: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onShareSummaryText: () -> Unit
) {
    val summary = activeState.summary

    // Wawasan Keuangan Otomatis Berbasis Data Riil Periode Aktif
    item(
        key = "laporan_financial_insights",
        span = { GridItemSpan(maxLineSpan) }
    ) {
        LaporanFinancialInsightCard(
            activeState = activeState,
            profitColor = profitColor,
            lossColor = lossColor,
            onOpenExpenses = onOpenOperationalExpenses,
            onOpenKasbonTransactions = onOpenKasbonReceivables,
            onOpenKasbonCustomers = onOpenKasbonCustomers,
            onOpenAnalytics = onOpenAnalytics
        )
    }

    // Bento Grid & Rincian Beban/Kasbon (dengan Pintasan Drill-Down ke Rincian)
    item(
        key = "laporan_financial_overview",
        span = { GridItemSpan(if (isWide) 1 else maxLineSpan) }
    ) {
        LaporanFinancialOverviewSection(
            summary = summary,
            monthlyComparison = activeState.monthlyComparison,
            showMonthlyComparison = showMonthlyComparison,
            profitColor = profitColor,
            lossColor = lossColor,
            onOpenOperationalExpenses = onOpenOperationalExpenses,
            onOpenKasbonReceivables = onOpenKasbonReceivables,
            onOpenKasbonPayments = onOpenKasbonPayments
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
            onSummaryModeChange = onSummaryModeChange,
            onExportPdf = onExportPdf,
            onExportCsv = onExportCsv,
            onShareSummaryText = onShareSummaryText,
            periodRangeLabel = periodRangeLabel
        )
    }
}

internal fun LazyGridScope.laporanAnalitikSectionItems(
    isWide: Boolean,
    activeState: LaporanUiComputedState,
    hasTrendCard: Boolean,
    hasProductCard: Boolean,
    hasAgingCard: Boolean,
    profitColor: Color,
    lossColor: Color,
    rankingTabIndex: Int,
    onSelectRankingTab: (Int) -> Unit,
    rankingSortMode: RankingSortMode,
    onSelectSortMode: (RankingSortMode) -> Unit,
    showAllRanking: Boolean,
    onToggleShowAllRanking: () -> Unit,
    onTapFilterTransactions: (String) -> Unit,
    onOpenKasbonCustomers: () -> Unit
) {
    val summary = activeState.summary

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
                onProductClick = { product -> onTapFilterTransactions(product.namaProduk) }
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
                onOpenKasbonCustomers = onOpenKasbonCustomers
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
                onSelectRankingTab = onSelectRankingTab,
                rankingSortMode = rankingSortMode,
                onSelectSortMode = onSelectSortMode,
                showAllRanking = showAllRanking,
                onToggleShowAll = onToggleShowAllRanking,
                rankedDesaEntries = activeState.rankedDesaEntries,
                rankedKurirEntries = activeState.rankedKurirEntries,
                onEntryClick = { entry -> onTapFilterTransactions(entry.title) }
            )
        }
    }

    if (!hasTrendCard && !hasProductCard && !hasAgingCard && !hasRankingEntries) {
        item(key = "laporan_analitik_empty", span = { GridItemSpan(maxLineSpan) }) {
            ToyaEmptyState(
                emptyType = ToyaEmptyType.LAPORAN,
                compact = true,
                title = stringResource(R.string.laporan_analitik_empty_title)
            )
        }
    }
}

@Composable
internal fun LaporanScreenDialogsHost(
    showDateRangePicker: Boolean,
    customStartMillis: Long,
    customEndMillis: Long,
    onDateRangeApplied: (Long, Long) -> Unit,
    onDismissDateRangePicker: () -> Unit,
    showQuickFillForPdf: Boolean,
    computedState: LaporanUiComputedState?,
    depotProfile: DepotProfile,
    onDismissQuickFill: () -> Unit,
    onSaveQuickFillAndExport: (String, String, String, LaporanUiComputedState) -> Unit,
    onSkipQuickFillAndExport: (DepotProfile, LaporanUiComputedState) -> Unit
) {
    if (showDateRangePicker) {
        ToyaDateRangePickerDialog(
            initialStartMillis = customStartMillis,
            initialEndMillis = customEndMillis,
            onRangeSelected = { pickedStart, pickedEnd ->
                val resolvedStart = FormatUtils.getStartOfDay(minOf(pickedStart, pickedEnd))
                val resolvedEnd = FormatUtils.getEndOfDay(maxOf(pickedStart, pickedEnd))
                onDateRangeApplied(resolvedStart, resolvedEnd)
            },
            onDismiss = onDismissDateRangePicker
        )
    }

    if (showQuickFillForPdf && computedState != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = onDismissQuickFill,
            onSaveAndContinue = { name, addr, phone ->
                onSaveQuickFillAndExport(name, addr, phone, computedState)
            },
            onSkip = {
                onSkipQuickFillAndExport(depotProfile, computedState)
            }
        )
    }
}
