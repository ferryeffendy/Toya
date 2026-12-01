package com.example.util

import com.example.data.database.AppDatabase
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.firestore.FieldValue
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

internal object FirestorePayloadBuilder {

    suspend fun buildDocumentPayload(db: AppDatabase, item: PendingSyncEntity): Map<String, Any?>? {
        val syncId = item.syncId
        val isDelete = item.operation == SyncOperations.DELETE
        return when (item.collectionName) {
            SyncCollections.PRODUK -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "nama_produk" to "(Dihapus)",
                        "harga" to 0.0,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val p = db.produkDao().getBySyncId(syncId) ?: return null
                    mapOf(
                        "syncId" to p.syncId,
                        "nama_produk" to p.nama_produk.trim().take(120).ifBlank { "Produk" },
                        "harga" to p.harga.coerceAtLeast(0.0),
                        "updatedAt" to p.updatedAt,
                        "isDeleted" to false,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.KURIR -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "nama" to "(Dihapus)",
                        "komisi_per_galon" to 0.0,
                        "email" to "",
                        "akses_aktif" to false,
                        "skema_komisi" to "TETAP",
                        "aturan_komisi" to "",
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val k = db.kurirDao().getBySyncId(syncId) ?: return null
                    mapOf(
                        "syncId" to k.syncId,
                        "nama" to k.nama.trim().take(120).ifBlank { "Karyawan" },
                        "komisi_per_galon" to k.komisi_per_galon.coerceAtLeast(0.0),
                        "email" to k.email.trim().lowercase().take(160),
                        "akses_aktif" to k.akses_aktif,
                        "skema_komisi" to k.skema_komisi.take(40),
                        "aturan_komisi" to k.aturan_komisi.take(200),
                        "updatedAt" to k.updatedAt,
                        "isDeleted" to k.isDeleted,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.PELANGGAN -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "nama" to "(Dihapus)",
                        "alamat" to "",
                        "no_hp" to "",
                        "sisa_kasbon" to 0.0,
                        "harga_khusus" to null,
                        "kurirSyncId" to null,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "_hardDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val p = db.pelangganDao().getBySyncId(syncId) ?: return null
                    if (p.isDeleted && p.updatedAt == 0L && p.nama == "Pelanggan Dihapus") {
                        return null
                    }
                    val kurirSyncId = p.id_kurir_langganan?.let { db.kurirDao().getById(it)?.syncId }?.take(128)
                    val derivedKasbon = KasbonReconcileHelper.computeDerivedCustomerKasbon(
                        pelanggan = p,
                        allCustomerTransactions = db.transaksiDao().getByPelangganOnce(p.id),
                        customerLogs = db.kasbonLogDao().getByPelangganIdOnce(p.id)
                    )
                    val effectiveSisaKasbon = (derivedKasbon ?: p.sisa_kasbon).let {
                        if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0
                    }
                    mapOf(
                        "syncId" to p.syncId,
                        "nama" to p.nama.trim().take(120).ifBlank { "Pelanggan" },
                        "alamat" to p.alamat.trim().take(300),
                        "no_hp" to p.no_hp.trim().take(40),
                        "sisa_kasbon" to effectiveSisaKasbon,
                        "harga_khusus" to p.harga_khusus?.takeIf { it >= 0.0 },
                        "kurirSyncId" to kurirSyncId,
                        "updatedAt" to p.updatedAt,
                        "isDeleted" to p.isDeleted,
                        "deletedBy" to p.deletedBy?.trim()?.take(120),
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.TRANSAKSI -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "tanggal" to 0L,
                        "pelangganSyncId" to "deleted",
                        "kurirSyncId" to null,
                        "produkSyncId" to null,
                        "jumlah" to 1,
                        "harga_satuan" to 0.0,
                        "total_harga" to 0.0,
                        "total_komisi" to 0.0,
                        "metode_bayar" to "Cash",
                        "status" to "Lunas",
                        "uangMuka" to 0L,
                        "sisaKasbon" to 0L,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "_hardDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val tx = db.transaksiDao().getBySyncId(syncId) ?: return null
                    val pelangganSyncId = db.pelangganDao().getById(tx.id_pelanggan)?.syncId
                        ?.takeIf { it.isNotBlank() }?.take(128)
                        ?: return null
                    val kurirSyncId = tx.id_kurir?.let { db.kurirDao().getById(it)?.syncId }?.take(128)
                    val produkSyncId = tx.id_produk?.let { db.produkDao().getById(it)?.syncId }?.take(128)
                    val safeJumlah = tx.jumlah.coerceAtLeast(1)
                    val safeHarga = tx.harga_satuan.coerceAtLeast(0.0)
                    val safeTotalHarga = if (abs(tx.total_harga - (safeJumlah * safeHarga)) <= 0.01) {
                        tx.total_harga.coerceAtLeast(0.0)
                    } else {
                        safeJumlah * safeHarga
                    }
                    val safeStatus = when {
                        tx.status.equals("Kasbon", ignoreCase = true) -> "Kasbon"
                        tx.status.equals("Lunas", ignoreCase = true) -> "Lunas"
                        tx.status.equals(KaryawanScopeHelper.STATUS_DIHAPUS, ignoreCase = true) || tx.isDeleted ->
                            KaryawanScopeHelper.STATUS_DIHAPUS
                        else -> tx.status.trim().take(40).ifBlank { "Lunas" }
                    }
                    val safeTotalLong = floor(safeTotalHarga).toLong().coerceAtLeast(0L)
                    val safeUangMuka = tx.uangMuka.coerceIn(0L, safeTotalLong)
                    val safeSisaKasbon: Number = when (safeStatus) {
                        "Kasbon" -> {
                            val rawSisa = (safeTotalHarga - safeUangMuka.toDouble()).coerceAtLeast(0.0)
                            val roundedSisa = rawSisa.roundToLong()
                            if (abs(rawSisa - roundedSisa) > 0.001) rawSisa else roundedSisa
                        }
                        "Lunas" -> 0L
                        else -> tx.sisaKasbon.coerceAtLeast(0L)
                    }
                    mapOf(
                        "syncId" to tx.syncId,
                        "tanggal" to tx.tanggal.coerceAtLeast(0L),
                        "pelangganSyncId" to pelangganSyncId,
                        "kurirSyncId" to kurirSyncId,
                        "produkSyncId" to produkSyncId,
                        "jumlah" to safeJumlah,
                        "harga_satuan" to safeHarga,
                        "total_harga" to safeTotalHarga,
                        "total_komisi" to (if (tx.total_komisi.isFinite()) tx.total_komisi else 0.0).coerceIn(0.0, safeTotalHarga),
                        "metode_bayar" to tx.metode_bayar.take(40),
                        "status" to safeStatus,
                        "uangMuka" to safeUangMuka,
                        "sisaKasbon" to safeSisaKasbon,
                        "tanggalBayar" to tx.tanggalBayar?.coerceAtLeast(0L),
                        "updatedAt" to tx.updatedAt.coerceAtLeast(0L),
                        "isDeleted" to (tx.isDeleted || safeStatus == KaryawanScopeHelper.STATUS_DIHAPUS),
                        "deletedBy" to tx.deletedBy?.trim()?.take(120),
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.PENGELUARAN -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "tanggal" to 0L,
                        "nama_item" to "(Dihapus)",
                        "kategori" to "Operasional",
                        "nominal" to 0.0,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val e = db.pengeluaranDao().getBySyncId(syncId) ?: return null
                    mapOf(
                        "syncId" to e.syncId,
                        "tanggal" to e.tanggal.coerceAtLeast(0L),
                        "nama_item" to e.nama_item.trim().take(200).ifBlank { "Pengeluaran" },
                        "kategori" to e.kategori.take(80),
                        "nominal" to e.nominal.coerceAtLeast(0.0),
                        "updatedAt" to e.updatedAt,
                        "isDeleted" to false,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.KASBON_LOGS -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "pelangganSyncId" to "deleted",
                        "tanggal" to 0L,
                        "jumlah_bayar" to 0.0,
                        "sisa_kasbon_sebelum" to 0.0,
                        "sisa_kasbon_sesudah" to 0.0,
                        "metode_bayar" to "Cash",
                        "catatan" to "Dihapus",
                        "transaksiSyncIds" to "",
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val log = db.kasbonLogDao().getBySyncId(syncId) ?: return null
                    val expectedSesudah = log.sisa_kasbon_sebelum - log.jumlah_bayar
                    if (log.jumlah_bayar < 0.0 ||
                        log.sisa_kasbon_sebelum < 0.0 ||
                        log.sisa_kasbon_sesudah < 0.0 ||
                        abs(log.sisa_kasbon_sesudah - expectedSesudah) > 0.01
                    ) {
                        return null
                    }
                    val pelangganSyncId = db.pelangganDao().getById(log.id_pelanggan)?.syncId
                        ?.takeIf { it.isNotBlank() }?.take(128)
                        ?: return null
                    mapOf(
                        "syncId" to log.syncId,
                        "pelangganSyncId" to pelangganSyncId,
                        "tanggal" to log.tanggal.coerceAtLeast(0L),
                        "jumlah_bayar" to log.jumlah_bayar,
                        "sisa_kasbon_sebelum" to log.sisa_kasbon_sebelum,
                        "sisa_kasbon_sesudah" to log.sisa_kasbon_sesudah,
                        "metode_bayar" to log.metode_bayar.take(40),
                        "catatan" to log.catatan.take(300),
                        "transaksiSyncIds" to log.transaksiSyncIds.take(1000),
                        "updatedAt" to log.updatedAt.coerceAtLeast(0L),
                        "isDeleted" to false,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.PERAWATAN_JADWAL -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "nama" to "(Dihapus)",
                        "intervalHari" to 30,
                        "terakhirSelesai" to null,
                        "jadwalBerikutnya" to 0L,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val itemPerawatan = db.perawatanDao().getBySyncId(syncId) ?: return null
                    mapOf(
                        "syncId" to itemPerawatan.syncId,
                        "nama" to itemPerawatan.nama.trim().take(120).ifBlank { "Perawatan RO" },
                        "intervalHari" to itemPerawatan.intervalHari.coerceIn(1, 3650),
                        "terakhirSelesai" to itemPerawatan.terakhirSelesai?.coerceAtLeast(0L),
                        "jadwalBerikutnya" to itemPerawatan.jadwalBerikutnya.coerceAtLeast(0L),
                        "updatedAt" to itemPerawatan.updatedAt,
                        "isDeleted" to false,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            SyncCollections.PERAWATAN_LOG -> {
                if (isDelete) {
                    mapOf(
                        "syncId" to syncId,
                        "perawatanSyncId" to "deleted",
                        "namaPerawatan" to "(Dihapus)",
                        "tanggalSelesai" to 0L,
                        "biaya" to 0.0,
                        "catatan" to "",
                        "pengeluaranSyncId" to null,
                        "updatedAt" to item.updatedAt,
                        "isDeleted" to true,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    val log = db.perawatanLogDao().getBySyncId(syncId) ?: return null
                    mapOf(
                        "syncId" to log.syncId,
                        "perawatanSyncId" to log.perawatanSyncId.take(128).ifBlank { "unknown" },
                        "namaPerawatan" to log.namaPerawatan.trim().take(120).ifBlank { "Perawatan RO" },
                        "tanggalSelesai" to log.tanggalSelesai.coerceAtLeast(0L),
                        "biaya" to log.biaya.coerceAtLeast(0.0),
                        "catatan" to log.catatan.trim().take(500),
                        "pengeluaranSyncId" to log.pengeluaranSyncId?.take(128),
                        "updatedAt" to log.updatedAt,
                        "isDeleted" to false,
                        "serverUpdatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }
            else -> null
        }
    }
}
