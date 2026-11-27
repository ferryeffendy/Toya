package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.viewmodel.LaporanPeriode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LaporanPeriodCompareKind {
    YESTERDAY,
    LAST_WEEK,
    LAST_MONTH,
    LAST_YEAR,
    PREVIOUS_RANGE,
    NONE
}

data class PreviousPeriodComparison(
    val kind: LaporanPeriodCompareKind,
    val previousStartTime: Long,
    val previousEndTime: Long,
    val previousNetProfit: Double,
    val previousKasMasuk: Double,
    val deltaNetProfit: Double,
    val deltaPercent: Double?,
    val hasPreviousActivity: Boolean,
    val periodDayCount: Int,
    val dailyAvgGalon: Double,
    val dailyAvgKasMasuk: Double
)

enum class LaporanTxStatusFilter {
    SEMUA,
    LUNAS,
    DP,
    KASBON
}

data class FilteredTxResult(
    val items: List<TransaksiDetail>,
    val totalGalon: Int,
    val totalOmzet: Double
)

data class FilteredPelunasanResult(
    val items: List<KasbonLogDetail>,
    val totalAmount: Double
)

data class FilteredExpenseResult(
    val items: List<Pengeluaran>,
    val totalAmount: Double,
    val availableCategories: List<String>
)

object LaporanAnalyticsHelper {

