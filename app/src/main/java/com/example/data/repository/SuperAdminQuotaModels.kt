package com.example.data.repository

import androidx.compose.runtime.Immutable
import kotlin.math.ceil
import kotlin.math.max

enum class SuperAdminQuotaLevel {
    SAFE,
    MODERATE,
    HEAVY,
    CRITICAL
}

enum class SuperAdminDepotSortOption {
    LAST_ACTIVE,
    QUOTA_DESC,
    NEWEST_REGISTERED,
    MOST_STAFF
}

enum class SuperAdminRoleFilter {
    ALL,
    OWNER,
    STAFF
}

@Immutable
data class SuperAdminDepotUsageStats(
    val depotId: String,
    val transaksiCount: Long,
    val pelangganCount: Long,
    val produkCount: Long,
    val kurirCount: Long,
    val kasbonLogCount: Long = 0L,
    val pengeluaranCount: Long = 0L,
    val perawatanJadwalCount: Long = 0L,
    val perawatanLogCount: Long = 0L,
    val countQueryReadsConsumed: Long = 8L
) {
    val totalSubcollectionDocs: Long
        get() = transaksiCount + pelangganCount + produkCount + kurirCount +
            kasbonLogCount + pengeluaranCount + perawatanJadwalCount + perawatanLogCount
}

@Immutable
data class SuperAdminDepotQuotaSummary(
    val depotId: String,
    val stats: SuperAdminDepotUsageStats,
    val totalDocuments: Long,
    val estimatedStorageBytes: Long,
    val storagePercentOfSpark: Float,
    val estimatedDailyReads: Long,
    val estimatedDailyWrites: Long,
    val initialSyncReads: Long,
    val quotaLevel: SuperAdminQuotaLevel
)

@Immutable
data class SuperAdminGlobalQuotaSummary(
    val scannedDepotCount: Int = 0,
    val totalDepotCount: Int = 0,
    val totalDocuments: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val storagePercentOfSpark: Float = 0f,
    val totalEstimatedDailyReads: Long = 0L,
    val readsPercentOfSpark: Float = 0f,
    val totalEstimatedDailyWrites: Long = 0L,
    val writesPercentOfSpark: Float = 0f,
    val overallLevel: SuperAdminQuotaLevel = SuperAdminQuotaLevel.SAFE
)

/**
 * Kalkulator estimasi kuota Firestore (berdasarkan batas Spark Plan resmi Google Cloud Firestore):
 * - Storage gratis: 1 GiB (1.073.741.824 byte)
 * - Reads gratis: 50.000 / hari
 * - Writes gratis: 20.000 / hari
 * - Aggregation `count()` billing: 1 read per 1.000 index entries (min 1 read per koleksi).
 */
object FirestoreQuotaCalculator {
    const val SPARK_STORAGE_BYTES: Long = 1024L * 1024L * 1024L // 1 GiB
    const val SPARK_DAILY_READS: Long = 50_000L
    const val SPARK_DAILY_WRITES: Long = 20_000L

    // Rata-rata ukuran dokumen + overhead path + index Firestore per koleksi (byte)
    const val BYTES_DEPOT_BASE = 1_750L // depot doc + owner user doc
    const val BYTES_PER_STAFF_LINK = 450L
    const val BYTES_PER_TRANSAKSI = 720L
    const val BYTES_PER_PELANGGAN = 680L
    const val BYTES_PER_PRODUK = 460L
    const val BYTES_PER_KURIR = 480L
    const val BYTES_PER_KASBON_LOG = 520L
    const val BYTES_PER_PENGELUARAN = 540L
    const val BYTES_PER_PERAWATAN_JADWAL = 580L
    const val BYTES_PER_PERAWATAN_LOG = 620L

    fun estimateCountQueryReads(docCount: Long): Long {
        if (docCount <= 0L) return 1L
        return ceil(docCount / 1000.0).toLong().coerceAtLeast(1L)
    }

