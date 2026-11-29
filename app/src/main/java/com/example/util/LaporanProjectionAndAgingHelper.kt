package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modul pendukung kalkulasi proyeksi bulanan, perbandingan kas masuk, analisis umur piutang (kasbon aging),
 * normalisasi desa, dan sanitasi CSV/HTML untuk [LaporanFinanceCalculator].
 */
internal object LaporanProjectionAndAgingHelper {

    private val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")
    private val NOTA_REF_REGEX = Regex("(?:Nota\\s+#|,\\s*#)(\\d+)", RegexOption.IGNORE_CASE)
    private val NOTA_ALLOC_REGEX = Regex("(?:Nota\\s+#|,\\s*#)(\\d+)(?:\\s*\\(Rp[\\s\\u00A0]*([0-9.,]+)\\))?", RegexOption.IGNORE_CASE)
    private val DESA_PREFIX_REGEX = Regex("(?i)^(jl\\.?\\s*raya|jalan\\s*raya|jl\\.?|jalan|desa|ds\\.?|kp\\.?|kampung|kel\\.?|kelurahan|dusun|dsn\\.?|perum\\.?|perumahan)\\s+")
    private val DESA_HOUSE_NUMBER_REGEX = Regex("(?i)\\s+(no\\.?|nomor|blok|rt|rw|#)\\s*[0-9a-zA-Z/.-]+.*$")
    private val DESA_TRAILING_NUM_REGEX = Regex("\\s+#?[0-9]+$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun computePeriodCoreTotals(
        activeAllTx: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        startTime: Long,
        endTime: Long,
        initialCashByTxId: Map<Int, Double>
    ): LaporanFinanceCalculator.PeriodCoreTotals {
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
        return LaporanFinanceCalculator.PeriodCoreTotals(
            totalGalon = totalGalon,
            totalOmzet = totalOmzet,
            totalKasMasuk = totalKasMasuk,
            labaBersih = totalKasMasuk - (totalKomisi + totalPengeluaran),
            hasActivity = hasActivity
        )
    }

    fun calculateMonthlyComparison(
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        nowMillis: Long,
        zoneId: ZoneId
    ): MonthlyComparisonSummary {
        val currentYm = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zoneId))
        val previousYm = currentYm.minusMonths(1)

        val currStart = currentYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val currEnd = currentYm.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val prevStart = previousYm.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevEnd = previousYm.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = LaporanFinanceCalculator.filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = LaporanFinanceCalculator.computeInitialCashByTxId(allTransaksi, effectiveLogs)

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

    fun calculateMonthlyProjection(
        allTransaksi: List<TransaksiDetail>,
        allPengeluaran: List<Pengeluaran>,
        allKasbonLogs: List<KasbonLog>,
        nowMillis: Long,
        zoneId: ZoneId
    ): MonthlyProjectionSummary {
        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val ym = YearMonth.from(todayDate)
        val daysInMonth = ym.lengthOfMonth().coerceAtLeast(1)
        val currentDay = todayDate.dayOfMonth.coerceIn(1, daysInMonth)
        val remainingDays = (daysInMonth - currentDay).coerceAtLeast(0)

        val monthStart = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthEnd = ym.atEndOfMonth().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val activeAllTx = allTransaksi.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
        val effectiveLogs = LaporanFinanceCalculator.filterEffectiveKasbonLogs(allTransaksi, allKasbonLogs)
        val initialCashMap = LaporanFinanceCalculator.computeInitialCashByTxId(allTransaksi, effectiveLogs)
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

    fun calculateMonthlyGallonProjection(
        allTransaksi: List<TransaksiDetail>,
        nowMillis: Long,
        zoneId: ZoneId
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

    fun calculateKasbonAging(
        allTransaksi: List<TransaksiDetail>,
        allPelanggan: List<Pelanggan>,
        nowMillis: Long,
        zoneId: ZoneId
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

    fun extractReferencedSyncIds(transaksiSyncIds: String?): List<String> {
        return extractReferencedSyncAllocations(transaksiSyncIds).map { it.first }
    }

    fun extractReferencedSyncAllocations(transaksiSyncIds: String?): List<Pair<String, Double?>> {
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

    fun extractReferencedNotaIds(catatan: String?): List<Int> {
        if (catatan.isNullOrBlank()) return emptyList()
        return NOTA_REF_REGEX.findAll(catatan)
            .mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
            .toList()
    }

    fun extractReferencedNotaAllocations(catatan: String?): List<Pair<Int, Double?>> {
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

    fun calculateGrowthPercent(current: Double, previous: Double): Double {
        if (!current.isFinite() || !previous.isFinite() || abs(previous) < 0.01) return 0.0
        return ((current - previous) / previous) * 100.0
    }
}
