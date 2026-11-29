package com.example.util

import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

internal data class NormalizedTxMath(
    val jumlah: Int,
    val hargaSatuan: Double,
    val totalHarga: Double,
    val totalKomisi: Double,
    val metode: String,
    val status: String,
    val uangMuka: Long,
    val sisaKasbon: Long,
    val tanggalBayar: Long?
)

internal object ExportJsonMasterDataUpserter {

    fun monotonicImportTime(existingUpdatedAt: Long, importNow: Long): Long {
        return if (importNow > existingUpdatedAt) importNow else existingUpdatedAt + 1L
    }

    fun normalizeImportedTransaksiMath(
        tgl: Long,
        rawJumlah: Int,
        rawHargaSatuan: Double,
        rawTotalHarga: Double,
        rawTotalKomisi: Double,
        rawMetode: String,
        rawStatus: String,
        rawUangMuka: Long,
        rawSisaKasbon: Long,
        rawTanggalBayar: Long? = null
    ): NormalizedTxMath {
        val safeJumlah = rawJumlah.coerceAtLeast(1)
        val safeHarga = if (rawHargaSatuan.isFinite()) rawHargaSatuan.coerceAtLeast(0.0) else 0.0
        val expectedTotal = safeJumlah * safeHarga
        val safeTotal = if (rawTotalHarga.isFinite() && abs(rawTotalHarga - expectedTotal) <= 0.01) {
            rawTotalHarga.coerceAtLeast(0.0)
        } else {
            expectedTotal
        }
        val maxTotalLong = floor(safeTotal).toLong().coerceAtLeast(0L)
        val safeKomisi = if (rawTotalKomisi.isFinite()) rawTotalKomisi.coerceIn(0.0, safeTotal) else 0.0
        val canonicalStatus = when {
            rawStatus.equals(KaryawanScopeHelper.STATUS_DIHAPUS, ignoreCase = true) -> KaryawanScopeHelper.STATUS_DIHAPUS
            rawStatus.equals("Kasbon", ignoreCase = true) -> "Kasbon"
            else -> "Lunas"
        }
        val clampedDp = rawUangMuka.coerceIn(0L, maxTotalLong)
        val computedSisa = when (canonicalStatus) {
            "Kasbon" -> (safeTotal - clampedDp.toDouble()).roundToLong().coerceAtLeast(0L)
            else -> 0L
        }
        val finalStatus = if (canonicalStatus == "Kasbon" && computedSisa == 0L && rawSisaKasbon <= 0L) {
            "Lunas"
        } else {
            canonicalStatus
        }
        val finalSisa = if (finalStatus == "Kasbon") computedSisa else 0L
        val cleanMetode = rawMetode.trim().ifBlank {
            if (finalStatus == "Kasbon") "-" else "Cash"
        }.take(40)
        val tanggalBayar = if (finalStatus == "Lunas") {
            rawTanggalBayar?.takeIf { it > 0L } ?: tgl
        } else {
            null
        }
        return NormalizedTxMath(
            jumlah = safeJumlah,
            hargaSatuan = safeHarga,
            totalHarga = safeTotal,
            totalKomisi = safeKomisi,
            metode = cleanMetode,
            status = finalStatus,
            uangMuka = clampedDp,
            sisaKasbon = finalSisa,
            tanggalBayar = tanggalBayar
        )
    }

