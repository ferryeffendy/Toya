package com.example.util

import com.example.data.entity.Transaksi
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

typealias WaterLossEvaluation = TorenWaterCalculator.WaterLossEvaluation

/**
 * Utilitas murni untuk perhitungan stok toren air mineral, pengurangan galon,
 * delta stok saat edit/hapus transaksi, dan evaluasi persentase susut air.
 */
object TorenWaterCalculator {

    const val LITERS_PER_GALLON: Double = 19.0
    const val WARNING_THRESHOLD_LITERS: Double = 500.0
    const val WARNING_THRESHOLD_GALLONS: Int = 25
    const val CRITICAL_THRESHOLD_LITERS: Double = 100.0

    /**
     * Mengonversi volume liter menjadi estimasi jumlah galon standar (19L).
     */
    fun calculateGallonsFromLiters(liters: Double): Double {
        if (!liters.isFinite() || liters <= 0.0) return 0.0
        return liters / LITERS_PER_GALLON
    }

    /**
     * Mengembalikan estimasi pembulatan galon utuh untuk tampilan ringkas.
     */
    fun calculateEstimatedGallonsInt(liters: Double): Int {
        if (!liters.isFinite() || liters <= 0.0) return 0
        return floor(liters / LITERS_PER_GALLON).toInt().coerceAtLeast(0)
    }

    fun litersToEstimatedGallons(liters: Double): Int = calculateEstimatedGallonsInt(liters)

    fun estimateRemainingGallons(liters: Double): Int = calculateEstimatedGallonsInt(liters)

    /**
     * Mengecek apakah sisa air toren berada di bawah ambang peringatan (< 500 Liter atau < 25 galon).
     */
    fun isLowStock(stockLiters: Double): Boolean {
        val safeStock = if (stockLiters.isFinite()) stockLiters.coerceAtLeast(0.0) else 0.0
        return safeStock < WARNING_THRESHOLD_LITERS ||
            calculateEstimatedGallonsInt(safeStock) < WARNING_THRESHOLD_GALLONS
    }

    /**
     * Menghitung total liter dari jumlah galon terjual.
     */
    fun calculateLitersFromGallons(gallons: Int): Double {
        if (gallons <= 0) return 0.0
        return gallons * LITERS_PER_GALLON
    }

    /**
     * Menghitung rasio visual progress bar terhadap kapasitas toren (dibatasi 0f..1f).
     */
    fun calculateProgressRatio(currentStockLiters: Double, capacityLiters: Double): Float {
        if (!currentStockLiters.isFinite() || currentStockLiters <= 0.0) return 0f
        if (!capacityLiters.isFinite() || capacityLiters <= 0.0) return 0f
        val ratio = (currentStockLiters / capacityLiters).toFloat()
        return if (ratio.isFinite()) ratio.coerceIn(0f, 1f) else 0f
    }

    /**
     * Menghitung perubahan (delta) stok air toren ketika transaksi dibuat, diedit, atau dihapus.
     * Nilai positif berarti air bertambah (dikembalikan ke toren), nilai negatif berarti air berkurang.
     */
    fun calculateDeltaStockForTransaksi(
        oldWaterType: String?,
        oldJumlah: Int,
        isOldDeleted: Boolean,
        newWaterType: String?,
        newJumlah: Int,
        isNewDeleted: Boolean
    ): Double {
        val oldConsumed = if (!isOldDeleted && oldWaterType.equals(Transaksi.WATER_TYPE_MINERAL, ignoreCase = true)) {
            oldJumlah.coerceAtLeast(0) * LITERS_PER_GALLON
        } else {
            0.0
        }

        val newConsumed = if (!isNewDeleted && newWaterType.equals(Transaksi.WATER_TYPE_MINERAL, ignoreCase = true)) {
            newJumlah.coerceAtLeast(0) * LITERS_PER_GALLON
        } else {
            0.0
        }

        return oldConsumed - newConsumed
    }

    /**
     * Overload praktis untuk menghitung selisih stok toren antara entitas [oldTx] dan [newTx].
     */
    fun calculateDeltaStockForTransaksi(oldTx: Transaksi?, newTx: Transaksi?): Double {
        return calculateDeltaStockForTransaksi(
            oldWaterType = oldTx?.waterType,
            oldJumlah = oldTx?.jumlah ?: 0,
            isOldDeleted = oldTx == null || KaryawanScopeHelper.isDeletedTransaksi(oldTx),
            newWaterType = newTx?.waterType,
            newJumlah = newTx?.jumlah ?: 0,
            isNewDeleted = newTx == null || KaryawanScopeHelper.isDeletedTransaksi(newTx)
        )
    }

