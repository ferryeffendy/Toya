package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Transaksi
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonPaymentBreakdown
import com.example.util.KasbonReconcileHelper
import com.example.util.PaymentMethodHelper
import com.example.util.PelangganAuditHelper
import com.example.util.SyncCollections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

internal class PelangganKasbonRepositoryDelegate(
    private val db: AppDatabase,
    private val notifyLocalMutation: () -> Unit
) {
    suspend fun insertPelanggan(pelanggan: Pelanggan): Long {
        val now = System.currentTimeMillis()
        val entity = pelanggan.copy(updatedAt = now)
        val id = db.withTransaction {
            val insertedId = db.pelangganDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, entity.syncId, now)
            insertedId
        }
        notifyLocalMutation()
        return id
    }

    suspend fun updatePelanggan(pelanggan: Pelanggan) {
        db.withTransaction {
            val existing = db.pelangganDao().getById(pelanggan.id)
            val now = RepositorySyncSupport.monotonicNow(pelanggan.updatedAt, existing?.updatedAt ?: 0L)
            val entity = pelanggan.copy(updatedAt = now)
            db.pelangganDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, entity.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun deletePelanggan(pelanggan: Pelanggan): Boolean {
        var softDeleted = false
        db.withTransaction {
            val latest = db.pelangganDao().getById(pelanggan.id) ?: pelanggan
            val unpaidTxs = db.transaksiDao().getUnpaidByPelanggan(latest.id)
                .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            if (latest.sisa_kasbon > 0.0 || unpaidTxs.isNotEmpty()) {
                return@withTransaction
            }
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(latest)) {
                softDeleted = true
                return@withTransaction
            }
            val now = RepositorySyncSupport.monotonicNow(pelanggan.updatedAt, latest.updatedAt)
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(latest.alamat)
            val updated = latest.copy(
                alamat = cleanAlamat,
                isDeleted = true,
                deletedBy = "Pemilik",
                updatedAt = now
            )
            db.pelangganDao().update(updated)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updated.syncId, now)
            softDeleted = true
        }
        if (softDeleted) notifyLocalMutation()
        return softDeleted
    }

    suspend fun permanentlyDeletePelanggan(pelanggan: Pelanggan) {
        var deleted = false
        db.withTransaction {
            val latest = db.pelangganDao().getById(pelanggan.id) ?: pelanggan
            val unpaidTxs = db.transaksiDao().getUnpaidByPelanggan(latest.id)
                .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            if (latest.sisa_kasbon > 0.0 || unpaidTxs.isNotEmpty()) {
                return@withTransaction
            }
            val now = RepositorySyncSupport.monotonicNow(pelanggan.updatedAt, latest.updatedAt)
            if (db.transaksiDao().countByPelanggan(latest.id) > 0) {
                if (!KaryawanScopeHelper.isSoftDeletedPelanggan(latest)) {
                    val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(latest.alamat)
                    db.pelangganDao().update(
                        latest.copy(
                            alamat = cleanAlamat,
                            isDeleted = true,
                            deletedBy = "Pemilik",
                            updatedAt = now
                        )
                    )
                }
            } else {
                db.pelangganDao().delete(latest)
            }
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.PELANGGAN, latest.syncId, now)
            deleted = true
        }
        if (deleted) notifyLocalMutation()
    }

    suspend fun softDeletePelangganByKaryawan(pelanggan: Pelanggan, karyawanName: String): Boolean {
        var softDeleted = false
        db.withTransaction {
            val latest = db.pelangganDao().getById(pelanggan.id) ?: pelanggan
            val unpaidTxs = db.transaksiDao().getUnpaidByPelanggan(latest.id)
                .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            if (latest.sisa_kasbon > 0.0 || unpaidTxs.isNotEmpty()) {
                return@withTransaction
            }
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(latest)) {
                softDeleted = true
                return@withTransaction
            }
            val now = RepositorySyncSupport.monotonicNow(pelanggan.updatedAt, latest.updatedAt)
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(latest.alamat)
            val updated = latest.copy(
                alamat = cleanAlamat,
                isDeleted = true,
                deletedBy = karyawanName.trim().ifBlank { "Karyawan" },
                updatedAt = now
            )
            db.pelangganDao().update(updated)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updated.syncId, now)
            softDeleted = true
        }
        if (softDeleted) notifyLocalMutation()
        return softDeleted
    }

    suspend fun restorePelanggan(pelanggan: Pelanggan) {
        var restored = false
        db.withTransaction {
            val latest = db.pelangganDao().getById(pelanggan.id) ?: pelanggan
            if (!KaryawanScopeHelper.isSoftDeletedPelanggan(latest)) return@withTransaction
            val now = RepositorySyncSupport.monotonicNow(pelanggan.updatedAt, latest.updatedAt)
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(latest.alamat)
            val updated = latest.copy(
                alamat = cleanAlamat,
                isDeleted = false,
                deletedBy = null,
                updatedAt = now
            )
            db.pelangganDao().update(updated)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updated.syncId, now)
            restored = true
        }
        if (restored) notifyLocalMutation()
    }

    suspend fun getPelangganById(id: Int): Pelanggan? = db.pelangganDao().getById(id)

    private suspend fun allocatePaymentToUnpaidNotesFifo(
        unpaidNotes: List<Transaksi>,
        amountToSettle: Long,
        metodeBayar: String,
        now: Long
    ): List<Triple<Int, String, Long>> {
        if (amountToSettle <= 0L || unpaidNotes.isEmpty()) return emptyList()
        var remainingPayment = amountToSettle
        val cleanMetode = metodeBayar.trim().ifBlank { "Cash" }
        val allocations = mutableListOf<Triple<Int, String, Long>>()

        val sortedNotes = unpaidNotes
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            .sortedWith(compareBy<Transaksi> { it.tanggal }.thenBy { it.id })

        for (tx in sortedNotes) {
            val txNow = RepositorySyncSupport.monotonicNow(now, tx.updatedAt)
            val txTotalLong = RepositorySyncSupport.safeRupiahToLong(tx.total_harga)
            val noteRemaining = RepositorySyncSupport.safeRupiahToLong(tx.remainingKasbonAmount())
            if (noteRemaining <= 0L) {
                val fixedTx = tx.copy(
                    status = "Lunas",
                    metode_bayar = tx.metode_bayar.takeIf { it.isNotBlank() && it != "-" } ?: cleanMetode,
                    uangMuka = tx.uangMuka.coerceIn(0L, txTotalLong),
                    sisaKasbon = 0L,
                    tanggalBayar = tx.tanggalBayar ?: txNow,
                    updatedAt = txNow
                )
                db.transaksiDao().update(fixedTx)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, fixedTx.syncId, txNow)
                continue
            }

            if (remainingPayment <= 0L) break

            if (remainingPayment >= noteRemaining) {
                remainingPayment -= noteRemaining
                val settledTx = tx.copy(
                    status = "Lunas",
                    metode_bayar = cleanMetode,
                    uangMuka = txTotalLong,
                    sisaKasbon = 0L,
                    tanggalBayar = txNow,
                    updatedAt = txNow
                )
                db.transaksiDao().update(settledTx)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, settledTx.syncId, txNow)
                allocations.add(Triple(tx.id, tx.syncId, noteRemaining))
            } else {
                val allocatedNow = remainingPayment
                val newNoteSisa = (noteRemaining - allocatedNow).coerceAtLeast(0L)
                val newNoteDp = (txTotalLong - newNoteSisa).coerceAtLeast(0L)
                remainingPayment = 0L
                val preservedPartialMetode = if (PaymentMethodHelper.isPartialPayment(tx.metode_bayar)) {
                    PaymentMethodHelper.formatPartialStorageValue(tx.metode_bayar)
                } else {
                    PaymentMethodHelper.PARTIAL_PREFIX
                }
                val partialTx = tx.copy(
                    status = "Kasbon",
                    metode_bayar = preservedPartialMetode,
                    uangMuka = newNoteDp,
                    sisaKasbon = newNoteSisa,
                    tanggalBayar = null,
                    updatedAt = txNow
                )
                db.transaksiDao().update(partialTx)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, partialTx.syncId, txNow)
                allocations.add(Triple(tx.id, tx.syncId, allocatedNow))
            }
        }
        return allocations
    }

    suspend fun reconcileKasbonDiscrepancies(): Int = withContext(Dispatchers.IO) {
        var reconciledCustomers = 0
        db.withTransaction {
            val allCustomers = db.pelangganDao().getAllOnce()
            val allTxs = db.transaksiDao().getAllOnce()
                .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            val allUnpaidNotes = allTxs.filter { it.status.equals("Kasbon", ignoreCase = true) }
            val unpaidByCustomer = allUnpaidNotes.groupBy { it.id_pelanggan }
            val allTxsByCustomer = allTxs.groupBy { it.id_pelanggan }
            val allLogsByCustomer = db.kasbonLogDao().getAllOnce().groupBy { it.id_pelanggan }

            for (pelanggan in allCustomers) {
                if (KaryawanScopeHelper.isSoftDeletedPelanggan(pelanggan)) continue
                val custUnpaid = unpaidByCustomer[pelanggan.id].orEmpty()
                val unpaidTotal = custUnpaid.sumOf {
                    val rem = it.remainingKasbonAmount()
                    if (rem.isFinite() && rem > 0.0) rem else 0.0
                }
                val isCorruptedKasbon = !pelanggan.sisa_kasbon.isFinite() ||
                    pelanggan.sisa_kasbon < -KasbonReconcileHelper.KASBON_EPSILON
                val rawTarget = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon else 0.0
                val targetKasbon = rawTarget.coerceAtLeast(0.0)

                if (isCorruptedKasbon) {
                    val now = RepositorySyncSupport.monotonicNow(
                        pelanggan.updatedAt,
                        allTxsByCustomer[pelanggan.id]?.maxOfOrNull { it.updatedAt } ?: 0L
                    )
                    val updatedPelanggan = pelanggan.copy(
                        sisa_kasbon = unpaidTotal.coerceAtLeast(0.0),
                        updatedAt = now
                    )
                    db.pelangganDao().update(updatedPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
                    reconciledCustomers++
                } else if (unpaidTotal > targetKasbon + KasbonReconcileHelper.KASBON_EPSILON && custUnpaid.isNotEmpty()) {
                    val customerLogs = allLogsByCustomer[pelanggan.id].orEmpty()
                    val unallocatedLegacyPaid = KasbonReconcileHelper.computeUnallocatedLegacyLogTotal(customerLogs)
                    val verifiedSettleDouble = minOf(unpaidTotal - targetKasbon, unallocatedLegacyPaid).coerceAtLeast(0.0)
                    val verifiedSettleLong = RepositorySyncSupport.safeRupiahToLong(verifiedSettleDouble)
                    val now = RepositorySyncSupport.monotonicNow(
                        pelanggan.updatedAt,
                        custUnpaid.maxOfOrNull { it.updatedAt } ?: 0L
                    )
                    var customerChanged = false
                    var actualSettledDouble = 0.0
                    if (verifiedSettleLong > 0L) {
                        val latestPaymentMethod = customerLogs
                            .filter { it.jumlah_bayar.isFinite() && it.jumlah_bayar > 0.0 }
                            .maxByOrNull { it.tanggal }
                            ?.metode_bayar
                            ?.takeIf { it.isNotBlank() && !it.equals("Kasbon", ignoreCase = true) }
                            ?: "Cash"
                        val settledAllocations = allocatePaymentToUnpaidNotesFifo(
                            unpaidNotes = custUnpaid,
                            amountToSettle = verifiedSettleLong,
                            metodeBayar = latestPaymentMethod,
                            now = now
                        )
                        if (settledAllocations.isNotEmpty()) {
                            actualSettledDouble = settledAllocations.sumOf { it.third.toDouble() }
                            customerChanged = true
                        }
                    }
                    val remainingUnpaidAfter = (unpaidTotal - actualSettledDouble).coerceAtLeast(0.0)
                    if (abs(remainingUnpaidAfter - targetKasbon) > KasbonReconcileHelper.KASBON_EPSILON) {
                        val pelangganNow = RepositorySyncSupport.monotonicNow(now, pelanggan.updatedAt)
                        val updatedPelanggan = pelanggan.copy(
                            sisa_kasbon = remainingUnpaidAfter,
                            updatedAt = pelangganNow
                        )
                        db.pelangganDao().update(updatedPelanggan)
                        RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, pelangganNow)
                        customerChanged = true
                    }
                    if (customerChanged) {
                        reconciledCustomers++
                    }
                } else if (targetKasbon > unpaidTotal + KasbonReconcileHelper.KASBON_EPSILON) {
                    val hasKasbonPaymentHistory = allLogsByCustomer[pelanggan.id].orEmpty().any {
                        it.jumlah_bayar.isFinite() && it.jumlah_bayar > 0.0
                    }
                    val hasSettledNotes = allTxsByCustomer[pelanggan.id].orEmpty().any {
                        it.status.equals("Lunas", ignoreCase = true) && it.tanggalBayar != null && it.tanggalBayar != it.tanggal
                    }
                    if (hasKasbonPaymentHistory || hasSettledNotes || custUnpaid.isNotEmpty()) {
                        val now = RepositorySyncSupport.monotonicNow(
                            pelanggan.updatedAt,
                            allTxsByCustomer[pelanggan.id]?.maxOfOrNull { it.updatedAt } ?: 0L
                        )
                        val updatedPelanggan = pelanggan.copy(
                            sisa_kasbon = unpaidTotal.coerceAtLeast(0.0),
                            updatedAt = now
                        )
                        db.pelangganDao().update(updatedPelanggan)
                        RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
                        reconciledCustomers++
                    }
                }
            }
        }
        if (reconciledCustomers > 0) {
            notifyLocalMutation()
        }
        reconciledCustomers
    }

    suspend fun bayarKasbonPelanggan(
        pelangganId: Int,
        nominalBayar: Double,
        metodeBayar: String
    ): KasbonPaymentBreakdown? {
        if (!nominalBayar.isFinite() || nominalBayar <= 0.0) return null
        val cleanMetode = metodeBayar.trim().ifBlank { "Cash" }
        var resultBreakdown: KasbonPaymentBreakdown? = null
        db.withTransaction {
            val pelanggan = db.pelangganDao().getById(pelangganId) ?: return@withTransaction
            val unpaidNotes = db.transaksiDao().getUnpaidByPelanggan(pelangganId)
                .filter { !KaryawanScopeHelper.isDeletedTransaksi(it) }
            val now = RepositorySyncSupport.monotonicNow(
                pelanggan.updatedAt,
                unpaidNotes.maxOfOrNull { it.updatedAt } ?: 0L
            )
            val customerLogs = db.kasbonLogDao().getByPelangganIdOnce(pelangganId)
            val unallocatedLegacyPaid = KasbonReconcileHelper.computeUnallocatedLegacyLogTotal(customerLogs)
            val unpaidTotal = unpaidNotes.sumOf { it.remainingKasbonAmount() }

            val safePelangganKasbon = if (pelanggan.sisa_kasbon.isFinite()) {
                pelanggan.sisa_kasbon.coerceAtLeast(0.0)
            } else {
                0.0
            }
            val verifiedPriorDiscrepancy = if (unpaidTotal > safePelangganKasbon + KasbonReconcileHelper.KASBON_EPSILON) {
                minOf(unpaidTotal - safePelangganKasbon, unallocatedLegacyPaid).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val effectiveUnpaidAfterLegacy = (unpaidTotal - verifiedPriorDiscrepancy).coerceAtLeast(0.0)
            val currentKasbon = if (unpaidTotal > KasbonReconcileHelper.KASBON_EPSILON) {
                maxOf(safePelangganKasbon, effectiveUnpaidAfterLegacy)
            } else {
                safePelangganKasbon
            }
            if (currentKasbon <= 0.0) return@withTransaction
            val breakdown = PelangganAuditHelper.calculateKasbonPaymentBreakdown(
                sisaKasbon = currentKasbon,
                inputNominal = nominalBayar
            )
            val effectiveBayar = breakdown.effectivePaid
            if (effectiveBayar <= 0.0) return@withTransaction
            val kembalian = breakdown.kembalian
            val newKasbon = if (breakdown.remainingAfterPay < KasbonReconcileHelper.KASBON_EPSILON) {
                0.0
            } else {
                breakdown.remainingAfterPay
            }

            val priorDiscrepancy = RepositorySyncSupport.safeRupiahToLong(verifiedPriorDiscrepancy)
            val totalToAllocateOnNotes = priorDiscrepancy + RepositorySyncSupport.safeRupiahToLong(effectiveBayar)
            val noteAllocations = allocatePaymentToUnpaidNotesFifo(
                unpaidNotes = unpaidNotes,
                amountToSettle = totalToAllocateOnNotes,
                metodeBayar = cleanMetode,
                now = now
            )

            val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
            db.pelangganDao().update(updatedPelanggan)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)

            val noteSummary = when {
                noteAllocations.isEmpty() -> ""
                noteAllocations.size == 1 -> " • Nota #${noteAllocations.first().first}"
                else -> " • Nota " + noteAllocations.joinToString(", ") { (noteId, _, allocatedAmt) ->
                    "#$noteId (${FormatUtils.formatRupiah(allocatedAmt.toDouble())})"
                }
            }
            val transaksiSyncIdsStr = noteAllocations
                .filter { (_, txSyncId, _) -> txSyncId.isNotBlank() }
                .joinToString(",") { (_, txSyncId, allocatedAmt) -> "$txSyncId:$allocatedAmt" }
                .take(1000)
            val kembalianSummary = if (kembalian > 0.0) {
                " (Diterima ${FormatUtils.formatRupiah(nominalBayar)}, Kembalian ${FormatUtils.formatRupiah(kembalian)})"
            } else {
                ""
            }
            val log = KasbonLog(
                id_pelanggan = pelangganId,
                tanggal = System.currentTimeMillis(),
                jumlah_bayar = effectiveBayar,
                sisa_kasbon_sebelum = currentKasbon,
                sisa_kasbon_sesudah = newKasbon,
                metode_bayar = cleanMetode,
                catatan = "Pelunasan Kasbon ($cleanMetode)$kembalianSummary$noteSummary".take(300),
                updatedAt = now,
                transaksiSyncIds = transaksiSyncIdsStr
            )
            db.kasbonLogDao().insert(log)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.KASBON_LOGS, log.syncId, now)
            resultBreakdown = breakdown
        }
        if (resultBreakdown != null) notifyLocalMutation()
        return resultBreakdown
    }
}
