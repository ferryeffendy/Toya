package com.example.util

import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import org.json.JSONArray
import org.json.JSONObject

internal object ExportBackupJsonBuilder {

    private val FAKE_KURIR_REGEX = Regex("^kurir\\s*#?\\d+$", RegexOption.IGNORE_CASE)

    fun isGenericFakeKurirName(name: String?): Boolean {
        if (name.isNullOrBlank()) return true
        val trimmed = name.trim()
        if (trimmed == "-" ||
            trimmed.equals("null", ignoreCase = true) ||
            trimmed.equals("Tanpa Kurir", ignoreCase = true) ||
            trimmed.equals("Ambil Sendiri", ignoreCase = true) ||
            trimmed.equals("Kurir", ignoreCase = true)
        ) {
            return true
        }
        return FAKE_KURIR_REGEX.matches(trimmed)
    }

    fun generateNestedJson(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        produkList: List<Produk>,
        kurirList: List<Kurir>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        perawatanList: List<PerawatanItem> = emptyList(),
        perawatanLogList: List<PerawatanLog> = emptyList(),
        depotProfile: DepotProfile? = null
    ): String {
        val root = JSONObject()
        root.put("app", "TOYA")
        root.put("version", "2.2")
        root.put("export_timestamp", System.currentTimeMillis())
        root.put("export_date", FormatUtils.formatDate(System.currentTimeMillis()))

        depotProfile?.let { prof ->
            val profObj = JSONObject()
            profObj.put("ownerName", prof.effectiveOwnerName())
            profObj.put("depotName", prof.depotName.trim())
            profObj.put("phoneNumber", prof.normalizedPhoneNumber())
            profObj.put("address", prof.address.trim())
            profObj.put("receiptFooter", prof.receiptFooter.trim())
            root.put("depot_profile", profObj)
        }

        val effectiveKurirMap = linkedMapOf<Int, Kurir>()
        kurirList.forEach { k -> effectiveKurirMap[k.id] = k }
        transaksiList.mapNotNull { it.kurir }.forEach { k ->
            if (!effectiveKurirMap.containsKey(k.id)) {
                effectiveKurirMap[k.id] = k
            }
        }
        val effectiveKurirList = effectiveKurirMap.values.toList()

        val effectiveProdukMap = linkedMapOf<Int, Produk>()
        produkList.forEach { p -> effectiveProdukMap[p.id] = p }
        transaksiList.mapNotNull { it.produk }.forEach { p ->
            if (!effectiveProdukMap.containsKey(p.id)) {
                effectiveProdukMap[p.id] = p
            }
        }
        val effectiveProdukList = effectiveProdukMap.values.toList()

        val kurirArray = JSONArray()
        effectiveKurirList.forEach { k ->
            val obj = JSONObject()
            obj.put("id", k.id)
            obj.put("syncId", k.syncId)
            obj.put("nama", k.nama)
            obj.put("komisi_per_galon", k.komisi_per_galon)
            obj.put("skema_komisi", k.skema_komisi)
            obj.put("aturan_komisi", k.aturan_komisi)
            obj.put("email", k.email)
            obj.put("akses_aktif", k.akses_aktif)
            kurirArray.put(obj)
        }
        root.put("master_kurir", kurirArray)

        val prodArray = JSONArray()
        effectiveProdukList.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("syncId", p.syncId)
            obj.put("nama_produk", p.nama_produk)
            obj.put("harga", p.harga)
            prodArray.put(obj)
        }
        root.put("master_produk", prodArray)

