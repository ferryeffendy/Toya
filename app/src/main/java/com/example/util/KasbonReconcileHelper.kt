package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import kotlin.math.abs
import kotlin.math.roundToLong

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
 * Hasil penyesuaian entri [KasbonLog] ketika satu nota referensi dihapus permanen atau diubah nilainya.
 */
sealed class KasbonLogAdjustment {
    data object Unchanged : KasbonLogAdjustment()
    data object Delete : KasbonLogAdjustment()
    data class Update(val updated: KasbonLog) : KasbonLogAdjustment()
}

/**
 * Helper murni untuk mendeteksi ketidakcocokan dua arah antara saldo kasbon pelanggan
 * dan daftar nota kasbon aktif (berjalan di background dispatcher).
 */
object KasbonReconcileHelper {

    /** Toleransi selisih floating-point (Rp 0,01) untuk mencegah drift biner memicu selisih palsu. */
    const val KASBON_EPSILON = 0.01

    /**
     * Menghitung total pembayaran [KasbonLog] lawas (pra-FIFO) yang tidak memiliki referensi
     * alokasi nota sama sekali (`transaksiSyncIds` kosong dan tanpa `Nota #id` pada `catatan`).
     * Hanya pembayaran dengan bukti log inilah yang boleh melunasi nota lama saat rekonsiliasi.
     */
    fun computeUnallocatedLegacyLogTotal(customerLogs: List<KasbonLog>): Double {
        var total = 0.0
        for (log in customerLogs) {
            if (!log.jumlah_bayar.isFinite() || log.jumlah_bayar <= KASBON_EPSILON) continue
            val hasSyncRef = LaporanFinanceCalculator.extractReferencedSyncIds(log.transaksiSyncIds).isNotEmpty()
            val hasNotaRef = LaporanFinanceCalculator.extractReferencedNotaIds(log.catatan).isNotEmpty()
            if (!hasSyncRef && !hasNotaRef) {
                total += log.jumlah_bayar
            }
        }
        return total
    }

    /**
     * Menghapus atau memangkas porsi alokasi milik [tx] dari sebuah [KasbonLog]
     * (termasuk log multi-nota) sambil mempertahankan konsistensi matematika `firestore.rules`:
     * `sisa_kasbon_sesudah == sisa_kasbon_sebelum - jumlah_bayar` (>= 0).
     */
    fun detachTransactionFromKasbonLog(
        log: KasbonLog,
        tx: Transaksi,
        now: Long
    ): KasbonLogAdjustment {
        val safeJumlahBayar = if (log.jumlah_bayar.isFinite()) log.jumlah_bayar.coerceAtLeast(0.0) else 0.0
        val safeSebelum = if (log.sisa_kasbon_sebelum.isFinite()) log.sisa_kasbon_sebelum.coerceAtLeast(0.0) else 0.0
        val syncAllocations = LaporanFinanceCalculator.extractReferencedSyncAllocations(log.transaksiSyncIds)

        if (syncAllocations.isNotEmpty()) {
            val matching = syncAllocations.filter { it.first == tx.syncId }
            if (matching.isEmpty()) return KasbonLogAdjustment.Unchanged
            val remaining = syncAllocations.filter { it.first != tx.syncId }
            if (remaining.isEmpty()) return KasbonLogAdjustment.Delete

            val removedAmt = computeRemovedAllocationAmount(
                totalLogPaid = safeJumlahBayar,
                matchingAmounts = matching.map { it.second },
                remainingAmounts = remaining.map { it.second },
                totalRefCount = syncAllocations.size
            )
            val newJumlahBayar = (safeJumlahBayar - removedAmt).coerceAtLeast(0.0)
            if (newJumlahBayar <= KASBON_EPSILON) return KasbonLogAdjustment.Delete

            val newSyncIds = remaining.joinToString(",") { (sid, amt) ->
                if (amt != null && amt.isFinite() && amt >= 0.0) "$sid:${amt.roundToLong()}" else sid
            }.take(1000)
            val newCatatan = rebuildCatatanWithoutNota(log.catatan, tx.id)
            val newSebelum = (safeSebelum - removedAmt).coerceAtLeast(newJumlahBayar)
            val newSesudah = (newSebelum - newJumlahBayar).coerceAtLeast(0.0)
            val updatedAt = if (now > log.updatedAt) now else log.updatedAt + 1L

            return KasbonLogAdjustment.Update(
                log.copy(
                    jumlah_bayar = newJumlahBayar,
                    sisa_kasbon_sebelum = newSebelum,
                    sisa_kasbon_sesudah = newSesudah,
                    catatan = newCatatan,
                    transaksiSyncIds = newSyncIds,
                    updatedAt = updatedAt
                )
            )
        }

        val notaAllocations = LaporanFinanceCalculator.extractReferencedNotaAllocations(log.catatan)
        if (notaAllocations.isEmpty()) return KasbonLogAdjustment.Unchanged
        val matchingNota = notaAllocations.filter { it.first == tx.id }
        if (matchingNota.isEmpty()) return KasbonLogAdjustment.Unchanged
        val remainingNota = notaAllocations.filter { it.first != tx.id }
        if (remainingNota.isEmpty()) return KasbonLogAdjustment.Delete

        val removedAmt = computeRemovedAllocationAmount(
            totalLogPaid = safeJumlahBayar,
            matchingAmounts = matchingNota.map { it.second },
            remainingAmounts = remainingNota.map { it.second },
            totalRefCount = notaAllocations.size
        )
        val newJumlahBayar = (safeJumlahBayar - removedAmt).coerceAtLeast(0.0)
        if (newJumlahBayar <= KASBON_EPSILON) return KasbonLogAdjustment.Delete

        val newCatatan = rebuildCatatanWithoutNota(log.catatan, tx.id)
        val newSebelum = (safeSebelum - removedAmt).coerceAtLeast(newJumlahBayar)
        val newSesudah = (newSebelum - newJumlahBayar).coerceAtLeast(0.0)
        val updatedAt = if (now > log.updatedAt) now else log.updatedAt + 1L

        return KasbonLogAdjustment.Update(
            log.copy(
                jumlah_bayar = newJumlahBayar,
                sisa_kasbon_sebelum = newSebelum,
                sisa_kasbon_sesudah = newSesudah,
                catatan = newCatatan,
                updatedAt = updatedAt
            )
        )
    }

