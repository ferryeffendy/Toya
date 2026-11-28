package com.example.util

import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal class PendingSyncSupport(
    private val db: AppDatabase,
    private val prefs: SharedPreferences
) {
    suspend fun validateAndPruneOfflineQueue() {
        try {
            val pendingSyncDao = db.pendingSyncDao()
            val queueSize = pendingSyncDao.getQueueSize()
            if (queueSize > 1000) {
                pendingSyncDao.pruneStaleEntries(
                    System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal memvalidasi antrean sinkronisasi offline: ${e.message}")
        }
    }

    fun unwrapFirestoreException(t: Throwable): FirebaseFirestoreException? {
        return generateSequence(t) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    fun isNonRetryableFirestoreError(e: Throwable): Boolean {
        val code = unwrapFirestoreException(e)?.code ?: return false
        return code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            code == FirebaseFirestoreException.Code.INVALID_ARGUMENT ||
            code == FirebaseFirestoreException.Code.FAILED_PRECONDITION ||
            code == FirebaseFirestoreException.Code.OUT_OF_RANGE ||
            code == FirebaseFirestoreException.Code.UNIMPLEMENTED ||
            code == FirebaseFirestoreException.Code.DATA_LOSS ||
            code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
            code == FirebaseFirestoreException.Code.NOT_FOUND
    }

    suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelay: Long = 1000L,
        block: suspend () -> T
    ): T {
        var attempt = 0
        var currentDelay = initialDelay
        while (true) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isNonRetryableFirestoreError(e) || ++attempt >= maxAttempts) throw e
                delay(currentDelay)
                currentDelay *= 2
            }
        }
    }

    suspend fun enqueueAllRoleScopedLocalRecords(
        uid: String,
        role: DepotRole,
        activeEmail: String,
        profileStore: DepotProfileStore
    ) {
        if (role == DepotRole.OWNER) {
            profileStore.markPendingSync(uid, true)
            enqueueAllLocalRecordsForOfflineMerge()
        } else {
            val allKurirs = db.kurirDao().getAllOnce()
            val staffKurir = KaryawanScopeHelper.resolveActiveKaryawan(activeEmail, allKurirs) ?: return
            val allPelanggan = db.pelangganDao().getAllOnce()
            val allTransaksi = db.transaksiDao().getAllOnce()

            val staffCustomerIds = mutableSetOf<Int>()
            val toEnqueue = mutableListOf<PendingSyncEntity>()
            allPelanggan.forEach { p ->
                val isPlaceholder = p.isDeleted && p.updatedAt == 0L && p.nama == "Pelanggan Dihapus"
                if (!isPlaceholder && p.id_kurir_langganan == staffKurir.id) {
                    staffCustomerIds.add(p.id)
                    toEnqueue.add(
                        PendingSyncEntity(
                            collectionName = SyncCollections.PELANGGAN,
                            syncId = p.syncId,
                            operation = SyncOperations.UPSERT,
                            updatedAt = p.updatedAt
                        )
                    )
                }
            }

            allTransaksi.forEach { tx ->
                if (tx.id_kurir == staffKurir.id || tx.id_pelanggan in staffCustomerIds) {
                    staffCustomerIds.add(tx.id_pelanggan)
                    toEnqueue.add(
                        PendingSyncEntity(
                            collectionName = SyncCollections.TRANSAKSI,
                            syncId = tx.syncId,
                            operation = SyncOperations.UPSERT,
                            updatedAt = tx.updatedAt
                        )
                    )
                }
            }

            db.kasbonLogDao().getAllOnce().forEach { log ->
                if (log.id_pelanggan in staffCustomerIds) {
                    toEnqueue.add(
                        PendingSyncEntity(
                            collectionName = SyncCollections.KASBON_LOGS,
                            syncId = log.syncId,
                            operation = SyncOperations.UPSERT,
                            updatedAt = log.updatedAt
                        )
                    )
                }
            }

            if (toEnqueue.isNotEmpty()) {
                enqueuePendingInBatches(toEnqueue)
            }
        }
    }

    suspend fun enqueuePendingInBatches(items: List<PendingSyncEntity>) {
        if (items.isEmpty()) return
        db.withTransaction {
            items.chunked(500).forEach { chunk ->
                db.pendingSyncDao().enqueueAll(chunk)
            }
        }
    }

    suspend fun removePendingInBatches(items: List<PendingSyncEntity>) {
        if (items.isEmpty()) return
        db.withTransaction {
            items.forEach { item ->
                db.pendingSyncDao().removeIfNotNewer(
                    collectionName = item.collectionName,
                    syncId = item.syncId,
                    maxUpdatedAt = item.updatedAt
                )
            }
        }
    }

    suspend fun enqueueAllLocalRecordsForOfflineMerge() {
        val pendingKeys = db.pendingSyncDao().getAllPending()
            .mapTo(HashSet()) { "${it.collectionName}:${it.syncId}" }

        val toEnqueue = mutableListOf<PendingSyncEntity>()
        fun collectIfAbsent(col: String, syncId: String, updatedAt: Long) {
            if ("$col:$syncId" in pendingKeys) return
            toEnqueue.add(
                PendingSyncEntity(
                    collectionName = col,
                    syncId = syncId,
                    operation = SyncOperations.UPSERT,
                    updatedAt = updatedAt
                )
            )
        }

        db.produkDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.PRODUK, it.syncId, it.updatedAt) }
        db.kurirDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.KURIR, it.syncId, it.updatedAt) }
        db.pelangganDao().getAllOnce().forEach {
            val isPlaceholder = it.isDeleted && it.updatedAt == 0L && it.nama == "Pelanggan Dihapus"
            if (!isPlaceholder) {
                collectIfAbsent(SyncCollections.PELANGGAN, it.syncId, it.updatedAt)
            }
        }
        db.transaksiDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.TRANSAKSI, it.syncId, it.updatedAt) }
        db.pengeluaranDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.PENGELUARAN, it.syncId, it.updatedAt) }
        db.kasbonLogDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.KASBON_LOGS, it.syncId, it.updatedAt) }
        db.perawatanDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.PERAWATAN_JADWAL, it.syncId, it.updatedAt) }
        db.perawatanLogDao().getAllOnce().forEach { collectIfAbsent(SyncCollections.PERAWATAN_LOG, it.syncId, it.updatedAt) }

        enqueuePendingInBatches(toEnqueue)
    }

    suspend fun sanitizeOwnerOnlyDataForStaffMerge() {
        val ownerOnlyCols = setOf(
            SyncCollections.PRODUK,
            SyncCollections.KURIR,
            SyncCollections.PENGELUARAN,
            SyncCollections.PERAWATAN_JADWAL,
            SyncCollections.PERAWATAN_LOG
        )
        db.withTransaction {
            db.perawatanLogDao().deleteAll()
            db.perawatanDao().deleteAll()
            db.pengeluaranDao().deleteAll()
            db.kurirDao().deleteAll()
            db.produkDao().deleteAll()
            val blocked = db.pendingSyncDao().getAllPending().filter { it.collectionName in ownerOnlyCols }
            blocked.groupBy({ it.collectionName }, { it.syncId }).forEach { (col, syncIds) ->
                syncIds.chunked(500).forEach { chunk ->
                    db.pendingSyncDao().removeByCollectionAndSyncIds(col, chunk)
                }
            }
        }
    }

    suspend fun enqueueMissingLocalRecordsForOwner(
        activeUid: String?,
        lastOwnerUidKey: String,
        sourceSnapshots: Map<String, List<DocumentSnapshot>>,
        allowedCollections: Set<String>?
    ) {
        val recordedOwnerUid = prefs.getString(lastOwnerUidKey, null)
        if (recordedOwnerUid.isNullOrBlank() || recordedOwnerUid != activeUid) return

        val pendingKeys = db.pendingSyncDao().getAllPending()
            .mapTo(HashSet()) { "${it.collectionName}:${it.syncId}" }

        val cloudByColAndId: Map<String, Map<String, DocumentSnapshot>> =
            sourceSnapshots.mapValues { (_, docs) -> docs.associateBy { it.id } }

        fun shouldProcess(col: String): Boolean = allowedCollections == null || col in allowedCollections

        val toEnqueue = mutableListOf<PendingSyncEntity>()
        fun checkAndCollect(col: String, syncId: String, localUpdatedAt: Long) {
            if ("$col:$syncId" in pendingKeys) return
            val cloudDoc = cloudByColAndId[col]?.get(syncId)
            val cloudUpdatedAt = (cloudDoc?.get("updatedAt") as? Number)?.toLong() ?: -1L
            val cloudDeleted = cloudDoc?.getBoolean("isDeleted") == true
            if (cloudDoc == null || (!cloudDeleted && localUpdatedAt > cloudUpdatedAt)) {
                toEnqueue.add(
                    PendingSyncEntity(
                        collectionName = col,
                        syncId = syncId,
                        operation = SyncOperations.UPSERT,
                        updatedAt = localUpdatedAt
                    )
                )
            }
        }

        if (shouldProcess(SyncCollections.PRODUK)) {
            db.produkDao().getAllOnce().forEach { checkAndCollect(SyncCollections.PRODUK, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.KURIR)) {
            db.kurirDao().getAllOnce().forEach { checkAndCollect(SyncCollections.KURIR, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.PELANGGAN)) {
            db.pelangganDao().getAllOnce().forEach {
                val isPlaceholder = it.isDeleted && it.updatedAt == 0L && it.nama == "Pelanggan Dihapus"
                if (!isPlaceholder) {
                    checkAndCollect(SyncCollections.PELANGGAN, it.syncId, it.updatedAt)
                }
            }
        }
        if (shouldProcess(SyncCollections.TRANSAKSI)) {
            db.transaksiDao().getAllOnce().forEach { checkAndCollect(SyncCollections.TRANSAKSI, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.PENGELUARAN)) {
            db.pengeluaranDao().getAllOnce().forEach { checkAndCollect(SyncCollections.PENGELUARAN, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.KASBON_LOGS)) {
            db.kasbonLogDao().getAllOnce().forEach { checkAndCollect(SyncCollections.KASBON_LOGS, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.PERAWATAN_JADWAL)) {
            db.perawatanDao().getAllOnce().forEach { checkAndCollect(SyncCollections.PERAWATAN_JADWAL, it.syncId, it.updatedAt) }
        }
        if (shouldProcess(SyncCollections.PERAWATAN_LOG)) {
            db.perawatanLogDao().getAllOnce().forEach { checkAndCollect(SyncCollections.PERAWATAN_LOG, it.syncId, it.updatedAt) }
        }

        enqueuePendingInBatches(toEnqueue)
    }

    companion object {
        private const val TAG = "PendingSyncSupport"
    }
}
