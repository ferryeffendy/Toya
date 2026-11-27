package com.example.util

import com.example.data.entity.DepotProfile
import com.example.data.entity.PerawatanLog
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Klasifikasi mutu air jadi (permeate) berdasarkan pembacaan TDS (ppm).
 */
enum class TdsWaterQuality {
    MURNI,      // <= 10 ppm (standar air RO sangat murni)
    LAYAK,      // > 10 .. <= 50 ppm (masih layak konsumsi)
    PERLU_CEK   // > 50 ppm (indikasi filter/membran perlu dicek)
}

/**
 * Arah pergerakan tren TDS air jadi dibandingkan pengukuran sebelumnya.
 */
enum class TdsTrendDirection {
    STABIL,
    MEMBAIK,
    MENINGKAT,
    BELUM_CUKUP_DATA
}

/**
 * Satu titik riwayat pengukuran TDS yang diekstrak secara aman dari [PerawatanLog.catatan].
 */
data class TdsTrendPoint(
    val logSyncId: String,
    val tanggalSelesai: Long,
    val tdsJadiPpm: Double,
    val tdsBakuPpm: Double? = null,
    val rejectionPercent: Double? = null,
    val flowDropPercent: Double? = null,
    val quality: TdsWaterQuality,
    val sourceName: String
)

/**
 * Ringkasan total biaya dan frekuensi pengerjaan perawatan dalam satu bulan kalender.
 */
data class MonthlyCostPoint(
    val year: Int,
    val month: Int,
    val shortLabel: String,
    val totalBiaya: Double,
    val logCount: Int
)

/**
 * Proporsi pengeluaran perawatan per nama komponen untuk bar distribusi.
 */
data class ComponentCostShare(
    val componentName: String,
    val totalBiaya: Double,
    val logCount: Int,
    val ratio: Float
)

/**
 * Tingkat kesehatan operasional mesin depot secara menyeluruh.
 */
enum class DepotHealthLevel {
    PRIMA,            // 80..100
    PERLU_PERHATIAN,  // 55..79
    SEGERA_CEK        // 0..54
}

/**
 * Ringkasan skor kesehatan mesin depot (0-100) yang adaptif terhadap tipe depot (RO / Mineral / Keduanya).
 */
data class DepotHealthSummary(
    val score: Int,
    val level: DepotHealthLevel,
    val scheduleScore: Int,
    val tdsScore: Int?,
    val torenScore: Int?,
    val latestTdsPoint: TdsTrendPoint?,
    val isTorenLowStock: Boolean,
    val currentTankStockLiters: Double,
    val supportsRo: Boolean,
    val supportsMineral: Boolean,
    val overdueCount: Int,
    val dueActionCount: Int,
    val safeCount: Int,
    val totalCount: Int
)

/**
 * Mesin analitik murni untuk Menu Perawatan TOYA tanpa perubahan skema database Room maupun Firestore.
 * Mengekstrak tren TDS dari riwayat perawatan, menyusun tren biaya 6 bulan, distribusi biaya komponen,
 * serta menghitung Skor Kesehatan Depot secara deterministik.
 */
object PerawatanAnalyticsEngine {

    const val TDS_PURE_MAX_PPM = 10.0
    const val TDS_ACCEPTABLE_MAX_PPM = 50.0
    private const val TDS_DELTA_SIGNIFICANT_PPM = 2.0

