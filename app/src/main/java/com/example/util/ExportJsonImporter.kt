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

    private fun monotonicImportTime(existingUpdatedAt: Long, importNow: Long): Long =
        ExportJsonMasterDataUpserter.monotonicImportTime(existingUpdatedAt, importNow)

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
                    pCount++
                    return ExportJsonMasterDataUpserter.upsertImportedPelanggan(
                        db = db,
                        existingCustomers = existingCustomers,
                        jsonPelangganIdMap = jsonPelangganIdMap,
                        pelangganSyncIdMap = pelangganSyncIdMap,
                        importNow = importNow,
                        oldId = oldId,
                        nama = nama,
                        alamat = alamat,
                        noHp = noHp,
                        kasbon = kasbon,
                        hKhusus = hKhusus,
                        idKurir = idKurir,
                        rawSyncId = rawSyncId
                    )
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
                    txCount++
                    ExportJsonMasterDataUpserter.upsertImportedTransaksi(
                        db = db,
                        existingTransactions = existingTransactions,
                        importNow = importNow,
                        oldTxId = oldTxId,
                        tgl = tgl,
                        custId = custId,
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
                        rawSyncId = rawSyncId
                    )
                }

                suspend fun upsertRealProduk(
                    oldId: Int,
                    name: String,
                    price: Double = 6000.0,
                    rawSyncId: String? = null
                ): Int = ExportJsonMasterDataUpserter.upsertRealProduk(
                    db = db,
                    currentProducts = currentProducts,
                    jsonProdukIdMap = jsonProdukIdMap,
                    importNow = importNow,
                    oldId = oldId,
                    name = name,
                    price = price,
                    rawSyncId = rawSyncId,
                    onNewProductInserted = { prodCount++ }
                )

                suspend fun upsertRealKurir(
                    oldId: Int,
                    name: String,
                    komisi: Double = 1000.0,
                    email: String = "",
                    aksesAktif: Boolean = true,
                    rawSyncId: String? = null,
                    skemaKomisi: String? = null,
                    aturanKomisi: String? = null
                ): Int? = ExportJsonMasterDataUpserter.upsertRealKurir(
                    db = db,
                    currentKurirs = currentKurirs,
                    jsonKurirIdMap = jsonKurirIdMap,
                    ownerEmail = ownerEmail,
                    importNow = importNow,
                    oldId = oldId,
                    name = name,
                    komisi = komisi,
                    email = email,
                    aksesAktif = aksesAktif,
                    rawSyncId = rawSyncId,
                    skemaKomisi = skemaKomisi,
                    aturanKomisi = aturanKomisi,
                    onNewKurirInserted = { kurirCount++ }
                )

                fun extractKurirIdFromObj(obj: JSONObject, vararg keys: String): Int =
                    ExportJsonSupplementaryImporter.extractKurirIdFromObj(obj, *keys)

                fun extractOptionalLong(obj: JSONObject, vararg keys: String): Long? =
                    ExportJsonSupplementaryImporter.extractOptionalLong(obj, *keys)

                fun extractOptionalString(obj: JSONObject, vararg keys: String): String? =
                    ExportJsonSupplementaryImporter.extractOptionalString(obj, *keys)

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

                    expCount += ExportJsonSupplementaryImporter.importPengeluaranSection(
                        root = root,
                        db = db,
                        existingExpenses = existingExpenses,
                        importNow = importNow
                    )
                    kasbonLogCount += ExportJsonSupplementaryImporter.importKasbonLogsSection(
                        root = root,
                        db = db,
                        existingCustomers = existingCustomers,
                        existingKasbonLogs = existingKasbonLogs,
                        jsonPelangganIdMap = jsonPelangganIdMap,
                        pelangganSyncIdMap = pelangganSyncIdMap,
                        importNow = importNow
                    )
                    perawatanCount += ExportJsonSupplementaryImporter.importPerawatanJadwalSection(
                        root = root,
                        db = db,
                        existingPerawatan = existingPerawatan,
                        importNow = importNow
                    )
                    perawatanLogCount += ExportJsonSupplementaryImporter.importPerawatanLogsSection(
                        root = root,
                        db = db,
                        existingPerawatanLogs = existingPerawatanLogs,
                        importNow = importNow
                    )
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
