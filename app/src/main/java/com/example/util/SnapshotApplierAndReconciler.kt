package com.example.util

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Menerapkan batch snapshot awal maupun delta `DocumentChange` dari Cloud Firestore ke Room
 * secara berurutan sesuai ketergantungan kunci asing serta merekonsiliasi penghapusan permanen.
 */
internal class SnapshotApplierAndReconciler(
    private val db: AppDatabase,
    private val documentMapper: FirestoreDocumentMapper,
    private val applyMutex: Mutex,
    private val activeRoleProvider: () -> DepotRole
) {
    suspend fun applySnapshotsInOrder(
        snapshotsByCollection: Map<String, List<DocumentSnapshot>>,
        seedDefaultPerawatanIfEmpty: Boolean,
        reconcileHardDeletes: Boolean = false
    ) {
        val hasAnyDocuments = snapshotsByCollection.values.any { it.isNotEmpty() }
        if (!hasAnyDocuments && !seedDefaultPerawatanIfEmpty && !reconcileHardDeletes) return

        applyMutex.withLock {
            val activeRole = activeRoleProvider()
            val pendingMap = db.pendingSyncDao().getAllPending()
                .associateBy { "${it.collectionName}:${it.syncId}" }

            db.withTransaction {
                if (hasAnyDocuments) {
                    snapshotsByCollection[SyncCollections.PRODUK]?.forEach { doc ->
                        documentMapper.applyProdukDoc(doc, pendingMap["${SyncCollections.PRODUK}:${doc.id}"])
                    }

                    snapshotsByCollection[SyncCollections.KURIR]?.forEach { doc ->
                        documentMapper.applyKurirDoc(doc, pendingMap["${SyncCollections.KURIR}:${doc.id}"])
                    }

                    val kurirSyncToId = db.kurirDao().getSyncIdMappings().associate { it.syncId to it.id }
                    snapshotsByCollection[SyncCollections.PELANGGAN]?.forEach { doc ->
                        documentMapper.applyPelangganDoc(doc, kurirSyncToId, pendingMap["${SyncCollections.PELANGGAN}:${doc.id}"])
                    }

                    val pelangganSyncToId = db.pelangganDao().getSyncIdMappings().associate { it.syncId to it.id }
                    val produkSyncToId = db.produkDao().getSyncIdMappings().associate { it.syncId to it.id }
                    snapshotsByCollection[SyncCollections.TRANSAKSI]?.forEach { doc ->
                        documentMapper.applyTransaksiDoc(
                            doc = doc,
                            pelangganSyncToId = pelangganSyncToId,
                            kurirSyncToId = kurirSyncToId,
                            produkSyncToId = produkSyncToId,
                            pending = pendingMap["${SyncCollections.TRANSAKSI}:${doc.id}"]
                        )
                    }

                    snapshotsByCollection[SyncCollections.KASBON_LOGS]?.forEach { doc ->
                        documentMapper.applyKasbonLogDoc(
                            doc = doc,
                            pelangganSyncToId = pelangganSyncToId,
                            pending = pendingMap["${SyncCollections.KASBON_LOGS}:${doc.id}"]
                        )
                    }

                    if (activeRole == DepotRole.OWNER) {
                        snapshotsByCollection[SyncCollections.PENGELUARAN]?.forEach { doc ->
                            documentMapper.applyPengeluaranDoc(doc, pendingMap["${SyncCollections.PENGELUARAN}:${doc.id}"])
                        }
                        snapshotsByCollection[SyncCollections.PERAWATAN_JADWAL]?.forEach { doc ->
                            documentMapper.applyPerawatanJadwalDoc(doc, pendingMap["${SyncCollections.PERAWATAN_JADWAL}:${doc.id}"])
                        }
                        snapshotsByCollection[SyncCollections.PERAWATAN_LOG]?.forEach { doc ->
                            documentMapper.applyPerawatanLogDoc(doc, pendingMap["${SyncCollections.PERAWATAN_LOG}:${doc.id}"])
                        }
                    }
                }

                if (reconcileHardDeletes) {
                    reconcileMissingCloudRecords(snapshotsByCollection, pendingMap, activeRole)
                }

                val kasbonRelatedChanged = reconcileHardDeletes ||
                    !snapshotsByCollection[SyncCollections.PELANGGAN].isNullOrEmpty() ||
                    !snapshotsByCollection[SyncCollections.TRANSAKSI].isNullOrEmpty() ||
                    !snapshotsByCollection[SyncCollections.KASBON_LOGS].isNullOrEmpty()
                if (kasbonRelatedChanged) {
                    val allPelangganIds = db.pelangganDao().getAllOnce().mapTo(HashSet()) { it.id }
                    refreshDerivedPelangganKasbon(allPelangganIds)
                }

                if (activeRole == DepotRole.OWNER &&
                    seedDefaultPerawatanIfEmpty &&
                    snapshotsByCollection[SyncCollections.PERAWATAN_JADWAL].isNullOrEmpty() &&
                    db.perawatanDao().count() == 0
                ) {
                    db.perawatanDao().insertAllIgnore(PerawatanScheduler.buildDefaultItems())
                }
            }
        }
    }

    private suspend fun reconcileMissingCloudRecords(
        snapshotsByCollection: Map<String, List<DocumentSnapshot>>,
        pendingMap: Map<String, PendingSyncEntity>,
        activeRole: DepotRole
    ) {
        suspend fun pruneCol(col: String, localSyncIds: List<String>) {
            val cloudIds = snapshotsByCollection[col]?.map { it.id }?.toSet() ?: return
            for (syncId in localSyncIds) {
                if (syncId !in cloudIds && !pendingMap.containsKey("$col:$syncId")) {
                    documentMapper.deleteLocalBySyncId(col, syncId)
                }
            }
        }

        pruneCol(SyncCollections.TRANSAKSI, db.transaksiDao().getAllOnce().map { it.syncId })
        pruneCol(SyncCollections.KASBON_LOGS, db.kasbonLogDao().getAllOnce().map { it.syncId })
        pruneCol(SyncCollections.PELANGGAN, db.pelangganDao().getAllOnce().map { it.syncId })
        pruneCol(SyncCollections.KURIR, db.kurirDao().getAllOnce().map { it.syncId })
        pruneCol(SyncCollections.PRODUK, db.produkDao().getAllOnce().map { it.syncId })
        if (activeRole == DepotRole.OWNER) {
            pruneCol(SyncCollections.PENGELUARAN, db.pengeluaranDao().getAllOnce().map { it.syncId })
            pruneCol(SyncCollections.PERAWATAN_JADWAL, db.perawatanDao().getAllOnce().map { it.syncId })
            pruneCol(SyncCollections.PERAWATAN_LOG, db.perawatanLogDao().getAllOnce().map { it.syncId })
        }
    }

    suspend fun applyChangedDocuments(colName: String, changes: List<DocumentChange>) {
        if (changes.isEmpty()) return
        applyMutex.withLock {
            val activeRole = activeRoleProvider()
            val hasUpserts = changes.any { it.type != DocumentChange.Type.REMOVED }
            db.withTransaction {
                val pendingMap = db.pendingSyncDao().getAllPending()
                    .associateBy { "${it.collectionName}:${it.syncId}" }
                val pelangganSyncToId = if (hasUpserts && (
                        colName == SyncCollections.TRANSAKSI ||
                            colName == SyncCollections.KASBON_LOGS
                    )
                ) {
                    db.pelangganDao().getSyncIdMappings().associate { it.syncId to it.id }
                } else {
                    emptyMap()
                }
                val kurirSyncToId = if (hasUpserts && (
                        colName == SyncCollections.PELANGGAN ||
                            colName == SyncCollections.TRANSAKSI
                    )
                ) {
                    db.kurirDao().getSyncIdMappings().associate { it.syncId to it.id }
                } else {
                    emptyMap()
                }
                val produkSyncToId = if (hasUpserts && colName == SyncCollections.TRANSAKSI) {
                    db.produkDao().getSyncIdMappings().associate { it.syncId to it.id }
                } else {
                    emptyMap()
                }
                val trackKasbonRefresh = colName == SyncCollections.PELANGGAN ||
                    colName == SyncCollections.TRANSAKSI ||
                    colName == SyncCollections.KASBON_LOGS
                val affectedPelangganIds = if (trackKasbonRefresh) HashSet<Int>() else null
                changes.forEach { change ->
                    val doc = change.document
                    val pending = pendingMap["$colName:${doc.id}"]
                    if (affectedPelangganIds != null) {
                        when (colName) {
                            SyncCollections.PELANGGAN -> {
                                db.pelangganDao().getBySyncId(doc.id)?.id?.let { affectedPelangganIds.add(it) }
                            }
                            SyncCollections.TRANSAKSI -> {
                                db.transaksiDao().getBySyncId(doc.id)?.id_pelanggan?.let { affectedPelangganIds.add(it) }
                                doc.getString("pelangganSyncId")?.let { psid ->
                                    pelangganSyncToId[psid]?.let { affectedPelangganIds.add(it) }
                                }
                            }
                            SyncCollections.KASBON_LOGS -> {
                                db.kasbonLogDao().getBySyncId(doc.id)?.id_pelanggan?.let { affectedPelangganIds.add(it) }
                                doc.getString("pelangganSyncId")?.let { psid ->
                                    pelangganSyncToId[psid]?.let { affectedPelangganIds.add(it) }
                                }
                            }
                        }
                    }
                    if (change.type == DocumentChange.Type.REMOVED) {
                        if (pending != null && pending.operation == SyncOperations.UPSERT) {
                            return@forEach
                        }
                        documentMapper.deleteLocalBySyncId(colName, doc.id)
                        if (pending != null && pending.operation == SyncOperations.DELETE) {
                            db.pendingSyncDao().removeIfNotNewer(colName, doc.id, pending.updatedAt)
                        }
                    } else {
                        when (colName) {
                            SyncCollections.PRODUK -> documentMapper.applyProdukDoc(doc, pending)
                            SyncCollections.KURIR -> documentMapper.applyKurirDoc(doc, pending)
                            SyncCollections.PELANGGAN -> {
                                documentMapper.applyPelangganDoc(doc, kurirSyncToId, pending)
                                affectedPelangganIds?.let { set ->
                                    db.pelangganDao().getBySyncId(doc.id)?.id?.let { set.add(it) }
                                }
                            }
                            SyncCollections.TRANSAKSI -> {
                                documentMapper.applyTransaksiDoc(
                                    doc = doc,
                                    pelangganSyncToId = pelangganSyncToId,
                                    kurirSyncToId = kurirSyncToId,
                                    produkSyncToId = produkSyncToId,
                                    pending = pending
                                )
                                affectedPelangganIds?.let { set ->
                                    db.transaksiDao().getBySyncId(doc.id)?.id_pelanggan?.let { set.add(it) }
                                }
                            }
                            SyncCollections.KASBON_LOGS -> {
                                documentMapper.applyKasbonLogDoc(
                                    doc = doc,
                                    pelangganSyncToId = pelangganSyncToId,
                                    pending = pending
                                )
                                affectedPelangganIds?.let { set ->
                                    db.kasbonLogDao().getBySyncId(doc.id)?.id_pelanggan?.let { set.add(it) }
                                }
                            }
                            SyncCollections.PENGELUARAN -> {
                                if (activeRole == DepotRole.OWNER) documentMapper.applyPengeluaranDoc(doc, pending)
                            }
                            SyncCollections.PERAWATAN_JADWAL -> {
                                if (activeRole == DepotRole.OWNER) documentMapper.applyPerawatanJadwalDoc(doc, pending)
                            }
                            SyncCollections.PERAWATAN_LOG -> {
                                if (activeRole == DepotRole.OWNER) documentMapper.applyPerawatanLogDoc(doc, pending)
                            }
                        }
                    }
                }
                if (!affectedPelangganIds.isNullOrEmpty()) {
                    refreshDerivedPelangganKasbon(affectedPelangganIds)
                }
            }
        }
    }

    /**
     * Memperbarui saldo `pelanggan.sisa_kasbon` lokal dari gabungan seluruh nota kasbon aktif
     * setiap kali transaksi/pelanggan/kasbon_log sinkron masuk.
     *
     * Tidak lagi melewati pelanggan yang sedang berada di `pending_sync`: jika Perangkat A
     * memiliki transaksi kasbon offline lalu menerima transaksi kasbon dari Perangkat B sebelum
     * flush selesai, saldo lokal langsung terakumulasi (`tx_A + tx_B`) sehingga tidak menimpa
     * kasbon perangkat lain saat push berikutnya.
     */
    private suspend fun refreshDerivedPelangganKasbon(
        affectedPelangganIds: Set<Int>
    ) {
        for (pelangganId in affectedPelangganIds) {
            val pelanggan = db.pelangganDao().getById(pelangganId) ?: continue
            val allCustomerTxs = db.transaksiDao().getByPelangganOnce(pelangganId)
            val custLogs = db.kasbonLogDao().getByPelangganIdOnce(pelangganId)

            val derivedKasbon = KasbonReconcileHelper.computeDerivedCustomerKasbon(
                pelanggan = pelanggan,
                allCustomerTransactions = allCustomerTxs,
                customerLogs = custLogs
            ) ?: continue

            db.pelangganDao().update(pelanggan.copy(sisa_kasbon = derivedKasbon))
        }
    }
}
