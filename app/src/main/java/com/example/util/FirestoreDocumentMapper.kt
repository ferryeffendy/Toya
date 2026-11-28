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
        val hargaSatuan = (doc.get("harga_satuan") as? Number)?.toDouble() ?: 0.0
        val totalHarga = (doc.get("total_harga") as? Number)?.toDouble() ?: (jumlah * hargaSatuan)
        val totalKomisi = (doc.get("total_komisi") as? Number)?.toDouble() ?: 0.0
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
                    mapOf(
                        "syncId" to p.syncId,
                        "nama" to p.nama.trim().take(120).ifBlank { "Pelanggan" },
                        "alamat" to p.alamat.trim().take(300),
                        "no_hp" to p.no_hp.trim().take(40),
                        "sisa_kasbon" to p.sisa_kasbon.coerceAtLeast(0.0),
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
                        "total_komisi" to tx.total_komisi.coerceAtLeast(0.0),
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
