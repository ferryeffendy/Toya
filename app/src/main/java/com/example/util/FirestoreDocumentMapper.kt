package com.example.util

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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

internal class FirestoreDocumentMapper(
    private val db: AppDatabase
) {
    /**
     * Mengekstrak timestamp logis pembaruan dokumen cloud.
     * Mengutamakan `updatedAt` (waktu mutasi logis perangkat) daripada `serverUpdatedAt`
     * (waktu penerimaan server) agar write offline lama yang terlambat sampai ke server
     * tidak menimpa pembaruan logis yang lebih baru pada perangkat lain.
     */
    fun extractCloudTimestamp(doc: DocumentSnapshot): Long {
        val docUpdatedAt = (doc.get("updatedAt") as? Number)?.toLong()
        val serverTs = try {
            doc.getTimestamp("serverUpdatedAt")?.toDate()?.time
        } catch (_: Exception) {
            null
        }
        return extractLogicalTimestamp(docUpdatedAt, serverTs)
    }

    suspend fun shouldSkipApplyingCloudDoc(
        colName: String,
        syncId: String,
        doc: DocumentSnapshot,
        pending: PendingSyncEntity?,
        cloudUpdatedAt: Long,
        isDocDeleted: Boolean
    ): Boolean {
        if (pending == null) return false
        if (cloudUpdatedAt > pending.updatedAt) return false
        val docUpdatedAt = (doc.get("updatedAt") as? Number)?.toLong() ?: 0L
        val hasPendingWrites = try {
            doc.metadata.hasPendingWrites()
        } catch (_: Exception) {
            false
        }
        if (isConfirmedAlreadyPersistedOnCloud(
                pending = pending,
                docUpdatedAt = docUpdatedAt,
                cloudUpdatedAt = cloudUpdatedAt,
                isDocDeleted = isDocDeleted,
                hasPendingLocalWrites = hasPendingWrites
            )
        ) {
            db.pendingSyncDao().removeIfNotNewer(colName, syncId, pending.updatedAt)
            return true
        }
        return true
    }

    suspend fun deleteLocalBySyncId(colName: String, syncId: String) {
        when (colName) {
            SyncCollections.PRODUK -> {
                val local = db.produkDao().getBySyncId(syncId)
                if (local != null) {
                    db.transaksiDao().clearProdukFromTransaksi(local.id, System.currentTimeMillis())
                }
                db.produkDao().deleteBySyncId(syncId)
            }
            SyncCollections.KURIR -> {
                val local = db.kurirDao().getBySyncId(syncId)
                if (local != null) {
                    db.kurirDao().update(
                        local.copy(
                            akses_aktif = false,
                            isDeleted = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            SyncCollections.PELANGGAN -> {
                val local = db.pelangganDao().getBySyncId(syncId)
                if (local != null) {
                    if (db.transaksiDao().countByPelanggan(local.id) > 0) {
                        if (!KaryawanScopeHelper.isSoftDeletedPelanggan(local)) {
                            db.pelangganDao().update(
                                local.copy(
                                    alamat = KaryawanScopeHelper.cleanPelangganAlamat(local.alamat),
                                    isDeleted = true,
                                    deletedBy = "Pemilik",
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        }
                    } else {
                        db.pelangganDao().deleteBySyncId(syncId)
                    }
                }
            }
            SyncCollections.TRANSAKSI -> db.transaksiDao().deleteBySyncId(syncId)
            SyncCollections.KASBON_LOGS -> db.kasbonLogDao().deleteBySyncId(syncId)
            SyncCollections.PENGELUARAN -> db.pengeluaranDao().deleteBySyncId(syncId)
            SyncCollections.PERAWATAN_JADWAL -> db.perawatanDao().deleteBySyncId(syncId)
            SyncCollections.PERAWATAN_LOG -> db.perawatanLogDao().deleteBySyncId(syncId)
        }
    }

    suspend fun applyProdukDoc(doc: DocumentSnapshot, pending: PendingSyncEntity?) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.PRODUK, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.produkDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.transaksiDao().clearProdukFromTransaksi(local.id, cloudUpdatedAt)
                db.produkDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PRODUK, syncId, pending.updatedAt)
            return
        }

        val nama = doc.getString("nama_produk")?.takeIf { it.isNotBlank() } ?: return
        val harga = (doc.get("harga") as? Number)?.toDouble() ?: 6000.0

        if (local == null) {
            val untouchedDefaultSeed = db.produkDao().getAllOnce().firstOrNull { existing ->
                existing.updatedAt == 1L &&
                    existing.syncId in DEFAULT_SEED_PRODUK_SYNC_IDS &&
                    existing.nama_produk.equals(nama, ignoreCase = true)
            }
            if (untouchedDefaultSeed != null) {
                db.pendingSyncDao().remove(SyncCollections.PRODUK, untouchedDefaultSeed.syncId)
                db.produkDao().update(
                    untouchedDefaultSeed.copy(
                        nama_produk = nama,
                        harga = harga,
                        updatedAt = cloudUpdatedAt,
                        syncId = syncId
                    )
                )
            } else {
                db.produkDao().insert(
                    Produk(
                        nama_produk = nama,
                        harga = harga,
                        updatedAt = cloudUpdatedAt,
                        syncId = syncId
                    )
                )
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PRODUK, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                nama_produk = nama,
                harga = harga,
                updatedAt = cloudUpdatedAt
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.produkDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PRODUK, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyKurirDoc(doc: DocumentSnapshot, pending: PendingSyncEntity?) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.KURIR, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.kurirDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.kurirDao().update(
                    local.copy(
                        akses_aktif = false,
                        isDeleted = true,
                        updatedAt = cloudUpdatedAt
                    )
                )
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KURIR, syncId, pending.updatedAt)
            return
        }

        val nama = doc.getString("nama")?.takeIf { it.isNotBlank() } ?: return
        val komisi = (doc.get("komisi_per_galon") as? Number)?.toDouble() ?: 0.0
        val email = doc.getString("email") ?: ""
        val aksesAktif = doc.getBoolean("akses_aktif") ?: true
        val skema = doc.getString("skema_komisi") ?: "TETAP"
        val aturan = doc.getString("aturan_komisi") ?: ""

        if (local == null) {
            val normalizedIncomingEmail = KaryawanScopeHelper.normalizeEmail(email)
            val duplicateSeeded = if (normalizedIncomingEmail.isNotBlank()) {
                val seededSyncId = KaryawanScopeHelper.defaultStaffSyncId(normalizedIncomingEmail)
                if (seededSyncId != syncId) db.kurirDao().getBySyncId(seededSyncId) else null
            } else {
                null
            }
            if (duplicateSeeded != null) {
                db.pendingSyncDao().remove(SyncCollections.KURIR, duplicateSeeded.syncId)
                db.kurirDao().deleteBySyncId(duplicateSeeded.syncId)
            }
            db.kurirDao().insert(
                Kurir(
                    nama = nama,
                    komisi_per_galon = komisi,
                    email = email,
                    password = "",
                    akses_aktif = aksesAktif,
                    skema_komisi = skema,
                    aturan_komisi = aturan,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KURIR, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                nama = nama,
                komisi_per_galon = komisi,
                email = email,
                akses_aktif = aksesAktif,
                skema_komisi = skema,
                aturan_komisi = aturan,
                updatedAt = cloudUpdatedAt,
                isDeleted = false
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.kurirDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KURIR, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyPelangganDoc(
        doc: DocumentSnapshot,
        kurirSyncToId: Map<String, Int>,
        pending: PendingSyncEntity?
    ) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        val isHardDeleted = doc.getBoolean("_hardDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.PELANGGAN, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val deletedBy = doc.getString("deletedBy")
        val local = db.pelangganDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                if (isHardDeleted && db.transaksiDao().countByPelanggan(local.id) == 0) {
                    db.pelangganDao().deleteBySyncId(syncId)
                } else if (!local.isDeleted || local.updatedAt != cloudUpdatedAt) {
                    val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(local.alamat)
                    db.pelangganDao().update(
                        local.copy(
                            alamat = cleanAlamat,
                            isDeleted = true,
                            deletedBy = deletedBy ?: local.deletedBy ?: "Pemilik",
                            updatedAt = cloudUpdatedAt
                        )
                    )
                }
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PELANGGAN, syncId, pending.updatedAt)
            return
        }

        val nama = doc.getString("nama")?.takeIf { it.isNotBlank() } ?: return
        val alamat = doc.getString("alamat") ?: ""
        val noHp = doc.getString("no_hp") ?: ""
        val sisaKasbon = (doc.get("sisa_kasbon") as? Number)?.toDouble() ?: 0.0
        val hargaKhusus = (doc.get("harga_khusus") as? Number)?.toDouble()?.takeIf { it > 0.0 }
        val kurirSyncId = doc.getString("kurirSyncId")
        val idKurirLangganan = kurirSyncId?.let { kurirSyncToId[it] }

        if (local == null) {
            db.pelangganDao().insert(
                Pelanggan(
                    nama = nama,
                    alamat = alamat,
                    no_hp = noHp,
                    sisa_kasbon = sisaKasbon,
                    harga_khusus = hargaKhusus,
                    id_kurir_langganan = idKurirLangganan,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId,
                    isDeleted = false,
                    deletedBy = null
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PELANGGAN, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                nama = nama,
                alamat = alamat,
                no_hp = noHp,
                sisa_kasbon = sisaKasbon,
                harga_khusus = hargaKhusus,
                id_kurir_langganan = idKurirLangganan,
                updatedAt = cloudUpdatedAt,
                isDeleted = false,
                deletedBy = null
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.pelangganDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PELANGGAN, syncId, pending.updatedAt)
            }
        }
    }

    private suspend fun ensurePlaceholderPelanggan(pelangganSyncId: String): Int {
        db.pelangganDao().getBySyncId(pelangganSyncId)?.let { return it.id }
        return db.pelangganDao().insert(
            Pelanggan(
                nama = "Pelanggan Dihapus",
                alamat = "",
                no_hp = "",
                sisa_kasbon = 0.0,
                updatedAt = 0L,
                syncId = pelangganSyncId,
                isDeleted = true,
                deletedBy = "Pemilik"
            )
        ).toInt()
    }

    suspend fun applyTransaksiDoc(
        doc: DocumentSnapshot,
        pelangganSyncToId: Map<String, Int>,
        kurirSyncToId: Map<String, Int>,
        produkSyncToId: Map<String, Int>,
        pending: PendingSyncEntity?
    ) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isHardDeleted = doc.getBoolean("_hardDeleted") == true ||
            (doc.getBoolean("isDeleted") == true && doc.getString("pelangganSyncId") == "deleted")
        if (shouldSkipApplyingCloudDoc(SyncCollections.TRANSAKSI, syncId, doc, pending, cloudUpdatedAt, isHardDeleted)) return

        val local = db.transaksiDao().getBySyncId(syncId)

        if (isHardDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.transaksiDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.TRANSAKSI, syncId, pending.updatedAt)
            return
        }

        val pelangganSyncId = doc.getString("pelangganSyncId") ?: return
        val idPelanggan = pelangganSyncToId[pelangganSyncId] ?: ensurePlaceholderPelanggan(pelangganSyncId)
        val kurirSyncId = doc.getString("kurirSyncId")
        val idKurir = kurirSyncId?.let { kurirSyncToId[it] }
        val produkSyncId = doc.getString("produkSyncId")
        val idProduk = produkSyncId?.let { produkSyncToId[it] }

        val tanggal = (doc.get("tanggal") as? Number)?.toLong() ?: System.currentTimeMillis()
        val jumlah = ((doc.get("jumlah") as? Number)?.toInt() ?: 1).coerceAtLeast(1)
        val rawHargaSatuan = (doc.get("harga_satuan") as? Number)?.toDouble() ?: 0.0
        val hargaSatuan = if (rawHargaSatuan.isFinite()) rawHargaSatuan.coerceAtLeast(0.0) else 0.0
        val rawTotalHarga = (doc.get("total_harga") as? Number)?.toDouble() ?: (jumlah * hargaSatuan)
        val totalHarga = if (rawTotalHarga.isFinite()) rawTotalHarga.coerceAtLeast(0.0) else (jumlah * hargaSatuan)
        val rawTotalKomisi = (doc.get("total_komisi") as? Number)?.toDouble() ?: 0.0
        val totalKomisi = if (rawTotalKomisi.isFinite()) rawTotalKomisi.coerceIn(0.0, totalHarga) else 0.0
        val metode = doc.getString("metode_bayar") ?: "Cash"
        val status = doc.getString("status") ?: "Lunas"
        val uangMuka = (doc.get("uangMuka") as? Number)?.toLong() ?: 0L
        val sisaKasbon = (doc.get("sisaKasbon") as? Number)?.toLong() ?: 0L
        val tanggalBayar = (doc.get("tanggalBayar") as? Number)?.toLong()
        val isSoftDeleted = doc.getBoolean("isDeleted") == true || status.equals("Dihapus", ignoreCase = true)
        val deletedBy = doc.getString("deletedBy")

        if (local == null) {
            db.transaksiDao().insert(
                Transaksi(
                    tanggal = tanggal,
                    id_pelanggan = idPelanggan,
                    id_kurir = idKurir,
                    id_produk = idProduk,
                    jumlah = jumlah,
                    harga_satuan = hargaSatuan,
                    total_harga = totalHarga,
                    total_komisi = totalKomisi,
                    metode_bayar = metode,
                    status = status,
                    uangMuka = uangMuka,
                    sisaKasbon = sisaKasbon,
                    tanggalBayar = tanggalBayar,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId,
                    isDeleted = isSoftDeleted,
                    deletedBy = deletedBy
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.TRANSAKSI, syncId, pending.updatedAt)
        } else {
            val effectiveTanggalBayar = when {
                status.equals("Kasbon", ignoreCase = true) -> null
                doc.contains("tanggalBayar") -> tanggalBayar
                else -> local.tanggalBayar
            }
            val remote = local.copy(
                tanggal = tanggal,
                id_pelanggan = idPelanggan,
                id_kurir = idKurir,
                id_produk = idProduk,
                jumlah = jumlah,
                harga_satuan = hargaSatuan,
                total_harga = totalHarga,
                total_komisi = totalKomisi,
                metode_bayar = metode,
                status = status,
                uangMuka = uangMuka,
                sisaKasbon = sisaKasbon,
                tanggalBayar = effectiveTanggalBayar,
                updatedAt = cloudUpdatedAt,
                isDeleted = isSoftDeleted,
                deletedBy = deletedBy
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.transaksiDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.TRANSAKSI, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyKasbonLogDoc(
        doc: DocumentSnapshot,
        pelangganSyncToId: Map<String, Int>,
        pending: PendingSyncEntity?
    ) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.KASBON_LOGS, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.kasbonLogDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.kasbonLogDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KASBON_LOGS, syncId, pending.updatedAt)
            return
        }

        val pelangganSyncId = doc.getString("pelangganSyncId") ?: return
        val idPelanggan = pelangganSyncToId[pelangganSyncId] ?: ensurePlaceholderPelanggan(pelangganSyncId)
        val tanggal = (doc.get("tanggal") as? Number)?.toLong() ?: System.currentTimeMillis()
        val jumlahBayar = (doc.get("jumlah_bayar") as? Number)?.toDouble() ?: 0.0
        val sebelum = (doc.get("sisa_kasbon_sebelum") as? Number)?.toDouble() ?: 0.0
        val sesudah = (doc.get("sisa_kasbon_sesudah") as? Number)?.toDouble() ?: 0.0
        val metode = doc.getString("metode_bayar") ?: "Cash"
        val catatan = doc.getString("catatan") ?: ""
        val transaksiSyncIds = doc.getString("transaksiSyncIds").orEmpty().take(1000)

        if (local == null) {
            db.kasbonLogDao().insert(
                KasbonLog(
                    id_pelanggan = idPelanggan,
                    tanggal = tanggal,
                    jumlah_bayar = jumlahBayar,
                    sisa_kasbon_sebelum = sebelum,
                    sisa_kasbon_sesudah = sesudah,
                    metode_bayar = metode,
                    catatan = catatan,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId,
                    transaksiSyncIds = transaksiSyncIds
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KASBON_LOGS, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                id_pelanggan = idPelanggan,
                tanggal = tanggal,
                jumlah_bayar = jumlahBayar,
                sisa_kasbon_sebelum = sebelum,
                sisa_kasbon_sesudah = sesudah,
                metode_bayar = metode,
                catatan = catatan,
                updatedAt = cloudUpdatedAt,
                transaksiSyncIds = transaksiSyncIds
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.kasbonLogDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.KASBON_LOGS, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyPengeluaranDoc(doc: DocumentSnapshot, pending: PendingSyncEntity?) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.PENGELUARAN, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.pengeluaranDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.pengeluaranDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PENGELUARAN, syncId, pending.updatedAt)
            return
        }

        val tanggal = (doc.get("tanggal") as? Number)?.toLong() ?: System.currentTimeMillis()
        val namaItem = doc.getString("nama_item")?.takeIf { it.isNotBlank() } ?: return
        val rawKategori = doc.getString("kategori") ?: "Operasional"
        val kategori = if (rawKategori.equals("Tutup & Tisu Galon", ignoreCase = true)) "Tisu & Segel Galon" else rawKategori
        val nominal = (doc.get("nominal") as? Number)?.toDouble() ?: 0.0

        if (local == null) {
            db.pengeluaranDao().insert(
                Pengeluaran(
                    tanggal = tanggal,
                    nama_item = namaItem,
                    kategori = kategori,
                    nominal = nominal,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PENGELUARAN, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                tanggal = tanggal,
                nama_item = namaItem,
                kategori = kategori,
                nominal = nominal,
                updatedAt = cloudUpdatedAt
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.pengeluaranDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PENGELUARAN, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyPerawatanJadwalDoc(doc: DocumentSnapshot, pending: PendingSyncEntity?) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.PERAWATAN_JADWAL, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.perawatanDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.perawatanDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_JADWAL, syncId, pending.updatedAt)
            return
        }

        val nama = doc.getString("nama")?.takeIf { it.isNotBlank() } ?: return
        val intervalHari = ((doc.get("intervalHari") as? Number)?.toInt() ?: 30).coerceIn(1, 3650)
        val terakhirSelesai = (doc.get("terakhirSelesai") as? Number)?.toLong()
        val jadwalBerikutnya = (doc.get("jadwalBerikutnya") as? Number)?.toLong()
            ?: PerawatanScheduler.calculateNextDueDateMillis(System.currentTimeMillis(), intervalHari)

        if (local == null) {
            db.perawatanDao().insert(
                PerawatanItem(
                    nama = nama,
                    intervalHari = intervalHari,
                    terakhirSelesai = terakhirSelesai,
                    jadwalBerikutnya = jadwalBerikutnya,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_JADWAL, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                nama = nama,
                intervalHari = intervalHari,
                terakhirSelesai = terakhirSelesai,
                jadwalBerikutnya = jadwalBerikutnya,
                updatedAt = cloudUpdatedAt
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.perawatanDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_JADWAL, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun applyPerawatanLogDoc(doc: DocumentSnapshot, pending: PendingSyncEntity?) {
        val syncId = doc.getString("syncId") ?: doc.id
        val cloudUpdatedAt = extractCloudTimestamp(doc)
        val isDeleted = doc.getBoolean("isDeleted") == true
        if (shouldSkipApplyingCloudDoc(SyncCollections.PERAWATAN_LOG, syncId, doc, pending, cloudUpdatedAt, isDeleted)) return

        val local = db.perawatanLogDao().getBySyncId(syncId)

        if (isDeleted) {
            if (local != null && cloudUpdatedAt >= local.updatedAt) {
                db.perawatanLogDao().deleteBySyncId(syncId)
            }
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_LOG, syncId, pending.updatedAt)
            return
        }

        val perawatanSyncId = doc.getString("perawatanSyncId")?.takeIf { it.isNotBlank() } ?: return
        val namaPerawatan = doc.getString("namaPerawatan")?.takeIf { it.isNotBlank() } ?: return
        val tanggalSelesai = (doc.get("tanggalSelesai") as? Number)?.toLong() ?: 0L
        val biaya = ((doc.get("biaya") as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0)
        val catatan = doc.getString("catatan") ?: ""
        val pengeluaranSyncId = doc.getString("pengeluaranSyncId")

        if (local == null) {
            db.perawatanLogDao().insert(
                PerawatanLog(
                    perawatanSyncId = perawatanSyncId,
                    namaPerawatan = namaPerawatan,
                    tanggalSelesai = tanggalSelesai,
                    biaya = biaya,
                    catatan = catatan,
                    pengeluaranSyncId = pengeluaranSyncId,
                    updatedAt = cloudUpdatedAt,
                    syncId = syncId
                )
            )
            if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_LOG, syncId, pending.updatedAt)
        } else {
            val remote = local.copy(
                perawatanSyncId = perawatanSyncId,
                namaPerawatan = namaPerawatan,
                tanggalSelesai = tanggalSelesai,
                biaya = biaya,
                catatan = catatan,
                pengeluaranSyncId = pengeluaranSyncId,
                updatedAt = cloudUpdatedAt
            )
            val resolved = SyncConflictResolver.resolveWithClockSkewGuard(local, remote)
            if (resolved !== local) {
                db.perawatanLogDao().update(resolved)
                if (pending != null) db.pendingSyncDao().removeIfNotNewer(SyncCollections.PERAWATAN_LOG, syncId, pending.updatedAt)
            }
        }
    }

    suspend fun buildDocumentPayload(item: PendingSyncEntity): Map<String, Any?>? {
        return FirestorePayloadBuilder.buildDocumentPayload(db, item)
    }

    companion object {
        private val DEFAULT_SEED_PRODUK_SYNC_IDS = setOf(
            "default_galon_ro_19l",
            "default_galon_mineral_19l"
        )

        fun isConfirmedAlreadyPersistedOnCloud(
            pending: PendingSyncEntity?,
            docUpdatedAt: Long,
            cloudUpdatedAt: Long,
            isDocDeleted: Boolean,
            hasPendingLocalWrites: Boolean
        ): Boolean {
            if (pending == null || hasPendingLocalWrites) return false
            if (pending.operation == SyncOperations.DELETE && !isDocDeleted) return false
            val acknowledgedTimestamp = maxOf(docUpdatedAt, cloudUpdatedAt)
            return acknowledgedTimestamp >= pending.updatedAt
        }

        fun extractLogicalTimestamp(
            docUpdatedAt: Long?,
            serverUpdatedAtMs: Long?
        ): Long {
            if (docUpdatedAt != null && docUpdatedAt > 0L) {
                return docUpdatedAt
            }
            return serverUpdatedAtMs?.takeIf { it > 0L } ?: 0L
        }
    }
}