    fun calculatePreviousPeriodComparison(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        startTime: Long,
        endTime: Long,
        periode: LaporanPeriode,
        isCustomDateRange: Boolean,
        currentSummary: LaporanPeriodSummary,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        precomputedInitialCashByTxId: Map<Int, Double>? = null
    ): PreviousPeriodComparison {
        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val initialCashMap = precomputedInitialCashByTxId
            ?: LaporanFinanceCalculator.computeInitialCashByTxId(activeAllTx, allKasbonLogs)

        val endDate = Instant.ofEpochMilli(minOf(endTime, nowMillis))
            .atZone(zoneId)
            .toLocalDate()

        val periodDayCount = if (!isCustomDateRange && periode == LaporanPeriode.SEMUA) {
            val minTx = currentSummary.filteredTx.minOfOrNull { it.transaksi.tanggal } ?: Long.MAX_VALUE
            val minExp = currentSummary.filteredExp.minOfOrNull { it.tanggal } ?: Long.MAX_VALUE
            val minLog = currentSummary.filteredKasbonLogs.minOfOrNull { it.log.tanggal } ?: Long.MAX_VALUE
            val earliest = minOf(minTx, minOf(minExp, minLog))
            if (earliest == Long.MAX_VALUE) {
                1
            } else {
                val startDate = Instant.ofEpochMilli(earliest).atZone(zoneId).toLocalDate()
                (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)
            }
        } else {
            val startDate = Instant.ofEpochMilli(startTime).atZone(zoneId).toLocalDate()
            val boundedEndDate = Instant.ofEpochMilli(endTime).atZone(zoneId).toLocalDate()
            (ChronoUnit.DAYS.between(startDate, boundedEndDate).toInt() + 1).coerceAtLeast(1)
        }

        val dailyAvgGalon = currentSummary.totalGalon.toDouble() / periodDayCount.toDouble()
        val dailyAvgKasMasuk = currentSummary.totalKasMasuk / periodDayCount.toDouble()

        if (!isCustomDateRange && periode == LaporanPeriode.SEMUA) {
            return PreviousPeriodComparison(
                kind = LaporanPeriodCompareKind.NONE,
                previousStartTime = 0L,
                previousEndTime = 0L,
                previousNetProfit = 0.0,
                previousKasMasuk = 0.0,
                deltaNetProfit = 0.0,
                deltaPercent = null,
                hasPreviousActivity = false,
                periodDayCount = periodDayCount,
                dailyAvgGalon = dailyAvgGalon,
                dailyAvgKasMasuk = dailyAvgKasMasuk
            )
        }

        val startLocalDate = Instant.ofEpochMilli(startTime).atZone(zoneId).toLocalDate()
        val endLocalDate = Instant.ofEpochMilli(endTime).atZone(zoneId).toLocalDate()

        val (kind, prevStartDate, prevEndDate) = if (isCustomDateRange) {
            val spanDays = ChronoUnit.DAYS.between(startLocalDate, endLocalDate).coerceAtLeast(0L) + 1L
            val pEnd = startLocalDate.minusDays(1L)
            val pStart = pEnd.minusDays(spanDays - 1L)
            Triple(LaporanPeriodCompareKind.PREVIOUS_RANGE, pStart, pEnd)
        } else {
            when (periode) {
                LaporanPeriode.HARI_INI -> {
                    val yesterday = startLocalDate.minusDays(1L)
                    Triple(LaporanPeriodCompareKind.YESTERDAY, yesterday, yesterday)
                }
                LaporanPeriode.MINGGU_INI -> {
                    val elapsedDays = ChronoUnit.DAYS.between(startLocalDate, endLocalDate).coerceAtLeast(0L)
                    val pStart = startLocalDate.minusWeeks(1L)
                    val pEnd = pStart.plusDays(elapsedDays)
                    Triple(LaporanPeriodCompareKind.LAST_WEEK, pStart, pEnd)
                }
                LaporanPeriode.BULAN_INI -> {
                    val prevYm = YearMonth.from(startLocalDate).minusMonths(1L)
                    val pStart = prevYm.atDay(1)
                    val targetDay = endLocalDate.dayOfMonth.coerceIn(1, prevYm.lengthOfMonth())
                    val pEnd = prevYm.atDay(targetDay)
                    Triple(LaporanPeriodCompareKind.LAST_MONTH, pStart, pEnd)
                }
                LaporanPeriode.TAHUN_INI -> {
                    val prevYear = startLocalDate.year - 1
                    val pStart = LocalDate.of(prevYear, 1, 1)
                    val prevYm = YearMonth.of(prevYear, endLocalDate.monthValue)
                    val targetDay = endLocalDate.dayOfMonth.coerceIn(1, prevYm.lengthOfMonth())
                    val pEnd = prevYm.atDay(targetDay)
                    Triple(LaporanPeriodCompareKind.LAST_YEAR, pStart, pEnd)
                }
                LaporanPeriode.SEMUA -> Triple(LaporanPeriodCompareKind.NONE, startLocalDate, endLocalDate)
            }
        }

        val prevStartMillis = prevStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevEndMillis = prevEndDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val prevCore = LaporanFinanceCalculator.computePeriodCoreTotals(
            activeAllTx = activeAllTx,
            allPengeluaran = allPengeluaran,
            allKasbonLogs = allKasbonLogs,
            startTime = prevStartMillis,
            endTime = prevEndMillis,
            initialCashByTxId = initialCashMap
        )

        val deltaNetProfit = currentSummary.labaBersih - prevCore.labaBersih
        val deltaPercent = if (prevCore.hasActivity && prevCore.labaBersih > 0.01) {
            ((currentSummary.labaBersih - prevCore.labaBersih) / prevCore.labaBersih) * 100.0
        } else {
            null
        }

        return PreviousPeriodComparison(
            kind = kind,
            previousStartTime = prevStartMillis,
            previousEndTime = prevEndMillis,
            previousNetProfit = prevCore.labaBersih,
            previousKasMasuk = prevCore.totalKasMasuk,
            deltaNetProfit = deltaNetProfit,
            deltaPercent = deltaPercent,
            hasPreviousActivity = prevCore.hasActivity,
            periodDayCount = periodDayCount,
            dailyAvgGalon = dailyAvgGalon,
            dailyAvgKasMasuk = dailyAvgKasMasuk
        )
    }

    fun formatSignedDeltaRupiah(delta: Double): String {
        val absText = FormatUtils.formatRupiah(abs(delta))
        return if (delta >= 0.0) "+$absText" else "-$absText"
    }

