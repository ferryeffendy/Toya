package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Mesin kalkulasi keuangan terpusat untuk TOYA.
 * Menjamin konsistensi 100% antara Dashboard, Laporan, Proyeksi, Badge Bulanan, PDF, dan CSV,
 * serta mencegah perhitungan ganda (double-counting) antara pembayaran awal nota (`uangMuka`)
 * dengan pelunasan/cicilan berikutnya (`KasbonLog`).
 */
object LaporanFinanceCalculator {

    private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    private val NOTA_REF_REGEX = Regex("(?:Nota\\s+#|,\\s*#)(\\d+)", RegexOption.IGNORE_CASE)
    private val NOTA_ALLOC_REGEX = Regex("(?:Nota\\s+#|,\\s*#)(\\d+)(?:\\s*\\(Rp[\\s\\u00A0]*([0-9.,]+)\\))?", RegexOption.IGNORE_CASE)
    private val DESA_PREFIX_REGEX = Regex("(?i)^(jl\\.?\\s*raya|jalan\\s*raya|jl\\.?|jalan|desa|ds\\.?|kp\\.?|kampung|kel\\.?|kelurahan|dusun|dsn\\.?|perum\\.?|perumahan)\\s+")
    private val DESA_HOUSE_NUMBER_REGEX = Regex("(?i)\\s+(no\\.?|nomor|blok|rt|rw|#)\\s*[0-9a-zA-Z/.-]+.*$")
    private val DESA_TRAILING_NUM_REGEX = Regex("\\s+#?[0-9]+$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    /**
     * Memformat persentase margin laba untuk pil Ringkasan Hari Ini agar angka negatif ekstrem
     * (misalnya kas masuk sangat kecil dengan pengeluaran besar) tetap ringkas & tidak merusak tata letak.
     */
    fun formatDashboardMarginPercent(totalKasMasuk: Double, marginLabaPersen: Double): String {
        if (!totalKasMasuk.isFinite() || totalKasMasuk <= 0.0 || !marginLabaPersen.isFinite()) return ""
        return when {
            marginLabaPersen < -999.0 -> "-999%+"
            marginLabaPersen > 100.0 -> FormatUtils.formatPercent(100.0, decimals = 0)
            else -> FormatUtils.formatPercent(marginLabaPersen, decimals = 0)
        }
    }

    /**
     * Menyaring atau menyesuaikan [allKasbonLogs] terhadap transaksi yang sudah dihapus (soft-deleted)
     * agar pelunasan/cicilan atas nota terhapus tidak menjadi kas masuk fiktif ("ghost cash").
     */
    fun filterEffectiveKasbonLogs(
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>
    ): List<KasbonLog> {
        if (allKasbonLogs.isEmpty()) return emptyList()
        val deletedTxs = allTransaksi
            .asSequence()
            .map { it.transaksi }
            .filter { KaryawanScopeHelper.isDeletedTransaksi(it) }
            .toList()
        if (deletedTxs.isEmpty()) return allKasbonLogs

        val deletedTxIds = deletedTxs.mapTo(HashSet()) { it.id }
        val deletedTxSyncIds = deletedTxs.mapNotNullTo(HashSet()) { it.syncId.takeIf { s -> s.isNotBlank() } }

        val result = ArrayList<KasbonLog>(allKasbonLogs.size)
        for (log in allKasbonLogs) {
            val syncAllocations = extractReferencedSyncAllocations(log.transaksiSyncIds)
            if (syncAllocations.isNotEmpty()) {
                val deletedRefs = syncAllocations.filter { (syncId, _) -> syncId in deletedTxSyncIds }
                when {
                    deletedRefs.isEmpty() -> result.add(log)
                    deletedRefs.size == syncAllocations.size -> {
                        // Seluruh nota yang dirujuk log ini sudah dihapus -> kecualikan dari arus kas
                    }
                    else -> {
                        val deletedAllocatedAmount = deletedRefs.sumOf { it.second ?: 0.0 }
                        if (deletedAllocatedAmount > 0.0) {
                            val remainingAmount = (log.jumlah_bayar - deletedAllocatedAmount).coerceAtLeast(0.0)
                            if (remainingAmount > 0.0001) {
                                result.add(log.copy(jumlah_bayar = remainingAmount))
                            }
                        } else {
                            result.add(log)
                        }
                    }
                }
                continue
            }

            val allocations = extractReferencedNotaAllocations(log.catatan)
            if (allocations.isEmpty()) {
                result.add(log)
                continue
            }
            val deletedRefs = allocations.filter { (id, _) -> id in deletedTxIds }
            when {
                deletedRefs.isEmpty() -> result.add(log)
                deletedRefs.size == allocations.size -> {
                    // Seluruh nota yang dirujuk log ini sudah dihapus -> kecualikan dari arus kas
                }
                else -> {
                    val deletedAllocatedAmount = deletedRefs.sumOf { it.second ?: 0.0 }
                    if (deletedAllocatedAmount > 0.0) {
                        val remainingAmount = (log.jumlah_bayar - deletedAllocatedAmount).coerceAtLeast(0.0)
                        if (remainingAmount > 0.0001) {
                            result.add(log.copy(jumlah_bayar = remainingAmount))
                        }
                    } else {
                        result.add(log)
                    }
                }
            }
        }
        return result
    }

    /**
     * Menghitung uang tunai/DP murni yang diterima pada saat transaksi dibuat (`tx.tanggal`),
     * dengan memisahkan seluruh pelunasan/cicilan lanjutan yang tercatat di [allKasbonLogs].
     */
    fun computeInitialCashByTxId(
        allActiveTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>
    ): Map<Int, Double> {
        if (allActiveTransaksi.isEmpty()) return emptyMap()

        val effectiveLogs = filterEffectiveKasbonLogs(allActiveTransaksi, allKasbonLogs)
        val activeOnly = allActiveTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        if (activeOnly.isEmpty()) return emptyMap()

        val logsByCustomer = effectiveLogs
            .filter { it.jumlah_bayar > 0.0 }
            .groupBy { it.id_pelanggan }

        val result = HashMap<Int, Double>(activeOnly.size)
        val txsByCustomer = activeOnly.groupBy { it.transaksi.id_pelanggan }

        txsByCustomer.forEach { (customerId, customerDetails) ->
            val customerLogs = logsByCustomer[customerId].orEmpty()
                .sortedWith(compareBy<KasbonLog> { it.tanggal }.thenBy { it.id })

            val explicitlyReferencedIds = customerLogs.flatMapTo(mutableSetOf()) { extractReferencedNotaIds(it.catatan) }
            val explicitlyReferencedSyncIds = customerLogs.flatMapTo(mutableSetOf()) { extractReferencedSyncIds(it.transaksiSyncIds) }
            val candidateNotes = mutableListOf<Transaksi>()

            customerDetails.forEach { detail ->
                val tx = detail.transaksi
                val isImmediateLunas = tx.status.equals("Lunas", ignoreCase = true) &&
                    (tx.tanggalBayar == null || tx.tanggalBayar == tx.tanggal) &&
                    tx.id !in explicitlyReferencedIds &&
                    tx.syncId !in explicitlyReferencedSyncIds

                if (isImmediateLunas) {
                    result[tx.id] = tx.total_harga.coerceAtLeast(0.0)
                } else {
                    candidateNotes.add(tx)
                }
            }

            if (candidateNotes.isEmpty()) return@forEach

            val recordedPaidById = HashMap<Int, Double>(candidateNotes.size)
            candidateNotes.forEach { tx ->
                val recordedPaid = if (tx.status.equals("Lunas", ignoreCase = true)) {
                    tx.total_harga.coerceAtLeast(0.0)
                } else {
                    val paidFromRemaining = (tx.total_harga - tx.remainingKasbonAmount()).coerceAtLeast(0.0)
                    maxOf(tx.uangMuka.toDouble(), paidFromRemaining).coerceIn(0.0, tx.total_harga.coerceAtLeast(0.0))
                }
                recordedPaidById[tx.id] = recordedPaid
            }

            val candidateById = candidateNotes.associateBy { it.id }
            val candidateBySyncId = candidateNotes.associateBy { it.syncId }
            val sortedCandidates = candidateNotes.sortedWith(compareBy<Transaksi> { it.tanggal }.thenBy { it.id })
            val unreferencedLogs = mutableListOf<KasbonLog>()

            customerLogs.forEach { log ->
                val syncAllocations = extractReferencedSyncAllocations(log.transaksiSyncIds)
                val matchedBySyncId = if (syncAllocations.isNotEmpty()) {
                    syncAllocations
                        .mapNotNull { (syncId, explicitAmt) ->
                            candidateBySyncId[syncId]?.let { it to explicitAmt }
                        }
                        .distinctBy { it.first.id }
                } else {
                    emptyList()
                }
                val matchedAllocations = matchedBySyncId.ifEmpty {
                    val rawAllocations = extractReferencedNotaAllocations(log.catatan)
                    rawAllocations
                        .mapNotNull { (notaId, explicitAmt) ->
                            candidateById[notaId]?.let { it to explicitAmt }
                        }
                        .distinctBy { it.first.id }
                }

                if (matchedAllocations.isEmpty()) {
                    unreferencedLogs.add(log)
                } else {
                    var remainingLogAmount = log.jumlah_bayar
                    for ((note, explicitAmt) in matchedAllocations) {
                        if (remainingLogAmount <= 0.0001) break
                        if (explicitAmt != null && explicitAmt > 0.0) {
                            val currentAvail = recordedPaidById[note.id] ?: 0.0
                            if (currentAvail > 0.0) {
                                val deducted = minOf(currentAvail, explicitAmt, remainingLogAmount)
                                recordedPaidById[note.id] = (currentAvail - deducted).coerceAtLeast(0.0)
                                remainingLogAmount -= deducted
                            }
                        }
                    }

                    if (remainingLogAmount > 0.0001) {
                        val fallbackNotes = matchedAllocations
                            .map { it.first }
                            .sortedWith(compareBy<Transaksi> { it.tanggal }.thenBy { it.id })
                            .reversed()
                        for (note in fallbackNotes) {
                            if (remainingLogAmount <= 0.0001) break
                            val currentAvail = recordedPaidById[note.id] ?: 0.0
                            if (currentAvail > 0.0) {
                                val deducted = minOf(currentAvail, remainingLogAmount)
                                recordedPaidById[note.id] = (currentAvail - deducted).coerceAtLeast(0.0)
                                remainingLogAmount -= deducted
                            }
                        }
                    }
                }
            }

            var firstAvailIdx = 0
            val candidateCount = sortedCandidates.size
            unreferencedLogs.forEach { log ->
                var remainingLogAmount = log.jumlah_bayar
                val deadline = log.tanggal + 60_000L

                while (firstAvailIdx < candidateCount && (recordedPaidById[sortedCandidates[firstAvailIdx].id] ?: 0.0) <= 0.0001) {
                    firstAvailIdx++
                }
                if (firstAvailIdx >= candidateCount) return@forEach

                val hasAnyEligible = sortedCandidates[0].tanggal <= deadline
                var idx = firstAvailIdx
                while (idx < candidateCount && remainingLogAmount > 0.0001) {
                    val note = sortedCandidates[idx]
                    if (hasAnyEligible && note.tanggal > deadline) break
                    val currentAvail = recordedPaidById[note.id] ?: 0.0
                    if (currentAvail > 0.0) {
                        val deducted = minOf(currentAvail, remainingLogAmount)
                        recordedPaidById[note.id] = (currentAvail - deducted).coerceAtLeast(0.0)
                        remainingLogAmount -= deducted
                    }
                    idx++
                }
            }

            candidateNotes.forEach { tx ->
                result[tx.id] = (recordedPaidById[tx.id] ?: 0.0).coerceAtLeast(0.0)
            }
        }

        return result
    }

    /**
     * Menghitung ringkasan lengkap laporan keuangan untuk periode [startTime]..[endTime].
     */
    fun summarizePeriod(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan> = emptyList(),
        startTime: Long,
        endTime: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        precomputedInitialCashByTxId: Map<Int, Double>? = null
    ): LaporanPeriodSummary {
        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveKasbonLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashByTxId = precomputedInitialCashByTxId ?: computeInitialCashByTxId(allTransaksi, effectiveKasbonLogs)

        val filteredTx = activeAllTx
            .filter { it.transaksi.tanggal in startTime..endTime }
            .sortedWith(compareByDescending<TransaksiDetail> { it.transaksi.tanggal }.thenByDescending { it.transaksi.id })

        val filteredExp = allPengeluaran
            .filter { it.tanggal in startTime..endTime }
            .sortedWith(compareByDescending<Pengeluaran> { it.tanggal }.thenByDescending { it.id })

        val customerNameById = LaporanTrendAndBreakdownBuilder.buildCustomerNameMap(allPelanggan, activeAllTx)
        val filteredLogsRaw = effectiveKasbonLogs
            .filter { it.tanggal in startTime..endTime && it.jumlah_bayar > 0.0 }
            .sortedWith(compareByDescending<KasbonLog> { it.tanggal }.thenByDescending { it.id })

        val filteredKasbonLogs = filteredLogsRaw.map { log ->
            KasbonLogDetail(
                log = log,
                namaPelanggan = customerNameById[log.id_pelanggan] ?: "Pelanggan"
            )
        }

        var totalGalon = 0
        var totalOmzetPenjualan = 0.0
        var penjualanTunaiLangsung = 0.0
        var kasTunaiDariJual = 0.0
        var kasTransferDariJual = 0.0
        var piutangKasbonPeriode = 0.0
        var totalKomisiKurir = 0.0
        var lunasCount = 0
        var dpCount = 0
        var fullKasbonCount = 0

        for (detail in filteredTx) {
            val tx = detail.transaksi
            val qty = tx.jumlah
            totalGalon += qty
            if (tx.total_harga.isFinite()) {
                totalOmzetPenjualan += tx.total_harga
            }
            if (tx.total_komisi.isFinite()) {
                totalKomisiKurir += tx.total_komisi
            }

            val rawInitial = initialCashByTxId[tx.id] ?: 0.0
            val initialCash = if (rawInitial.isFinite()) rawInitial.coerceAtLeast(0.0) else 0.0
            penjualanTunaiLangsung += initialCash
            if (initialCash > 0.0) {
                val wasLaterSettledDp = tx.status.equals("Lunas", ignoreCase = true) &&
                    tx.tanggalBayar != null &&
                    tx.tanggalBayar != tx.tanggal &&
                    initialCash < tx.total_harga - 0.5
                if (!wasLaterSettledDp && isNonCashPaymentMethod(tx.metode_bayar)) {
                    kasTransferDariJual += initialCash
                } else {
                    kasTunaiDariJual += initialCash
                }
            }

            if (tx.status.equals("Lunas", ignoreCase = true)) {
                lunasCount++
            } else if (tx.status.equals("Kasbon", ignoreCase = true)) {
                val rem = tx.remainingKasbonAmount()
                if (rem.isFinite() && rem > 0.0) {
                    piutangKasbonPeriode += rem
                }
                if (initialCash > 0.0 || tx.uangMuka > 0L) {
                    dpCount++
                } else {
                    fullKasbonCount++
                }
            }
        }

        var pelunasanKasbonPeriode = 0.0
        var kasTunaiDariKasbon = 0.0
        var kasTransferDariKasbon = 0.0

        for (log in filteredLogsRaw) {
            val amount = if (log.jumlah_bayar.isFinite()) log.jumlah_bayar.coerceAtLeast(0.0) else 0.0
            pelunasanKasbonPeriode += amount
            if (isNonCashPaymentMethod(log.metode_bayar)) {
                kasTransferDariKasbon += amount
            } else {
                kasTunaiDariKasbon += amount
            }
        }

        val totalKasMasuk = penjualanTunaiLangsung + pelunasanKasbonPeriode
        val totalKasTunai = kasTunaiDariJual + kasTunaiDariKasbon
        val totalKasNonTunai = kasTransferDariJual + kasTransferDariKasbon

        var totalPengeluaran = 0.0
        for (exp in filteredExp) {
            if (exp.nominal.isFinite()) {
                totalPengeluaran += exp.nominal
            }
        }
        val totalBebanKeluar = totalKomisiKurir + totalPengeluaran
        val labaBersih = totalKasMasuk - totalBebanKeluar

        val marginLabaPersen = if (totalKasMasuk > 0.0) {
            (labaBersih / totalKasMasuk) * 100.0
        } else {
            0.0
        }

        val collectionRatio = when {
            totalOmzetPenjualan > 0.0 -> {
                val settledOfPeriod = (totalOmzetPenjualan - piutangKasbonPeriode).coerceAtLeast(0.0)
                (settledOfPeriod / totalOmzetPenjualan).toFloat().coerceIn(0f, 1f)
            }
            pelunasanKasbonPeriode > 0.0 -> 1f
            else -> 0f
        }

        val expenseRatioActualPercent = when {
            totalKasMasuk > 0.0 -> (totalBebanKeluar / totalKasMasuk) * 100.0
            totalBebanKeluar > 0.0 -> 100.0
            else -> 0.0
        }
        val expenseRatioFraction = when {
            totalKasMasuk > 0.0 -> (totalBebanKeluar / totalKasMasuk).toFloat().coerceIn(0f, 1f)
            totalBebanKeluar > 0.0 -> 1f
            else -> 0f
        }

        val expenseCategories = LaporanTrendAndBreakdownBuilder.buildExpenseCategoryBreakdown(filteredExp, totalPengeluaran)
        val productBreakdown = LaporanTrendAndBreakdownBuilder.buildProductSalesBreakdown(filteredTx, totalOmzetPenjualan)
        val desaEntries = LaporanTrendAndBreakdownBuilder.buildDesaRankingEntries(filteredTx)
        val kurirEntries = LaporanTrendAndBreakdownBuilder.buildKurirRankingEntries(filteredTx)

        val (trendPoints, isMonthlyTrend) = LaporanTrendAndBreakdownBuilder.buildTrendPoints(
            filteredTx = filteredTx,
            filteredExp = filteredExp,
            filteredLogs = filteredLogsRaw,
            initialCashByTxId = initialCashByTxId,
            startTime = startTime,
            endTime = endTime,
            zoneId = zoneId
        )

        val hasPeriodActivity = filteredTx.isNotEmpty() || filteredExp.isNotEmpty() || filteredLogsRaw.isNotEmpty()

        return LaporanPeriodSummary(
            startTime = startTime,
            endTime = endTime,
            filteredTx = filteredTx,
            filteredExp = filteredExp,
            filteredKasbonLogs = filteredKasbonLogs,
            totalGalon = totalGalon,
            totalOmzetPenjualan = totalOmzetPenjualan,
            penjualanTunaiLangsung = penjualanTunaiLangsung,
            pelunasanKasbonPeriode = pelunasanKasbonPeriode,
            totalKasMasuk = totalKasMasuk,
            piutangKasbonPeriode = piutangKasbonPeriode,
            totalKomisiKurir = totalKomisiKurir,
            totalPengeluaran = totalPengeluaran,
            totalBebanKeluar = totalBebanKeluar,
            labaBersih = labaBersih,
            marginLabaPersen = marginLabaPersen,
            lunasCount = lunasCount,
            dpCount = dpCount,
            fullKasbonCount = fullKasbonCount,
            collectionRatio = collectionRatio,
            expenseRatioFraction = expenseRatioFraction,
            expenseRatioActualPercent = expenseRatioActualPercent,
            kasTunaiDariJual = kasTunaiDariJual,
            kasTunaiDariKasbon = kasTunaiDariKasbon,
            kasTransferDariJual = kasTransferDariJual,
            kasTransferDariKasbon = kasTransferDariKasbon,
            totalKasTunai = totalKasTunai,
            totalKasNonTunai = totalKasNonTunai,
            hasPeriodActivity = hasPeriodActivity,
            expenseCategories = expenseCategories,
            productBreakdown = productBreakdown,
            desaEntries = desaEntries,
            kurirEntries = kurirEntries,
            trendPoints = trendPoints,
            isMonthlyTrendGranularity = isMonthlyTrend
        )
    }

    /**
     * Ringkasan inti super-ringan (tanpa sorting, ranking, maupun titik grafik) untuk perbandingan periode cepat.
     */
    data class PeriodCoreTotals(
        val totalGalon: Int,
        val totalOmzet: Double,
        val totalKasMasuk: Double,
        val labaBersih: Double,
        val hasActivity: Boolean
    )

    fun computePeriodCoreTotals(
        activeAllTx: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        startTime: Long,
        endTime: Long,
        initialCashByTxId: Map<Int, Double>
    ): PeriodCoreTotals = LaporanProjectionAndAgingHelper.computePeriodCoreTotals(
        activeAllTx = activeAllTx,
        allPengeluaran = allPengeluaran,
        allKasbonLogs = allKasbonLogs,
        startTime = startTime,
        endTime = endTime,
        initialCashByTxId = initialCashByTxId
    )

    @Suppress("UNUSED_PARAMETER")
    fun calculateMonthlyComparison(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyComparisonSummary = LaporanProjectionAndAgingHelper.calculateMonthlyComparison(
        allTransaksi = allTransaksi,
        allKasbonLogs = allKasbonLogs,
        nowMillis = nowMillis,
        zoneId = zoneId
    )

    @Suppress("UNUSED_PARAMETER")
    fun calculateMonthlyProjection(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyProjectionSummary = LaporanProjectionAndAgingHelper.calculateMonthlyProjection(
        allTransaksi = allTransaksi,
        allPengeluaran = allPengeluaran,
        allKasbonLogs = allKasbonLogs,
        nowMillis = nowMillis,
        zoneId = zoneId
    )

    fun calculateMonthlyGallonProjection(
        allTransaksi: List<TransaksiDetail>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Int, Int> = LaporanProjectionAndAgingHelper.calculateMonthlyGallonProjection(
        allTransaksi = allTransaksi,
        nowMillis = nowMillis,
        zoneId = zoneId
    )

    fun calculateKasbonAging(
        allTransaksi: List<TransaksiDetail>,
        allPelanggan: List<Pelanggan>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): KasbonAgingSummary = LaporanProjectionAndAgingHelper.calculateKasbonAging(
        allTransaksi = allTransaksi,
        allPelanggan = allPelanggan,
        nowMillis = nowMillis,
        zoneId = zoneId
    )

    fun buildDailySummaryRows(
        summary: LaporanPeriodSummary,
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<FinancialTrendPoint> {
        val effectiveLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = computeInitialCashByTxId(allTransaksi, effectiveLogs)
        val filteredLogs = summary.filteredKasbonLogs.map { it.log }
        return LaporanTrendAndBreakdownBuilder.buildTrendPoints(
            filteredTx = summary.filteredTx,
            filteredExp = summary.filteredExp,
            filteredLogs = filteredLogs,
            initialCashByTxId = initialCashMap,
            startTime = summary.startTime,
            endTime = summary.endTime,
            zoneId = zoneId,
            forceDaily = true
        ).first
    }

    fun normalizeDesaName(rawAlamat: String?): String =
        LaporanProjectionAndAgingHelper.normalizeDesaName(rawAlamat)

    fun isNonCashPaymentMethod(metode: String?): Boolean =
        LaporanProjectionAndAgingHelper.isNonCashPaymentMethod(metode)

    fun escapeHtml(text: String?): String =
        LaporanProjectionAndAgingHelper.escapeHtml(text)

    fun escapeCsvField(raw: String?): String =
        LaporanProjectionAndAgingHelper.escapeCsvField(raw)

    internal fun extractReferencedSyncIds(transaksiSyncIds: String?): List<String> =
        LaporanProjectionAndAgingHelper.extractReferencedSyncIds(transaksiSyncIds)

    internal fun extractReferencedSyncAllocations(transaksiSyncIds: String?): List<Pair<String, Double?>> =
        LaporanProjectionAndAgingHelper.extractReferencedSyncAllocations(transaksiSyncIds)

    internal fun extractReferencedNotaIds(catatan: String?): List<Int> =
        LaporanProjectionAndAgingHelper.extractReferencedNotaIds(catatan)

    internal fun extractReferencedNotaAllocations(catatan: String?): List<Pair<Int, Double?>> =
        LaporanProjectionAndAgingHelper.extractReferencedNotaAllocations(catatan)

    fun calculateGrowthPercent(current: Double, previous: Double): Double =
        LaporanProjectionAndAgingHelper.calculateGrowthPercent(current, previous)

    fun buildSevenDayDashboardTrend(
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardSevenDayTrend = LaporanTrendAndBreakdownBuilder.buildSevenDayDashboardTrend(
        allTransaksi = allTransaksi,
        allKasbonLogs = allKasbonLogs,
        nowMillis = nowMillis,
        zoneId = zoneId
    )
}
