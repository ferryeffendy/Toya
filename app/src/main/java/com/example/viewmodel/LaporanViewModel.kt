package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.entity.AiBusinessInsight
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.util.AiBusinessSummary
import com.example.util.AiBusinessSummaryBuilder
import com.example.util.ExportHelper
import com.example.util.KasbonAgingSummary
import com.example.util.LaporanAnalyticsHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.LaporanPeriodCompareKind
import com.example.util.LaporanPeriodSummary
import com.example.util.MonthlyComparisonSummary
import com.example.util.MonthlyProjectionSummary
import com.example.util.ParsedAiInsightResponse
import com.example.util.PdfExporter
import com.example.util.PreviousPeriodComparison
import com.example.util.RankingEntryUi
import com.example.util.RankingMetricsHelper
import com.example.util.RankingSortMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

enum class LaporanPeriode(val label: String) {
    HARI_INI("Hari Ini"),
    MINGGU_INI("Minggu Ini"),
    BULAN_INI("Bulan Ini"),
    TAHUN_INI("Tahun Ini"),
    SEMUA("Semua")
}

@Immutable
data class LaporanUiComputedState(
    val summary: LaporanPeriodSummary,
    val prevComparison: PreviousPeriodComparison,
    val monthlyComparison: MonthlyComparisonSummary,
    val monthlyProjection: MonthlyProjectionSummary,
    val kasbonAgingSummary: KasbonAgingSummary,
    val rankedDesaEntries: List<RankingEntryUi>,
    val rankedKurirEntries: List<RankingEntryUi>
)

@Immutable
data class LaporanAiInsightUiState(
    val isLoading: Boolean = false,
    val periodDays: Int = AiBusinessInsight.DEFAULT_PERIOD_DAYS,
    val summary: AiBusinessSummary? = null,
    val insight: ParsedAiInsightResponse? = null
)

/**
 * ViewModel domain Laporan Keuangan & Pengeluaran:
 * Mengelola filter periode laporan, kalkulasi laba rugi dan metrik perbandingan,
 * ringkasan insight bisnis dari [AiBusinessSummaryBuilder], pencatatan pengeluaran,
 * serta ekspor laporan PDF, CSV, dan ringkasan teks.
 */
