package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import kotlin.math.abs

/**
 * Representasi selisih antara saldo kasbon tercatat pada profil pelanggan dengan total nota kasbon aktif.
 */
@Immutable
data class KasbonDiscrepancy(
    val pelangganId: Int,
    val namaPelanggan: String,
    val saldoTercatat: Double,
    val totalNotaBelumLunas: Double,
    val selisih: Double
)

/**
 * Helper murni untuk mendeteksi ketidakcocokan dua arah antara saldo kasbon pelanggan
 * dan daftar nota kasbon aktif (berjalan di background dispatcher).
 */
object KasbonReconcileHelper {

    /** Toleransi selisih floating-point (Rp 0,01) untuk mencegah drift biner memicu selisih palsu. */
    const val KASBON_EPSILON = 0.01

    /**
     * Menghitung daftar pelanggan yang memiliki selisih antara [Pelanggan.sisa_kasbon]
     * dan akumulasi nota berstatus "Kasbon" yang belum dihapus.
     */
    fun detectDiscrepancies(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        kasbonLogs: List<KasbonLog>
    ): List<KasbonDiscrepancy> {
        if (pelangganList.isEmpty()) return emptyList()

        val activeTxByCust = transaksiList.asSequence()
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
            .groupBy { it.transaksi.id_pelanggan }
        val custIdsWithLogs = kasbonLogs.asSequence()
            .filter { it.jumlah_bayar.isFinite() && it.jumlah_bayar > 0.0 }
            .mapTo(HashSet()) { it.id_pelanggan }

        return pelangganList.mapNotNull { p ->
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(p)) return@mapNotNull null
            val custTxs = activeTxByCust[p.id].orEmpty()
            var unpaidSum = 0.0
            var hasSettledNote = false
            for (detail in custTxs) {
                val tx = detail.transaksi
                if (tx.status.equals("Kasbon", ignoreCase = true)) {
                    val rem = tx.remainingKasbonAmount()
                    if (rem.isFinite() && rem > 0.0) {
                        unpaidSum += rem
                    }
                } else if (!hasSettledNote &&
                    tx.status.equals("Lunas", ignoreCase = true) &&
                    tx.tanggalBayar != null &&
                    tx.tanggalBayar != tx.tanggal
                ) {
                    hasSettledNote = true
                }
            }
            val isCorruptedKasbon = !p.sisa_kasbon.isFinite()
            val rawKasbon = if (p.sisa_kasbon.isFinite()) p.sisa_kasbon else 0.0
            val targetKasbon = rawKasbon.coerceAtLeast(0.0)
            val hasSettledHistory = p.id in custIdsWithLogs || hasSettledNote

            val unpaidExceedsTarget = unpaidSum > targetKasbon + KASBON_EPSILON
            val targetExceedsUnpaid = targetKasbon > unpaidSum + KASBON_EPSILON &&
                (hasSettledHistory || unpaidSum > KASBON_EPSILON)

            if (isCorruptedKasbon || unpaidExceedsTarget || targetExceedsUnpaid) {
                KasbonDiscrepancy(
                    pelangganId = p.id,
                    namaPelanggan = p.nama,
                    saldoTercatat = targetKasbon,
                    totalNotaBelumLunas = unpaidSum,
                    selisih = abs(unpaidSum - targetKasbon)
                )
            } else {
                null
            }
        }
    }

    /**
     * Menghitung saldo kasbon efektif pelanggan dari kombinasi nota kasbon aktif,
     * riwayat nota kasbon yang sudah lunas, dan saldo profil [Pelanggan.sisa_kasbon].
     */
    fun resolveEffectiveCustomerKasbon(
        pelanggan: Pelanggan,
        customerTransactions: List<TransaksiDetail>
    ): Double {
        var unpaidTotal = 0.0
        var hasSettledKasbonNote = false
        for (detail in customerTransactions) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx)) continue
            if (tx.status.equals("Kasbon", ignoreCase = true)) {
                val remaining = tx.remainingKasbonAmount()
                if (remaining.isFinite() && remaining > 0.0) {
                    unpaidTotal += remaining
                }
            } else if (tx.status.equals("Lunas", ignoreCase = true) &&
                tx.tanggalBayar != null &&
                tx.tanggalBayar != tx.tanggal
            ) {
                hasSettledKasbonNote = true
            }
        }
        val recorded = if (pelanggan.sisa_kasbon.isFinite()) {
            pelanggan.sisa_kasbon.coerceAtLeast(0.0)
        } else {
            0.0
        }
        return when {
            unpaidTotal > KASBON_EPSILON -> unpaidTotal
            hasSettledKasbonNote -> 0.0
            else -> recorded
        }
    }
}
