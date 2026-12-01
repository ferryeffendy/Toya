package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal object LaporanTrendAndBreakdownBuilder {

    private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    private val DAY_LABEL_FORMATTER = DateTimeFormatter.ofPattern("dd/MM", INDONESIAN_LOCALE)
    private val DAY_FULL_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy", INDONESIAN_LOCALE)
    private val MONTH_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MMM yy", INDONESIAN_LOCALE)
    private val MONTH_FULL_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", INDONESIAN_LOCALE)

    fun buildCustomerNameMap(
        allPelanggan: List<Pelanggan>,
        allTransaksi: List<TransaksiDetail>
    ): Map<Int, String> {
        val map = HashMap<Int, String>()
        allPelanggan.forEach { p ->
            val clean = p.nama.trim()
            if (clean.isNotBlank()) {
                map[p.id] = clean
            }
        }
        allTransaksi.forEach { d ->
            val cust = d.pelanggan ?: return@forEach
            if (!map.containsKey(cust.id)) {
                val clean = cust.nama.trim()
                if (clean.isNotBlank()) {
                    map[cust.id] = clean
                }
            }
        }
        return map
    }

    fun buildExpenseCategoryBreakdown(
        filteredExp: List<Pengeluaran>,
        totalPengeluaran: Double
    ): List<ExpenseCategorySummary> {
        if (filteredExp.isEmpty()) return emptyList()
        return filteredExp
            .groupBy { it.kategori.trim().ifBlank { "Lainnya" } }
            .map { (kategori, items) ->
                val sum = items.sumOf { it.nominal }
                val share = if (totalPengeluaran > 0.0) ((sum / totalPengeluaran) * 100.0).coerceIn(0.0, 100.0) else 0.0
                ExpenseCategorySummary(
                    kategori = kategori,
                    count = items.size,
                    nominal = sum,
                    sharePercent = share
                )
            }
            .sortedByDescending { it.nominal }
    }

    fun buildProductSalesBreakdown(
        filteredTx: List<TransaksiDetail>,
        totalOmzetPenjualan: Double
    ): List<ProductSalesSummary> {
        if (filteredTx.isEmpty()) return emptyList()
        return filteredTx
            .groupBy { it.produk?.nama_produk?.trim()?.ifBlank { "Galon RO" } ?: "Galon RO" }
            .map { (namaProduk, list) ->
                val sumOmzet = list.sumOf { it.transaksi.total_harga }
                val share = if (totalOmzetPenjualan > 0.0) ((sumOmzet / totalOmzetPenjualan) * 100.0).coerceIn(0.0, 100.0) else 0.0
                ProductSalesSummary(
                    namaProduk = namaProduk,
                    totalGalon = list.sumOf { it.transaksi.jumlah },
                    totalTransaksi = list.size,
                    totalOmzet = sumOmzet,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ProductSalesSummary> { it.totalGalon }.thenByDescending { it.totalOmzet })
    }

    fun buildDesaRankingEntries(filteredTx: List<TransaksiDetail>): List<RankingRawEntry> {
        return filteredTx
            .groupBy { tx -> LaporanFinanceCalculator.normalizeDesaName(tx.pelanggan?.alamat) }
            .map { (desa, list) ->
                RankingRawEntry(
                    title = desa,
                    totalGalon = list.sumOf { it.transaksi.jumlah },
                    totalTransaksi = list.size,
                    totalPendapatan = list.sumOf { it.transaksi.total_harga }
                )
            }
    }

    fun buildKurirRankingEntries(filteredTx: List<TransaksiDetail>): List<RankingRawEntry> {
        return filteredTx
            .groupBy { it.kurir?.nama?.trim()?.takeIf { name -> name.isNotBlank() && !name.equals("Unknown", ignoreCase = true) } ?: "Ambil Sendiri" }
            .map { (kurir, list) ->
                RankingRawEntry(
                    title = kurir,
                    totalGalon = list.sumOf { it.transaksi.jumlah },
                    totalTransaksi = list.size,
                    totalPendapatan = list.sumOf { it.transaksi.total_harga },
                    totalKomisi = list.sumOf { it.transaksi.total_komisi }
                )
            }
    }

    fun buildTrendPoints(
        filteredTx: List<TransaksiDetail>,
        filteredExp: List<Pengeluaran>,
        filteredLogs: List<KasbonLog>,
        initialCashByTxId: Map<Int, Double>,
        startTime: Long,
        endTime: Long,
        zoneId: ZoneId,
        forceDaily: Boolean = false
    ): Pair<List<FinancialTrendPoint>, Boolean> {
        if (filteredTx.isEmpty() && filteredExp.isEmpty() && filteredLogs.isEmpty()) {
            return Pair(emptyList(), false)
        }

        var minTs = Long.MAX_VALUE
        var maxTs = Long.MIN_VALUE
        for (d in filteredTx) {
            if (d.transaksi.tanggal < minTs) minTs = d.transaksi.tanggal
            if (d.transaksi.tanggal > maxTs) maxTs = d.transaksi.tanggal
        }
        for (e in filteredExp) {
            if (e.tanggal < minTs) minTs = e.tanggal
            if (e.tanggal > maxTs) maxTs = e.tanggal
        }
        for (l in filteredLogs) {
            if (l.tanggal < minTs) minTs = l.tanggal
            if (l.tanggal > maxTs) maxTs = l.tanggal
        }
        val effectiveStart = if (startTime > 0L) startTime else if (minTs == Long.MAX_VALUE) 0L else minTs
        val effectiveEnd = maxOf(
            effectiveStart,
            if (endTime == Long.MAX_VALUE && maxTs != Long.MIN_VALUE) maxTs else endTime
        )
        val startDate = Instant.ofEpochMilli(effectiveStart).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(effectiveEnd).atZone(zoneId).toLocalDate()
        val spanDays = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0L)
        val useMonthly = !forceDaily && spanDays > 45L

        data class MutableBucket(
            val key: String,
            val label: String,
            val fullLabel: String,
            val sortOrder: Long,
            var galon: Int = 0,
            var omzet: Double = 0.0,
            var kasJual: Double = 0.0,
            var kasbon: Double = 0.0,
            var beban: Double = 0.0
        )

        val buckets = LinkedHashMap<String, MutableBucket>()

        fun bucketFor(millis: Long): MutableBucket {
            val zdt = Instant.ofEpochMilli(millis).atZone(zoneId)
            return if (useMonthly) {
                val ym = YearMonth.from(zdt)
                val key = ym.toString()
                buckets.getOrPut(key) {
                    MutableBucket(
                        key = key,
                        label = ym.atDay(1).format(MONTH_LABEL_FORMATTER),
                        fullLabel = ym.atDay(1).format(MONTH_FULL_FORMATTER),
                        sortOrder = ym.atDay(1).toEpochDay()
                    )
                }
            } else {
                val date: LocalDate = zdt.toLocalDate()
                val key = date.toString()
                buckets.getOrPut(key) {
                    MutableBucket(
                        key = key,
                        label = date.format(DAY_LABEL_FORMATTER),
                        fullLabel = date.format(DAY_FULL_FORMATTER),
                        sortOrder = date.toEpochDay()
                    )
                }
            }
        }

        filteredTx.forEach { detail ->
            val tx = detail.transaksi
            val b = bucketFor(tx.tanggal)
            b.galon += tx.jumlah.coerceAtLeast(0)
            if (tx.total_harga.isFinite()) b.omzet += tx.total_harga
            val initialCash = initialCashByTxId[tx.id] ?: 0.0
            if (initialCash.isFinite() && initialCash > 0.0) b.kasJual += initialCash
            if (tx.total_komisi.isFinite() && tx.total_komisi > 0.0) b.beban += tx.total_komisi
        }

        filteredLogs.forEach { log ->
            val b = bucketFor(log.tanggal)
            if (log.jumlah_bayar.isFinite() && log.jumlah_bayar > 0.0) {
                b.kasbon += log.jumlah_bayar
            }
        }

        filteredExp.forEach { exp ->
            val b = bucketFor(exp.tanggal)
            if (exp.nominal.isFinite() && exp.nominal > 0.0) {
                b.beban += exp.nominal
            }
        }

        val sortedPoints = buckets.values
            .sortedBy { it.sortOrder }
            .map { b ->
                val kasMasuk = b.kasJual + b.kasbon
                FinancialTrendPoint(
                    bucketKey = b.key,
                    label = b.label,
                    fullDateLabel = b.fullLabel,
                    totalGalon = b.galon,
                    totalOmzet = b.omzet,
                    kasMasuk = kasMasuk,
                    kasbonMasuk = b.kasbon,
                    bebanKeluar = b.beban,
                    labaBersih = kasMasuk - b.beban
                )
            }

        return Pair(sortedPoints, useMonthly)
    }

    fun buildSevenDayDashboardTrend(
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        nowMillis: Long,
        zoneId: ZoneId
    ): DashboardSevenDayTrend {
        val activeTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = LaporanFinanceCalculator.filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val chartWindowStart = today.minusDays(6)

        // Jendela perbandingan tren: 7 hari lengkap (H-7 s.d. Kemarin) vs 7 hari lengkap sebelumnya (H-14 s.d. H-8)
        val completedCurrStart = today.minusDays(7)
        val completedCurrEnd = today.minusDays(1)
        val completedPrevStart = today.minusDays(14)
        val completedPrevEnd = today.minusDays(8)

        val queryStartMillis = completedPrevStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEndMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val initialCashByTxId = LaporanFinanceCalculator.computeInitialCashByTxId(allTransaksi, effectiveLogs)

        data class DayAccumulator(
            var kasMasuk: Double = 0.0,
            var omzet: Double = 0.0,
            var galon: Int = 0,
            var orders: Int = 0
        )

        val dayMap = LinkedHashMap<LocalDate, DayAccumulator>(7)
        for (offset in 6 downTo 0) {
            dayMap[today.minusDays(offset.toLong())] = DayAccumulator()
        }

        var completedCurr7dKasMasuk = 0.0
        var completedPrev7dKasMasuk = 0.0

        for (detail in activeTx) {
            val tx = detail.transaksi
            if (tx.tanggal !in queryStartMillis..queryEndMillis) continue
            val txDate = Instant.ofEpochMilli(tx.tanggal).atZone(zoneId).toLocalDate()
            val txCash = initialCashByTxId[tx.id] ?: 0.0
            if (!txDate.isBefore(chartWindowStart) && !txDate.isAfter(today)) {
                val acc = dayMap[txDate]
                if (acc != null) {
                    acc.kasMasuk += txCash
                    acc.omzet += tx.total_harga.coerceAtLeast(0.0)
                    acc.galon += tx.jumlah.coerceAtLeast(0)
                    acc.orders += 1
                }
            }
            if (!txDate.isBefore(completedCurrStart) && !txDate.isAfter(completedCurrEnd)) {
                completedCurr7dKasMasuk += txCash
            } else if (!txDate.isBefore(completedPrevStart) && !txDate.isAfter(completedPrevEnd)) {
                completedPrev7dKasMasuk += txCash
            }
        }

        for (log in effectiveLogs) {
            if (log.tanggal !in queryStartMillis..queryEndMillis) continue
            val logDate = Instant.ofEpochMilli(log.tanggal).atZone(zoneId).toLocalDate()
            val paid = log.jumlah_bayar.coerceAtLeast(0.0)
            if (!logDate.isBefore(chartWindowStart) && !logDate.isAfter(today)) {
                dayMap[logDate]?.let { it.kasMasuk += paid }
            }
            if (!logDate.isBefore(completedCurrStart) && !logDate.isAfter(completedCurrEnd)) {
                completedCurr7dKasMasuk += paid
            } else if (!logDate.isBefore(completedPrevStart) && !logDate.isAfter(completedPrevEnd)) {
                completedPrev7dKasMasuk += paid
            }
        }

        val points = dayMap.entries.map { (date, acc) ->
            DashboardSevenDayPoint(
                dateKey = date.toString(),
                dayShortLabel = shortIndonesianDayOfWeek(date),
                dateShortLabel = date.format(DAY_LABEL_FORMATTER),
                kasMasuk = acc.kasMasuk,
                totalOmzet = acc.omzet,
                totalGalon = acc.galon,
                orderCount = acc.orders,
                isToday = date == today
            )
        }

        val total7dCash = points.sumOf { it.kasMasuk }
        val total7dGalon = points.sumOf { it.totalGalon }
        val deltaPct = if (completedPrev7dKasMasuk >= 1.0) {
            LaporanFinanceCalculator.calculateGrowthPercent(completedCurr7dKasMasuk, completedPrev7dKasMasuk)
        } else {
            null
        }

        return DashboardSevenDayTrend(
            points = points,
            totalKasMasuk7d = total7dCash,
            totalGalon7d = total7dGalon,
            previous7dKasMasuk = completedPrev7dKasMasuk,
            deltaPercent = deltaPct
        )
    }

    private fun shortIndonesianDayOfWeek(date: LocalDate): String = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "Sen"
        java.time.DayOfWeek.TUESDAY -> "Sel"
        java.time.DayOfWeek.WEDNESDAY -> "Rab"
        java.time.DayOfWeek.THURSDAY -> "Kam"
        java.time.DayOfWeek.FRIDAY -> "Jum"
        java.time.DayOfWeek.SATURDAY -> "Sab"
        java.time.DayOfWeek.SUNDAY -> "Min"
    }
}
