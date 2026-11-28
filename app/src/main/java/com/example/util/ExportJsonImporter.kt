package com.example.util

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

internal object ExportJsonImporter {

    private const val TAG = "ExportJsonImporter"
    private val VALID_SYNC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    fun sanitizeSyncId(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return null
        return if (VALID_SYNC_ID_REGEX.matches(trimmed)) trimmed else null
    }

    fun sanitizeImportedCourierEmail(raw: String?, ownerEmail: String? = null): String {
        val normalized = KaryawanScopeHelper.normalizeEmail(raw)
        if (normalized.isBlank()) return ""
        val normalizedOwner = KaryawanScopeHelper.normalizeEmail(ownerEmail)
        if (normalizedOwner.isNotBlank() && normalized == normalizedOwner) {
            return ""
        }
        return normalized
    }

    private data class NormalizedTxMath(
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

    private fun normalizeImportedTransaksiMath(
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
        val safeKomisi = if (rawTotalKomisi.isFinite()) rawTotalKomisi.coerceAtLeast(0.0) else 0.0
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

    private fun monotonicImportTime(existingUpdatedAt: Long, importNow: Long): Long {
        return if (importNow > existingUpdatedAt) importNow else existingUpdatedAt + 1L
    }

    suspend fun importJsonData(
        context: Context,
        db: AppDatabase,
        jsonString: String,
        ownerEmail: String? = null
    ): ImportResult = withContext(Dispatchers.IO) {
        try {
            if (jsonString.toByteArray(Charsets.UTF_8).size > ExportHelper.MAX_IMPORT_FILE_BYTES) {
                return@withContext ImportResult(
                    success = false,
                    message = "Ukuran file cadangan terlalu besar (maksimal 10 MB)"
                )
            }
            val trimmed = jsonString.trim()
            if (trimmed.isEmpty()) {
                return@withContext ImportResult(
                    success = false,
                    message = "File cadangan kosong dan tidak dapat diimpor."
                )
            }
            val parsedRoot: JSONObject? = if (trimmed.startsWith("{")) JSONObject(trimmed) else null
            val parsedArray: JSONArray? = if (trimmed.startsWith("[")) JSONArray(trimmed) else null
            if (parsedRoot == null && parsedArray == null) {
                return@withContext ImportResult(
                    success = false,
                    message = "File cadangan rusak atau bukan format JSON yang valid."
                )
            }
            if (parsedRoot != null) {
                val knownKeys = listOf(
                    "data_pelanggan_nested", "pelanggan", "customers",
                    "master_kurir", "kurir", "data_kurir",
                    "master_produk", "produk",
                    "pengeluaran", "kasbon_logs",
                    "perawatan_jadwal", "perawatan_log",
                    "depot_profile", "transaksi"
                )
                val isToyaAppHeader = parsedRoot.optString("app", "").equals("TOYA", ignoreCase = true)
                val hasKnownSection = knownKeys.any { parsedRoot.has(it) }
                if (!isToyaAppHeader && !hasKnownSection) {
                    return@withContext ImportResult(
                        success = false,
                        message = "Format file JSON tidak dikenali sebagai cadangan TOYA."
                    )
                }
            }
            if (parsedArray != null) {
                for (i in 0 until parsedArray.length()) {
                    if (parsedArray.optJSONObject(i) == null) {
                        return@withContext ImportResult(
                            success = false,
                            message = "File cadangan rusak: elemen daftar pelanggan pada indeks $i bukan objek JSON."
                        )
                    }
                }
            }

            val oldP = db.pelangganDao().getAll().first()
            val oldTx = db.transaksiDao().getAllWithDetail().first()
            val oldPr = db.produkDao().getAll().first()
            val oldK = db.kurirDao().getAll().first()
            val oldExp = db.pengeluaranDao().getAll().first()
            val oldKasbonLogs = db.kasbonLogDao().getAllOnce()
            val oldPerawatan = db.perawatanDao().getAllOnce()
            val oldPerawatanLogs = db.perawatanLogDao().getAllOnce()
            if (oldP.isNotEmpty() || oldTx.isNotEmpty() || oldPerawatan.isNotEmpty()) {
                ExportReportFormatter.createAutoBackupBeforeImport(
                    context = context,
                    pelangganList = oldP,
                    transaksiList = oldTx,
                    produkList = oldPr,
                    kurirList = oldK,
                    pengeluaranList = oldExp,
                    kasbonLogList = oldKasbonLogs,
                    perawatanList = oldPerawatan,
                    perawatanLogList = oldPerawatanLogs
                )
            }

            var pCount = 0
            var txCount = 0
            var prodCount = 0
            var kurirCount = 0
            var expCount = 0
            var kasbonLogCount = 0
            var perawatanCount = 0
            var perawatanLogCount = 0

            db.withTransaction {
                val importNow = System.currentTimeMillis()
                val currentProducts = db.produkDao().getAllOnce().toMutableList()
                val allDbKurirs = db.kurirDao().getAllOnce().toMutableList()

                val realDbKurirs = allDbKurirs.filter {
                    !it.isDeleted && !ExportBackupJsonBuilder.isGenericFakeKurirName(it.nama)
                }
                val fakeDbKurirs = allDbKurirs.filter {
                    !it.isDeleted && ExportBackupJsonBuilder.isGenericFakeKurirName(it.nama)
                }
                if (realDbKurirs.isNotEmpty() && fakeDbKurirs.isNotEmpty()) {
                    fakeDbKurirs.forEach { fake ->
                        val softDeletedFake = fake.copy(
                            akses_aktif = false,
                            isDeleted = true,
                            updatedAt = monotonicImportTime(fake.updatedAt, importNow)
                        )
                        db.kurirDao().update(softDeletedFake)
                        val idx = allDbKurirs.indexOfFirst { it.id == fake.id }
                        if (idx >= 0) allDbKurirs[idx] = softDeletedFake
                    }
                }
                val currentKurirs = allDbKurirs

                if (currentProducts.isEmpty()) {
                    val defProd = Produk(
                        nama_produk = "Galon Air RO 19L",
                        harga = 6000.0,
                        updatedAt = 1L,
                        syncId = "default_galon_ro_19l"
                    )
                    val defId = db.produkDao().insert(defProd).toInt()
                    currentProducts.add(defProd.copy(id = defId))
                }

                val jsonProdukIdMap = mutableMapOf<Int, Int>()
                val jsonKurirIdMap = mutableMapOf<Int, Int>()
                val jsonPelangganIdMap = mutableMapOf<Int, Int>()
                val pelangganSyncIdMap = mutableMapOf<String, Int>()
                val existingCustomers = db.pelangganDao().getAllOnce().toMutableList()
                val existingTransactions = db.transaksiDao().getAllOnce().toMutableList()
                val existingExpenses = db.pengeluaranDao().getAllOnce().toMutableList()
                val existingKasbonLogs = db.kasbonLogDao().getAllOnce().toMutableList()
                val existingPerawatan = db.perawatanDao().getAllOnce().toMutableList()
                val existingPerawatanLogs = db.perawatanLogDao().getAllOnce().toMutableList()

                existingCustomers.forEach { c ->
                    pelangganSyncIdMap[c.syncId] = c.id
                }

                suspend fun upsertImportedPelanggan(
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
                    val cleanSyncId = sanitizeSyncId(rawSyncId)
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
                        pCount++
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
                    pCount++
                    return newId
                }

                suspend fun upsertImportedTransaksi(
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
                    val cleanSyncId = sanitizeSyncId(rawSyncId)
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
                        txCount++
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
                    txCount++
                }

                suspend fun upsertRealProduk(
                    oldId: Int,
                    name: String,
                    price: Double = 6000.0,
                    rawSyncId: String? = null
                ): Int {
                    val cleanName = name.trim().ifBlank { "Galon Air RO 19L" }.take(120)
                    val cleanSyncId = sanitizeSyncId(rawSyncId)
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
                    prodCount++
                    return newId
                }

                suspend fun upsertRealKurir(
                    oldId: Int,
                    name: String,
                    komisi: Double = 1000.0,
                    email: String = "",
                    aksesAktif: Boolean = true,
                    rawSyncId: String? = null,
                    skemaKomisi: String? = null,
                    aturanKomisi: String? = null
                ): Int? {
                    val cleanName = name.trim().take(120)
                    val cleanEmail = sanitizeImportedCourierEmail(email, ownerEmail)
                    val cleanSyncId = sanitizeSyncId(rawSyncId)
                    val safeKomisi = if (komisi.isFinite() && komisi >= 0.0) komisi else 1000.0
                    val cleanSkema = skemaKomisi?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
                    val cleanAturan = aturanKomisi?.trim()?.take(1000)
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
                        kurirCount++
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
                    kurirCount++
                    return newId
                }

                fun extractKurirIdFromObj(obj: JSONObject, vararg keys: String): Int {
                    for (key in keys) {
                        if (obj.has(key) && !obj.isNull(key)) {
                            val v = obj.optInt(key, -1)
                            if (v > 0) return v
                        }
                    }
                    return -1
                }

                fun extractOptionalLong(obj: JSONObject, vararg keys: String): Long? {
                    for (key in keys) {
                        if (obj.has(key) && !obj.isNull(key)) {
                            val v = obj.optLong(key, -1L)
                            if (v > 0L) return v
                        }
                    }
                    return null
                }

                fun extractOptionalString(obj: JSONObject, vararg keys: String): String? {
                    for (key in keys) {
                        if (obj.has(key) && !obj.isNull(key)) {
                            val v = obj.optString(key, "").trim()
                            if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) return v
                        }
                    }
                    return null
                }

                suspend fun resolveTransactionKurirId(tObj: JSONObject, fallbackCustomerKurirId: Int?): Int? {
                    val rawIdKurir = extractKurirIdFromObj(tObj, "id_kurir", "kurirId", "kurir_id")
                    val rawKurirName = when {
                        tObj.has("kurir_nama") && !tObj.isNull("kurir_nama") -> tObj.optString("kurir_nama", "")
                        tObj.has("nama_kurir") && !tObj.isNull("nama_kurir") -> tObj.optString("nama_kurir", "")
                        tObj.has("kurir") && !tObj.isNull("kurir") -> tObj.optString("kurir", "")
                        else -> ""
                    }.trim()
                    val jumlah = tObj.optInt("jumlah", 1).coerceAtLeast(1)
                    val totalKomisi = tObj.optDouble("total_komisi", 0.0)
                    val inferredKomisi = if (totalKomisi > 0.0) (totalKomisi / jumlah) else 1000.0

                    if (!ExportBackupJsonBuilder.isGenericFakeKurirName(rawKurirName)) {
                        return upsertRealKurir(rawIdKurir, rawKurirName, inferredKomisi)
                    }

                    if (rawIdKurir > 0) {
                        jsonKurirIdMap[rawIdKurir]?.let { return it }
                        val mapped = upsertRealKurir(rawIdKurir, rawKurirName, inferredKomisi)
                        if (mapped != null) return mapped
                    }

                    return fallbackCustomerKurirId
                }

                suspend fun resolveTransactionProdukId(tObj: JSONObject): Int {
                    val rawIdProduk = extractKurirIdFromObj(tObj, "id_produk", "produkId", "produk_id")
                    val prodName = tObj.optString("produk", "Galon Air RO 19L").trim()
                    val hargaSatuan = tObj.optDouble("harga_satuan", 6000.0)

                    if (rawIdProduk > 0) {
                        jsonProdukIdMap[rawIdProduk]?.let { return it }
                        if (prodName.isNotBlank() && prodName != "-") {
                            return upsertRealProduk(rawIdProduk, prodName, hargaSatuan)
                        }
                        val existingById = currentProducts.find { it.id == rawIdProduk }
                        if (existingById != null) {
                            jsonProdukIdMap[rawIdProduk] = existingById.id
                            return existingById.id
                        }
                    }
                    return upsertRealProduk(-1, prodName, hargaSatuan)
                }

                suspend fun preScanAndInsertKurirFromCustomers(custArray: JSONArray?) {
                    if (custArray == null) return
                    for (i in 0 until custArray.length()) {
                        val cObj = custArray.optJSONObject(i) ?: continue
                        val rawCustKurirId = extractKurirIdFromObj(cObj, "id_kurir_langganan", "kurir_langganan_id")
                        val custKurirName = when {
                            cObj.has("kurir_langganan_nama") -> cObj.optString("kurir_langganan_nama", "")
                            cObj.has("kurir_nama") -> cObj.optString("kurir_nama", "")
                            cObj.has("kurir") -> cObj.optString("kurir", "")
                            else -> ""
                        }.trim()
                        if (!ExportBackupJsonBuilder.isGenericFakeKurirName(custKurirName)) {
                            upsertRealKurir(rawCustKurirId, custKurirName, 1000.0)
                        }

                        val trxArray = when {
                            cObj.has("riwayat_transaksi") -> cObj.optJSONArray("riwayat_transaksi")
                            cObj.has("transaksi") -> cObj.optJSONArray("transaksi")
                            else -> null
                        }
                        if (trxArray != null) {
                            for (j in 0 until trxArray.length()) {
                                val tObj = trxArray.optJSONObject(j) ?: continue
                                val tKurirId = extractKurirIdFromObj(tObj, "id_kurir", "kurirId", "kurir_id")
                                val tKurirName = when {
                                    tObj.has("kurir_nama") -> tObj.optString("kurir_nama", "")
                                    tObj.has("nama_kurir") -> tObj.optString("nama_kurir", "")
                                    tObj.has("kurir") -> tObj.optString("kurir", "")
                                    else -> ""
                                }.trim()
                                val jumlah = tObj.optInt("jumlah", 1).coerceAtLeast(1)
                                val totalKomisi = tObj.optDouble("total_komisi", 0.0)
                                val inferredKomisi = if (totalKomisi > 0.0) (totalKomisi / jumlah) else 1000.0
                                if (!ExportBackupJsonBuilder.isGenericFakeKurirName(tKurirName)) {
                                    upsertRealKurir(tKurirId, tKurirName, inferredKomisi)
                                }
                            }
                        }
                    }
                }

                suspend fun importCustomersArray(custArray: JSONArray) {
                    for (i in 0 until custArray.length()) {
                        val cObj = custArray.getJSONObject(i)
                        val nama = cObj.optString("nama", "Pelanggan")
                        val alamat = cObj.optString("alamat", "")
                        val noHp = cObj.optString("no_hp", "")
                        val kasbon = cObj.optDouble("sisa_kasbon", 0.0)
                        val hKhusus = if (cObj.has("harga_khusus") && !cObj.isNull("harga_khusus")) {
                            cObj.optDouble("harga_khusus")
                        } else null
                        val rawCustKurirId = extractKurirIdFromObj(cObj, "id_kurir_langganan", "kurir_langganan_id")
                        val kLanggananName = when {
                            cObj.has("kurir_langganan_nama") -> cObj.optString("kurir_langganan_nama", "")
                            cObj.has("kurir_nama") -> cObj.optString("kurir_nama", "")
                            cObj.has("kurir") -> cObj.optString("kurir", "")
                            else -> ""
                        }.trim()

                        val idKurir = when {
                            !ExportBackupJsonBuilder.isGenericFakeKurirName(kLanggananName) ->
                                upsertRealKurir(rawCustKurirId, kLanggananName, 1000.0)
                            rawCustKurirId > 0 ->
                                jsonKurirIdMap[rawCustKurirId] ?: upsertRealKurir(rawCustKurirId, "", 1000.0)
                            else -> null
                        }

                        val oldCustId = extractKurirIdFromObj(cObj, "id", "id_pelanggan", "pelangganId")
                        val rawCustSyncId = extractOptionalString(cObj, "syncId")
                        val newCustId = upsertImportedPelanggan(
                            oldId = oldCustId,
                            nama = nama,
                            alamat = alamat,
                            noHp = noHp,
                            kasbon = kasbon,
                            hKhusus = hKhusus,
                            idKurir = idKurir,
                            rawSyncId = rawCustSyncId
                        )

                        val trxArray = when {
                            cObj.has("riwayat_transaksi") -> cObj.optJSONArray("riwayat_transaksi")
                            cObj.has("transaksi") -> cObj.optJSONArray("transaksi")
                            else -> null
                        }

                        if (trxArray != null) {
                            for (j in 0 until trxArray.length()) {
                                val tObj = trxArray.getJSONObject(j)
                                val oldTxId = extractKurirIdFromObj(tObj, "id", "id_transaksi", "transaksiId")
                                val rawTxSyncId = extractOptionalString(tObj, "syncId")
                                val tgl = tObj.optLong("tanggal", System.currentTimeMillis())
                                val rawTanggalBayar = extractOptionalLong(tObj, "tanggalBayar", "tanggal_bayar")
                                val hargaSatuan = tObj.optDouble("harga_satuan", 6000.0)
                                val prodId = resolveTransactionProdukId(tObj)
                                val kurirId = resolveTransactionKurirId(tObj, idKurir)

                                val jumlah = tObj.optInt("jumlah", 1)
                                val totalHarga = tObj.optDouble("total_harga", jumlah * hargaSatuan)
                                val totalKomisi = tObj.optDouble("total_komisi", 0.0)
                                val metode = tObj.optString("metode_bayar", "Cash")
                                val status = tObj.optString("status", "Lunas")
                                val uangMuka = tObj.optLong("uangMuka", 0L)
                                val defaultSisa = if (status.equals("Kasbon", ignoreCase = true)) {
                                    (totalHarga.toLong() - uangMuka).coerceAtLeast(0L)
                                } else 0L
                                val sisaKasbon = tObj.optLong("sisaKasbon", defaultSisa)

                                upsertImportedTransaksi(
                                    oldTxId = oldTxId,
                                    tgl = tgl,
                                    custId = newCustId,
                                    kurirId = kurirId,
                                    prodId = prodId,
                                    jumlah = jumlah,
                                    hargaSatuan = hargaSatuan,
                                    totalHarga = totalHarga,
                                    totalKomisi = totalKomisi,
                                    metode = metode,
                                    status = status,
                                    uangMuka = uangMuka,
                                    sisaKasbon = sisaKasbon,
                                    rawTanggalBayar = rawTanggalBayar,
                                    rawSyncId = rawTxSyncId
                                )
                            }
                        }
                    }
                }

                if (parsedRoot != null) {
                    val root = parsedRoot
                    val custArray = when {
                        root.has("data_pelanggan_nested") -> root.optJSONArray("data_pelanggan_nested")
                        root.has("pelanggan") -> root.optJSONArray("pelanggan")
                        root.has("customers") -> root.optJSONArray("customers")
                        else -> null
                    }

                    val kArray = when {
                        root.has("master_kurir") -> root.optJSONArray("master_kurir")
                        root.has("kurir") -> root.optJSONArray("kurir")
                        root.has("data_kurir") -> root.optJSONArray("data_kurir")
                        else -> null
                    }
                    if (kArray != null) {
                        for (i in 0 until kArray.length()) {
                            val kObj = kArray.optJSONObject(i) ?: continue
                            val oldId = extractKurirIdFromObj(kObj, "id", "id_kurir", "kurirId")
                            val rawSyncId = extractOptionalString(kObj, "syncId")
                            val nama = kObj.optString("nama", kObj.optString("nama_kurir", "")).trim()
                            val komisi = kObj.optDouble("komisi_per_galon", kObj.optDouble("komisi", 1000.0))
                            val email = kObj.optString("email", "").trim().lowercase()
                            val aksesAktif = kObj.optBoolean("akses_aktif", true)
                            val skemaKomisi = extractOptionalString(kObj, "skema_komisi", "skemaKomisi")
                            val aturanKomisi = if (kObj.has("aturan_komisi") && !kObj.isNull("aturan_komisi")) {
                                kObj.optString("aturan_komisi", "")
                            } else null
                            upsertRealKurir(
                                oldId = oldId,
                                name = nama,
                                komisi = komisi,
                                email = email,
                                aksesAktif = aksesAktif,
                                rawSyncId = rawSyncId,
                                skemaKomisi = skemaKomisi,
                                aturanKomisi = aturanKomisi
                            )
                        }
                    }

                    preScanAndInsertKurirFromCustomers(custArray)

                    val prodArray = when {
                        root.has("master_produk") -> root.optJSONArray("master_produk")
                        root.has("produk") -> root.optJSONArray("produk")
                        else -> null
                    }
                    if (prodArray != null) {
                        for (i in 0 until prodArray.length()) {
                            val pObj = prodArray.optJSONObject(i) ?: continue
                            val oldId = extractKurirIdFromObj(pObj, "id", "id_produk", "produkId")
                            val rawSyncId = extractOptionalString(pObj, "syncId")
                            val nama = pObj.optString("nama_produk", pObj.optString("nama", "")).trim()
                            val harga = pObj.optDouble("harga", 6000.0)
                            if (nama.isNotBlank()) {
                                upsertRealProduk(oldId, nama, harga, rawSyncId)
                            }
                        }
                    }

                    if (custArray != null) {
                        importCustomersArray(custArray)
                    }

                    if (root.has("pengeluaran")) {
                        val expArray = root.getJSONArray("pengeluaran")
                        for (i in 0 until expArray.length()) {
                            val eObj = expArray.getJSONObject(i)
                            val oldExpId = extractKurirIdFromObj(eObj, "id", "id_pengeluaran")
                            val rawExpSyncId = sanitizeSyncId(extractOptionalString(eObj, "syncId"))
                            val namaItem = eObj.optString("nama_item", "Operasional").trim().ifBlank { "Operasional" }.take(200)
                            val rawNominal = eObj.optDouble("nominal", 0.0)
                            val nominal = if (rawNominal.isFinite()) rawNominal else 0.0
                            val rawKat = eObj.optString("kategori", "Operasional").trim().ifBlank { "Operasional" }.take(80)
                            val kat = if (rawKat.equals("Tutup & Tisu Galon", ignoreCase = true)) "Tisu & Segel Galon" else rawKat
                            val tgl = eObj.optLong("tanggal", System.currentTimeMillis()).coerceAtLeast(0L)
                            if (nominal > 0.0) {
                                val matchExp = (if (rawExpSyncId != null) existingExpenses.find { it.syncId == rawExpSyncId } else null)
                                    ?: (if (oldExpId > 0) existingExpenses.find { it.id == oldExpId && it.tanggal == tgl } else null)
                                    ?: existingExpenses.find {
                                        it.tanggal == tgl &&
                                            it.nama_item.equals(namaItem, ignoreCase = true) &&
                                            it.nominal == nominal
                                    }
                                if (matchExp != null) {
                                    val updatedExp = matchExp.copy(
                                        tanggal = tgl,
                                        nama_item = namaItem,
                                        kategori = kat,
                                        nominal = nominal,
                                        updatedAt = monotonicImportTime(matchExp.updatedAt, importNow)
                                    )
                                    db.pengeluaranDao().update(updatedExp)
                                    val idx = existingExpenses.indexOfFirst { it.id == matchExp.id }
                                    if (idx >= 0) existingExpenses[idx] = updatedExp
                                    expCount++
                                } else {
                                    val chosenSyncId = if (rawExpSyncId != null && existingExpenses.none { it.syncId == rawExpSyncId }) {
                                        rawExpSyncId
                                    } else {
                                        UUID.randomUUID().toString()
                                    }
                                    val toInsertExp = if (oldExpId > 0 && existingExpenses.none { it.id == oldExpId }) {
                                        Pengeluaran(
                                            id = oldExpId,
                                            tanggal = tgl,
                                            nama_item = namaItem,
                                            kategori = kat,
                                            nominal = nominal,
                                            updatedAt = importNow,
                                            syncId = chosenSyncId
                                        )
                                    } else {
                                        Pengeluaran(
                                            tanggal = tgl,
                                            nama_item = namaItem,
                                            kategori = kat,
                                            nominal = nominal,
                                            updatedAt = importNow,
                                            syncId = chosenSyncId
                                        )
                                    }
                                    val newExpId = db.pengeluaranDao().insert(toInsertExp).toInt()
                                    existingExpenses.add(toInsertExp.copy(id = newExpId))
                                    expCount++
                                }
                            }
                        }
                    }

                    val kasbonLogArray = when {
                        root.has("kasbon_logs") -> root.optJSONArray("kasbon_logs")
                        root.has("kasbon_log") -> root.optJSONArray("kasbon_log")
                        else -> null
                    }
                    if (kasbonLogArray != null) {
                        for (i in 0 until kasbonLogArray.length()) {
                            val lObj = kasbonLogArray.optJSONObject(i) ?: continue
                            val oldLogId = extractKurirIdFromObj(lObj, "id", "id_log")
                            val rawLogSyncId = sanitizeSyncId(extractOptionalString(lObj, "syncId"))
                            val rawPelangganId = extractKurirIdFromObj(lObj, "id_pelanggan", "pelangganId")
                            val rawPelangganSyncId = sanitizeSyncId(extractOptionalString(lObj, "pelangganSyncId", "pelanggan_sync_id"))
                            val rawNamaPelanggan = extractOptionalString(lObj, "nama_pelanggan", "namaPelanggan")
                            val targetPelangganId = (if (rawPelangganSyncId != null) pelangganSyncIdMap[rawPelangganSyncId] else null)
                                ?: (if (rawPelangganId > 0) jsonPelangganIdMap[rawPelangganId] else null)
                                ?: (if (!rawNamaPelanggan.isNullOrBlank()) {
                                    existingCustomers.find { it.nama.equals(rawNamaPelanggan, ignoreCase = true) }?.id
                                } else null)
                                ?: existingCustomers.find { it.id == rawPelangganId }?.id
                                ?: continue

                            val tgl = lObj.optLong("tanggal", System.currentTimeMillis()).coerceAtLeast(0L)
                            val jumlahBayar = lObj.optDouble("jumlah_bayar", 0.0).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
                            if (jumlahBayar <= 0.0) continue
                            val sisaSebelum = lObj.optDouble("sisa_kasbon_sebelum", jumlahBayar).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: jumlahBayar
                            val sisaSesudah = lObj.optDouble("sisa_kasbon_sesudah", (sisaSebelum - jumlahBayar).coerceAtLeast(0.0)).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
                            val metode = lObj.optString("metode_bayar", "Cash").trim().ifBlank { "Cash" }.take(40)
                            val catatan = lObj.optString("catatan", "").take(300)
                            val transaksiSyncIds = lObj.optString("transaksiSyncIds", "").take(1000)

                            val matchLog = (if (rawLogSyncId != null) existingKasbonLogs.find { it.syncId == rawLogSyncId } else null)
                                ?: (if (oldLogId > 0) existingKasbonLogs.find { it.id == oldLogId && it.tanggal == tgl } else null)
                                ?: existingKasbonLogs.find {
                                    it.id_pelanggan == targetPelangganId &&
                                        it.tanggal == tgl &&
                                        abs(it.jumlah_bayar - jumlahBayar) <= 0.01
                                }
                            if (matchLog != null) {
                                val updatedLog = matchLog.copy(
                                    id_pelanggan = targetPelangganId,
                                    tanggal = tgl,
                                    jumlah_bayar = jumlahBayar,
                                    sisa_kasbon_sebelum = sisaSebelum,
                                    sisa_kasbon_sesudah = sisaSesudah,
                                    metode_bayar = metode,
                                    catatan = catatan,
                                    transaksiSyncIds = transaksiSyncIds.ifBlank { matchLog.transaksiSyncIds },
                                    updatedAt = monotonicImportTime(matchLog.updatedAt, importNow)
                                )
                                db.kasbonLogDao().update(updatedLog)
                                val idx = existingKasbonLogs.indexOfFirst { it.id == matchLog.id }
                                if (idx >= 0) existingKasbonLogs[idx] = updatedLog
                                kasbonLogCount++
                            } else {
                                val chosenSyncId = if (rawLogSyncId != null && existingKasbonLogs.none { it.syncId == rawLogSyncId }) {
                                    rawLogSyncId
                                } else {
                                    UUID.randomUUID().toString()
                                }
                                val toInsertLog = if (oldLogId > 0 && existingKasbonLogs.none { it.id == oldLogId }) {
                                    KasbonLog(
                                        id = oldLogId,
                                        id_pelanggan = targetPelangganId,
                                        tanggal = tgl,
                                        jumlah_bayar = jumlahBayar,
                                        sisa_kasbon_sebelum = sisaSebelum,
                                        sisa_kasbon_sesudah = sisaSesudah,
                                        metode_bayar = metode,
                                        catatan = catatan,
                                        transaksiSyncIds = transaksiSyncIds,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                } else {
                                    KasbonLog(
                                        id_pelanggan = targetPelangganId,
                                        tanggal = tgl,
                                        jumlah_bayar = jumlahBayar,
                                        sisa_kasbon_sebelum = sisaSebelum,
                                        sisa_kasbon_sesudah = sisaSesudah,
                                        metode_bayar = metode,
                                        catatan = catatan,
                                        transaksiSyncIds = transaksiSyncIds,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                }
                                val newLogId = db.kasbonLogDao().insert(toInsertLog).toInt()
                                existingKasbonLogs.add(toInsertLog.copy(id = newLogId))
                                kasbonLogCount++
                            }
                        }
                    }

                    val perawatanArray = root.optJSONArray("perawatan_jadwal")
                    if (perawatanArray != null) {
                        for (i in 0 until perawatanArray.length()) {
                            val pObj = perawatanArray.optJSONObject(i) ?: continue
                            val oldItemId = extractKurirIdFromObj(pObj, "id")
                            val rawSyncId = sanitizeSyncId(extractOptionalString(pObj, "syncId"))
                            val nama = pObj.optString("nama", "").trim().take(120)
                            if (nama.isBlank()) continue
                            val intervalHari = pObj.optInt("intervalHari", 30).coerceIn(1, 3650)
                            val terakhirSelesai = extractOptionalLong(pObj, "terakhirSelesai", "terakhir_selesai")
                            val jadwalBerikutnya = extractOptionalLong(pObj, "jadwalBerikutnya", "jadwal_berikutnya")
                                ?: PerawatanScheduler.calculateNextDueDateMillis(terakhirSelesai ?: importNow, intervalHari)

                            val matchItem = (if (rawSyncId != null) existingPerawatan.find { it.syncId == rawSyncId } else null)
                                ?: existingPerawatan.find { it.nama.equals(nama, ignoreCase = true) }
                            if (matchItem != null) {
                                val updatedItem = matchItem.copy(
                                    nama = nama,
                                    intervalHari = intervalHari,
                                    terakhirSelesai = terakhirSelesai ?: matchItem.terakhirSelesai,
                                    jadwalBerikutnya = jadwalBerikutnya,
                                    updatedAt = monotonicImportTime(matchItem.updatedAt, importNow)
                                )
                                db.perawatanDao().update(updatedItem)
                                val idx = existingPerawatan.indexOfFirst { it.id == matchItem.id }
                                if (idx >= 0) existingPerawatan[idx] = updatedItem
                                perawatanCount++
                            } else {
                                val chosenSyncId = if (rawSyncId != null && existingPerawatan.none { it.syncId == rawSyncId }) {
                                    rawSyncId
                                } else {
                                    UUID.randomUUID().toString()
                                }
                                val toInsertItem = if (oldItemId > 0 && existingPerawatan.none { it.id == oldItemId }) {
                                    PerawatanItem(
                                        id = oldItemId,
                                        nama = nama,
                                        intervalHari = intervalHari,
                                        terakhirSelesai = terakhirSelesai,
                                        jadwalBerikutnya = jadwalBerikutnya,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                } else {
                                    PerawatanItem(
                                        nama = nama,
                                        intervalHari = intervalHari,
                                        terakhirSelesai = terakhirSelesai,
                                        jadwalBerikutnya = jadwalBerikutnya,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                }
                                val newItemId = db.perawatanDao().insert(toInsertItem).toInt()
                                existingPerawatan.add(toInsertItem.copy(id = newItemId))
                                perawatanCount++
                            }
                        }
                    }

                    val perawatanLogArray = root.optJSONArray("perawatan_log")
                    if (perawatanLogArray != null) {
                        for (i in 0 until perawatanLogArray.length()) {
                            val lObj = perawatanLogArray.optJSONObject(i) ?: continue
                            val oldLogId = extractKurirIdFromObj(lObj, "id")
                            val rawSyncId = sanitizeSyncId(extractOptionalString(lObj, "syncId"))
                            val perawatanSyncId = sanitizeSyncId(lObj.optString("perawatanSyncId", "").trim()) ?: ""
                            val namaPerawatan = lObj.optString("namaPerawatan", "").trim().take(120)
                            if (namaPerawatan.isBlank()) continue
                            val tanggalSelesai = lObj.optLong("tanggalSelesai", System.currentTimeMillis()).coerceAtLeast(0L)
                            val biaya = lObj.optDouble("biaya", 0.0).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
                            val catatan = lObj.optString("catatan", "").take(500)
                            val pengeluaranSyncId = sanitizeSyncId(extractOptionalString(lObj, "pengeluaranSyncId"))

                            val matchLog = (if (rawSyncId != null) existingPerawatanLogs.find { it.syncId == rawSyncId } else null)
                                ?: existingPerawatanLogs.find {
                                    it.namaPerawatan.equals(namaPerawatan, ignoreCase = true) &&
                                        it.tanggalSelesai == tanggalSelesai &&
                                        abs(it.biaya - biaya) <= 0.01
                                }
                            if (matchLog != null) {
                                val updatedLog = matchLog.copy(
                                    perawatanSyncId = perawatanSyncId.ifBlank { matchLog.perawatanSyncId },
                                    namaPerawatan = namaPerawatan,
                                    tanggalSelesai = tanggalSelesai,
                                    biaya = biaya,
                                    catatan = catatan,
                                    pengeluaranSyncId = pengeluaranSyncId ?: matchLog.pengeluaranSyncId,
                                    updatedAt = monotonicImportTime(matchLog.updatedAt, importNow)
                                )
                                db.perawatanLogDao().update(updatedLog)
                                val idx = existingPerawatanLogs.indexOfFirst { it.id == matchLog.id }
                                if (idx >= 0) existingPerawatanLogs[idx] = updatedLog
                                perawatanLogCount++
                            } else {
                                val chosenSyncId = if (rawSyncId != null && existingPerawatanLogs.none { it.syncId == rawSyncId }) {
                                    rawSyncId
                                } else {
                                    UUID.randomUUID().toString()
                                }
                                val toInsertLog = if (oldLogId > 0 && existingPerawatanLogs.none { it.id == oldLogId }) {
                                    PerawatanLog(
                                        id = oldLogId,
                                        perawatanSyncId = perawatanSyncId.ifBlank { chosenSyncId },
                                        namaPerawatan = namaPerawatan,
                                        tanggalSelesai = tanggalSelesai,
                                        biaya = biaya,
                                        catatan = catatan,
                                        pengeluaranSyncId = pengeluaranSyncId,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                } else {
                                    PerawatanLog(
                                        perawatanSyncId = perawatanSyncId.ifBlank { chosenSyncId },
                                        namaPerawatan = namaPerawatan,
                                        tanggalSelesai = tanggalSelesai,
                                        biaya = biaya,
                                        catatan = catatan,
                                        pengeluaranSyncId = pengeluaranSyncId,
                                        updatedAt = importNow,
                                        syncId = chosenSyncId
                                    )
                                }
                                val newLogId = db.perawatanLogDao().insert(toInsertLog).toInt()
                                existingPerawatanLogs.add(toInsertLog.copy(id = newLogId))
                                perawatanLogCount++
                            }
                        }
                    }
                } else if (parsedArray != null) {
                    preScanAndInsertKurirFromCustomers(parsedArray)
                    importCustomersArray(parsedArray)
                }
            }

            ImportResult(
                success = true,
                pelangganCount = pCount,
                transaksiCount = txCount,
                produkCount = prodCount,
                kurirCount = kurirCount,
                pengeluaranCount = expCount,
                kasbonLogCount = kasbonLogCount,
                perawatanCount = perawatanCount,
                perawatanLogCount = perawatanLogCount,
                message = "Impor selesai: $pCount pelanggan dan $txCount transaksi",
                importedDepotProfile = ExportBackupJsonBuilder.extractImportedDepotProfile(parsedRoot)
            )
        } catch (e: JSONException) {
            AppLogger.w(TAG, "Gagal parsing JSON saat impor cadangan", e)
            ImportResult(
                success = false,
                message = "File cadangan rusak atau tidak valid (kesalahan struktur JSON)."
            )
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal mengimpor data cadangan JSON", e)
            ImportResult(
                success = false,
                message = "File cadangan gagal diimpor: ${e.localizedMessage?.take(120) ?: "format tidak sesuai"}"
            )
        }
    }
}