    fun calculateDepotQuota(
        depot: SuperAdminDepotItem,
        stats: SuperAdminDepotUsageStats,
        nowMillis: Long
    ): SuperAdminDepotQuotaSummary {
        val totalDocuments = stats.totalSubcollectionDocs + 1L + depot.staffLinks.size.toLong()
        val storageBytes = BYTES_DEPOT_BASE +
            (depot.staffLinks.size.toLong() * BYTES_PER_STAFF_LINK) +
            (stats.transaksiCount * BYTES_PER_TRANSAKSI) +
            (stats.pelangganCount * BYTES_PER_PELANGGAN) +
            (stats.produkCount * BYTES_PER_PRODUK) +
            (stats.kurirCount * BYTES_PER_KURIR) +
            (stats.kasbonLogCount * BYTES_PER_KASBON_LOG) +
            (stats.pengeluaranCount * BYTES_PER_PENGELUARAN) +
            (stats.perawatanJadwalCount * BYTES_PER_PERAWATAN_JADWAL) +
            (stats.perawatanLogCount * BYTES_PER_PERAWATAN_LOG)

        val storagePct = ((storageBytes.toDouble() / SPARK_STORAGE_BYTES.toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)

        val ageDays = depot.registeredAtMillis?.let { reg ->
            max(1L, (nowMillis - reg) / SuperAdminAggregator.MILLIS_24H)
        } ?: 7L

        val avgTxPerDay = if (stats.transaksiCount > 0L) {
            (stats.transaksiCount.toDouble() / ageDays.toDouble()).coerceAtLeast(1.0)
        } else {
            0.0
        }

        val activeDeviceMultiplier = (1 + depot.activeStaffCount).coerceAtLeast(1)
        val activityWeight = when (depot.activityStatus) {
            SuperAdminActivityStatus.ACTIVE_24H -> 1.0
            SuperAdminActivityStatus.ACTIVE_7D -> 0.45
            SuperAdminActivityStatus.INACTIVE -> 0.05
            SuperAdminActivityStatus.UNKNOWN -> 0.1
        }

        // Incremental sync TOYA hanya membaca delta + baseline pengecekan profil/staff saat sesi dibuka
        val estimatedDailyWrites = max(
            if (depot.activityStatus == SuperAdminActivityStatus.ACTIVE_24H) 2L else 0L,
            ceil((avgTxPerDay * 2.2) * activityWeight).toLong()
        )
        val estimatedDailyReads = max(
            if (depot.activityStatus == SuperAdminActivityStatus.ACTIVE_24H) (12L * activeDeviceMultiplier) else 0L,
            ceil(((12.0 + avgTxPerDay * 3.0) * activeDeviceMultiplier) * activityWeight).toLong()
        )
        val initialSyncReads = totalDocuments.coerceAtLeast(1L)

        val level = when {
            totalDocuments >= 30_000L || storageBytes >= 75L * 1024L * 1024L || estimatedDailyReads >= 8_000L ->
                SuperAdminQuotaLevel.CRITICAL
            totalDocuments >= 10_000L || storageBytes >= 25L * 1024L * 1024L || estimatedDailyReads >= 3_000L ->
                SuperAdminQuotaLevel.HEAVY
            totalDocuments >= 2_500L || storageBytes >= 5L * 1024L * 1024L || estimatedDailyReads >= 800L ->
                SuperAdminQuotaLevel.MODERATE
            else -> SuperAdminQuotaLevel.SAFE
        }

        return SuperAdminDepotQuotaSummary(
            depotId = depot.depotId,
            stats = stats,
            totalDocuments = totalDocuments,
            estimatedStorageBytes = storageBytes,
            storagePercentOfSpark = storagePct,
            estimatedDailyReads = estimatedDailyReads,
            estimatedDailyWrites = estimatedDailyWrites,
            initialSyncReads = initialSyncReads,
            quotaLevel = level
        )
    }

    fun aggregateGlobalQuota(
        quotas: Collection<SuperAdminDepotQuotaSummary>,
        totalDepots: Int
    ): SuperAdminGlobalQuotaSummary {
        if (quotas.isEmpty()) {
            return SuperAdminGlobalQuotaSummary(
                scannedDepotCount = 0,
                totalDepotCount = totalDepots
            )
        }
        val totalDocs = quotas.sumOf { it.totalDocuments }
        val totalBytes = quotas.sumOf { it.estimatedStorageBytes }
        val totalReads = quotas.sumOf { it.estimatedDailyReads }
        val totalWrites = quotas.sumOf { it.estimatedDailyWrites }

        val storagePct = ((totalBytes.toDouble() / SPARK_STORAGE_BYTES.toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)
        val readsPct = ((totalReads.toDouble() / SPARK_DAILY_READS.toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)
        val writesPct = ((totalWrites.toDouble() / SPARK_DAILY_WRITES.toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)

        val maxPct = maxOf(storagePct, readsPct, writesPct)
        val level = when {
            maxPct >= 80f -> SuperAdminQuotaLevel.CRITICAL
            maxPct >= 50f -> SuperAdminQuotaLevel.HEAVY
            maxPct >= 20f -> SuperAdminQuotaLevel.MODERATE
            else -> SuperAdminQuotaLevel.SAFE
        }

        return SuperAdminGlobalQuotaSummary(
            scannedDepotCount = quotas.size,
            totalDepotCount = totalDepots,
            totalDocuments = totalDocs,
            totalStorageBytes = totalBytes,
            storagePercentOfSpark = storagePct,
            totalEstimatedDailyReads = totalReads,
            readsPercentOfSpark = readsPct,
            totalEstimatedDailyWrites = totalWrites,
            writesPercentOfSpark = writesPct,
            overallLevel = level
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format(java.util.Locale.US, "%.2f GB", gb)
    }

    fun formatSparkPercent(percent: Float): String {
        return when {
            percent <= 0f -> "0%"
            percent < 0.01f -> "<0.01%"
            percent < 1f -> String.format(java.util.Locale.US, "%.2f%%", percent)
            else -> String.format(java.util.Locale.US, "%.1f%%", percent)
        }
    }

    /**
     * Membandingkan versi semver sederhana (mis. "1.2.10" > "1.2.9") untuk mendeteksi versi aplikasi terbaru.
     */
    fun compareAppVersions(v1: String, v2: String): Int {
        val parts1 = v1.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val parts2 = v2.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return v1.compareTo(v2)
    }
}