    fun buildShareableReportText(
        summary: LaporanPeriodSummary,
        periodRangeLabel: String,
        depotName: String,
        prevComparison: PreviousPeriodComparison? = null,
        compareLabel: String? = null
    ): String {
        val cleanDepot = depotName.trim().ifBlank { "Depot Air Minum" }
        val profitTitle = if (summary.labaBersih >= 0.0) "Laba Bersih" else "Rugi Bersih"
        val sb = StringBuilder()
        sb.append("*LAPORAN KEUANGAN — ").append(cleanDepot).append("*\n")
        sb.append("Periode: ").append(periodRangeLabel).append("\n\n")
        sb.append("• Volume Terjual: ").append(FormatUtils.formatNumber(summary.totalGalon)).append(" Galon")
        if (summary.totalGalonRo > 0 && summary.totalGalonMineral > 0) {
            sb.append(" (RO: ").append(FormatUtils.formatNumber(summary.totalGalonRo))
                .append(" | Mineral: ").append(FormatUtils.formatNumber(summary.totalGalonMineral)).append(")")
        }
        sb.append("\n")
        sb.append("• Omzet Nota: ").append(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))
            .append(" (").append(summary.filteredTx.size).append(" nota)\n")
        sb.append("• Total Kas Masuk: ").append(FormatUtils.formatRupiah(summary.totalKasMasuk)).append("\n")
        sb.append("   - Tunai (Laci): ").append(FormatUtils.formatRupiah(summary.totalKasTunai)).append("\n")
        sb.append("   - Transfer / Non-Tunai: ").append(FormatUtils.formatRupiah(summary.totalKasNonTunai)).append("\n")
        if (summary.pelunasanKasbonPeriode > 0.0) {
            sb.append("• Pelunasan Kasbon: ").append(FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))
                .append(" (").append(summary.filteredKasbonLogs.size).append("x)\n")
        }
        if (summary.piutangKasbonPeriode > 0.0) {
            sb.append("• Piutang Kasbon Baru: ").append(FormatUtils.formatRupiah(summary.piutangKasbonPeriode)).append("\n")
        }
        sb.append("• Pengeluaran Operasional: ").append(FormatUtils.formatRupiah(summary.totalPengeluaran)).append("\n")
        sb.append("• Komisi Kurir: ").append(FormatUtils.formatRupiah(summary.totalKomisiKurir)).append("\n")
        sb.append("• *").append(profitTitle).append(": ").append(FormatUtils.formatRupiah(summary.labaBersih))
            .append("* (Margin ").append(FormatUtils.formatPercent(summary.marginLabaPersen)).append(")\n")

        if (prevComparison != null && prevComparison.hasPreviousActivity && !compareLabel.isNullOrBlank()) {
            val deltaStr = formatSignedDeltaRupiah(prevComparison.deltaNetProfit)
            val pctStr = prevComparison.deltaPercent?.let { pct ->
                val rounded = pct.roundToInt()
                val sign = if (rounded > 0) "+" else ""
                " ($sign$rounded%)"
            }.orEmpty()
            sb.append("• Tren ").append(compareLabel).append(": ").append(deltaStr).append(pctStr).append("\n")
        }

        if (summary.productBreakdown.isNotEmpty()) {
            sb.append("\n*Produk Terlaris:*\n")
            summary.productBreakdown.take(3).forEachIndexed { idx, prod ->
                sb.append(idx + 1).append(". ").append(prod.namaProduk)
                    .append(" — ").append(FormatUtils.formatNumber(prod.totalGalon)).append(" Galon (")
                    .append(FormatUtils.formatRupiah(prod.totalOmzet)).append(")\n")
            }
        }

        sb.append("\n_Ringkasan laporan dari ").append(cleanDepot).append("_")
        return sb.toString()
    }
}

object LaporanDetailFilterHelper {

