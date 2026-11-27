package com.example.util

import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail

/**
 * Ringkasan perhitungan pembayaran kasbon termasuk pembatasan nilai masuk kas
 * maksimal sebesar sisa kasbon aktif dan perhitungan uang kembalian.
 */
data class KasbonPaymentBreakdown(
    val effectivePaid: Double,
    val receivedAmount: Double,
    val kembalian: Double,
    val remainingAfterPay: Double,
    val isLunas: Boolean
)

/**
 * Statistik belanja teragregasi per pelanggan dari transaksi non-terhapus.
 */
data class CustomerSpendStats(
    val totalGalon: Int,
    val totalOrder: Int,
    val totalOmzet: Double,
    val lastOrderMillis: Long?
)

/**
 * Mode pengurutan daftar pelanggan pada tab Semua.
 */
enum class SemuaPelangganSort {
    NAMA_AZ,
    KASBON_TERTINGGI,
    TERBARU
}

/**
 * Filter cepat kategori pelanggan pada tab Semua agar pemilik atau kurir cepat memfokuskan daftar.
 */
enum class SemuaPelangganQuickFilter {
    SEMUA,
    KASBON,
    HARGA_KHUSUS,
    TANPA_HP
}

/**
 * Utilitas murni untuk perhitungan akurasi data pelanggan, pembagian bayar kasbon + kembalian,
 * deteksi potensi duplikasi data pelanggan, dan agregasi riwayat transaksi aktif.
 */
object PelangganAuditHelper {

    /**
     * Menyaring daftar [PelangganUiModel] berdasarkan [quickFilter] kategori pelanggan
     * dan opsional [kurirIdFilter] (khusus mode Pemilik).
     */
    fun filterPelangganUiModels(
        models: List<com.example.viewmodel.PelangganUiModel>,
        quickFilter: SemuaPelangganQuickFilter = SemuaPelangganQuickFilter.SEMUA,
        kurirIdFilter: Int? = null
    ): List<com.example.viewmodel.PelangganUiModel> {
        if (quickFilter == SemuaPelangganQuickFilter.SEMUA && kurirIdFilter == null) {
            return models
        }
        return models.filter { item ->
            val p = item.pelanggan
            val matchesCategory = when (quickFilter) {
                SemuaPelangganQuickFilter.SEMUA -> true
                SemuaPelangganQuickFilter.KASBON -> p.sisa_kasbon > 0.0
                SemuaPelangganQuickFilter.HARGA_KHUSUS -> (p.harga_khusus ?: 0.0) > 0.0
                SemuaPelangganQuickFilter.TANPA_HP -> p.no_hp.isBlank()
            }
            val matchesKurir = kurirIdFilter == null || p.id_kurir_langganan == kurirIdFilter
            matchesCategory && matchesKurir
        }
    }

    /**
     * Mengurutkan daftar [PelangganUiModel] sesuai mode [sort] dengan tie-breaker nama alfabetis.
     */
    fun sortPelangganUiModels(
        models: List<com.example.viewmodel.PelangganUiModel>,
        sort: SemuaPelangganSort
    ): List<com.example.viewmodel.PelangganUiModel> {
        return when (sort) {
            SemuaPelangganSort.NAMA_AZ -> models.sortedBy { it.pelanggan.nama.lowercase() }
            SemuaPelangganSort.KASBON_TERTINGGI -> models.sortedWith(
                compareByDescending<com.example.viewmodel.PelangganUiModel> { it.pelanggan.sisa_kasbon }
                    .thenBy { it.pelanggan.nama.lowercase() }
            )
            SemuaPelangganSort.TERBARU -> models.sortedWith(
                compareByDescending<com.example.viewmodel.PelangganUiModel> {
                    it.crmPrediction.lastOrderMillis ?: it.pelanggan.updatedAt
                }
                    .thenByDescending { it.pelanggan.id }
                    .thenBy { it.pelanggan.nama.lowercase() }
            )
        }
    }

    /**
     * Menghitung nominal pelunasan kasbon efektif (maksimal sebesar [sisaKasbon]),
     * uang diterima, kembalian, dan sisa tagihan akhir setelah bayar.
     */
    fun calculateKasbonPaymentBreakdown(
        sisaKasbon: Double,
        inputNominal: Double
    ): KasbonPaymentBreakdown {
        val currentDebt = if (sisaKasbon.isFinite()) sisaKasbon.coerceAtLeast(0.0) else 0.0
        val received = if (inputNominal.isFinite()) inputNominal.coerceAtLeast(0.0) else 0.0
        val effectivePaid = if (currentDebt > 0.0) received.coerceAtMost(currentDebt) else 0.0
        val kembalian = (received - effectivePaid).coerceAtLeast(0.0)
        val remainingAfter = (currentDebt - effectivePaid).coerceAtLeast(0.0)
        return KasbonPaymentBreakdown(
            effectivePaid = effectivePaid,
            receivedAmount = received,
            kembalian = kembalian,
            remainingAfterPay = remainingAfter,
            isLunas = currentDebt > 0.0 && remainingAfter <= KasbonReconcileHelper.KASBON_EPSILON && effectivePaid > 0.0
        )
    }

    /**
     * Menormalisasi input harga khusus pelanggan sehingga nilai 0, negatif, atau non-finite
     * dianggap memakai harga galon normal (`null`).
     */
    fun normalizeSpecialPrice(rawPrice: Double?): Double? {
        return rawPrice?.takeIf { it.isFinite() && it > 0.0 }
    }