        val activePelangganList = pelangganList.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
        val activeTransaksiList = transaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }

        val pelangganArray = JSONArray()
        activePelangganList.forEach { p ->
            val pObj = JSONObject()
            pObj.put("id", p.id)
            pObj.put("syncId", p.syncId)
            pObj.put("nama", p.nama)
            pObj.put("alamat", KaryawanScopeHelper.cleanPelangganAlamat(p.alamat))
            pObj.put("no_hp", p.no_hp)
            pObj.put("sisa_kasbon", p.sisa_kasbon)
            p.harga_khusus?.let { pObj.put("harga_khusus", it) }
            p.id_kurir_langganan?.let { kId ->
                pObj.put("id_kurir_langganan", kId)
                val kName = effectiveKurirMap[kId]?.nama?.takeIf { !isGenericFakeKurirName(it) }
                if (!kName.isNullOrBlank()) {
                    pObj.put("kurir_langganan_nama", kName)
                }
            }

            val trxArray = JSONArray()
            val custTrx = activeTransaksiList.filter { it.transaksi.id_pelanggan == p.id }
            custTrx.forEach { t ->
                val tObj = JSONObject()
                val resolvedProdName = effectiveProdukMap[t.transaksi.id_produk]?.nama_produk
                    ?: t.produk?.nama_produk
                    ?: "-"
                val resolvedKurirName = t.transaksi.id_kurir?.let { kId ->
                    effectiveKurirMap[kId]?.nama ?: t.kurir?.nama
                }?.takeIf { !isGenericFakeKurirName(it) } ?: "-"

                tObj.put("id", t.transaksi.id)
                tObj.put("syncId", t.transaksi.syncId)
                tObj.put("id_pelanggan", t.transaksi.id_pelanggan)
                tObj.put("id_produk", t.transaksi.id_produk)
                if (t.transaksi.id_kurir != null) {
                    tObj.put("id_kurir", t.transaksi.id_kurir)
                } else {
                    tObj.put("id_kurir", JSONObject.NULL)
                }
                tObj.put("tanggal", t.transaksi.tanggal)
                tObj.put("tanggal_formatted", FormatUtils.formatDate(t.transaksi.tanggal))
                if (t.transaksi.tanggalBayar != null) {
                    tObj.put("tanggalBayar", t.transaksi.tanggalBayar)
                } else {
                    tObj.put("tanggalBayar", JSONObject.NULL)
                }
                tObj.put("produk", resolvedProdName)
                tObj.put("kurir", resolvedKurirName)
                tObj.put("jumlah", t.transaksi.jumlah)
                tObj.put("harga_satuan", t.transaksi.harga_satuan)
                tObj.put("total_harga", t.transaksi.total_harga)
                tObj.put("total_komisi", t.transaksi.total_komisi)
                tObj.put("metode_bayar", t.transaksi.metode_bayar)
                tObj.put("status", t.transaksi.status)
                tObj.put("uangMuka", t.transaksi.uangMuka)
                tObj.put("sisaKasbon", t.transaksi.sisaKasbon)
                trxArray.put(tObj)
            }
            pObj.put("riwayat_transaksi", trxArray)
            pelangganArray.put(pObj)
        }
        root.put("data_pelanggan_nested", pelangganArray)

        val expArray = JSONArray()
        pengeluaranList.forEach { e ->
            val obj = JSONObject()
            obj.put("id", e.id)
            obj.put("syncId", e.syncId)
            obj.put("tanggal", e.tanggal)
            obj.put("kategori", e.kategori)
            obj.put("nama_item", e.nama_item)
            obj.put("nominal", e.nominal)
            expArray.put(obj)
        }
        root.put("pengeluaran", expArray)

        val pelangganById = pelangganList.associateBy { it.id }
        val kasbonLogArray = JSONArray()
        kasbonLogList.forEach { log ->
            val obj = JSONObject()
            obj.put("id", log.id)
            obj.put("syncId", log.syncId)
            obj.put("id_pelanggan", log.id_pelanggan)
            val cust = pelangganById[log.id_pelanggan]
            if (cust != null) {
                obj.put("pelangganSyncId", cust.syncId)
                obj.put("nama_pelanggan", cust.nama)
            }
            obj.put("tanggal", log.tanggal)
            obj.put("jumlah_bayar", log.jumlah_bayar)
            obj.put("sisa_kasbon_sebelum", log.sisa_kasbon_sebelum)
            obj.put("sisa_kasbon_sesudah", log.sisa_kasbon_sesudah)
            obj.put("metode_bayar", log.metode_bayar)
            obj.put("catatan", log.catatan)
            obj.put("transaksiSyncIds", log.transaksiSyncIds)
            kasbonLogArray.put(obj)
        }
        root.put("kasbon_logs", kasbonLogArray)

        val perawatanArray = JSONArray()
        perawatanList.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("syncId", item.syncId)
            obj.put("nama", item.nama)
            obj.put("intervalHari", item.intervalHari)
            if (item.terakhirSelesai != null) {
                obj.put("terakhirSelesai", item.terakhirSelesai)
            } else {
                obj.put("terakhirSelesai", JSONObject.NULL)
            }
            obj.put("jadwalBerikutnya", item.jadwalBerikutnya)
            perawatanArray.put(obj)
        }
        root.put("perawatan_jadwal", perawatanArray)

        val perawatanLogArray = JSONArray()
        perawatanLogList.forEach { log ->
            val obj = JSONObject()
            obj.put("id", log.id)
            obj.put("syncId", log.syncId)
            obj.put("perawatanSyncId", log.perawatanSyncId)
            obj.put("namaPerawatan", log.namaPerawatan)
            obj.put("tanggalSelesai", log.tanggalSelesai)
            obj.put("biaya", log.biaya)
            obj.put("catatan", log.catatan)
            if (!log.pengeluaranSyncId.isNullOrBlank()) {
                obj.put("pengeluaranSyncId", log.pengeluaranSyncId)
            } else {
                obj.put("pengeluaranSyncId", JSONObject.NULL)
            }
            perawatanLogArray.put(obj)
        }
        root.put("perawatan_log", perawatanLogArray)

        return root.toString(2)
    }

    fun extractImportedDepotProfile(root: JSONObject?): ImportedDepotProfileData? {
        val profObj = root?.optJSONObject("depot_profile") ?: return null
        val owner = profObj.optString("ownerName", "").trim().take(120)
        val depot = profObj.optString("depotName", "").trim().take(100)
        val phone = DepotProfile.normalizePhoneInput(profObj.optString("phoneNumber", ""))
        val address = profObj.optString("address", "").trim().take(300)
        val footer = profObj.optString("receiptFooter", "").trim().take(200)
        if (owner.isEmpty() && depot.isEmpty() && phone.isEmpty() && address.isEmpty() && footer.isEmpty()) {
            return null
        }
        return ImportedDepotProfileData(
            ownerName = owner,
            depotName = depot,
            phoneNumber = phone,
            address = address,
            receiptFooter = footer
        )
    }
}
