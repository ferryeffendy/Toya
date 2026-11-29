package com.example.util

/**
 * Helper kanonis untuk menyandikan dan membaca kanal pembayaran pada transaksi
 * DP / Bayar Sebagian tanpa menambah kolom database baru.
 *
 * Nilai penyimpanan tetap mematuhi batas 40 karakter pada `firestore.rules`
 * serta kompatibel mundur 100% dengan nilai historis `"Bayar Sebagian"` (Tunai).
 */
object PaymentMethodHelper {
    const val METHOD_CASH = "Cash"
    const val METHOD_QRIS = "QRIS"
    const val METHOD_TRANSFER = "Transfer"
    const val PARTIAL_PREFIX = "Bayar Sebagian"

    fun isPartialPayment(metode: String?): Boolean {
        val clean = metode?.trim().orEmpty()
        return clean.equals(PARTIAL_PREFIX, ignoreCase = true) ||
            clean.startsWith("$PARTIAL_PREFIX (", ignoreCase = true)
    }

    /**
     * Mengekstrak kanal pembayaran kanonis (`"Cash"`, `"QRIS"`, `"Transfer"`)
     * dari metode bayar penuh maupun metode bayar sebagian.
     */
    fun extractChannel(metode: String?): String {
        val clean = metode?.trim().orEmpty()
        return when {
            clean.contains(METHOD_QRIS, ignoreCase = true) -> METHOD_QRIS
            clean.contains(METHOD_TRANSFER, ignoreCase = true) -> METHOD_TRANSFER
            clean.isBlank() ||
                clean == "-" ||
                clean.equals(PARTIAL_PREFIX, ignoreCase = true) ||
                clean.equals(METHOD_CASH, ignoreCase = true) ||
                clean.equals("Tunai", ignoreCase = true) ||
                isPartialPayment(clean) -> METHOD_CASH
            else -> clean.take(40)
        }
    }

    /**
     * Membentuk nilai `metode_bayar` untuk transaksi DP / Bayar Sebagian:
     * - Cash/Tunai -> `"Bayar Sebagian"` (kompatibel mundur)
     * - QRIS -> `"Bayar Sebagian (QRIS)"`
     * - Transfer -> `"Bayar Sebagian (Transfer)"`
     */
    fun formatPartialStorageValue(channel: String?): String {
        return when (extractChannel(channel)) {
            METHOD_QRIS -> "$PARTIAL_PREFIX ($METHOD_QRIS)"
            METHOD_TRANSFER -> "$PARTIAL_PREFIX ($METHOD_TRANSFER)"
            else -> PARTIAL_PREFIX
        }
    }

    /**
     * Membentuk label tampilan UI dalam Bahasa Indonesia untuk metode bayar penuh maupun DP.
     */
    fun formatDisplayLabel(metode: String?): String {
        val clean = metode?.trim().orEmpty()
        return when {
            clean.isBlank() ||
                clean == "-" ||
                clean.equals(METHOD_CASH, ignoreCase = true) ||
                clean.equals("Tunai", ignoreCase = true) -> "Tunai"
            isPartialPayment(clean) -> formatPartialStorageValue(clean)
            else -> clean
        }
    }
}