    data class WaterLossEvaluation(
        val startingStockLiters: Double,
        val totalRefillLiters: Double,
        val currentStockLiters: Double,
        val totalWaterUsedLiters: Double,
        val totalWaterSoldLiters: Double,
        val soldGallons: Int,
        val lossLiters: Double,
        val lossPercent: Double
    ) {
        val isLossPositive: Boolean get() = lossLiters > 0.0
        val totalAirMasukLiter: Double get() = totalWaterUsedLiters
        val totalGalonMineralTerjual: Int get() = soldGallons
        val estimasiAirTerjualLiter: Double get() = totalWaterSoldLiters
        val selisihSusutLiter: Double get() = lossLiters
        val susutPersen: Double get() = lossPercent
    }

    /**
     * Mengevaluasi pemakaian air toren dan persentase susut air:
     * Total Air Terpakai = (Stok Awal + Total Beli Air Tangki) - Sisa Air Aktual di Toren
     * Air Terjual = Total Galon Mineral Terjual * 19 Liter
     * Air Susut = Total Air Terpakai - Air Terjual
     * Persentase Susut = (Air Susut / Total Air Terpakai) * 100%
     */
    fun evaluateWaterLoss(
        startingStockLiters: Double,
        totalRefillLiters: Double,
        currentStockLiters: Double,
        soldMineralGallons: Int
    ): WaterLossEvaluation {
        val safeStart = if (startingStockLiters.isFinite()) startingStockLiters.coerceAtLeast(0.0) else 0.0
        val safeRefill = if (totalRefillLiters.isFinite()) totalRefillLiters.coerceAtLeast(0.0) else 0.0
        val safeCurrent = if (currentStockLiters.isFinite()) currentStockLiters.coerceAtLeast(0.0) else 0.0
        val safeGallons = soldMineralGallons.coerceAtLeast(0)

        val totalWaterUsed = (safeStart + safeRefill - safeCurrent).coerceAtLeast(0.0)
        val totalWaterSold = safeGallons * LITERS_PER_GALLON
        val lossLiters = totalWaterUsed - totalWaterSold
        val lossPercent = if (totalWaterUsed > 0.0) {
            val rawPct = (lossLiters / totalWaterUsed) * 100.0
            if (rawPct.isFinite()) rawPct.coerceIn(-100.0, 100.0) else 0.0
        } else {
            0.0
        }

        return WaterLossEvaluation(
            startingStockLiters = safeStart,
            totalRefillLiters = safeRefill,
            currentStockLiters = safeCurrent,
            totalWaterUsedLiters = totalWaterUsed,
            totalWaterSoldLiters = totalWaterSold,
            soldGallons = safeGallons,
            lossLiters = lossLiters,
            lossPercent = lossPercent
        )
    }

    private val INDONESIAN_THOUSANDS_DOT_REGEX = Regex("^\\d{1,3}(\\.\\d{3})+$")

    /**
     * Mem-parsing teks input volume atau kapasitas menjadi Double secara aman (mendukung koma,
     * titik desimal seperti "1500.5", dan pemisah ribuan Indonesia seperti "5.000").
     */
    fun parseInputToLiters(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val stripped = raw.trim()
            .replace(" ", "")
            .replace("liter", "", ignoreCase = true)
            .replace("ltr", "", ignoreCase = true)
            .replace("l", "", ignoreCase = true)
        if (stripped.isEmpty()) return null

        val normalized = when {
            stripped.contains(',') && stripped.contains('.') -> {
                stripped.replace(".", "").replace(",", ".")
            }
            stripped.contains(',') -> {
                stripped.replace(",", ".")
            }
            INDONESIAN_THOUSANDS_DOT_REGEX.matches(stripped) -> {
                stripped.replace(".", "")
            }
            else -> stripped
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    /**
     * Format tampilan liter dengan pemisah ribuan standar Indonesia (contoh: 5.000 L).
     */
    fun formatLiters(liters: Double): String {
        val safeLiters = if (liters.isFinite()) liters.coerceAtLeast(0.0) else 0.0
        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val df = if (safeLiters % 1.0 == 0.0) {
            DecimalFormat("#,##0", symbols)
        } else {
            DecimalFormat("#,##0.#", symbols)
        }
        return "${df.format(safeLiters)} L"
    }

    /**
     * Format angka desimal persentase susut air (contoh: "8,5%").
     */
    fun formatPercent(percent: Double): String {
        val safePercent = if (percent.isFinite()) percent else 0.0
        val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
            decimalSeparator = ','
        }
        val df = DecimalFormat("0.#", symbols)
        return "${df.format(safePercent)}%"
    }
}