class LaporanViewModel(
    application: Application,
    internal val sharedDeps: ToyaSharedDependencies = ToyaSharedDependencies(application)
) : AndroidViewModel(application) {

    private val repository get() = sharedDeps.repository

    val allPengeluaran: StateFlow<List<Pengeluaran>> = sharedDeps.allPengeluaran
    val allTransaksi: StateFlow<List<TransaksiDetail>> = sharedDeps.allTransaksi
    val allKasbonLogs: StateFlow<List<KasbonLog>> = sharedDeps.allKasbonLogs
    val allPelanggan: StateFlow<List<Pelanggan>> = sharedDeps.allPelanggan

    val scopedPengeluaran: StateFlow<List<Pengeluaran>> = combine(
        sharedDeps.allPengeluaran,
        sharedDeps.isKaryawan
    ) { list, karyawan ->
        if (karyawan) emptyList() else list
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _laporanPeriode = MutableStateFlow(LaporanPeriode.BULAN_INI)
    val laporanPeriode: StateFlow<LaporanPeriode> = _laporanPeriode.asStateFlow()

    fun setLaporanPeriode(periode: LaporanPeriode) {
        _laporanPeriode.value = periode
    }

    private val _aiInsightUiState = MutableStateFlow(LaporanAiInsightUiState())
    val aiInsightUiState: StateFlow<LaporanAiInsightUiState> = _aiInsightUiState.asStateFlow()

    fun getTotalPendapatanByDateRange(start: Long, end: Long) =
        repository.getTotalPendapatanByDateRange(start, end)

    /**
     * Menghitung seluruh metrik laba rugi, perbandingan periode, proyeksi bulanan, umur piutang,
     * dan peringkat penjualan pada [Dispatchers.Default].
     */
    suspend fun computeReportState(
        effectiveTransaksiList: List<TransaksiDetail>,
        effectivePengeluaranList: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan>,
        startTime: Long,
        endTime: Long,
        selectedPeriode: LaporanPeriode,
        isCustomDateRange: Boolean,
        rankingSortMode: RankingSortMode,
        nowMillis: Long,
        zoneId: ZoneId
    ): LaporanUiComputedState = withContext(Dispatchers.Default) {
        val initialCashMap = LaporanFinanceCalculator.computeInitialCashByTxId(
            allActiveTransaksi = effectiveTransaksiList,
            allKasbonLogs = allKasbonLogs
        )
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = effectiveTransaksiList,
            allPengeluaran = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogs,
            allPelanggan = allPelanggan,
            startTime = startTime,
            endTime = endTime,
            zoneId = zoneId,
            precomputedInitialCashByTxId = initialCashMap
        )
        val prevComparison = LaporanAnalyticsHelper.calculatePreviousPeriodComparison(
            allTransaksi = effectiveTransaksiList,
            allPengeluaran = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogs,
            startTime = startTime,
            endTime = endTime,
            periode = selectedPeriode,
            isCustomDateRange = isCustomDateRange,
            currentSummary = summary,
            nowMillis = nowMillis,
            zoneId = zoneId,
            precomputedInitialCashByTxId = initialCashMap
        )
        val monthlyComparison = LaporanFinanceCalculator.calculateMonthlyComparison(
            allTransaksi = effectiveTransaksiList,
            allPengeluaran = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogs,
            allPelanggan = allPelanggan,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        val monthlyProjection = LaporanFinanceCalculator.calculateMonthlyProjection(
            allTransaksi = effectiveTransaksiList,
            allPengeluaran = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogs,
            allPelanggan = allPelanggan,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        val kasbonAging = LaporanFinanceCalculator.calculateKasbonAging(
            allTransaksi = effectiveTransaksiList,
            allPelanggan = allPelanggan,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        LaporanUiComputedState(
            summary = summary,
            prevComparison = prevComparison,
            monthlyComparison = monthlyComparison,
            monthlyProjection = monthlyProjection,
            kasbonAgingSummary = kasbonAging,
            rankedDesaEntries = RankingMetricsHelper.buildRankedEntries(summary.desaEntries, rankingSortMode),
            rankedKurirEntries = RankingMetricsHelper.buildRankedEntries(summary.kurirEntries, rankingSortMode)
        )
    }

    /**
     * Membangun ringkasan metrik bisnis & insight deterministik dari [AiBusinessSummaryBuilder]
     * secara lokal berbasis data Room terkini.
     */
    fun refreshAiBusinessSummary(periodDays: Int = AiBusinessInsight.DEFAULT_PERIOD_DAYS) {
        if (sharedDeps.isUserKaryawan()) return
        val safePeriod = AiBusinessSummaryBuilder.sanitizePeriodDays(periodDays)
        _aiInsightUiState.value = _aiInsightUiState.value.copy(
            isLoading = true,
            periodDays = safePeriod
        )
        viewModelScope.launch(Dispatchers.Default) {
            val summary = AiBusinessSummaryBuilder.buildSummaryFromEntities(
                transaksiList = sharedDeps.allTransaksi.value,
                pelangganList = sharedDeps.allPelanggan.value,
                produkList = sharedDeps.allProduk.value,
                pengeluaranList = sharedDeps.allPengeluaran.value,
                kasbonLogs = sharedDeps.allKasbonLogs.value,
                perawatanItems = sharedDeps.allPerawatanRaw.value,
                tangkiRefillList = sharedDeps.allTangkiRefill.value,
                depotProfile = sharedDeps.depotProfile.value,
                periodDays = safePeriod
            )
            val insight = AiBusinessSummaryBuilder.buildDeterministicLocalInsight(summary)
            _aiInsightUiState.value = LaporanAiInsightUiState(
                isLoading = false,
                periodDays = safePeriod,
                summary = summary,
                insight = insight
            )
        }
    }

    fun buildShareableAiInsightText(depotName: String = sharedDeps.depotProfile.value.effectiveDepotName()): String? {
        val current = _aiInsightUiState.value
        val summary = current.summary ?: return null
        val parsed = current.insight ?: return null
        val topExpense = summary.topExpenseCategories.firstOrNull()
        val insightDoc = AiBusinessInsight(
            periodDays = summary.periodDays,
            periodLabel = summary.periodLabel,
            insights = parsed.insights,
            stockAdvice = parsed.stockAdvice,
            healthStatus = parsed.healthStatus,
            priorityActionTitle = parsed.priorityActionTitle,
            priorityActionTarget = parsed.priorityActionTarget,
            totalOmzet = summary.totalOmzet30d,
            totalKasMasuk = summary.totalKasMasuk30d,
            totalKomisiKurir = summary.totalKomisiKurir,
            totalPengeluaran = summary.totalPengeluaran30d,
            topExpenseCategory = topExpense?.first.orEmpty(),
            topExpenseAmount = topExpense?.second ?: 0.0,
            labaBersih = summary.labaBersih,
            marginLabaPersen = summary.marginLabaPersen,
            totalGalon = summary.totalGalon30d,
            activeCustomers = summary.activeCustomerCount,
            totalPiutang = summary.totalPiutang,
            overduePiutangOver30d = summary.overduePiutangOver30d,
            omzetGrowthPercent = summary.omzetGrowthPercent,
            galonGrowthPercent = summary.galonGrowthPercent,
            labaGrowthPercent = summary.labaGrowthPercent
        )
        return AiBusinessSummaryBuilder.buildShareableText(
            insight = insightDoc,
            depotName = depotName
        )
    }

    // --- Ekspor Laporan PDF, CSV, & Ringkasan Teks ---

    fun exportLaporanPdf(
        context: Context,
        activeProfile: DepotProfile,
        state: LaporanUiComputedState,
        effectiveTransaksiList: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        periodRangeLabel: String,
        isSummaryMode: Boolean
    ) {
        val html = ExportHelper.generateLaporanHtml(
            summary = state.summary,
            allTransaksi = effectiveTransaksiList,
            allKasbonLogs = allKasbonLogs,
            periodeLabel = periodRangeLabel,
            isSummaryMode = isSummaryMode,
            kasbonAgingSummary = state.kasbonAgingSummary,
            rankedDesaEntries = state.rankedDesaEntries,
            depotProfile = activeProfile,
            isProUser = activeProfile.isProUser()
        )
        val safePrefix = activeProfile.effectiveDepotName()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Depot" }
        val pdfJobName = ExportHelper.buildExportFileName(
            prefix = "Laporan_$safePrefix",
            periodeLabel = periodRangeLabel,
            extension = "pdf"
        ).removeSuffix(".pdf")
        PdfExporter.printHtmlAsPdf(context, html, pdfJobName)
    }

    fun exportLaporanCsv(
        context: Context,
        state: LaporanUiComputedState,
        effectiveTransaksiList: List<TransaksiDetail>,
        effectivePengeluaranList: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan>,
        startTime: Long,
        endTime: Long,
        periodRangeLabel: String
    ) {
        val csvContent = ExportHelper.generateCsv(
            transaksiList = effectiveTransaksiList,
            pengeluaranList = effectivePengeluaranList,
            kasbonLogList = allKasbonLogs,
            pelangganList = allPelanggan,
            startTime = startTime,
            endTime = endTime,
            periodeLabel = periodRangeLabel,
            kasbonAgingSummary = state.kasbonAgingSummary,
            rankedDesaEntries = state.rankedDesaEntries
        )
        val csvFileName = ExportHelper.buildExportFileName(
            prefix = "Laporan_TOYA",
            periodeLabel = periodRangeLabel,
            extension = "csv"
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = csvFileName,
            content = csvContent,
            mimeType = "text/csv"
        )
    }

    fun shareLaporanSummaryText(
        context: Context,
        depotProfile: DepotProfile,
        state: LaporanUiComputedState,
        periodRangeLabel: String
    ) {
        val compareLabel = when (state.prevComparison.kind) {
            LaporanPeriodCompareKind.YESTERDAY -> context.getString(R.string.laporan_vs_yesterday)
            LaporanPeriodCompareKind.LAST_WEEK -> context.getString(R.string.laporan_vs_last_week)
            LaporanPeriodCompareKind.LAST_MONTH -> context.getString(R.string.laporan_vs_last_month)
            LaporanPeriodCompareKind.LAST_YEAR -> context.getString(R.string.laporan_vs_last_year)
            LaporanPeriodCompareKind.PREVIOUS_RANGE -> context.getString(R.string.laporan_vs_prev_range)
            LaporanPeriodCompareKind.NONE -> null
        }
        val shareText = LaporanAnalyticsHelper.buildShareableReportText(
            summary = state.summary,
            periodRangeLabel = periodRangeLabel,
            depotName = depotProfile.effectiveDepotName(),
            prevComparison = state.prevComparison,
            compareLabel = compareLabel
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(
                    R.string.laporan_export_share_subject,
                    depotProfile.effectiveDepotName(),
                    periodRangeLabel
                )
            )
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            context.getString(R.string.laporan_export_share_chooser)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    // --- Pengeluaran CRUD ---

    fun addPengeluaran(
        namaItem: String,
        kategori: String,
        nominal: Double,
        tanggal: Long = System.currentTimeMillis()
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_expense_add))
            return
        }
        if (namaItem.isBlank() || nominal <= 0) return
        sharedDeps.launchGuardedAction(viewModelScope, "Mencatat pengeluaran...") {
            repository.insertPengeluaran(
                Pengeluaran(
                    tanggal = tanggal,
                    nama_item = namaItem.trim().take(200),
                    kategori = kategori.trim().take(80),
                    nominal = nominal
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_expense_saved))
        }
    }

    fun updatePengeluaran(pengeluaran: Pengeluaran) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_expense_edit))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memperbarui pengeluaran...") {
            repository.updatePengeluaran(
                pengeluaran.copy(
                    nama_item = pengeluaran.nama_item.trim().take(200),
                    kategori = pengeluaran.kategori.trim().take(80)
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_expense_updated))
        }
    }

    fun deletePengeluaran(pengeluaran: Pengeluaran) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_expense_delete))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus pengeluaran...") {
            repository.deletePengeluaran(pengeluaran)
            val context = getApplication<Application>()
            sharedDeps.showSnackbar(
                message = context.getString(
                    R.string.pengeluaran_deleted_snackbar,
                    pengeluaran.nama_item
                ),
                actionLabel = context.getString(R.string.pengeluaran_undo_action),
                isLongDuration = true,
                onAction = { restorePengeluaran(pengeluaran) }
            )
        }
    }

    fun restorePengeluaran(pengeluaran: Pengeluaran) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_expense_restore))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memulihkan pengeluaran...") {
            repository.restorePengeluaran(pengeluaran)
            val context = getApplication<Application>()
            sharedDeps.showSnackbar(
                context.getString(
                    R.string.pengeluaran_restored_snackbar,
                    pengeluaran.nama_item
                )
            )
        }
    }
}