    /**
     * Memangkas sebagian alokasi pembayaran milik [tx] pada sebuah [KasbonLog] sebesar maksimal
     * [trimAmount] (misalnya saat total belanja nota dikurangi di bawah total cicilan yang pernah dicatat).
     * Mengembalikan pasangan `(adjustment, actualTrimmed)`.
     */
    fun trimTransactionAllocationFromKasbonLog(
        log: KasbonLog,
        tx: Transaksi,
        trimAmount: Double,
        now: Long
    ): Pair<KasbonLogAdjustment, Double> {
        if (!trimAmount.isFinite() || trimAmount <= KASBON_EPSILON) {
            return KasbonLogAdjustment.Unchanged to 0.0
        }
        val safeJumlahBayar = if (log.jumlah_bayar.isFinite()) log.jumlah_bayar.coerceAtLeast(0.0) else 0.0
        val safeSebelum = if (log.sisa_kasbon_sebelum.isFinite()) log.sisa_kasbon_sebelum.coerceAtLeast(0.0) else 0.0
        val syncAllocations = LaporanFinanceCalculator.extractReferencedSyncAllocations(log.transaksiSyncIds)

        if (syncAllocations.isNotEmpty()) {
            val matching = syncAllocations.filter { it.first == tx.syncId }
            if (matching.isEmpty()) return KasbonLogAdjustment.Unchanged to 0.0
            val currentTxAlloc = computeRemovedAllocationAmount(
                totalLogPaid = safeJumlahBayar,
                matchingAmounts = matching.map { it.second },
                remainingAmounts = syncAllocations.filter { it.first != tx.syncId }.map { it.second },
                totalRefCount = syncAllocations.size
            )
            if (currentTxAlloc <= KASBON_EPSILON) return KasbonLogAdjustment.Unchanged to 0.0
            if (trimAmount >= currentTxAlloc - KASBON_EPSILON) {
                return detachTransactionFromKasbonLog(log, tx, now) to currentTxAlloc
            }

            val actualTrim = trimAmount.coerceIn(0.0, currentTxAlloc)
            val newTxAlloc = (currentTxAlloc - actualTrim).coerceAtLeast(0.0)
            val newJumlahBayar = (safeJumlahBayar - actualTrim).coerceAtLeast(0.0)
            if (newJumlahBayar <= KASBON_EPSILON) {
                return KasbonLogAdjustment.Delete to currentTxAlloc
            }

            var updatedFirstMatch = false
            val rebuiltSync = buildList {
                for ((sid, amt) in syncAllocations) {
                    if (sid == tx.syncId) {
                        if (!updatedFirstMatch) {
                            add("$sid:${newTxAlloc.roundToLong()}")
                            updatedFirstMatch = true
                        }
                    } else {
                        if (amt != null && amt.isFinite() && amt >= 0.0) {
                            add("$sid:${amt.roundToLong()}")
                        } else {
                            add(sid)
                        }
                    }
                }
            }.joinToString(",").take(1000)

            val newCatatan = rebuildCatatanWithUpdatedNotaAmount(log.catatan, tx.id, newTxAlloc)
            val newSebelum = (safeSebelum - actualTrim).coerceAtLeast(newJumlahBayar)
            val newSesudah = (newSebelum - newJumlahBayar).coerceAtLeast(0.0)
            val updatedAt = if (now > log.updatedAt) now else log.updatedAt + 1L

            return KasbonLogAdjustment.Update(
                log.copy(
                    jumlah_bayar = newJumlahBayar,
                    sisa_kasbon_sebelum = newSebelum,
                    sisa_kasbon_sesudah = newSesudah,
                    catatan = newCatatan,
                    transaksiSyncIds = rebuiltSync,
                    updatedAt = updatedAt
                )
            ) to actualTrim
        }

        val notaAllocations = LaporanFinanceCalculator.extractReferencedNotaAllocations(log.catatan)
        val matchingNota = notaAllocations.filter { it.first == tx.id }
        if (matchingNota.isEmpty()) return KasbonLogAdjustment.Unchanged to 0.0
        val currentTxAlloc = computeRemovedAllocationAmount(
            totalLogPaid = safeJumlahBayar,
            matchingAmounts = matchingNota.map { it.second },
            remainingAmounts = notaAllocations.filter { it.first != tx.id }.map { it.second },
            totalRefCount = notaAllocations.size
        )
        if (currentTxAlloc <= KASBON_EPSILON) return KasbonLogAdjustment.Unchanged to 0.0
        if (trimAmount >= currentTxAlloc - KASBON_EPSILON) {
            return detachTransactionFromKasbonLog(log, tx, now) to currentTxAlloc
        }

        val actualTrim = trimAmount.coerceIn(0.0, currentTxAlloc)
        val newTxAlloc = (currentTxAlloc - actualTrim).coerceAtLeast(0.0)
        val newJumlahBayar = (safeJumlahBayar - actualTrim).coerceAtLeast(0.0)
        if (newJumlahBayar <= KASBON_EPSILON) {
            return KasbonLogAdjustment.Delete to currentTxAlloc
        }
        val newCatatan = rebuildCatatanWithUpdatedNotaAmount(log.catatan, tx.id, newTxAlloc)
        val newSebelum = (safeSebelum - actualTrim).coerceAtLeast(newJumlahBayar)
        val newSesudah = (newSebelum - newJumlahBayar).coerceAtLeast(0.0)
        val updatedAt = if (now > log.updatedAt) now else log.updatedAt + 1L

        return KasbonLogAdjustment.Update(
            log.copy(
                jumlah_bayar = newJumlahBayar,
                sisa_kasbon_sebelum = newSebelum,
                sisa_kasbon_sesudah = newSesudah,
                catatan = newCatatan,
                updatedAt = updatedAt
            )
        ) to actualTrim
    }