    /**
     * Menormalisasi nomor HP dari input bebas atau buku kontak perangkat (mis. `+62 812-3456-7890`)
     * menjadi format lokal Indonesia (`081234567890`). Mengembalikan string kosong jika tidak valid.
     */
    fun formatLocalPhoneNumber(rawPhone: String?): String {
        val input = rawPhone ?: return ""
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            val ch = input[i]
            if (ch in '0'..'9' || ch == '+') {
                sb.append(ch)
            }
        }
        if (sb.isEmpty()) return ""
        val cleaned = sb.toString()
        val rawLocal = when {
            cleaned.startsWith("+62") -> "0" + cleaned.substring(3)
            cleaned.startsWith("62") -> "0" + cleaned.substring(2)
            else -> cleaned
        }
        val digitsOnly = StringBuilder(rawLocal.length)
        for (i in rawLocal.indices) {
            val ch = rawLocal[i]
            if (ch != '+') digitsOnly.append(ch)
        }
        return if (digitsOnly.length >= 6) digitsOnly.toString() else ""
    }

    /**
     * Menormalisasi nomor HP Indonesia (`08...` -> `628...`) untuk komparasi dan tautan WhatsApp.
     */
    fun normalizePhoneDigits(rawPhone: String?): String {
        val input = rawPhone ?: return ""
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            val ch = input[i]
            if (ch in '0'..'9') sb.append(ch)
        }
        if (sb.isEmpty()) return ""
        return if (sb[0] == '0') {
            "62${sb.substring(1)}"
        } else {
            sb.toString()
        }
    }

    /**
     * Mencari pelanggan aktif lain yang sudah memakai nomor HP identik (berbasis digit ternormalisasi).
     */
    fun findDuplicatePhoneOwner(
        noHp: String,
        existingList: List<Pelanggan>,
        excludeId: Int? = null
    ): Pelanggan? {
        val normalizedPhone = normalizePhoneDigits(noHp)
        if (normalizedPhone.length < 8) return null
        return existingList.firstOrNull { candidate ->
            if (excludeId != null && candidate.id == excludeId) return@firstOrNull false
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(candidate)) return@firstOrNull false
            normalizePhoneDigits(candidate.no_hp) == normalizedPhone
        }
    }

    /**
     * Mendeteksi apakah terdapat pelanggan aktif lain yang memiliki nama atau nomor HP identik
     * guna membantu pemilik mencegah duplikasi data pelanggan.
     */
    fun findPotentialDuplicatePelanggan(
        nama: String,
        noHp: String,
        existingList: List<Pelanggan>,
        excludeId: Int? = null
    ): Pelanggan? {
        val normalizedName = nama.trim().lowercase()
        val normalizedPhone = normalizePhoneDigits(noHp)
        if (normalizedName.isBlank() && normalizedPhone.isBlank()) return null

        return existingList.firstOrNull { candidate ->
            if (excludeId != null && candidate.id == excludeId) return@firstOrNull false
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(candidate)) return@firstOrNull false

            val candidatePhone = normalizePhoneDigits(candidate.no_hp)
            val phoneMatch = normalizedPhone.length >= 8 && candidatePhone == normalizedPhone
            val nameMatch = normalizedName.length >= 2 &&
                candidate.nama.trim().lowercase() == normalizedName
            phoneMatch || nameMatch
        }
    }

    /**
     * Mengagregasi statistik volume galon, jumlah order, total omzet, dan tanggal order terakhir
     * per pelanggan dengan mengeksklusi transaksi bertanda hapus.
     */
    private class MutableSpendAcc {
        var galon: Int = 0
        var orderCount: Int = 0
        var omzet: Double = 0.0
        var lastDate: Long? = null
    }

    fun buildCustomerSpendStats(
        transaksiList: List<TransaksiDetail>
    ): Map<Int, CustomerSpendStats> {
        val accMap = HashMap<Int, MutableSpendAcc>()
        for (detail in transaksiList) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx) || tx.jumlah <= 0) continue
            val cid = tx.id_pelanggan ?: continue
            val acc = accMap.getOrPut(cid) { MutableSpendAcc() }
            acc.galon += tx.jumlah
            acc.orderCount++
            if (tx.total_harga.isFinite()) acc.omzet += tx.total_harga
            val curLast = acc.lastDate
            if (curLast == null || tx.tanggal > curLast) {
                acc.lastDate = tx.tanggal
            }
        }
        val result = HashMap<Int, CustomerSpendStats>(accMap.size)
        for ((cid, acc) in accMap) {
            result[cid] = CustomerSpendStats(
                totalGalon = acc.galon,
                totalOrder = acc.orderCount,
                totalOmzet = acc.omzet,
                lastOrderMillis = acc.lastDate
            )
        }
        return result
    }

    /**
     * Menyaring seluruh nota kasbon aktif (non-terhapus) milik [pelangganId]
     * terurut kronologis dari yang paling lama ke terbaru (urutan FIFO).
     */
    fun filterActiveUnpaidKasbonNotes(
        pelangganId: Int,
        transaksiList: List<TransaksiDetail>
    ): List<TransaksiDetail> {
        return transaksiList
            .filter {
                !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) &&
                    it.transaksi.id_pelanggan == pelangganId &&
                    it.transaksi.status.equals("Kasbon", ignoreCase = true)
            }
            .sortedWith(compareBy<TransaksiDetail> { it.transaksi.tanggal }.thenBy { it.transaksi.id })
    }
}