    // Format baku dari RoMembraneCalculator.buildHistoryNote:
    // "Rejeksi TDS: 96,5% (Baku 320,0 ppm -> Jadi 11,2 ppm)"
    private val STRUCTURED_TDS_PAIR_REGEX = Regex(
        pattern = """Baku\s+([0-9][0-9.,]*)\s*ppm\s*(?:->|→)\s*Jadi\s+([0-9][0-9.,]*)\s*ppm""",
        option = RegexOption.IGNORE_CASE
    )
    private val STRUCTURED_REJECTION_REGEX = Regex(
        pattern = """Rejeksi\s*TDS\s*[:=]?\s*([0-9][0-9.,]*)\s*%""",
        option = RegexOption.IGNORE_CASE
    )
    private val STRUCTURED_FLOW_DROP_REGEX = Regex(
        pattern = """Penurunan\s*Flow\s*[:=]?\s*(-?[0-9][0-9.,]*)\s*%""",
        option = RegexOption.IGNORE_CASE
    )
    // Format catatan manual umum: "TDS turun ke 12 ppm", "TDS: 14,5 ppm", "11 ppm"
    private val MANUAL_TDS_PPM_REGEX = Regex(
        pattern = """(?:tds[^0-9\n]{0,18})?([0-9]+(?:[.,][0-9]+)?)\s*ppm\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val MONTH_LABELS_ID = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    /**
     * Mengklasifikasikan mutu air berdasarkan nilai TDS air jadi (ppm).
     */
    fun classifyTdsQuality(tdsJadiPpm: Double): TdsWaterQuality = when {
        tdsJadiPpm <= TDS_PURE_MAX_PPM -> TdsWaterQuality.MURNI
        tdsJadiPpm <= TDS_ACCEPTABLE_MAX_PPM -> TdsWaterQuality.LAYAK
        else -> TdsWaterQuality.PERLU_CEK
    }

    /**
     * Mengekstrak satu pembacaan TDS dari catatan [PerawatanLog] (baik hasil Kalkulator RO maupun manual).
     * Mengembalikan null jika catatan tidak memuat pembacaan TDS yang valid.
     */
    fun extractTdsPoint(log: PerawatanLog): TdsTrendPoint? {
        val note = log.catatan.trim()
        if (note.isEmpty()) return null

        val pairMatch = STRUCTURED_TDS_PAIR_REGEX.find(note)
        if (pairMatch != null) {
            val baku = parseLocaleNumber(pairMatch.groupValues[1])
            val jadi = parseLocaleNumber(pairMatch.groupValues[2])
            if (jadi != null && jadi >= 0.0 && jadi <= 10000.0) {
                val rejectionFromText = STRUCTURED_REJECTION_REGEX.find(note)
                    ?.groupValues?.getOrNull(1)
                    ?.let(::parseLocaleNumber)
                val computedRejection = if (rejectionFromText != null) {
                    rejectionFromText
                } else if (baku != null && baku > 0.0) {
                    (((baku - jadi) / baku) * 100.0).coerceIn(0.0, 100.0)
                } else {
                    null
                }
                val flowDrop = STRUCTURED_FLOW_DROP_REGEX.find(note)
                    ?.groupValues?.getOrNull(1)
                    ?.let(::parseLocaleNumber)
                return TdsTrendPoint(
                    logSyncId = log.syncId,
                    tanggalSelesai = log.tanggalSelesai,
                    tdsJadiPpm = jadi,
                    tdsBakuPpm = baku,
                    rejectionPercent = computedRejection,
                    flowDropPercent = flowDrop,
                    quality = classifyTdsQuality(jadi),
                    sourceName = log.namaPerawatan.ifBlank { "Cek TDS" }
                )
            }
        }

        // Hindari salah baca pada catatan CIP kimia kecuali ada kata TDS eksplisit
        val mentionsTds = note.contains("tds", ignoreCase = true) ||
            log.namaPerawatan.contains("tds", ignoreCase = true) ||
            log.namaPerawatan.contains("membran", ignoreCase = true)
        val isCipLog = log.namaPerawatan.contains("cip", ignoreCase = true)
        if (!mentionsTds || (isCipLog && !note.contains("tds", ignoreCase = true))) {
            return null
        }

        val manualMatch = MANUAL_TDS_PPM_REGEX.find(note) ?: return null
        val tdsValue = parseLocaleNumber(manualMatch.groupValues[1]) ?: return null
        if (tdsValue < 0.0 || tdsValue > 5000.0) return null

        return TdsTrendPoint(
            logSyncId = log.syncId,
            tanggalSelesai = log.tanggalSelesai,
            tdsJadiPpm = tdsValue,
            tdsBakuPpm = null,
            rejectionPercent = null,
            flowDropPercent = null,
            quality = classifyTdsQuality(tdsValue),
            sourceName = log.namaPerawatan.ifBlank { "Cek TDS" }
        )
    }

    /**
     * Membangun seri tren TDS kronologis (terlama -> terbaru) maksimal [maxPoints] titik terakhir.
     */
    fun buildTdsTrend(
        logs: List<PerawatanLog>,
        maxPoints: Int = 12
    ): List<TdsTrendPoint> {
        if (logs.isEmpty() || maxPoints <= 0) return emptyList()
        val points = logs
            .mapNotNull(::extractTdsPoint)
            .sortedWith(compareBy<TdsTrendPoint> { it.tanggalSelesai }.thenBy { it.logSyncId })
        return if (points.size > maxPoints) {
            points.takeLast(maxPoints)
        } else {
            points
        }
    }

    /**
     * Menentukan arah tren TDS air jadi dari titik terbaru dibandingkan titik sebelumnya.
     */
    fun evaluateTdsTrendDirection(points: List<TdsTrendPoint>): TdsTrendDirection {
        if (points.size < 2) return TdsTrendDirection.BELUM_CUKUP_DATA
        val latest = points.last().tdsJadiPpm
        val previous = points[points.size - 2].tdsJadiPpm
        val delta = latest - previous
        return when {
            delta >= TDS_DELTA_SIGNIFICANT_PPM -> TdsTrendDirection.MENINGKAT
            delta <= -TDS_DELTA_SIGNIFICANT_PPM -> TdsTrendDirection.MEMBAIK
            else -> TdsTrendDirection.STABIL
        }
    }

    /**
     * Menghitung tren total biaya perawatan selama [months] bulan terakhir hingga bulan [nowMillis].
     */
    fun buildMonthlyCostTrend(
        logs: List<PerawatanLog>,
        months: Int = 6,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<MonthlyCostPoint> {
        val safeMonths = months.coerceIn(1, 12)
        val currentYm = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zone))
        val targetMonths = (safeMonths - 1 downTo 0).map { currentYm.minusMonths(it.toLong()) }
        val windowStartMillis = targetMonths.first().atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val windowEndExclusiveMillis = currentYm.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val totalsByYm = HashMap<YearMonth, Double>(safeMonths * 2)
        val countsByYm = HashMap<YearMonth, Int>(safeMonths * 2)
        for (log in logs) {
            val ts = log.tanggalSelesai
            if (ts < windowStartMillis || ts >= windowEndExclusiveMillis) continue
            val logYm = YearMonth.from(Instant.ofEpochMilli(ts).atZone(zone))
            val safeCost = if (log.biaya.isFinite()) log.biaya.coerceAtLeast(0.0) else 0.0
            totalsByYm[logYm] = (totalsByYm[logYm] ?: 0.0) + safeCost
            countsByYm[logYm] = (countsByYm[logYm] ?: 0) + 1
        }

        return targetMonths.map { ym ->
            val label = MONTH_LABELS_ID.getOrElse(ym.monthValue - 1) { ym.monthValue.toString() }
            MonthlyCostPoint(
                year = ym.year,
                month = ym.monthValue,
                shortLabel = label,
                totalBiaya = totalsByYm[ym] ?: 0.0,
                logCount = countsByYm[ym] ?: 0
            )
        }
    }

    /**
     * Menghitung distribusi komponen berbiaya terbesar (hanya komponen dengan biaya > 0).
     */
    fun buildComponentCostBreakdown(
        logs: List<PerawatanLog>,
        limit: Int = 4
    ): List<ComponentCostShare> {
        if (logs.isEmpty() || limit <= 0) return emptyList()
        val totals = linkedMapOf<String, Pair<Double, Int>>()
        var grandTotal = 0.0
        for (log in logs) {
            val safeCost = if (log.biaya.isFinite()) log.biaya.coerceAtLeast(0.0) else 0.0
            if (safeCost <= 0.0) continue
            grandTotal += safeCost
            val key = log.namaPerawatan.trim().ifBlank { "Perawatan" }
            val current = totals[key] ?: (0.0 to 0)
            totals[key] = (current.first + safeCost) to (current.second + 1)
        }
        if (grandTotal <= 0.0) return emptyList()

        return totals.entries
            .sortedByDescending { it.value.first }
            .take(limit)
            .map { (name, pair) ->
                ComponentCostShare(
                    componentName = name,
                    totalBiaya = pair.first,
                    logCount = pair.second,
                    ratio = (pair.first / grandTotal).toFloat().coerceIn(0f, 1f)
                )
            }
    }

    /**
     * Mengekstrak daftar nama komponen unik dari riwayat untuk chip filter komponen.
     */
    fun extractAvailableComponents(logs: List<PerawatanLog>): List<String> {
        if (logs.isEmpty()) return emptyList()
        val freq = linkedMapOf<String, Int>()
        for (log in logs) {
            val clean = log.namaPerawatan.trim()
            if (clean.isNotEmpty()) {
                freq[clean] = (freq[clean] ?: 0) + 1
            }
        }
        return freq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase(Locale.ROOT) })
            .map { it.key }
    }

    /**
     * Menghitung Skor Kesehatan Depot (0..100) berdasarkan:
     * - Kepatuhan jadwal perawatan (selalu aktif)
     * - Mutu TDS / rejeksi terakhir (bila depot mendukung RO dan sudah ada catatan TDS)
     * - Ketersediaan stok air toren (bila depot mendukung Mineral dan kapasitas > 0)
     */
    fun computeDepotHealthSummary(
        depotProfile: DepotProfile,
        stats: PerawatanScheduleStats,
        latestTdsPoint: TdsTrendPoint?
    ): DepotHealthSummary {
        val supportsRo = depotProfile.isRoSupported()
        val supportsMineral = depotProfile.isMineralSupported()

        // 1. Sub-skor jadwal (0..100): penalti lebih berat untuk item terlambat dibanding H-3
        val scheduleScore = if (stats.totalCount <= 0) {
            100
        } else {
            val overduePenalty = stats.overdueCount * 24.0
            val dueTodayPenalty = stats.dueTodayCount * 10.0
            val soonPenalty = stats.soonCount * 5.0
            val normalizedPenalty = ((overduePenalty + dueTodayPenalty + soonPenalty) / stats.totalCount.toDouble()) * 2.5
            val safeCompliance = if (stats.complianceRatio.isFinite()) stats.complianceRatio.coerceIn(0f, 1f) else 0f
            val complianceBase = safeCompliance * 100.0
            ((complianceBase * 0.55) + ((100.0 - normalizedPenalty).coerceIn(0.0, 100.0) * 0.45))
                .roundToInt()
                .coerceIn(0, 100)
        }

        // 2. Sub-skor TDS (hanya jika mendukung RO & sudah pernah ada catatan TDS)
        val tdsScore: Int? = if (supportsRo && latestTdsPoint != null) {
            when {
                latestTdsPoint.rejectionPercent != null && latestTdsPoint.rejectionPercent.isFinite() -> {
                    when {
                        latestTdsPoint.tdsJadiPpm <= TDS_PURE_MAX_PPM && latestTdsPoint.rejectionPercent >= 90.0 -> 100
                        latestTdsPoint.rejectionPercent > 96.0 -> 96
                        latestTdsPoint.rejectionPercent >= 90.0 -> 72
                        else -> 38
                    }
                }
                else -> when (latestTdsPoint.quality) {
                    TdsWaterQuality.MURNI -> 100
                    TdsWaterQuality.LAYAK -> 78
                    TdsWaterQuality.PERLU_CEK -> 42
                }
            }
        } else {
            null
        }

        // 3. Sub-skor Toren (hanya jika mendukung Mineral; kompatibilitas legacy)
        val safeStockLiters = if (depotProfile.currentTankStockLiters.isFinite()) depotProfile.currentTankStockLiters.coerceAtLeast(0.0) else 0.0
        val safeCapacityLiters = if (depotProfile.tankCapacityLiters.isFinite()) depotProfile.tankCapacityLiters.coerceAtLeast(0.0) else 0.0
        val isTorenLow = supportsMineral && TorenWaterCalculator.isLowStock(safeStockLiters)
        val torenScore: Int? = if (supportsMineral) {
            val ratio = TorenWaterCalculator.calculateProgressRatio(
                safeStockLiters,
                safeCapacityLiters
            )
            when {
                safeStockLiters <= TorenWaterCalculator.CRITICAL_THRESHOLD_LITERS -> 35
                isTorenLow -> 62
                ratio >= 0.40f -> 100
                else -> 82
            }
        } else {
            null
        }

        // Bobot adaptif sesuai komponen metrik yang tersedia
        val weightedParts = mutableListOf(scheduleScore to 0.55)
        if (tdsScore != null) weightedParts.add(tdsScore to 0.25)
        if (torenScore != null) weightedParts.add(torenScore to 0.20)
        val totalWeight = weightedParts.sumOf { it.second }.coerceAtLeast(0.01)
        val finalScore = (weightedParts.sumOf { it.first * it.second } / totalWeight)
            .roundToInt()
            .coerceIn(0, 100)

        val level = when {
            finalScore >= 80 && stats.overdueCount == 0 -> DepotHealthLevel.PRIMA
            finalScore >= 55 -> DepotHealthLevel.PERLU_PERHATIAN
            else -> DepotHealthLevel.SEGERA_CEK
        }

        return DepotHealthSummary(
            score = finalScore,
            level = level,
            scheduleScore = scheduleScore,
            tdsScore = tdsScore,
            torenScore = torenScore,
            latestTdsPoint = latestTdsPoint,
            isTorenLowStock = isTorenLow,
            currentTankStockLiters = depotProfile.currentTankStockLiters,
            supportsRo = supportsRo,
            supportsMineral = supportsMineral,
            overdueCount = stats.overdueCount,
            dueActionCount = stats.dueActionCount,
            safeCount = stats.safeCount,
            totalCount = stats.totalCount
        )
    }

    /**
     * Mem-parsing angka lokal Indonesia (mendukung ribuan titik seperti "1.250,5" maupun desimal koma/titik).
     */
    internal fun parseLocaleNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val normalized = when {
            trimmed.contains('.') && trimmed.contains(',') -> {
                // Contoh Indonesia: 1.250,5 -> 1250.5
                trimmed.replace(".", "").replace(',', '.')
            }
            trimmed.contains(',') -> trimmed.replace(',', '.')
            trimmed.count { it == '.' } > 1 -> trimmed.replace(".", "")
            trimmed.contains('.') -> {
                val afterDot = trimmed.substringAfterLast('.')
                if (afterDot.length == 3 && trimmed.substringBeforeLast('.').length in 1..3) {
                    // Contoh ribuan "2.000" -> 2000
                    trimmed.replace(".", "")
                } else {
                    trimmed
                }
            }
            else -> trimmed
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}
