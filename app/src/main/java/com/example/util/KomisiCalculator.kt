package com.example.util

import com.example.data.entity.Kurir
import com.example.data.entity.TransaksiDetail

data class TransactionCommissionBreakdown(
    val perGalonRate: Double,
    val totalKomisi: Double
)

data class CourierCompensationSummary(
    val kurir: Kurir?,
    val totalGallons: Int = 0,
    val totalOrders: Int = 0,
    val totalKomisi: Double = 0.0
)

object KomisiCalculator {

    fun calculateTransactionCommission(
        kurir: Kurir?,
        jumlah: Int
    ): TransactionCommissionBreakdown {
        if (kurir == null || jumlah <= 0) {
            return TransactionCommissionBreakdown(
                perGalonRate = 0.0,
                totalKomisi = 0.0
            )
        }
        val rawRate = kurir.komisi_per_galon
        val rate = if (rawRate.isFinite()) rawRate.coerceAtLeast(0.0) else 0.0
        val total = rate * jumlah
        return TransactionCommissionBreakdown(
            perGalonRate = rate,
            totalKomisi = if (total.isFinite()) total else 0.0
        )
    }

    fun summarizeCourierCompensation(
        kurir: Kurir?,
        transactions: List<TransaksiDetail>
    ): CourierCompensationSummary {
        var totalGallons = 0
        var activeOrders = 0
        var totalKomisi = 0.0
        for (detail in transactions) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx)) continue
            activeOrders++
            totalGallons += tx.jumlah.coerceAtLeast(0)
            if (tx.total_komisi.isFinite() && tx.total_komisi > 0.0) {
                totalKomisi += tx.total_komisi
            }
        }
        return CourierCompensationSummary(
            kurir = kurir,
            totalGallons = totalGallons,
            totalOrders = activeOrders,
            totalKomisi = totalKomisi
        )
    }

    fun formatCompactRuleSummary(kurir: Kurir): String {
        val safeRate = if (kurir.komisi_per_galon.isFinite()) kurir.komisi_per_galon.coerceAtLeast(0.0) else 0.0
        return "Komisi ${FormatUtils.formatRupiah(safeRate)} / galon"
    }
}
