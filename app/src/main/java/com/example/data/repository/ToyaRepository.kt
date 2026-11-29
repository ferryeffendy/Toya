package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.KasbonPaymentBreakdown
import com.example.util.SyncCollections
import com.example.util.SyncOperations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repositori utama data operasional TOYA untuk transaksi, pelanggan, kasbon, kurir,
 * produk, pengeluaran, perawatan mesin RO, serta antrean sinkronisasi lokal.
 */
class ToyaRepository(
    private val db: AppDatabase,
    private val context: Context? = null,
    var onLocalMutation: (() -> Unit)? = null
) {
    var isOwnerRoleProvider: () -> Boolean = { true }

    private val notifyMutation: () -> Unit = { onLocalMutation?.invoke() }
    private val masterDelegate = MasterDataRepositoryDelegate(db, notifyMutation)
    private val pelangganDelegate = PelangganKasbonRepositoryDelegate(db, notifyMutation)
    private val perawatanDelegate = PerawatanRepositoryDelegate(db, notifyMutation)
    private val transaksiDelegate = TransaksiRepositoryDelegate(db, notifyMutation)

    // --- Produk ---
    val allProduk: Flow<List<Produk>> = db.produkDao().getAll()

    suspend fun insertProduk(produk: Produk): Long = masterDelegate.insertProduk(produk)

    suspend fun updateProduk(produk: Produk) = masterDelegate.updateProduk(produk)

    suspend fun deleteProduk(produk: Produk) = masterDelegate.deleteProduk(produk)

    suspend fun getProdukById(id: Int): Produk? = masterDelegate.getProdukById(id)

    // --- Kurir ---
    val allKurir: Flow<List<Kurir>> = db.kurirDao().getAll()

    suspend fun insertKurir(kurir: Kurir): Long = masterDelegate.insertKurir(kurir)

    suspend fun updateKurir(kurir: Kurir) = masterDelegate.updateKurir(kurir)

    suspend fun deleteKurir(kurir: Kurir) = masterDelegate.deleteKurir(kurir)

    suspend fun getKurirById(id: Int): Kurir? = masterDelegate.getKurirById(id)

    // --- Pelanggan ---
    val allPelanggan: Flow<List<Pelanggan>> = db.pelangganDao().getAll()
    val pelangganKasbon: Flow<List<Pelanggan>> = db.pelangganDao().getWithKasbon()

    suspend fun insertPelanggan(pelanggan: Pelanggan): Long = pelangganDelegate.insertPelanggan(pelanggan)

    suspend fun updatePelanggan(pelanggan: Pelanggan) = pelangganDelegate.updatePelanggan(pelanggan)

    suspend fun deletePelanggan(pelanggan: Pelanggan): Boolean = pelangganDelegate.deletePelanggan(pelanggan)

    suspend fun permanentlyDeletePelanggan(pelanggan: Pelanggan) =
        pelangganDelegate.permanentlyDeletePelanggan(pelanggan)

    suspend fun softDeletePelangganByKaryawan(pelanggan: Pelanggan, karyawanName: String): Boolean =
        pelangganDelegate.softDeletePelangganByKaryawan(pelanggan, karyawanName)

    suspend fun restorePelanggan(pelanggan: Pelanggan) = pelangganDelegate.restorePelanggan(pelanggan)

    suspend fun getPelangganById(id: Int): Pelanggan? = pelangganDelegate.getPelangganById(id)

    suspend fun reconcileKasbonDiscrepancies(): Int = pelangganDelegate.reconcileKasbonDiscrepancies()

    suspend fun bayarKasbonPelanggan(
        pelangganId: Int,
        nominalBayar: Double,
        metodeBayar: String
    ): KasbonPaymentBreakdown? =
        pelangganDelegate.bayarKasbonPelanggan(pelangganId, nominalBayar, metodeBayar)

    // --- Pengeluaran ---
    val allPengeluaran: Flow<List<Pengeluaran>> = db.pengeluaranDao().getAll()

    suspend fun insertPengeluaran(pengeluaran: Pengeluaran): Long =
        perawatanDelegate.insertPengeluaran(pengeluaran)

    suspend fun updatePengeluaran(pengeluaran: Pengeluaran) =
        perawatanDelegate.updatePengeluaran(pengeluaran)

    suspend fun deletePengeluaran(pengeluaran: Pengeluaran) =
        perawatanDelegate.deletePengeluaran(pengeluaran)

    suspend fun restorePengeluaran(pengeluaran: Pengeluaran) =
        perawatanDelegate.restorePengeluaran(pengeluaran)

    // --- Jadwal & Riwayat Perawatan RO (Khusus Pemilik) ---
    val allPerawatan: Flow<List<PerawatanItem>> = db.perawatanDao().getAll()
    val allPerawatanLogs: Flow<List<PerawatanLog>> = db.perawatanLogDao().getAll()

    suspend fun insertPerawatan(item: PerawatanItem): Long =
        perawatanDelegate.insertPerawatan(item)

    suspend fun updatePerawatan(item: PerawatanItem) =
        perawatanDelegate.updatePerawatan(item)

    suspend fun reschedulePerawatan(item: PerawatanItem, newDueMillis: Long): Boolean =
        perawatanDelegate.reschedulePerawatan(item, newDueMillis)

    suspend fun restoreMissingDefaultPerawatan(): Int =
        perawatanDelegate.restoreMissingDefaultPerawatan()

    suspend fun completePerawatanBatch(
        items: List<PerawatanItem>,
        tanggalSelesai: Long,
        catatan: String
    ): Int = perawatanDelegate.completePerawatanBatch(items, tanggalSelesai, catatan)

    suspend fun deletePerawatan(item: PerawatanItem) =
        perawatanDelegate.deletePerawatan(item)

    suspend fun completePerawatan(
        item: PerawatanItem,
        tanggalSelesai: Long,
        biaya: Double,
        catatan: String
    ): Boolean = perawatanDelegate.completePerawatan(item, tanggalSelesai, biaya, catatan)

    suspend fun updatePerawatanLog(
        log: PerawatanLog,
        tanggalSelesaiBaru: Long,
        biayaBaru: Double,
        catatanBaru: String
    ): Boolean = perawatanDelegate.updatePerawatanLog(log, tanggalSelesaiBaru, biayaBaru, catatanBaru)

    suspend fun deletePerawatanLog(log: PerawatanLog) =
        perawatanDelegate.deletePerawatanLog(log)

    suspend fun recordLinkedOrStandalonePerawatanLog(
        targetScheduleSyncId: String?,
        namaPerawatan: String,
        tanggalSelesai: Long,
        catatan: String,
        biaya: Double = 0.0
    ): Boolean = perawatanDelegate.recordLinkedOrStandalonePerawatanLog(
        targetScheduleSyncId = targetScheduleSyncId,
        namaPerawatan = namaPerawatan,
        tanggalSelesai = tanggalSelesai,
        catatan = catatan,
        biaya = biaya
    )

    suspend fun recordStandalonePerawatanLog(
        namaPerawatan: String,
        tanggalSelesai: Long,
        catatan: String,
        biaya: Double = 0.0
    ): Boolean = recordLinkedOrStandalonePerawatanLog(
        targetScheduleSyncId = null,
        namaPerawatan = namaPerawatan,
        tanggalSelesai = tanggalSelesai,
        catatan = catatan,
        biaya = biaya
    )

    // --- Transaksi ---
    val allTransaksiWithDetail: Flow<List<TransaksiDetail>> = db.transaksiDao().getAllWithDetail()
    val allKasbonTransaksiWithDetail: Flow<List<TransaksiDetail>> = db.transaksiDao().getAllKasbonWithDetail()

    suspend fun recordTransaksi(
        tanggal: Long,
        idPelanggan: Int,
        idKurir: Int?,
        idProduk: Int?,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        status: String,
        uangMuka: Long,
        sisaKasbon: Long
    ): Long = transaksiDelegate.recordTransaksi(
        tanggal = tanggal,
        idPelanggan = idPelanggan,
        idKurir = idKurir,
        idProduk = idProduk,
        jumlah = jumlah,
        hargaSatuan = hargaSatuan,
        metodeBayar = metodeBayar,
        status = status,
        uangMuka = uangMuka,
        sisaKasbon = sisaKasbon
    )

    suspend fun ensureGeneralCustomer(): Pelanggan = transaksiDelegate.ensureGeneralCustomer()

    suspend fun createFastCashTransaksi(
        idProduk: Int,
        jumlah: Int,
        idKurir: Int? = null
    ) = transaksiDelegate.createFastCashTransaksi(idProduk, jumlah, idKurir)

    suspend fun markTransaksiLunas(transaksiId: Int, metodeBayar: String = "Cash") =
        transaksiDelegate.markTransaksiLunas(transaksiId, metodeBayar)

    suspend fun softDeleteTransaksiByKaryawan(transaksi: Transaksi, karyawanName: String) =
        transaksiDelegate.softDeleteTransaksiByKaryawan(transaksi, karyawanName)

    suspend fun restoreTransaksi(transaksi: Transaksi) = transaksiDelegate.restoreTransaksi(transaksi)

    suspend fun deleteTransaksi(transaksi: Transaksi, deletedByName: String = "Pemilik") =
        transaksiDelegate.deleteTransaksi(transaksi, deletedByName)

    suspend fun permanentDeleteTransaksi(transaksi: Transaksi) =
        transaksiDelegate.permanentDeleteTransaksi(transaksi)

    suspend fun updateTransaksi(
        id: Int,
        tanggal: Long,
        idPelanggan: Int,
        idKurir: Int?,
        idProduk: Int?,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        status: String,
        uangMuka: Long,
        preserveExistingCommission: Boolean = false
    ) = transaksiDelegate.updateTransaksi(
        id = id,
        tanggal = tanggal,
        idPelanggan = idPelanggan,
        idKurir = idKurir,
        idProduk = idProduk,
        jumlah = jumlah,
        hargaSatuan = hargaSatuan,
        metodeBayar = metodeBayar,
        status = status,
        uangMuka = uangMuka,
        preserveExistingCommission = preserveExistingCommission
    )

    suspend fun enqueueAllLocalDataForSync() {
        db.withTransaction {
            val batch = mutableListOf<PendingSyncEntity>()
            fun collect(col: String, syncId: String, updatedAt: Long) {
                batch.add(
                    PendingSyncEntity(
                        collectionName = col,
                        syncId = syncId,
                        operation = SyncOperations.UPSERT,
                        updatedAt = updatedAt
                    )
                )
            }
            db.produkDao().getAllOnce().forEach { collect(SyncCollections.PRODUK, it.syncId, it.updatedAt) }
            db.kurirDao().getAllOnce().forEach { collect(SyncCollections.KURIR, it.syncId, it.updatedAt) }
            val validPelangganIds = HashSet<Int>()
            db.pelangganDao().getAllOnce().forEach { p ->
                val isEmptyPlaceholder = p.isDeleted && p.updatedAt == 0L
                if (!isEmptyPlaceholder) {
                    validPelangganIds.add(p.id)
                    collect(SyncCollections.PELANGGAN, p.syncId, p.updatedAt)
                }
            }
            db.transaksiDao().getAllOnce().forEach { tx ->
                if (tx.id_pelanggan in validPelangganIds) {
                    collect(SyncCollections.TRANSAKSI, tx.syncId, tx.updatedAt)
                }
            }
            db.pengeluaranDao().getAllOnce().forEach { collect(SyncCollections.PENGELUARAN, it.syncId, it.updatedAt) }
            db.kasbonLogDao().getAllOnce().forEach { log ->
                if (log.id_pelanggan in validPelangganIds) {
                    collect(SyncCollections.KASBON_LOGS, log.syncId, log.updatedAt)
                }
            }
            db.perawatanDao().getAllOnce().forEach { collect(SyncCollections.PERAWATAN_JADWAL, it.syncId, it.updatedAt) }
            db.perawatanLogDao().getAllOnce().forEach { collect(SyncCollections.PERAWATAN_LOG, it.syncId, it.updatedAt) }

            batch.chunked(500).forEach { chunk ->
                db.pendingSyncDao().enqueueAll(chunk)
            }
        }
        onLocalMutation?.invoke()
    }

    suspend fun getTransaksiDetailById(id: Int): TransaksiDetail? = db.transaksiDao().getDetailById(id)

    fun getTotalPendapatanByDateRange(start: Long, end: Long): Flow<Double?> =
        db.transaksiDao().getTotalPendapatanByDateRange(start, end)

    fun getKasbonLogsByPelanggan(pelangganId: Int): Flow<List<KasbonLog>> =
        db.kasbonLogDao().getByPelangganId(pelangganId)

    val allKasbonLogs: Flow<List<KasbonLog>> = db.kasbonLogDao().getAll()

    suspend fun deleteAllLocalData() {
        db.withTransaction {
            db.transaksiDao().deleteAll()
            db.pelangganDao().deleteAll()
            db.kurirDao().deleteAll()
            db.produkDao().deleteAll()
            db.pengeluaranDao().deleteAll()
            db.kasbonLogDao().deleteAll()
            db.perawatanLogDao().deleteAll()
            db.perawatanDao().deleteAll()
            db.pendingSyncDao().deleteAll()
        }
    }

    suspend fun isLocalDatabaseEmpty(): Boolean = withContext(Dispatchers.IO) {
        db.produkDao().count() == 0
    }
}
