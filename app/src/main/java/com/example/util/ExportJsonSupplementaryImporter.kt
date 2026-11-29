package com.example.util

import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs

internal object ExportJsonSupplementaryImporter {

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

    fun monotonicImportTime(existingUpdatedAt: Long, importNow: Long): Long {
        return if (importNow > existingUpdatedAt) importNow else existingUpdatedAt + 1L
    }

    suspend fun importPengeluaranSection(
        root: JSONObject,
        db: AppDatabase,
        existingExpenses: MutableList<Pengeluaran>,
        importNow: Long
    ): Int {
        if (!root.has("pengeluaran")) return 0
        var expCount = 0
        val expArray = root.getJSONArray("pengeluaran")
        for (i in 0 until expArray.length()) {
            val eObj = expArray.getJSONObject(i)
            val oldExpId = extractKurirIdFromObj(eObj, "id", "id_pengeluaran")
            val rawExpSyncId = ExportJsonImporter.sanitizeSyncId(extractOptionalString(eObj, "syncId"))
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
        return expCount
    }

    suspend fun importKasbonLogsSection(
        root: JSONObject,
        db: AppDatabase,
        existingCustomers: List<Pelanggan>,
        existingKasbonLogs: MutableList<KasbonLog>,
        jsonPelangganIdMap: Map<Int, Int>,
        pelangganSyncIdMap: Map<String, Int>,
        importNow: Long
    ): Int {
        val kasbonLogArray: JSONArray = when {
            root.has("kasbon_logs") -> root.optJSONArray("kasbon_logs")
            root.has("kasbon_log") -> root.optJSONArray("kasbon_log")
            else -> null
        } ?: return 0

        var kasbonLogCount = 0
        for (i in 0 until kasbonLogArray.length()) {
            val lObj = kasbonLogArray.optJSONObject(i) ?: continue
            val oldLogId = extractKurirIdFromObj(lObj, "id", "id_log")
            val rawLogSyncId = ExportJsonImporter.sanitizeSyncId(extractOptionalString(lObj, "syncId"))
            val rawPelangganId = extractKurirIdFromObj(lObj, "id_pelanggan", "pelangganId")
            val rawPelangganSyncId = ExportJsonImporter.sanitizeSyncId(
                extractOptionalString(lObj, "pelangganSyncId", "pelanggan_sync_id")
            )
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
            val rawSisaSebelum = lObj.optDouble("sisa_kasbon_sebelum", jumlahBayar).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: jumlahBayar
            val sisaSebelum = rawSisaSebelum.coerceAtLeast(jumlahBayar)
            val expectedSesudah = (sisaSebelum - jumlahBayar).coerceAtLeast(0.0)
            val rawSisaSesudah = lObj.optDouble("sisa_kasbon_sesudah", expectedSesudah).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: expectedSesudah
            val sisaSesudah = if (abs(rawSisaSesudah - expectedSesudah) <= 0.01) rawSisaSesudah else expectedSesudah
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
        return kasbonLogCount
    }

    suspend fun importPerawatanJadwalSection(
        root: JSONObject,
        db: AppDatabase,
        existingPerawatan: MutableList<PerawatanItem>,
        importNow: Long
    ): Int {
        val perawatanArray = root.optJSONArray("perawatan_jadwal") ?: return 0
        var perawatanCount = 0
        for (i in 0 until perawatanArray.length()) {
            val pObj = perawatanArray.optJSONObject(i) ?: continue
            val oldItemId = extractKurirIdFromObj(pObj, "id")
            val rawSyncId = ExportJsonImporter.sanitizeSyncId(extractOptionalString(pObj, "syncId"))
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
        return perawatanCount
    }

    suspend fun importPerawatanLogsSection(
        root: JSONObject,
        db: AppDatabase,
        existingPerawatanLogs: MutableList<PerawatanLog>,
        importNow: Long
    ): Int {
        val perawatanLogArray = root.optJSONArray("perawatan_log") ?: return 0
        var perawatanLogCount = 0
        for (i in 0 until perawatanLogArray.length()) {
            val lObj = perawatanLogArray.optJSONObject(i) ?: continue
            val oldLogId = extractKurirIdFromObj(lObj, "id")
            val rawSyncId = ExportJsonImporter.sanitizeSyncId(extractOptionalString(lObj, "syncId"))
            val perawatanSyncId = ExportJsonImporter.sanitizeSyncId(lObj.optString("perawatanSyncId", "").trim()) ?: ""
            val namaPerawatan = lObj.optString("namaPerawatan", "").trim().take(120)
            if (namaPerawatan.isBlank()) continue
            val tanggalSelesai = lObj.optLong("tanggalSelesai", System.currentTimeMillis()).coerceAtLeast(0L)
            val biaya = lObj.optDouble("biaya", 0.0).takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
            val catatan = lObj.optString("catatan", "").take(500)
            val pengeluaranSyncId = ExportJsonImporter.sanitizeSyncId(extractOptionalString(lObj, "pengeluaranSyncId"))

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
        return perawatanLogCount
    }
}
