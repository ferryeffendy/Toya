package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Representasi pelunasan kasbon yang telah dipasangkan dengan nama pelanggan aktif/tercatat.
 */
data class KasbonLogDetail(
    val log: KasbonLog,
    val namaPelanggan: String
)

/**
 * Rincian pengeluaran berdasarkan kategori dalam suatu periode laporan.
 */
data class ExpenseCategorySummary(
    val kategori: String,
    val count: Int,
    val nominal: Double,
    val sharePercent: Double
)

/**
 * Rincian penjualan berdasarkan varian produk dalam suatu periode laporan.
 */
data class ProductSalesSummary(
    val namaProduk: String,
    val totalGalon: Int,
    val totalTransaksi: Int,
    val totalOmzet: Double,
    val sharePercent: Double
)

/**
 * Satu titik data tren keuangan (harian atau bulanan) untuk grafik Laporan Keuangan.
 */
data class FinancialTrendPoint(
    val bucketKey: String,
    val label: String,
    val fullDateLabel: String,
    val totalGalon: Int,
    val totalOmzet: Double,
    val kasMasuk: Double,
    val kasbonMasuk: Double,
    val bebanKeluar: Double,
    val labaBersih: Double
)

/**
 * Satu titik data harian pada Grafik Mini Tren 7 Hari di Dashboard Bento.
 */
data class DashboardSevenDayPoint(
    val dateKey: String,
    val dayShortLabel: String,
    val dateShortLabel: String,
    val kasMasuk: Double,
    val totalOmzet: Double,
    val totalGalon: Int,
    val orderCount: Int,
    val isToday: Boolean
)

/**
 * Agregasi tren penjualan 7 hari terakhir (H-6 s.d. Hari Ini) beserta perbandingan 7 hari sebelumnya.
 */
data class DashboardSevenDayTrend(
    val points: List<DashboardSevenDayPoint> = emptyList(),
    val totalKasMasuk7d: Double = 0.0,
    val totalGalon7d: Int = 0,
    val previous7dKasMasuk: Double = 0.0,
    val deltaPercent: Double? = null
)

/**
 * Ringkasan kesehatan piutang (umur kasbon aktif) lintas seluruh pelanggan.
 */
data class KasbonAgingSummary(
    val totalActiveNotes: Int,
    val totalActiveReceivable: Double,
    val bucket0To7Count: Int,
    val bucket0To7Amount: Double,
    val bucket8To30Count: Int,
    val bucket8To30Amount: Double,
    val bucketOver30Count: Int,
    val bucketOver30Amount: Double
)

/**
 * Ringkasan proyeksi akhir bulan yang dihitung dengan rumus arus kas yang sama persis dengan Laporan & Dashboard.
 */
data class MonthlyProjectionSummary(
    val monthGalon: Int,
    val projectedGalon: Int,
    val monthKasMasuk: Double,
    val monthNetProfit: Double,
    val projectedProfit: Double
)

/**
 * Perbandingan kas masuk bulan berjalan dengan bulan sebelumnya menggunakan sumber data yang seragam.
 */
data class MonthlyComparisonSummary(
    val bulanIniKasMasuk: Double,
    val bulanLaluKasMasuk: Double
)

/**
 * Ringkasan metrik keuangan lengkap untuk suatu rentang waktu laporan.
 * Menjadi Single Source of Truth bagi DashboardScreen, LaporanScreen, Proyeksi, Ekspor PDF, dan Ekspor CSV.
 */
