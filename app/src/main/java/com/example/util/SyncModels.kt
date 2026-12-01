package com.example.util

import androidx.compose.runtime.Immutable

enum class DepotRole {
    OWNER,
    STAFF
}

enum class SyncConnectionStatus {
    OFFLINE,
    CONNECTING,
    SYNCING,
    LIVE,
    REVOKED,
    AWAITING_ROLE_CONFIRMATION,
    ERROR
}

@Immutable
data class RealtimeSyncState(
    val status: SyncConnectionStatus = SyncConnectionStatus.OFFLINE,
    val role: DepotRole = DepotRole.OWNER,
    val depotId: String = "",
    val ownerEmail: String = "",
    val pendingCount: Int = 0,
    val pendingByCollection: Map<String, Int> = emptyMap(),
    val failedCount: Int = 0,
    val failedByCollection: Map<String, Int> = emptyMap(),
    val isOnline: Boolean = true,
    val lastSyncedAt: Long? = null,
    val errorMessage: String? = null,
    val isSwitchingOwner: Boolean = false,
    val syncStageLabel: String? = null,
    val syncProgressFraction: Float? = null,
    val activeListenerCount: Int = 0,
    val expectedListenerCount: Int = 0,
    val autoRetryAttempt: Int = 0,
    val maxAutoRetryAttempts: Int = 5,
    val isAutoRetryScheduled: Boolean = false,
    val sessionReads: Int = 0,
    val sessionWrites: Int = 0
)

/**
 * Ringkasan jumlah data yang berhasil disinkronkan antara Room dan Firestore.
 */
@Immutable
data class SyncSummary(
    val pelangganCount: Int = 0,
    val produkCount: Int = 0,
    val kurirCount: Int = 0,
    val transaksiCount: Int = 0,
    val pengeluaranCount: Int = 0,
    val kasbonLogCount: Int = 0,
    val perawatanCount: Int = 0,
    val pushedCount: Int = 0,
    val message: String = ""
) {
    /** Mengembalikan total seluruh rekaman domain yang disinkronkan dalam sesi ini. */
    fun totalRecordsCount(): Int =
        pelangganCount +
            produkCount +
            kurirCount +
            transaksiCount +
            pengeluaranCount +
            kasbonLogCount +
            perawatanCount
}

object SyncCollections {
    const val PRODUK = "produk"
    const val KURIR = "kurir"
    const val PELANGGAN = "pelanggan"
    const val TRANSAKSI = "transaksi"
    const val KASBON_LOGS = "kasbon_logs"
    const val PENGELUARAN = "pengeluaran"
    const val PERAWATAN_JADWAL = "perawatan_jadwal"
    const val PERAWATAN_LOG = "perawatan_log"
    const val PROFIL = "profil"

    val ALL_DEPOT_COLLECTIONS: List<String> = listOf(
        PRODUK,
        KURIR,
        PELANGGAN,
        TRANSAKSI,
        KASBON_LOGS,
        PENGELUARAN,
        PERAWATAN_JADWAL,
        PERAWATAN_LOG
    )

    val ORDERED_DISPLAY_KEYS: List<String> = listOf(
        TRANSAKSI,
        PELANGGAN,
        KASBON_LOGS,
        PRODUK,
        KURIR,
        PENGELUARAN,
        PERAWATAN_JADWAL,
        PERAWATAN_LOG,
        PROFIL
    )
}

object SyncOperations {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}