    private fun computeRemovedAllocationAmount(
        totalLogPaid: Double,
        matchingAmounts: List<Double?>,
        remainingAmounts: List<Double?>,
        totalRefCount: Int
    ): Double {
        if (totalLogPaid <= 0.0) return 0.0
        return when {
            matchingAmounts.isNotEmpty() && matchingAmounts.all { it != null && it.isFinite() && it >= 0.0 } -> {
                matchingAmounts.sumOf { it ?: 0.0 }.coerceIn(0.0, totalLogPaid)
            }
            remainingAmounts.isNotEmpty() && remainingAmounts.all { it != null && it.isFinite() && it >= 0.0 } -> {
                (totalLogPaid - remainingAmounts.sumOf { it ?: 0.0 }).coerceIn(0.0, totalLogPaid)
            }
            totalRefCount > 0 -> {
                (totalLogPaid * (matchingAmounts.size.toDouble() / totalRefCount.toDouble())).coerceIn(0.0, totalLogPaid)
            }
            else -> 0.0
        }
    }

    private fun rebuildCatatanWithoutNota(catatan: String, removedTxId: Int): String {
        val notaAllocations = LaporanFinanceCalculator.extractReferencedNotaAllocations(catatan)
        val remaining = notaAllocations.filter { it.first != removedTxId }
        val marker = " • Nota "
        if (catatan.contains(marker)) {
            val prefix = catatan.substringBefore(marker)
            return when {
                remaining.isEmpty() -> prefix.take(300)
                remaining.size == 1 -> {
                    val (nid, amt) = remaining.first()
                    if (amt != null) "$prefix$marker#$nid (${FormatUtils.formatRupiah(amt)})".take(300)
                    else "$prefix$marker#$nid".take(300)
                }
                else -> {
                    val joined = remaining.joinToString(", ") { (nid, amt) ->
                        if (amt != null) "#$nid (${FormatUtils.formatRupiah(amt)})" else "#$nid"
                    }
                    "$prefix$marker$joined".take(300)
                }
            }
        }
        return catatan
            .replace(Regex("(?i)(?:,\\s*)?#${removedTxId}\\b(?:\\s*\\([^)]*\\))?(?:\\s*,)?"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .take(300)
    }

    private fun rebuildCatatanWithUpdatedNotaAmount(catatan: String, txId: Int, newAmt: Double): String {
        val notaAllocations = LaporanFinanceCalculator.extractReferencedNotaAllocations(catatan)
        val marker = " • Nota "
        if (catatan.contains(marker) && notaAllocations.isNotEmpty()) {
            val prefix = catatan.substringBefore(marker)
            val joined = notaAllocations.joinToString(", ") { (nid, amt) ->
                val effectiveAmt = if (nid == txId) newAmt else amt
                if (effectiveAmt != null) "#$nid (${FormatUtils.formatRupiah(effectiveAmt)})" else "#$nid"
            }
            return "$prefix$marker$joined".take(300)
        }
        return catatan.take(300)
    }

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

    /**
     * Menghitung saldo `sisa_kasbon` otoritatif dari daftar seluruh transaksi pelanggan
     * (aktif maupun soft-deleted) dan riwayat [KasbonLog].
     *
     * Mengembalikan nilai saldo baru apabila terdapat drift lintas perangkat (mis. dua perangkat
     * sama-sama mencatat kasbon saat offline, atau satu perangkat melunasi/menghapus nota kasbon
     * sementara dokumen `pelanggan` perangkat lain menang LWW), atau `null` jika saldo tercatat
     * sudah konsisten maupun merupakan saldo kasbon awal manual tanpa riwayat nota/log.
     */
    fun computeDerivedCustomerKasbon(
        pelanggan: Pelanggan,
        allCustomerTransactions: List<Transaksi>,
        customerLogs: List<KasbonLog>
    ): Double? {
        if (KaryawanScopeHelper.isSoftDeletedPelanggan(pelanggan)) return null

        var unpaidTotal = 0.0
        var hasSettledNote = false
        var hasDeletedKasbonNote = false
        for (tx in allCustomerTransactions) {
            if (KaryawanScopeHelper.isDeletedTransaksi(tx)) {
                if (tx.sisaKasbon > 0L) {
                    hasDeletedKasbonNote = true
                }
                continue
            }
            if (tx.status.equals("Kasbon", ignoreCase = true)) {
                val rem = tx.remainingKasbonAmount()
                if (rem.isFinite() && rem > 0.0) {
                    unpaidTotal += rem
                }
            } else if (tx.status.equals("Lunas", ignoreCase = true) &&
                tx.tanggalBayar != null &&
                tx.tanggalBayar != tx.tanggal
            ) {
                hasSettledNote = true
            }
        }

        val hasLogs = customerLogs.any { it.jumlah_bayar.isFinite() && it.jumlah_bayar > KASBON_EPSILON }
        val unallocatedLegacyPaid = computeUnallocatedLegacyLogTotal(customerLogs)
        val isCorrupted = !pelanggan.sisa_kasbon.isFinite() ||
            pelanggan.sisa_kasbon < -KASBON_EPSILON
        val recorded = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0

        val shouldRefreshToUnpaid = isCorrupted ||
            (unpaidTotal > recorded + KASBON_EPSILON &&
                unallocatedLegacyPaid <= KASBON_EPSILON) ||
            (recorded > unpaidTotal + KASBON_EPSILON &&
                (hasSettledNote || hasLogs || hasDeletedKasbonNote || unpaidTotal > KASBON_EPSILON))

        if (!shouldRefreshToUnpaid) return null
        val target = if (unpaidTotal < KASBON_EPSILON) 0.0 else unpaidTotal
        if (!isCorrupted && abs(target - recorded) <= KASBON_EPSILON) return null
        return target
    }
}