    fun filterTransaksiDetails(
        items: List<TransaksiDetail>,
        statusFilter: LaporanTxStatusFilter,
        query: String
    ): FilteredTxResult {
        val q = query.trim().lowercase()
        val filtered = items.filter { item ->
            val tx = item.transaksi
            val isLunas = tx.status.equals("Lunas", ignoreCase = true)
            val isDp = !isLunas && tx.uangMuka > 0L
            val matchesStatus = when (statusFilter) {
                LaporanTxStatusFilter.SEMUA -> true
                LaporanTxStatusFilter.LUNAS -> isLunas
                LaporanTxStatusFilter.DP -> isDp
                LaporanTxStatusFilter.KASBON -> !isLunas && tx.uangMuka <= 0L
            }
            if (!matchesStatus) return@filter false
            if (q.isEmpty()) return@filter true

            val cName = item.pelanggan?.nama?.trim()?.ifBlank { "Umum" }?.lowercase() ?: "umum"
            val rawAlamat = KaryawanScopeHelper.cleanPelangganAlamat(item.pelanggan?.alamat ?: "").lowercase()
            val normalizedDesa = LaporanFinanceCalculator.normalizeDesaName(item.pelanggan?.alamat).lowercase()
            val kName = item.kurir?.nama?.trim()?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }?.lowercase()
                ?: "ambil sendiri"
            val pName = item.produk?.nama_produk?.trim()?.ifBlank { "Galon RO" }?.lowercase() ?: "galon ro"
            val metode = tx.metode_bayar.lowercase()
            val metodeLabel = FormatUtils.formatMetodeBayarLabel(tx.metode_bayar).lowercase()
            val statusStr = tx.status.lowercase()
            val amountStr = tx.total_harga.toLong().toString()

            cName.contains(q) ||
                rawAlamat.contains(q) ||
                normalizedDesa.contains(q) ||
                kName.contains(q) ||
                pName.contains(q) ||
                metode.contains(q) ||
                metodeLabel.contains(q) ||
                statusStr.contains(q) ||
                amountStr.contains(q)
        }

        var galonSum = 0
        var omzetSum = 0.0
        for (detail in filtered) {
            galonSum += detail.transaksi.jumlah
            if (detail.transaksi.total_harga.isFinite()) {
                omzetSum += detail.transaksi.total_harga
            }
        }
        return FilteredTxResult(
            items = filtered,
            totalGalon = galonSum,
            totalOmzet = omzetSum
        )
    }

    fun filterKasbonLogs(
        items: List<KasbonLogDetail>,
        query: String
    ): FilteredPelunasanResult {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            items
        } else {
            items.filter { detail ->
                val log = detail.log
                val cName = detail.namaPelanggan.lowercase()
                val metode = log.metode_bayar.lowercase()
                val metodeLabel = FormatUtils.formatMetodeBayarLabel(log.metode_bayar).lowercase()
                val note = log.catatan.lowercase()
                val amountStr = log.jumlah_bayar.toLong().toString()
                cName.contains(q) ||
                    metode.contains(q) ||
                    metodeLabel.contains(q) ||
                    note.contains(q) ||
                    amountStr.contains(q)
            }
        }
        var total = 0.0
        for (detail in filtered) {
            if (detail.log.jumlah_bayar.isFinite()) {
                total += detail.log.jumlah_bayar
            }
        }
        return FilteredPelunasanResult(
            items = filtered,
            totalAmount = total
        )
    }

    fun filterPengeluaran(
        items: List<Pengeluaran>,
        selectedCategory: String,
        query: String
    ): FilteredExpenseResult {
        val availableCategories = items
            .map { PengeluaranHelper.normalizeCategory(it.kategori) }
            .distinct()

        val q = query.trim().lowercase()
        val filtered = items.filter { exp ->
            val matchesCat = PengeluaranHelper.matchesCategoryFilter(exp.kategori, selectedCategory)
            if (!matchesCat) return@filter false
            if (q.isEmpty()) return@filter true

            val name = exp.nama_item.lowercase()
            val cat = exp.kategori.lowercase()
            val normCat = PengeluaranHelper.normalizeCategory(exp.kategori).lowercase()
            val amountStr = exp.nominal.toLong().toString()
            name.contains(q) || cat.contains(q) || normCat.contains(q) || amountStr.contains(q)
        }
        var total = 0.0
        for (exp in filtered) {
            if (exp.nominal.isFinite()) {
                total += exp.nominal
            }
        }
        return FilteredExpenseResult(
            items = filtered,
            totalAmount = total,
            availableCategories = availableCategories
        )
    }
}