    suspend fun upsertImportedPelanggan(
        db: AppDatabase,
        existingCustomers: MutableList<Pelanggan>,
        jsonPelangganIdMap: MutableMap<Int, Int>,
        pelangganSyncIdMap: MutableMap<String, Int>,
        importNow: Long,
        oldId: Int,
        nama: String,
        alamat: String,
        noHp: String,
        kasbon: Double,
        hKhusus: Double?,
        idKurir: Int?,
        rawSyncId: String? = null
    ): Int {
        val cleanNama = nama.trim().ifBlank { "Pelanggan" }.take(120)
        val cleanAlamat = alamat.trim().take(300)
        val cleanHp = noHp.trim().take(40)
        val cleanSyncId = ExportJsonImporter.sanitizeSyncId(rawSyncId)
        val safeKasbon = if (kasbon.isFinite()) kasbon.coerceAtLeast(0.0) else 0.0
        val safeHKhusus = hKhusus?.takeIf { it.isFinite() && it >= 0.0 }
        val match = (if (cleanSyncId != null) existingCustomers.find { it.syncId == cleanSyncId } else null)
            ?: (if (oldId > 0) existingCustomers.find { it.id == oldId && it.nama.equals(cleanNama, ignoreCase = true) } else null)
            ?: existingCustomers.find {
                it.nama.equals(cleanNama, ignoreCase = true) &&
                    it.alamat.trim().equals(cleanAlamat, ignoreCase = true) &&
                    it.no_hp.trim().equals(cleanHp, ignoreCase = true)
            }
        if (match != null) {
            val updated = match.copy(
                nama = cleanNama,
                alamat = cleanAlamat,
                no_hp = cleanHp,
                sisa_kasbon = safeKasbon,
                harga_khusus = safeHKhusus ?: match.harga_khusus,
                id_kurir_langganan = idKurir ?: match.id_kurir_langganan,
                isDeleted = false,
                deletedBy = null,
                updatedAt = monotonicImportTime(match.updatedAt, importNow)
            )
            db.pelangganDao().update(updated)
            val idx = existingCustomers.indexOfFirst { it.id == match.id }
            if (idx >= 0) existingCustomers[idx] = updated
            if (oldId > 0) jsonPelangganIdMap[oldId] = match.id
            pelangganSyncIdMap[updated.syncId] = match.id
            if (cleanSyncId != null) pelangganSyncIdMap[cleanSyncId] = match.id
            return match.id
        }
        val chosenSyncId = if (cleanSyncId != null && existingCustomers.none { it.syncId == cleanSyncId }) {
            cleanSyncId
        } else {
            UUID.randomUUID().toString()
        }
        val toInsert = if (oldId > 0 && existingCustomers.none { it.id == oldId }) {
            Pelanggan(
                id = oldId,
                nama = cleanNama,
                alamat = cleanAlamat,
                no_hp = cleanHp,
                sisa_kasbon = safeKasbon,
                harga_khusus = safeHKhusus,
                id_kurir_langganan = idKurir,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        } else {
            Pelanggan(
                nama = cleanNama,
                alamat = cleanAlamat,
                no_hp = cleanHp,
                sisa_kasbon = safeKasbon,
                harga_khusus = safeHKhusus,
                id_kurir_langganan = idKurir,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        }
        val newId = db.pelangganDao().insert(toInsert).toInt()
        val insertedCustomer = toInsert.copy(id = newId)
        existingCustomers.add(insertedCustomer)
        if (oldId > 0) jsonPelangganIdMap[oldId] = newId
        pelangganSyncIdMap[insertedCustomer.syncId] = newId
        if (cleanSyncId != null) pelangganSyncIdMap[cleanSyncId] = newId
        return newId
    }

    suspend fun upsertImportedTransaksi(
        db: AppDatabase,
        existingTransactions: MutableList<Transaksi>,
        importNow: Long,
        oldTxId: Int,
        tgl: Long,
        custId: Int,
        kurirId: Int?,
        prodId: Int,
        jumlah: Int,
        hargaSatuan: Double,
        totalHarga: Double,
        totalKomisi: Double,
        metode: String,
        status: String,
        uangMuka: Long,
        sisaKasbon: Long,
        rawTanggalBayar: Long? = null,
        rawSyncId: String? = null
    ) {
        val cleanSyncId = ExportJsonImporter.sanitizeSyncId(rawSyncId)
        val normalized = normalizeImportedTransaksiMath(
            tgl = tgl,
            rawJumlah = jumlah,
            rawHargaSatuan = hargaSatuan,
            rawTotalHarga = totalHarga,
            rawTotalKomisi = totalKomisi,
            rawMetode = metode,
            rawStatus = status,
            rawUangMuka = uangMuka,
            rawSisaKasbon = sisaKasbon,
            rawTanggalBayar = rawTanggalBayar
        )
        val match = (if (cleanSyncId != null) existingTransactions.find { it.syncId == cleanSyncId } else null)
            ?: (if (oldTxId > 0) existingTransactions.find { it.id == oldTxId && it.tanggal == tgl } else null)
            ?: existingTransactions.find {
                it.id_pelanggan == custId &&
                    it.tanggal == tgl &&
                    it.jumlah == normalized.jumlah &&
                    abs(it.total_harga - normalized.totalHarga) <= 0.01
            }
        if (match != null) {
            val updated = match.copy(
                tanggal = tgl,
                id_pelanggan = custId,
                id_kurir = kurirId,
                id_produk = prodId,
                jumlah = normalized.jumlah,
                harga_satuan = normalized.hargaSatuan,
                total_harga = normalized.totalHarga,
                total_komisi = normalized.totalKomisi,
                metode_bayar = normalized.metode,
                status = normalized.status,
                uangMuka = normalized.uangMuka,
                sisaKasbon = normalized.sisaKasbon,
                tanggalBayar = rawTanggalBayar?.takeIf { it > 0L }
                    ?: if (normalized.status == "Lunas") (match.tanggalBayar ?: normalized.tanggalBayar) else null,
                isDeleted = normalized.status == KaryawanScopeHelper.STATUS_DIHAPUS,
                updatedAt = monotonicImportTime(match.updatedAt, importNow)
            )
            db.transaksiDao().update(updated)
            val idx = existingTransactions.indexOfFirst { it.id == match.id }
            if (idx >= 0) existingTransactions[idx] = updated
            return
        }
        val chosenSyncId = if (cleanSyncId != null && existingTransactions.none { it.syncId == cleanSyncId }) {
            cleanSyncId
        } else {
            UUID.randomUUID().toString()
        }
        val toInsert = if (oldTxId > 0 && existingTransactions.none { it.id == oldTxId }) {
            Transaksi(
                id = oldTxId,
                tanggal = tgl,
                id_pelanggan = custId,
                id_kurir = kurirId,
                id_produk = prodId,
                jumlah = normalized.jumlah,
                harga_satuan = normalized.hargaSatuan,
                total_harga = normalized.totalHarga,
                total_komisi = normalized.totalKomisi,
                metode_bayar = normalized.metode,
                status = normalized.status,
                uangMuka = normalized.uangMuka,
                sisaKasbon = normalized.sisaKasbon,
                tanggalBayar = normalized.tanggalBayar,
                isDeleted = normalized.status == KaryawanScopeHelper.STATUS_DIHAPUS,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        } else {
            Transaksi(
                tanggal = tgl,
                id_pelanggan = custId,
                id_kurir = kurirId,
                id_produk = prodId,
                jumlah = normalized.jumlah,
                harga_satuan = normalized.hargaSatuan,
                total_harga = normalized.totalHarga,
                total_komisi = normalized.totalKomisi,
                metode_bayar = normalized.metode,
                status = normalized.status,
                uangMuka = normalized.uangMuka,
                sisaKasbon = normalized.sisaKasbon,
                tanggalBayar = normalized.tanggalBayar,
                isDeleted = normalized.status == KaryawanScopeHelper.STATUS_DIHAPUS,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        }
        val newId = db.transaksiDao().insert(toInsert).toInt()
        existingTransactions.add(toInsert.copy(id = newId))
    }

    suspend fun upsertRealProduk(
        db: AppDatabase,
        currentProducts: MutableList<Produk>,
        jsonProdukIdMap: MutableMap<Int, Int>,
        importNow: Long,
        oldId: Int,
        name: String,
        price: Double = 6000.0,
        rawSyncId: String? = null,
        onNewProductInserted: () -> Unit
    ): Int {
        val cleanName = name.trim().ifBlank { "Galon Air RO 19L" }.take(120)
        val cleanSyncId = ExportJsonImporter.sanitizeSyncId(rawSyncId)
        val safePrice = if (price.isFinite() && price >= 0.0) price else 6000.0
        val matchBySyncOrName = (if (cleanSyncId != null) currentProducts.find { it.syncId == cleanSyncId } else null)
            ?: currentProducts.find { it.nama_produk.equals(cleanName, ignoreCase = true) }
        if (matchBySyncOrName != null) {
            if (safePrice > 0.0 && (matchBySyncOrName.harga != safePrice || !matchBySyncOrName.nama_produk.equals(cleanName, ignoreCase = true))) {
                val updated = matchBySyncOrName.copy(
                    nama_produk = cleanName,
                    harga = safePrice,
                    updatedAt = monotonicImportTime(matchBySyncOrName.updatedAt, importNow)
                )
                db.produkDao().update(updated)
                val idx = currentProducts.indexOfFirst { it.id == matchBySyncOrName.id }
                if (idx >= 0) currentProducts[idx] = updated
            }
            if (oldId > 0) jsonProdukIdMap[oldId] = matchBySyncOrName.id
            return matchBySyncOrName.id
        }
        val chosenSyncId = if (cleanSyncId != null && currentProducts.none { it.syncId == cleanSyncId }) {
            cleanSyncId
        } else {
            UUID.randomUUID().toString()
        }
        val toInsert = if (oldId > 0 && currentProducts.none { it.id == oldId }) {
            Produk(
                id = oldId,
                nama_produk = cleanName,
                harga = safePrice,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        } else {
            Produk(
                nama_produk = cleanName,
                harga = safePrice,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
        }
        val newId = db.produkDao().insert(toInsert).toInt()
        val newP = toInsert.copy(id = newId)
        currentProducts.add(newP)
        if (oldId > 0) jsonProdukIdMap[oldId] = newId
        onNewProductInserted()
        return newId
    }

    suspend fun upsertRealKurir(
        db: AppDatabase,
        currentKurirs: MutableList<Kurir>,
        jsonKurirIdMap: MutableMap<Int, Int>,
        ownerEmail: String?,
        importNow: Long,
        oldId: Int,
        name: String,
        komisi: Double = 1000.0,
        email: String = "",
        aksesAktif: Boolean = true,
        rawSyncId: String? = null,
        skemaKomisi: String? = null,
        aturanKomisi: String? = null,
        onNewKurirInserted: () -> Unit
    ): Int? {
        val cleanName = name.trim().take(120)
        val cleanEmail = ExportJsonImporter.sanitizeImportedCourierEmail(email, ownerEmail)
        val cleanSyncId = ExportJsonImporter.sanitizeSyncId(rawSyncId)
        val safeKomisi = if (komisi.isFinite() && komisi >= 0.0) komisi else 1000.0
        val cleanSkema = skemaKomisi?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
        val cleanAturan = aturanKomisi?.trim()?.take(200)
        if (ExportBackupJsonBuilder.isGenericFakeKurirName(cleanName)) {
            if (oldId > 0) {
                jsonKurirIdMap[oldId]?.let { return it }
                val existingById = currentKurirs.find {
                    it.id == oldId && !it.isDeleted && !ExportBackupJsonBuilder.isGenericFakeKurirName(it.nama)
                }
                if (existingById != null) {
                    if (safeKomisi > 0.0 && existingById.komisi_per_galon != safeKomisi) {
                        val updated = existingById.copy(
                            komisi_per_galon = safeKomisi,
                            updatedAt = monotonicImportTime(existingById.updatedAt, importNow)
                        )
                        db.kurirDao().update(updated)
                        val idx = currentKurirs.indexOfFirst { it.id == existingById.id }
                        if (idx >= 0) currentKurirs[idx] = updated
                    }
                    jsonKurirIdMap[oldId] = existingById.id
                    return existingById.id
                }
                val usedTargetIds = jsonKurirIdMap.values.toSet()
                val fallbackReal = currentKurirs.firstOrNull {
                    !it.isDeleted && !ExportBackupJsonBuilder.isGenericFakeKurirName(it.nama) && it.id !in usedTargetIds
                }
                if (fallbackReal != null) {
                    jsonKurirIdMap[oldId] = fallbackReal.id
                    return fallbackReal.id
                }
            }
            return null
        }

        val matchBySyncOrName = (if (cleanSyncId != null) currentKurirs.find { it.syncId == cleanSyncId } else null)
            ?: currentKurirs.find { it.nama.equals(cleanName, ignoreCase = true) }
        if (matchBySyncOrName != null) {
            val effectiveEmail = if (cleanEmail.isNotBlank()) cleanEmail else matchBySyncOrName.email
            val effectiveAktif = if (cleanEmail.isNotBlank()) aksesAktif else matchBySyncOrName.akses_aktif
            val effectiveSkema = cleanSkema ?: matchBySyncOrName.skema_komisi.ifBlank { "TETAP" }
            val effectiveAturan = cleanAturan ?: matchBySyncOrName.aturan_komisi
            if (matchBySyncOrName.isDeleted ||
                (safeKomisi > 0.0 && matchBySyncOrName.komisi_per_galon != safeKomisi) ||
                effectiveEmail != matchBySyncOrName.email ||
                effectiveAktif != matchBySyncOrName.akses_aktif ||
                effectiveSkema != matchBySyncOrName.skema_komisi ||
                effectiveAturan != matchBySyncOrName.aturan_komisi
            ) {
                val updated = matchBySyncOrName.copy(
                    nama = cleanName,
                    komisi_per_galon = if (safeKomisi > 0.0) safeKomisi else matchBySyncOrName.komisi_per_galon,
                    email = effectiveEmail,
                    akses_aktif = effectiveAktif,
                    isDeleted = false,
                    skema_komisi = effectiveSkema,
                    aturan_komisi = effectiveAturan,
                    updatedAt = monotonicImportTime(matchBySyncOrName.updatedAt, importNow)
                )
                db.kurirDao().update(updated)
                val idx = currentKurirs.indexOfFirst { it.id == matchBySyncOrName.id }
                if (idx >= 0) currentKurirs[idx] = updated
            }
            if (oldId > 0) jsonKurirIdMap[oldId] = matchBySyncOrName.id
            return matchBySyncOrName.id
        }

        val chosenSyncId = if (cleanSyncId != null && currentKurirs.none { it.syncId == cleanSyncId }) {
            cleanSyncId
        } else {
            UUID.randomUUID().toString()
        }
        val targetSkema = cleanSkema ?: "TETAP"
        val targetAturan = cleanAturan ?: ""

        if (oldId > 0 && currentKurirs.none { it.id == oldId }) {
            val toInsertK = Kurir(
                id = oldId,
                nama = cleanName,
                komisi_per_galon = if (safeKomisi > 0.0) safeKomisi else 1000.0,
                email = cleanEmail,
                akses_aktif = aksesAktif,
                skema_komisi = targetSkema,
                aturan_komisi = targetAturan,
                updatedAt = importNow,
                syncId = chosenSyncId
            )
            val newId = db.kurirDao().insert(toInsertK).toInt()
            currentKurirs.add(toInsertK.copy(id = newId))
            jsonKurirIdMap[oldId] = newId
            onNewKurirInserted()
            return newId
        }

        val toInsertK = Kurir(
            nama = cleanName,
            komisi_per_galon = if (safeKomisi > 0.0) safeKomisi else 1000.0,
            email = cleanEmail,
            akses_aktif = aksesAktif,
            skema_komisi = targetSkema,
            aturan_komisi = targetAturan,
            updatedAt = importNow,
            syncId = chosenSyncId
        )
        val newId = db.kurirDao().insert(toInsertK).toInt()
        currentKurirs.add(toInsertK.copy(id = newId))
        onNewKurirInserted()
        return newId
    }
}
