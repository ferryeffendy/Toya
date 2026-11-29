package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.util.PerawatanScheduler
import com.example.util.SyncCollections
import java.util.concurrent.ConcurrentHashMap

internal class PerawatanRepositoryDelegate(
    private val db: AppDatabase,
    private val notifyLocalMutation: () -> Unit
) {
    /**
     * Snapshot sesi sementara untuk menautkan kembali biaya pada [PerawatanLog] apabila pemilik
     * membatalkan (Undo) penghapusan pengeluaran perawatan dari layar Pengeluaran.
     */
    private val deletedLinkedLogSnapshots = ConcurrentHashMap<String, List<Pair<String, Double>>>()

    // --- Pengeluaran ---
    suspend fun insertPengeluaran(pengeluaran: Pengeluaran): Long {
        val now = System.currentTimeMillis()
        val entity = pengeluaran.copy(updatedAt = now)
        val id = db.withTransaction {
            val insertedId = db.pengeluaranDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, entity.syncId, now)
            insertedId
        }
        notifyLocalMutation()
        return id
    }

    suspend fun updatePengeluaran(pengeluaran: Pengeluaran) {
        val cleanNominal = if (pengeluaran.nominal.isFinite()) pengeluaran.nominal.coerceAtLeast(0.0) else 0.0
        db.withTransaction {
            val existing = db.pengeluaranDao().getById(pengeluaran.id)
                ?: db.pengeluaranDao().getBySyncId(pengeluaran.syncId)
            val linkedLogs = db.perawatanLogDao().getByPengeluaranSyncId(pengeluaran.syncId)
            val maxLinkedTs = linkedLogs.maxOfOrNull { it.updatedAt } ?: 0L
            val now = RepositorySyncSupport.monotonicNow(
                pengeluaran.updatedAt,
                existing?.updatedAt ?: 0L,
                maxLinkedTs
            )
            val entity = pengeluaran.copy(nominal = cleanNominal, updatedAt = now)
            db.pengeluaranDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, entity.syncId, now)

            for (log in linkedLogs) {
                if (log.biaya != cleanNominal) {
                    val updatedLog = log.copy(biaya = cleanNominal, updatedAt = now)
                    db.perawatanLogDao().update(updatedLog)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, updatedLog.syncId, now)
                }
            }
        }
        notifyLocalMutation()
    }

    suspend fun deletePengeluaran(pengeluaran: Pengeluaran) {
        db.withTransaction {
            val existing = db.pengeluaranDao().getById(pengeluaran.id)
                ?: db.pengeluaranDao().getBySyncId(pengeluaran.syncId)
            val targetSyncId = existing?.syncId ?: pengeluaran.syncId
            val linkedLogs = db.perawatanLogDao().getByPengeluaranSyncId(targetSyncId)
            val maxLinkedTs = linkedLogs.maxOfOrNull { it.updatedAt } ?: 0L
            val now = RepositorySyncSupport.monotonicNow(
                pengeluaran.updatedAt,
                existing?.updatedAt ?: 0L,
                maxLinkedTs
            )
            if (linkedLogs.isNotEmpty()) {
                if (deletedLinkedLogSnapshots.size > 32) {
                    deletedLinkedLogSnapshots.clear()
                }
                deletedLinkedLogSnapshots[targetSyncId] = linkedLogs.map { it.syncId to it.biaya }
                for (log in linkedLogs) {
                    val unlinkedLog = log.copy(
                        biaya = 0.0,
                        pengeluaranSyncId = null,
                        updatedAt = now
                    )
                    db.perawatanLogDao().update(unlinkedLog)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, unlinkedLog.syncId, now)
                }
            }
            db.pengeluaranDao().delete(existing ?: pengeluaran)
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.PENGELUARAN, targetSyncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun restorePengeluaran(pengeluaran: Pengeluaran) {
        val cleanNominal = if (pengeluaran.nominal.isFinite()) pengeluaran.nominal.coerceAtLeast(0.0) else 0.0
        db.withTransaction {
            val existing = db.pengeluaranDao().getBySyncId(pengeluaran.syncId)
            val pending = db.pendingSyncDao().getByKey(SyncCollections.PENGELUARAN, pengeluaran.syncId)
            val linkedSnapshot = deletedLinkedLogSnapshots.remove(pengeluaran.syncId).orEmpty()
            val candidateLogs = linkedSnapshot.mapNotNull { (logSyncId, prevBiaya) ->
                db.perawatanLogDao().getBySyncId(logSyncId)?.let { it to prevBiaya }
            }
            val maxLogTs = candidateLogs.maxOfOrNull { it.first.updatedAt } ?: 0L
            val now = RepositorySyncSupport.monotonicNow(
                pengeluaran.updatedAt,
                existing?.updatedAt ?: 0L,
                pending?.updatedAt ?: 0L,
                maxLogTs
            )
            val entity = pengeluaran.copy(nominal = cleanNominal, updatedAt = now)
            db.pengeluaranDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, entity.syncId, now)

            for ((log, prevBiaya) in candidateLogs) {
                if (log.pengeluaranSyncId == null) {
                    val restoredBiaya = if (cleanNominal > 0.0) cleanNominal else prevBiaya.coerceAtLeast(0.0)
                    val relinkedLog = log.copy(
                        biaya = restoredBiaya,
                        pengeluaranSyncId = entity.syncId,
                        updatedAt = now
                    )
                    db.perawatanLogDao().update(relinkedLog)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, relinkedLog.syncId, now)
                }
            }
        }
        notifyLocalMutation()
    }

    // --- Jadwal & Riwayat Perawatan RO (Khusus Pemilik) ---
    suspend fun insertPerawatan(item: PerawatanItem): Long {
        val now = System.currentTimeMillis()
        val safeInterval = item.intervalHari.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        val nextDue = if (item.jadwalBerikutnya > 0L) {
            item.jadwalBerikutnya
        } else {
            PerawatanScheduler.calculateNextDueDateMillis(now, safeInterval)
        }
        val entity = item.copy(
            nama = item.nama.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH),
            intervalHari = safeInterval,
            jadwalBerikutnya = nextDue,
            updatedAt = now
        )
        val id = db.withTransaction {
            val insertedId = db.perawatanDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, entity.syncId, now)
            insertedId
        }
        notifyLocalMutation()
        return id
    }

    suspend fun updatePerawatan(item: PerawatanItem) {
        val safeInterval = item.intervalHari.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        db.withTransaction {
            val existing = db.perawatanDao().getById(item.id)
                ?: db.perawatanDao().getBySyncId(item.syncId)
            val now = RepositorySyncSupport.monotonicNow(item.updatedAt, existing?.updatedAt ?: 0L)
            val effectiveDue = if (existing != null &&
                existing.intervalHari != safeInterval &&
                item.jadwalBerikutnya == existing.jadwalBerikutnya &&
                item.terakhirSelesai != null
            ) {
                PerawatanScheduler.calculateNextDueDateMillis(item.terakhirSelesai, safeInterval)
            } else {
                item.jadwalBerikutnya.coerceAtLeast(0L)
            }
            val entity = item.copy(
                nama = item.nama.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH),
                intervalHari = safeInterval,
                jadwalBerikutnya = effectiveDue,
                updatedAt = now
            )
            db.perawatanDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, entity.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun reschedulePerawatan(
        item: PerawatanItem,
        newDueMillis: Long
    ): Boolean {
        val safeDueMillis = newDueMillis.coerceAtLeast(0L)
        var updated = false
        db.withTransaction {
            val latest = db.perawatanDao().getById(item.id)
                ?: db.perawatanDao().getBySyncId(item.syncId)
                ?: return@withTransaction
            val now = RepositorySyncSupport.monotonicNow(item.updatedAt, latest.updatedAt)
            val entity = latest.copy(
                jadwalBerikutnya = safeDueMillis,
                updatedAt = now
            )
            db.perawatanDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, entity.syncId, now)
            updated = true
        }
        if (updated) notifyLocalMutation()
        return updated
    }

    suspend fun restoreMissingDefaultPerawatan(): Int {
        val now = System.currentTimeMillis()
        var insertedCount = 0
        db.withTransaction {
            val existing = db.perawatanDao().getAllOnce()
            val missing = PerawatanScheduler.buildMissingDefaultItems(
                existingItems = existing,
                baseTimeMillis = now
            )
            for (item in missing) {
                db.perawatanDao().insert(item)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, item.syncId, now)
                insertedCount++
            }
        }
        if (insertedCount > 0) notifyLocalMutation()
        return insertedCount
    }

    suspend fun completePerawatanBatch(
        items: List<PerawatanItem>,
        tanggalSelesai: Long,
        catatan: String
    ): Int {
        if (items.isEmpty()) return 0
        val cleanCatatan = catatan.trim().take(500)
        var completedCount = 0
        db.withTransaction {
            for (item in items) {
                val latest = db.perawatanDao().getById(item.id)
                    ?: db.perawatanDao().getBySyncId(item.syncId)
                    ?: continue
                val now = RepositorySyncSupport.monotonicNow(item.updatedAt, latest.updatedAt)
                val shouldAdvanceSchedule = latest.terakhirSelesai == null || tanggalSelesai >= latest.terakhirSelesai
                if (shouldAdvanceSchedule) {
                    val nextDue = PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = tanggalSelesai,
                        intervalHari = latest.intervalHari
                    )
                    val updatedItem = latest.copy(
                        terakhirSelesai = tanggalSelesai,
                        jadwalBerikutnya = nextDue,
                        updatedAt = now
                    )
                    db.perawatanDao().update(updatedItem)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, updatedItem.syncId, now)
                }

                val log = PerawatanLog(
                    perawatanSyncId = latest.syncId,
                    namaPerawatan = latest.nama,
                    tanggalSelesai = tanggalSelesai,
                    biaya = 0.0,
                    catatan = cleanCatatan,
                    pengeluaranSyncId = null,
                    updatedAt = now
                )
                db.perawatanLogDao().insert(log)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, log.syncId, now)
                completedCount++
            }
        }
        if (completedCount > 0) notifyLocalMutation()
        return completedCount
    }

    suspend fun deletePerawatan(item: PerawatanItem) {
        db.withTransaction {
            val existing = db.perawatanDao().getById(item.id)
            val now = RepositorySyncSupport.monotonicNow(item.updatedAt, existing?.updatedAt ?: 0L)
            db.perawatanDao().delete(item)
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.PERAWATAN_JADWAL, item.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun completePerawatan(
        item: PerawatanItem,
        tanggalSelesai: Long,
        biaya: Double,
        catatan: String
    ): Boolean {
        val cleanBiaya = if (biaya.isFinite()) biaya.coerceAtLeast(0.0) else 0.0
        val cleanCatatan = catatan.trim().take(500)
        var saved = false

        db.withTransaction {
            val latest = db.perawatanDao().getById(item.id)
                ?: db.perawatanDao().getBySyncId(item.syncId)
                ?: return@withTransaction
            val now = RepositorySyncSupport.monotonicNow(item.updatedAt, latest.updatedAt)

            val shouldAdvanceSchedule = latest.terakhirSelesai == null || tanggalSelesai >= latest.terakhirSelesai

            var pengeluaranSyncId: String? = null
            if (cleanBiaya > 0.0) {
                val expense = Pengeluaran(
                    tanggal = tanggalSelesai,
                    nama_item = "Perawatan: ${latest.nama}".take(200),
                    kategori = PerawatanScheduler.KATEGORI_PENGELUARAN_PERAWATAN,
                    nominal = cleanBiaya,
                    updatedAt = now
                )
                db.pengeluaranDao().insert(expense)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, expense.syncId, now)
                pengeluaranSyncId = expense.syncId
            }

            if (shouldAdvanceSchedule) {
                val nextDue = PerawatanScheduler.calculateNextDueDateMillis(
                    completionDateMillis = tanggalSelesai,
                    intervalHari = latest.intervalHari
                )
                val updatedItem = latest.copy(
                    terakhirSelesai = tanggalSelesai,
                    jadwalBerikutnya = nextDue,
                    updatedAt = now
                )
                db.perawatanDao().update(updatedItem)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, updatedItem.syncId, now)
            }

            val log = PerawatanLog(
                perawatanSyncId = latest.syncId,
                namaPerawatan = latest.nama,
                tanggalSelesai = tanggalSelesai,
                biaya = cleanBiaya,
                catatan = cleanCatatan,
                pengeluaranSyncId = pengeluaranSyncId,
                updatedAt = now
            )
            db.perawatanLogDao().insert(log)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, log.syncId, now)
            saved = true
        }
        if (saved) notifyLocalMutation()
        return saved
    }

    suspend fun updatePerawatanLog(
        log: PerawatanLog,
        tanggalSelesaiBaru: Long,
        biayaBaru: Double,
        catatanBaru: String
    ): Boolean {
        val cleanBiaya = if (biayaBaru.isFinite()) biayaBaru.coerceAtLeast(0.0) else 0.0
        val cleanCatatan = catatanBaru.trim().take(500)
        val cleanDate = tanggalSelesaiBaru.coerceAtLeast(0L)
        var saved = false

        db.withTransaction {
            val existing = db.perawatanLogDao().getBySyncId(log.syncId)
                ?: db.perawatanLogDao().getById(log.id)
                ?: return@withTransaction
            val expSyncId = existing.pengeluaranSyncId?.trim().orEmpty()
            val linkedExpense = if (expSyncId.isNotEmpty()) {
                db.pengeluaranDao().getBySyncId(expSyncId)
            } else {
                null
            }
            val scheduleSyncId = existing.perawatanSyncId.trim()
            val parentItem = if (scheduleSyncId.isNotEmpty() && scheduleSyncId != "standalone") {
                db.perawatanDao().getBySyncId(scheduleSyncId)
            } else {
                null
            }

            val now = RepositorySyncSupport.monotonicNow(
                log.updatedAt,
                existing.updatedAt,
                linkedExpense?.updatedAt ?: 0L,
                parentItem?.updatedAt ?: 0L
            )

            val updatedPengeluaranSyncId: String? = when {
                cleanBiaya > 0.0 && linkedExpense != null -> {
                    val updatedExpense = linkedExpense.copy(
                        tanggal = cleanDate,
                        nama_item = "Perawatan: ${existing.namaPerawatan}".take(200),
                        kategori = PerawatanScheduler.KATEGORI_PENGELUARAN_PERAWATAN,
                        nominal = cleanBiaya,
                        updatedAt = now
                    )
                    db.pengeluaranDao().update(updatedExpense)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, updatedExpense.syncId, now)
                    updatedExpense.syncId
                }
                cleanBiaya > 0.0 -> {
                    val newExpense = Pengeluaran(
                        tanggal = cleanDate,
                        nama_item = "Perawatan: ${existing.namaPerawatan}".take(200),
                        kategori = PerawatanScheduler.KATEGORI_PENGELUARAN_PERAWATAN,
                        nominal = cleanBiaya,
                        updatedAt = now
                    )
                    db.pengeluaranDao().insert(newExpense)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, newExpense.syncId, now)
                    newExpense.syncId
                }
                expSyncId.isNotEmpty() -> {
                    if (linkedExpense != null) {
                        db.pengeluaranDao().delete(linkedExpense)
                    } else {
                        db.pengeluaranDao().deleteBySyncId(expSyncId)
                    }
                    RepositorySyncSupport.enqueueDelete(db, SyncCollections.PENGELUARAN, expSyncId, now)
                    null
                }
                else -> null
            }

            val updatedLog = existing.copy(
                tanggalSelesai = cleanDate,
                biaya = cleanBiaya,
                catatan = cleanCatatan,
                pengeluaranSyncId = updatedPengeluaranSyncId,
                updatedAt = now
            )
            db.perawatanLogDao().update(updatedLog)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, updatedLog.syncId, now)

            if (parentItem != null && existing.tanggalSelesai != cleanDate) {
                val allScheduleLogs = db.perawatanLogDao().getByPerawatanSyncId(scheduleSyncId)
                    .map { if (it.syncId == updatedLog.syncId) updatedLog else it }
                val latestAfterEdit = allScheduleLogs.maxByOrNull { it.tanggalSelesai }
                val wasLatestCompleted = parentItem.terakhirSelesai == existing.tanggalSelesai
                val becameLatestCompleted = latestAfterEdit?.syncId == updatedLog.syncId
                if (wasLatestCompleted || becameLatestCompleted) {
                    val latestDoneMillis = latestAfterEdit?.tanggalSelesai ?: cleanDate
                    val nextDue = PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = latestDoneMillis,
                        intervalHari = parentItem.intervalHari
                    )
                    val updatedParent = parentItem.copy(
                        terakhirSelesai = latestDoneMillis,
                        jadwalBerikutnya = nextDue,
                        updatedAt = now
                    )
                    db.perawatanDao().update(updatedParent)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, updatedParent.syncId, now)
                }
            }
            saved = true
        }
        if (saved) notifyLocalMutation()
        return saved
    }

    suspend fun deletePerawatanLog(log: PerawatanLog) {
        db.withTransaction {
            val existing = db.perawatanLogDao().getBySyncId(log.syncId)
            val targetLog = existing ?: log
            val expSyncId = targetLog.pengeluaranSyncId?.trim().orEmpty()
            val linkedExpense = if (expSyncId.isNotEmpty()) {
                db.pengeluaranDao().getBySyncId(expSyncId)
            } else {
                null
            }
            val scheduleSyncId = targetLog.perawatanSyncId.trim()
            val parentItem = if (scheduleSyncId.isNotEmpty() && scheduleSyncId != "standalone") {
                db.perawatanDao().getBySyncId(scheduleSyncId)
            } else {
                null
            }

            val now = RepositorySyncSupport.monotonicNow(
                log.updatedAt,
                existing?.updatedAt ?: 0L,
                linkedExpense?.updatedAt ?: 0L,
                parentItem?.updatedAt ?: 0L
            )

            db.perawatanLogDao().delete(targetLog)
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.PERAWATAN_LOG, targetLog.syncId, now)

            if (expSyncId.isNotEmpty()) {
                if (linkedExpense != null) {
                    db.pengeluaranDao().delete(linkedExpense)
                } else {
                    db.pengeluaranDao().deleteBySyncId(expSyncId)
                }
                RepositorySyncSupport.enqueueDelete(db, SyncCollections.PENGELUARAN, expSyncId, now)
            }

            if (parentItem != null && parentItem.terakhirSelesai == targetLog.tanggalSelesai) {
                val remainingLogs = db.perawatanLogDao().getByPerawatanSyncId(scheduleSyncId)
                    .filter { it.syncId != targetLog.syncId }
                val prevLatest = remainingLogs.maxByOrNull { it.tanggalSelesai }
                val revertedTerakhir = prevLatest?.tanggalSelesai
                val revertedNextDue = if (revertedTerakhir != null) {
                    PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = revertedTerakhir,
                        intervalHari = parentItem.intervalHari
                    )
                } else {
                    PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = now,
                        intervalHari = parentItem.intervalHari
                    )
                }
                val updatedParent = parentItem.copy(
                    terakhirSelesai = revertedTerakhir,
                    jadwalBerikutnya = revertedNextDue,
                    updatedAt = now
                )
                db.perawatanDao().update(updatedParent)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, updatedParent.syncId, now)
            }
        }
        notifyLocalMutation()
    }

    suspend fun recordLinkedOrStandalonePerawatanLog(
        targetScheduleSyncId: String?,
        namaPerawatan: String,
        tanggalSelesai: Long,
        catatan: String,
        biaya: Double = 0.0
    ): Boolean {
        val cleanName = namaPerawatan.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH)
        if (cleanName.isEmpty()) return false
        val cleanBiaya = if (biaya.isFinite()) biaya.coerceAtLeast(0.0) else 0.0
        val cleanCatatan = catatan.trim().take(500)
        val nowBase = System.currentTimeMillis()
        db.withTransaction {
            val linkedItem = if (!targetScheduleSyncId.isNullOrBlank()) {
                db.perawatanDao().getBySyncId(targetScheduleSyncId)
            } else {
                null
            }
            val now = if (linkedItem != null) {
                RepositorySyncSupport.monotonicNow(linkedItem.updatedAt, nowBase)
            } else {
                nowBase
            }
            var pengeluaranSyncId: String? = null
            if (cleanBiaya > 0.0) {
                val expense = Pengeluaran(
                    tanggal = tanggalSelesai,
                    nama_item = "Perawatan: $cleanName".take(200),
                    kategori = PerawatanScheduler.KATEGORI_PENGELUARAN_PERAWATAN,
                    nominal = cleanBiaya,
                    updatedAt = now
                )
                db.pengeluaranDao().insert(expense)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PENGELUARAN, expense.syncId, now)
                pengeluaranSyncId = expense.syncId
            }

            if (linkedItem != null && (linkedItem.terakhirSelesai == null || tanggalSelesai >= linkedItem.terakhirSelesai)) {
                val nextDue = PerawatanScheduler.calculateNextDueDateMillis(
                    completionDateMillis = tanggalSelesai,
                    intervalHari = linkedItem.intervalHari
                )
                val updatedItem = linkedItem.copy(
                    terakhirSelesai = tanggalSelesai,
                    jadwalBerikutnya = nextDue,
                    updatedAt = now
                )
                db.perawatanDao().update(updatedItem)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_JADWAL, updatedItem.syncId, now)
            }

            val log = PerawatanLog(
                perawatanSyncId = linkedItem?.syncId ?: "standalone",
                namaPerawatan = cleanName,
                tanggalSelesai = tanggalSelesai,
                biaya = cleanBiaya,
                catatan = cleanCatatan,
                pengeluaranSyncId = pengeluaranSyncId,
                updatedAt = now
            )
            db.perawatanLogDao().insert(log)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PERAWATAN_LOG, log.syncId, now)
        }
        notifyLocalMutation()
        return true
    }
}