data class LaporanPeriodSummary(
    val startTime: Long,
    val endTime: Long,
    val filteredTx: List<TransaksiDetail>,
    val filteredExp: List<Pengeluaran>,
    val filteredKasbonLogs: List<KasbonLogDetail>,
    val totalGalon: Int,
    val totalOmzetPenjualan: Double,
    val penjualanTunaiLangsung: Double,
    val pelunasanKasbonPeriode: Double,
    val totalKasMasuk: Double,
    val piutangKasbonPeriode: Double,
    val totalKomisiKurir: Double,
    val totalPengeluaran: Double,
    val totalBebanKeluar: Double,
    val labaBersih: Double,
    val marginLabaPersen: Double,
    val lunasCount: Int,
    val dpCount: Int,
    val fullKasbonCount: Int,
    val collectionRatio: Float,
    val expenseRatioFraction: Float,
    val expenseRatioActualPercent: Double,
    val kasTunaiDariJual: Double,
    val kasTunaiDariKasbon: Double,
    val kasTransferDariJual: Double,
    val kasTransferDariKasbon: Double,
    val totalKasTunai: Double,
    val totalKasNonTunai: Double,
    val hasPeriodActivity: Boolean,
    val expenseCategories: List<ExpenseCategorySummary>,
    val productBreakdown: List<ProductSalesSummary>,
    val desaEntries: List<RankingRawEntry>,
    val kurirEntries: List<RankingRawEntry>,
    val trendPoints: List<FinancialTrendPoint>,
    val isMonthlyTrendGranularity: Boolean
)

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
    private val DAY_LABEL_FORMATTER = DateTimeFormatter.ofPattern("dd/MM", INDONESIAN_LOCALE)
    private val DAY_FULL_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy", INDONESIAN_LOCALE)
    private val MONTH_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MMM yy", INDONESIAN_LOCALE)
    private val MONTH_FULL_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", INDONESIAN_LOCALE)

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

            // Tahap 1: Alokasikan log yang eksplisit menyebut syncId nota (lintas perangkat) atau ID nota lokal.
            // Prioritaskan nominal per-nota eksplisit jika tersedia; jika format lama tanpa nominal,
            // potong dari nota terbaru ke terlama (LIFO pada matchedNotes) karena pada FIFO hanya nota terakhir
            // yang bisa terbayar sebagian, sementara nota sebelumnya bisa memiliki DP awal.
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

            // Tahap 2: Alokasikan sisa log (misal hasil sinkronisasi lintas perangkat di mana local ID berbeda)
            // secara kronologis FIFO dengan two-pointer agar tidak mengalokasi sublist berulang (O(L + N)).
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

        val customerNameById = buildCustomerNameMap(allPelanggan, activeAllTx)
        val filteredLogsRaw = effectiveKasbonLogs
            .filter { it.tanggal in startTime..endTime && it.jumlah_bayar > 0.0 }
            .sortedWith(compareByDescending<KasbonLog> { it.tanggal }.thenByDescending { it.id })

        val filteredKasbonLogs = filteredLogsRaw.map { log ->
            KasbonLogDetail(
                log = log,
                namaPelanggan = customerNameById[log.id_pelanggan] ?: "Pelanggan"
            )
        }

        // Agregasi metrik transaksi dalam satu lintasan (single-pass) untuk menekan GC & iterasi ganda.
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

        // Rasio tertagih khusus untuk omzet penjualan periode ini (tidak terdistorsi pelunasan hutang lama)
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

        val expenseCategories = buildExpenseCategoryBreakdown(filteredExp, totalPengeluaran)
        val productBreakdown = buildProductSalesBreakdown(filteredTx, totalOmzetPenjualan)
        val desaEntries = buildDesaRankingEntries(filteredTx)
        val kurirEntries = buildKurirRankingEntries(filteredTx)

        val (trendPoints, isMonthlyTrend) = buildTrendPoints(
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
    ): PeriodCoreTotals {
        var totalGalon = 0
        var totalOmzet = 0.0
        var kasJual = 0.0
        var totalKomisi = 0.0
        var hasActivity = false

        for (detail in activeAllTx) {
            val tx = detail.transaksi
            if (tx.tanggal in startTime..endTime) {
                hasActivity = true
                totalGalon += tx.jumlah
                if (tx.total_harga.isFinite()) totalOmzet += tx.total_harga
                if (tx.total_komisi.isFinite()) totalKomisi += tx.total_komisi
                val initial = initialCashByTxId[tx.id] ?: 0.0
                if (initial.isFinite() && initial > 0.0) {
                    kasJual += initial
                }
            }
        }

        var kasbonMasuk = 0.0
        for (log in allKasbonLogs) {
            if (log.tanggal in startTime..endTime && log.jumlah_bayar.isFinite() && log.jumlah_bayar > 0.0) {
                hasActivity = true
                kasbonMasuk += log.jumlah_bayar
            }
        }

        var totalPengeluaran = 0.0
        for (exp in allPengeluaran) {
            if (exp.tanggal in startTime..endTime) {
                hasActivity = true
                if (exp.nominal.isFinite()) totalPengeluaran += exp.nominal
            }
        }

        val totalKasMasuk = kasJual + kasbonMasuk
        return PeriodCoreTotals(
            totalGalon = totalGalon,
            totalOmzet = totalOmzet,
            totalKasMasuk = totalKasMasuk,
            labaBersih = totalKasMasuk - (totalKomisi + totalPengeluaran),
            hasActivity = hasActivity
        )
    }

    /**
     * Menghitung perbandingan kas masuk bulan ini vs bulan lalu dengan jalur agregasi ringan
     * (tanpa membangun ranking/grafik) menggunakan formula arus kas yang identik.
     */
    fun calculateMonthlyComparison(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyComparisonSummary {
        val currentYm = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zoneId))
        val previousYm = currentYm.minusMonths(1)

        val currStart = currentYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val currEnd = currentYm.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val prevStart = previousYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevEnd = previousYm.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = computeInitialCashByTxId(allTransaksi, effectiveLogs)

        var bulanIniKas = 0.0
        var bulanLaluKas = 0.0

        for (detail in activeAllTx) {
            val tx = detail.transaksi
            val initial = initialCashMap[tx.id] ?: 0.0
            if (!initial.isFinite() || initial <= 0.0) continue
            when (tx.tanggal) {
                in currStart..currEnd -> bulanIniKas += initial
                in prevStart..prevEnd -> bulanLaluKas += initial
            }
        }
        for (log in effectiveLogs) {
            val amount = log.jumlah_bayar
            if (!amount.isFinite() || amount <= 0.0) continue
            when (log.tanggal) {
                in currStart..currEnd -> bulanIniKas += amount
                in prevStart..prevEnd -> bulanLaluKas += amount
            }
        }

        return MonthlyComparisonSummary(
            bulanIniKasMasuk = bulanIniKas,
            bulanLaluKasMasuk = bulanLaluKas
        )
    }

    /**
     * Menghitung proyeksi run-rate akhir bulan menggunakan kas masuk & laba bersih riil bulan berjalan.
     */
    fun calculateMonthlyProjection(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        allPelanggan: List<Pelanggan> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyProjectionSummary {
        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val ym = YearMonth.from(todayDate)
        val daysInMonth = ym.lengthOfMonth().coerceAtLeast(1)
        val currentDay = todayDate.dayOfMonth.coerceIn(1, daysInMonth)
        val remainingDays = (daysInMonth - currentDay).coerceAtLeast(0)

        val monthStart = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = ym.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = computeInitialCashByTxId(allTransaksi, effectiveLogs)
        val core = computePeriodCoreTotals(
            activeAllTx = activeAllTx,
            allPengeluaran = allPengeluaran,
            allKasbonLogs = effectiveLogs,
            startTime = monthStart,
            endTime = monthEnd,
            initialCashByTxId = initialCashMap
        )

        val avgGalon = core.totalGalon.toDouble() / currentDay.toDouble()
        val projectedGalon = (core.totalGalon + (avgGalon * remainingDays)).roundToInt().coerceAtLeast(core.totalGalon)
        val avgProfit = core.labaBersih / currentDay.toDouble()
        val projectedProfit = core.labaBersih + (avgProfit * remainingDays)

        return MonthlyProjectionSummary(
            monthGalon = core.totalGalon,
            projectedGalon = projectedGalon,
            monthKasMasuk = core.totalKasMasuk,
            monthNetProfit = core.labaBersih,
            projectedProfit = if (projectedProfit.isFinite()) projectedProfit else core.labaBersih
        )
    }

    /**
     * Menghitung ringkas (galon aktual bulan berjalan, estimasi galon akhir bulan)
     * menggunakan rumus run-rate harian yang identik dengan [calculateMonthlyProjection].
     */
    fun calculateMonthlyGallonProjection(
        allTransaksi: List<TransaksiDetail>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Int, Int> {
        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val ym = YearMonth.from(todayDate)
        val daysInMonth = ym.lengthOfMonth().coerceAtLeast(1)
        val currentDay = todayDate.dayOfMonth.coerceIn(1, daysInMonth)
        val remainingDays = (daysInMonth - currentDay).coerceAtLeast(0)

        val monthStart = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = ym.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val monthGalon = allTransaksi
            .asSequence()
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
            .filter { it.transaksi.tanggal in monthStart..monthEnd }
            .sumOf { it.transaksi.jumlah }

        val avgGalon = monthGalon.toDouble() / currentDay.toDouble()
        val projectedGalon = (monthGalon + (avgGalon * remainingDays))
            .roundToInt()
            .coerceAtLeast(monthGalon)

        return monthGalon to projectedGalon
    }

    /**
     * Menghitung rincian umur piutang kasbon aktif di seluruh depot (0–7 hari, 8–30 hari, > 30 hari).
     */
    fun calculateKasbonAging(
        allTransaksi: List<TransaksiDetail>,
        allPelanggan: List<Pelanggan>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): KasbonAgingSummary {
        val activeUnpaidNotes = allTransaksi
            .asSequence()
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
            .filter { it.transaksi.status.equals("Kasbon", ignoreCase = true) }
            .map { it.transaksi to it.transaksi.remainingKasbonAmount() }
            .filter { (_, sisa) -> sisa > 0.0 }
            .toList()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        var b0Count = 0
        var b0Amount = 0.0
        var b8Count = 0
        var b8Amount = 0.0
        var b30Count = 0
        var b30Amount = 0.0

        activeUnpaidNotes.forEach { (tx, sisa) ->
            val txDate = Instant.ofEpochMilli(tx.tanggal).atZone(zoneId).toLocalDate()
            val ageDays = ChronoUnit.DAYS.between(txDate, today).coerceAtLeast(0L)
            when {
                ageDays <= 7L -> {
                    b0Count++
                    b0Amount += sisa
                }
                ageDays <= 30L -> {
                    b8Count++
                    b8Amount += sisa
                }
                else -> {
                    b30Count++
                    b30Amount += sisa
                }
            }
        }

        val totalFromPelanggan = allPelanggan
            .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) && it.sisa_kasbon.isFinite() && it.sisa_kasbon > 0.0 }
            .sumOf { it.sisa_kasbon }
        val totalFromNotes = b0Amount + b8Amount + b30Amount
        val effectiveTotal = if (totalFromPelanggan > 0.0) totalFromPelanggan else totalFromNotes

        return KasbonAgingSummary(
            totalActiveNotes = activeUnpaidNotes.size,
            totalActiveReceivable = effectiveTotal,
            bucket0To7Count = b0Count,
            bucket0To7Amount = b0Amount,
            bucket8To30Count = b8Count,
            bucket8To30Amount = b8Amount,
            bucketOver30Count = b30Count,
            bucketOver30Amount = b30Amount
        )
    }

    /**
     * Menghasilkan baris ringkasan harian (atau bulanan jika rentang > 45 hari) yang jumlah kolomnya
     * konsisten 100% dengan ringkasan [summary] (memasukkan pelunasan kasbon, komisi, pengeluaran, dan laba).
     */
    fun buildDailySummaryRows(
        summary: LaporanPeriodSummary,
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<FinancialTrendPoint> {
        val effectiveLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = computeInitialCashByTxId(allTransaksi, effectiveLogs)
        val filteredLogs = summary.filteredKasbonLogs.map { it.log }
        return buildTrendPoints(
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

    /**
     * Menormalisasi nama desa/wilayah agar pengelompokan tidak terpecah akibat huruf besar/kecil,
     * nomor rumah, atau penanda placeholder pelanggan terhapus.
     */
    fun normalizeDesaName(rawAlamat: String?): String {
        val cleanDeletedPrefix = KaryawanScopeHelper.cleanPelangganAlamat(rawAlamat ?: "")
        if (cleanDeletedPrefix.isBlank() || cleanDeletedPrefix.trim() == "-") {
            return "Umum / TOYA"
        }
        val stripped = cleanDeletedPrefix.trim()
            .replace(DESA_PREFIX_REGEX, "")
            .replace(DESA_HOUSE_NUMBER_REGEX, "")
            .replace(DESA_TRAILING_NUM_REGEX, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()

        if (stripped.isBlank() || stripped == "-" || stripped.equals("umum", ignoreCase = true)) {
            return "Umum / TOYA"
        }

        return stripped.split(" ").joinToString(" ") { word ->
            val lower = word.lowercase(INDONESIAN_LOCALE)
            lower.replaceFirstChar { ch -> ch.titlecase(INDONESIAN_LOCALE) }
        }
    }

    /**
     * Menentukan apakah label metode bayar termasuk pembayaran non-tunai (Transfer/QRIS/Bank/E-Wallet).
     */
    fun isNonCashPaymentMethod(metode: String?): Boolean {
        val norm = metode?.trim()?.lowercase(INDONESIAN_LOCALE).orEmpty()
        if (norm.isBlank() || norm == "-" || norm == "cash" || norm == "tunai" || norm == "bayar sebagian") {
            return false
        }
        return norm.contains("transfer") ||
            norm.contains("qris") ||
            norm.contains("bank") ||
            norm.contains("bca") ||
            norm.contains("bri") ||
            norm.contains("bni") ||
            norm.contains("mandiri") ||
            norm.contains("dana") ||
            norm.contains("ovo") ||
            norm.contains("gopay") ||
            norm.contains("non")
    }

    /**
     * Meng-escape teks bebas agar aman disisipkan ke tabel HTML laporan PDF.
     */
    fun escapeHtml(text: String?): String {
        if (text.isNullOrEmpty()) return ""
        val sb = StringBuilder(text.length + 16)
        text.forEach { ch ->
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Meng-escape satu sel CSV sesuai standar RFC 4180 dan menetralkan pemicu rumus spreadsheet
     * (`=`, `+`, `@`, `\t`, `\r`, atau `-` formula) agar aman dari CSV Formula Injection
     * saat dibuka di Microsoft Excel & Google Sheets.
     */
    fun escapeCsvField(raw: String?): String {
        val rawValue = raw.orEmpty()
        val sanitized = if (isCsvFormulaPayload(rawValue)) {
            "'$rawValue"
        } else {
            rawValue
        }
        val needsQuotes = sanitized.contains(',') || sanitized.contains('"') || sanitized.contains('\n') || sanitized.contains('\r')
        return if (needsQuotes) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    private fun isCsvFormulaPayload(value: String): Boolean {
        if (value.isEmpty()) return false
        val first = value[0]
        if (first == '=' || first == '+' || first == '@' || first == '\t' || first == '\r') {
            return true
        }
        if (first == '-' && value.length > 1) {
            val rest = value.substring(1).trim()
            val isPlainNegativeNumber = rest.isNotEmpty() && rest.all { it.isDigit() || it == '.' || it == ',' || it == '%' }
            if (!isPlainNegativeNumber) return true
        }
        return false
    }

    internal fun extractReferencedSyncIds(transaksiSyncIds: String?): List<String> {
        return extractReferencedSyncAllocations(transaksiSyncIds).map { it.first }
    }

    internal fun extractReferencedSyncAllocations(transaksiSyncIds: String?): List<Pair<String, Double?>> {
        if (transaksiSyncIds.isNullOrBlank()) return emptyList()
        return transaksiSyncIds.split(',')
            .mapNotNull { token ->
                val clean = token.trim()
                if (clean.isEmpty()) return@mapNotNull null
                val sepIdx = clean.lastIndexOf(':')
                if (sepIdx > 0) {
                    val syncId = clean.substring(0, sepIdx).trim()
                    if (syncId.isEmpty()) return@mapNotNull null
                    val amt = clean.substring(sepIdx + 1).trim().toDoubleOrNull()
                        ?.takeIf { it.isFinite() && it > 0.0 }
                    syncId to amt
                } else {
                    clean to null
                }
            }
    }

    internal fun extractReferencedNotaIds(catatan: String?): List<Int> {
        if (catatan.isNullOrBlank()) return emptyList()
        return NOTA_REF_REGEX.findAll(catatan)
            .mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
            .toList()
    }

    internal fun extractReferencedNotaAllocations(catatan: String?): List<Pair<Int, Double?>> {
        if (catatan.isNullOrBlank()) return emptyList()
        return NOTA_ALLOC_REGEX.findAll(catatan)
            .mapNotNull { match ->
                val id = match.groupValues.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                val rawAmt = match.groupValues.getOrNull(2).orEmpty()
                val parsedAmt = if (rawAmt.isNotBlank()) {
                    rawAmt.replace(".", "").replace(",", ".").toDoubleOrNull()
                } else {
                    null
                }
                id to parsedAmt
            }
            .toList()
    }

    private fun buildCustomerNameMap(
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

    private fun buildExpenseCategoryBreakdown(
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

    private fun buildProductSalesBreakdown(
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

    private fun buildDesaRankingEntries(filteredTx: List<TransaksiDetail>): List<RankingRawEntry> {
        return filteredTx
            .groupBy { tx -> normalizeDesaName(tx.pelanggan?.alamat) }
            .map { (desa, list) ->
                RankingRawEntry(
                    title = desa,
                    totalGalon = list.sumOf { it.transaksi.jumlah },
                    totalTransaksi = list.size,
                    totalPendapatan = list.sumOf { it.transaksi.total_harga }
                )
            }
    }

    private fun buildKurirRankingEntries(filteredTx: List<TransaksiDetail>): List<RankingRawEntry> {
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

    private fun buildTrendPoints(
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

    /**
     * Menghitung selisih persentase pertumbuhan antara [current] dan [previous].
     */
    fun calculateGrowthPercent(current: Double, previous: Double): Double {
        if (!current.isFinite() || !previous.isFinite() || abs(previous) < 0.01) return 0.0
        return ((current - previous) / previous) * 100.0
    }

    /**
     * Membangun 7 titik harian berurutan (H-6 s.d. Hari Ini) secara konsisten dengan rumus arus kas
     * [summarizePeriod], lengkap dengan perbandingan terhadap 7 hari sebelumnya (H-13 s.d. H-7).
     */
    fun buildSevenDayDashboardTrend(
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardSevenDayTrend {
        val activeTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val windowStart = today.minusDays(6)
        val prevWindowStart = today.minusDays(13)
        val prevWindowEnd = today.minusDays(7)

        val windowStartMillis = prevWindowStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val windowEndMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val initialCashByTxId = computeInitialCashByTxId(allTransaksi, effectiveLogs)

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

        var prev7dKasMasuk = 0.0

        for (detail in activeTx) {
            val tx = detail.transaksi
            if (tx.tanggal !in windowStartMillis..windowEndMillis) continue
            val txDate = Instant.ofEpochMilli(tx.tanggal).atZone(zoneId).toLocalDate()
            val txCash = initialCashByTxId[tx.id] ?: 0.0
            if (!txDate.isBefore(windowStart) && !txDate.isAfter(today)) {
                val acc = dayMap[txDate]
                if (acc != null) {
                    acc.kasMasuk += txCash
                    acc.omzet += tx.total_harga.coerceAtLeast(0.0)
                    acc.galon += tx.jumlah.coerceAtLeast(0)
                    acc.orders += 1
                }
            } else if (!txDate.isBefore(prevWindowStart) && !txDate.isAfter(prevWindowEnd)) {
                prev7dKasMasuk += txCash
            }
        }

        for (log in effectiveLogs) {
            if (log.tanggal !in windowStartMillis..windowEndMillis) continue
            val logDate = Instant.ofEpochMilli(log.tanggal).atZone(zoneId).toLocalDate()
            val paid = log.jumlah_bayar.coerceAtLeast(0.0)
            if (!logDate.isBefore(windowStart) && !logDate.isAfter(today)) {
                dayMap[logDate]?.let { it.kasMasuk += paid }
            } else if (!logDate.isBefore(prevWindowStart) && !logDate.isAfter(prevWindowEnd)) {
                prev7dKasMasuk += paid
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
        val deltaPct = if (prev7dKasMasuk >= 1.0) {
            calculateGrowthPercent(total7dCash, prev7dKasMasuk)
        } else {
            null
        }

        return DashboardSevenDayTrend(
            points = points,
            totalKasMasuk7d = total7dCash,
            totalGalon7d = total7dGalon,
            previous7dKasMasuk = prev7dKasMasuk,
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
