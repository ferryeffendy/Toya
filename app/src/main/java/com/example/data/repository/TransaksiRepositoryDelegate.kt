package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Transaksi
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonLogAdjustment
import com.example.util.KasbonReconcileHelper
import com.example.util.KomisiCalculator
import com.example.util.LaporanFinanceCalculator
import com.example.util.PaymentMethodHelper
import com.example.util.SyncCollections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class TransaksiRepositoryDelegate(
    private val db: AppDatabase,
    private val notifyLocalMutation: () -> Unit
) {
    suspend fun recordTransaksi(
        tanggal: Long,
        idPelanggan: Int,
        idKurir: Int?,
        idProduk: Int?,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        status: String,
        uangMuka: Long,
        sisaKasbon: Long
    ): Long = withContext(Dispatchers.IO) {
        val safeJumlah = jumlah.coerceAtLeast(1)
        val safeHarga = if (hargaSatuan.isFinite()) hargaSatuan.coerceAtLeast(0.0) else 0.0
        val safeUangMukaInput = uangMuka.coerceAtLeast(0L)
        val totalBelanja = (safeJumlah * safeHarga).let { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 }
        val totalBelanjaLong = RepositorySyncSupport.safeRupiahToLong(totalBelanja)

        val txId = db.withTransaction {
            val now = System.currentTimeMillis()
            val kurir = idKurir?.let { db.kurirDao().getById(it) }
            val breakdown = KomisiCalculator.calculateTransactionCommission(kurir, safeJumlah)
            val totalKomisi = breakdown.totalKomisi.coerceIn(0.0, totalBelanja)

            val isBayarSebagian = PaymentMethodHelper.isPartialPayment(metodeBayar)
            val dpChannel = PaymentMethodHelper.extractChannel(metodeBayar)
            val isFullPaidByDp = isBayarSebagian && safeUangMukaInput >= totalBelanjaLong
            val statusVal = when {
                isFullPaidByDp -> "Lunas"
                isBayarSebagian -> "Kasbon"
                else -> status
            }
            val metodeVal = when {
                isFullPaidByDp -> dpChannel
                isBayarSebagian -> PaymentMethodHelper.formatPartialStorageValue(dpChannel)
                statusVal.equals("Kasbon", ignoreCase = true) -> "-"
                else -> metodeBayar.ifBlank { "Cash" }
            }
            val uangMukaVal = when {
                isFullPaidByDp -> totalBelanjaLong
                isBayarSebagian -> safeUangMukaInput.coerceIn(0L, totalBelanjaLong)
                else -> 0L
            }
            val sisaKasbonVal = when {
                isFullPaidByDp -> 0L
                isBayarSebagian -> (totalBelanjaLong - uangMukaVal).coerceAtLeast(0L)
                statusVal.equals("Kasbon", ignoreCase = true) -> totalBelanjaLong
                else -> 0L
            }
            val tanggalBayarVal = if (statusVal.equals("Lunas", ignoreCase = true)) tanggal else null

            val transaksi = Transaksi(
                tanggal = tanggal,
                id_pelanggan = idPelanggan,
                id_kurir = idKurir,
                id_produk = idProduk,
                jumlah = safeJumlah,
                harga_satuan = safeHarga,
                total_harga = totalBelanja,
                total_komisi = totalKomisi,
                metode_bayar = metodeVal,
                status = statusVal,
                uangMuka = uangMukaVal,
                sisaKasbon = sisaKasbonVal,
                tanggalBayar = tanggalBayarVal,
                updatedAt = now
            )
            val insertedTxId = db.transaksiDao().insert(transaksi)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, transaksi.syncId, now)

            if (statusVal.equals("Kasbon", ignoreCase = true) && sisaKasbonVal > 0) {
                val pelanggan = db.pelangganDao().getById(idPelanggan)
                if (pelanggan != null) {
                    val pelangganNow = RepositorySyncSupport.monotonicNow(now, pelanggan.updatedAt)
                    val oldKasbon = if (pelanggan.sisa_kasbon.isFinite()) {
                        pelanggan.sisa_kasbon.coerceAtLeast(0.0)
                    } else {
                        0.0
                    }
                    val newKasbon = oldKasbon + sisaKasbonVal.toDouble()
                    val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = pelangganNow)
                    db.pelangganDao().update(updatedPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, pelangganNow)
                }
            }
            insertedTxId
        }
        notifyLocalMutation()
        txId
    }

    suspend fun ensureGeneralCustomer(): Pelanggan {
        val now = System.currentTimeMillis()
        var createdDefaultCustomer = false
        val defaultPelanggan = db.pelangganDao().getBySyncId("pelanggan_umum_tunai")
            ?: db.withTransaction {
                val entity = Pelanggan(
                    nama = "Umum / Tunai",
                    alamat = "-",
                    no_hp = "-",
                    updatedAt = now,
                    syncId = "pelanggan_umum_tunai"
                )
                val insertedId = db.pelangganDao().insert(entity)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, entity.syncId, now)
                createdDefaultCustomer = true
                entity.copy(id = insertedId.toInt())
            }

        if (createdDefaultCustomer) {
            notifyLocalMutation()
        }
        return defaultPelanggan
    }

    suspend fun createFastCashTransaksi(
        idProduk: Int,
        jumlah: Int,
        idKurir: Int? = null
    ) {
        val produk = db.produkDao().getById(idProduk) ?: return
        val now = System.currentTimeMillis()
        val defaultPelanggan = ensureGeneralCustomer()

        recordTransaksi(
            tanggal = now,
            idPelanggan = defaultPelanggan.id,
            idKurir = idKurir,
            idProduk = produk.id,
            jumlah = jumlah,
            hargaSatuan = produk.harga,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L,
            sisaKasbon = 0L
        )
    }

    suspend fun markTransaksiLunas(transaksiId: Int, metodeBayar: String = "Cash") {
        val cleanMetode = metodeBayar.trim().ifBlank { "Cash" }
        var changed = false
        db.withTransaction {
            val detail = db.transaksiDao().getDetailById(transaksiId) ?: return@withTransaction
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx)) return@withTransaction
            if (tx.status.equals("Lunas", ignoreCase = true)) return@withTransaction

            val sisa = tx.remainingKasbonAmount()
            val pelanggan = db.pelangganDao().getById(tx.id_pelanggan)
            val now = RepositorySyncSupport.monotonicNow(tx.updatedAt, pelanggan?.updatedAt ?: 0L)
            if (pelanggan != null && sisa > 0) {
                val oldKasbon = if (pelanggan.sisa_kasbon.isFinite()) {
                    pelanggan.sisa_kasbon.coerceAtLeast(0.0)
                } else {
                    0.0
                }
                val rawNewKasbon = (oldKasbon - sisa).coerceAtLeast(0.0)
                val newKasbon = if (rawNewKasbon < KasbonReconcileHelper.KASBON_EPSILON) 0.0 else rawNewKasbon
                val loggedBayar = (oldKasbon - newKasbon).coerceAtLeast(0.0)
                val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                db.pelangganDao().update(updatedPelanggan)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)

                if (loggedBayar > 0.0) {
                    val syncIdAllocation = if (tx.syncId.isNotBlank()) {
                        "${tx.syncId}:${RepositorySyncSupport.safeRupiahToLong(loggedBayar)}".take(1000)
                    } else {
                        ""
                    }
                    val log = KasbonLog(
                        id_pelanggan = pelanggan.id,
                        tanggal = System.currentTimeMillis(),
                        jumlah_bayar = loggedBayar,
                        sisa_kasbon_sebelum = oldKasbon,
                        sisa_kasbon_sesudah = newKasbon,
                        metode_bayar = cleanMetode,
                        catatan = "Pelunasan Nota #${tx.id} ($cleanMetode)",
                        updatedAt = now,
                        transaksiSyncIds = syncIdAllocation
                    )
                    db.kasbonLogDao().insert(log)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.KASBON_LOGS, log.syncId, now)
                }
            }

            val updatedTx = tx.copy(
                status = "Lunas",
                metode_bayar = cleanMetode,
                uangMuka = RepositorySyncSupport.safeRupiahToLong(tx.total_harga),
                sisaKasbon = 0L,
                tanggalBayar = now,
                updatedAt = now
            )
            db.transaksiDao().update(updatedTx)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, updatedTx.syncId, now)
            changed = true
        }
        if (changed) notifyLocalMutation()
    }

    suspend fun softDeleteTransaksiByKaryawan(transaksi: Transaksi, karyawanName: String) {
        var changed = false
        db.withTransaction {
            val latest = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(latest)) return@withTransaction

            val pelanggan = db.pelangganDao().getById(latest.id_pelanggan)
            val now = RepositorySyncSupport.monotonicNow(transaksi.updatedAt, latest.updatedAt, pelanggan?.updatedAt ?: 0L)

            val preservedSisa = if (latest.status.equals("Kasbon", ignoreCase = true)) {
                val deduct = latest.remainingKasbonAmount()
                if (deduct > 0.0 && pelanggan != null) {
                    val safeCurrent = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                    val rawNewKasbon = (safeCurrent - deduct).coerceAtLeast(0.0)
                    val newKasbon = if (rawNewKasbon < KasbonReconcileHelper.KASBON_EPSILON) 0.0 else rawNewKasbon
                    val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                    db.pelangganDao().update(updatedPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
                }
                RepositorySyncSupport.safeRupiahToLong(deduct)
            } else {
                latest.sisaKasbon
            }

            val softDeletedTx = latest.copy(
                status = KaryawanScopeHelper.STATUS_DIHAPUS,
                sisaKasbon = preservedSisa,
                isDeleted = true,
                deletedBy = karyawanName.trim().ifBlank { "Karyawan" },
                updatedAt = now
            )
            db.transaksiDao().update(softDeletedTx)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, softDeletedTx.syncId, now)
            changed = true
        }
        if (changed) notifyLocalMutation()
    }

    suspend fun restoreTransaksi(transaksi: Transaksi) {
        var changed = false
        db.withTransaction {
            val latest = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            if (!KaryawanScopeHelper.isDeletedTransaksi(latest)) return@withTransaction

            val pelanggan = db.pelangganDao().getById(latest.id_pelanggan)
            val now = RepositorySyncSupport.monotonicNow(transaksi.updatedAt, latest.updatedAt, pelanggan?.updatedAt ?: 0L)

            val kurir = latest.id_kurir?.let { db.kurirDao().getById(it) }
            val breakdown = KomisiCalculator.calculateTransactionCommission(kurir, latest.jumlah)

            val (statusStr, metodeStr, dpLong, sisaLong) = if (latest.metode_bayar.startsWith("DEL:")) {
                val decoded = KaryawanScopeHelper.decodeRestoredTransaksiPayment(latest)
                DecodedRestorePayment(decoded.status, decoded.metodeBayar, decoded.uangMuka, decoded.sisaKasbon)
            } else {
                val sisa = latest.sisaKasbon
                val dp = latest.uangMuka
                val total = RepositorySyncSupport.safeRupiahToLong(latest.total_harga)
                val isKasbon = sisa > 0L ||
                    latest.metode_bayar == "-" ||
                    latest.metode_bayar.equals("Kasbon", ignoreCase = true) ||
                    (PaymentMethodHelper.isPartialPayment(latest.metode_bayar) && dp < total)
                val st = if (isKasbon) "Kasbon" else "Lunas"
                val finalSisa = if (isKasbon && sisa == 0L) (total - dp).coerceAtLeast(0L) else sisa
                val finalMetode = when {
                    isKasbon && dp > 0L -> if (PaymentMethodHelper.isPartialPayment(latest.metode_bayar)) {
                        PaymentMethodHelper.formatPartialStorageValue(latest.metode_bayar)
                    } else {
                        PaymentMethodHelper.PARTIAL_PREFIX
                    }
                    isKasbon -> "-"
                    latest.metode_bayar.isBlank() || latest.metode_bayar == "-" -> "Cash"
                    else -> latest.metode_bayar
                }
                DecodedRestorePayment(st, finalMetode, dp, finalSisa)
            }

            val restoredTanggalBayar = if (statusStr.equals("Lunas", ignoreCase = true)) {
                latest.tanggalBayar ?: latest.tanggal
            } else {
                null
            }
            val safeTotalHarga = if (latest.total_harga.isFinite()) latest.total_harga.coerceAtLeast(0.0) else 0.0
            val restoredKomisi = (if (latest.total_komisi > 0.0) latest.total_komisi else breakdown.totalKomisi)
                .coerceIn(0.0, safeTotalHarga)

            val restoredTx = latest.copy(
                status = statusStr,
                metode_bayar = metodeStr,
                uangMuka = dpLong,
                sisaKasbon = sisaLong,
                tanggalBayar = restoredTanggalBayar,
                isDeleted = false,
                deletedBy = null,
                total_komisi = restoredKomisi,
                updatedAt = now
            )
            db.transaksiDao().update(restoredTx)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, restoredTx.syncId, now)

            if (statusStr.equals("Kasbon", ignoreCase = true) && sisaLong > 0L && pelanggan != null) {
                val safeCurrent = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                val newKasbon = safeCurrent + sisaLong.toDouble()
                val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                db.pelangganDao().update(updatedPelanggan)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
            }
            changed = true
        }
        if (changed) notifyLocalMutation()
    }

    suspend fun deleteTransaksi(transaksi: Transaksi, deletedByName: String = "Pemilik") {
        var changed = false
        db.withTransaction {
            val latest = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(latest)) return@withTransaction

            val pelanggan = db.pelangganDao().getById(latest.id_pelanggan)
            val now = RepositorySyncSupport.monotonicNow(transaksi.updatedAt, latest.updatedAt, pelanggan?.updatedAt ?: 0L)

            val preservedSisa = if (latest.status.equals("Kasbon", ignoreCase = true)) {
                val deduct = latest.remainingKasbonAmount()
                if (deduct > 0.0 && pelanggan != null) {
                    val safeCurrent = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                    val rawNewKasbon = (safeCurrent - deduct).coerceAtLeast(0.0)
                    val newKasbon = if (rawNewKasbon < KasbonReconcileHelper.KASBON_EPSILON) 0.0 else rawNewKasbon
                    val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                    db.pelangganDao().update(updatedPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
                }
                RepositorySyncSupport.safeRupiahToLong(deduct)
            } else {
                latest.sisaKasbon
            }

            val softDeletedTx = latest.copy(
                status = KaryawanScopeHelper.STATUS_DIHAPUS,
                sisaKasbon = preservedSisa,
                isDeleted = true,
                deletedBy = deletedByName.trim().ifBlank { "Pemilik" },
                updatedAt = now
            )
            db.transaksiDao().update(softDeletedTx)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, softDeletedTx.syncId, now)
            changed = true
        }
        if (changed) notifyLocalMutation()
    }

    suspend fun permanentDeleteTransaksi(transaksi: Transaksi) {
        db.withTransaction {
            val latest = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            val pelanggan = db.pelangganDao().getById(latest.id_pelanggan)
            val now = RepositorySyncSupport.monotonicNow(transaksi.updatedAt, latest.updatedAt, pelanggan?.updatedAt ?: 0L)
            if (!KaryawanScopeHelper.isDeletedTransaksi(latest) && latest.status.equals("Kasbon", ignoreCase = true)) {
                val deduct = latest.remainingKasbonAmount()
                if (deduct > 0.0 && pelanggan != null) {
                    val safeCurrent = if (pelanggan.sisa_kasbon.isFinite()) pelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                    val rawNewKasbon = (safeCurrent - deduct).coerceAtLeast(0.0)
                    val newKasbon = if (rawNewKasbon < KasbonReconcileHelper.KASBON_EPSILON) 0.0 else rawNewKasbon
                    val updatedPelanggan = pelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                    db.pelangganDao().update(updatedPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedPelanggan.syncId, now)
                }
            }
            detachTransactionFromCustomerKasbonLogs(latest.id_pelanggan, latest, now)
            db.transaksiDao().delete(latest)
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.TRANSAKSI, latest.syncId, now)
        }
        notifyLocalMutation()
    }

    private suspend fun detachTransactionFromCustomerKasbonLogs(
        pelangganId: Int,
        tx: Transaksi,
        now: Long
    ) {
        val customerLogs = db.kasbonLogDao().getByPelangganIdOnce(pelangganId)
        for (log in customerLogs) {
            when (val adjustment = KasbonReconcileHelper.detachTransactionFromKasbonLog(log, tx, now)) {
                KasbonLogAdjustment.Unchanged -> Unit
                KasbonLogAdjustment.Delete -> {
                    db.kasbonLogDao().deleteBySyncId(log.syncId)
                    RepositorySyncSupport.enqueueDelete(db, SyncCollections.KASBON_LOGS, log.syncId, now)
                }
                is KasbonLogAdjustment.Update -> {
                    db.kasbonLogDao().update(adjustment.updated)
                    RepositorySyncSupport.enqueueUpsert(
                        db,
                        SyncCollections.KASBON_LOGS,
                        adjustment.updated.syncId,
                        adjustment.updated.updatedAt
                    )
                }
            }
        }
    }

    private suspend fun trimCustomerKasbonLogsForTx(
        pelangganId: Int,
        tx: Transaksi,
        excessAmount: Double,
        now: Long
    ) {
        if (!excessAmount.isFinite() || excessAmount <= KasbonReconcileHelper.KASBON_EPSILON) return
        var remainingToTrim = excessAmount
        val customerLogs = db.kasbonLogDao().getByPelangganIdOnce(pelangganId)
            .sortedWith(compareByDescending<KasbonLog> { it.tanggal }.thenByDescending { it.id })
        for (log in customerLogs) {
            if (remainingToTrim <= KasbonReconcileHelper.KASBON_EPSILON) break
            val (adjustment, actualTrimmed) = KasbonReconcileHelper.trimTransactionAllocationFromKasbonLog(
                log = log,
                tx = tx,
                trimAmount = remainingToTrim,
                now = now
            )
            when (adjustment) {
                KasbonLogAdjustment.Unchanged -> Unit
                KasbonLogAdjustment.Delete -> {
                    db.kasbonLogDao().deleteBySyncId(log.syncId)
                    RepositorySyncSupport.enqueueDelete(db, SyncCollections.KASBON_LOGS, log.syncId, now)
                    remainingToTrim = (remainingToTrim - actualTrimmed).coerceAtLeast(0.0)
                }
                is KasbonLogAdjustment.Update -> {
                    db.kasbonLogDao().update(adjustment.updated)
                    RepositorySyncSupport.enqueueUpsert(
                        db,
                        SyncCollections.KASBON_LOGS,
                        adjustment.updated.syncId,
                        adjustment.updated.updatedAt
                    )
                    remainingToTrim = (remainingToTrim - actualTrimmed).coerceAtLeast(0.0)
                }
            }
        }
    }

    suspend fun updateTransaksi(
        id: Int,
        tanggal: Long,
        idPelanggan: Int,
        idKurir: Int?,
        idProduk: Int?,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        status: String,
        uangMuka: Long,
        preserveExistingCommission: Boolean = false
    ) {
        var changed = false
        db.withTransaction {
            val oldDetail = db.transaksiDao().getDetailById(id) ?: return@withTransaction
            val oldTx = oldDetail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(oldTx)) return@withTransaction
            val oldPelanggan = db.pelangganDao().getById(oldTx.id_pelanggan)
            val targetPelanggan = if (idPelanggan == oldTx.id_pelanggan) {
                oldPelanggan
            } else {
                db.pelangganDao().getById(idPelanggan)
            }
            val now = RepositorySyncSupport.monotonicNow(
                oldTx.updatedAt,
                oldPelanggan?.updatedAt ?: 0L,
                targetPelanggan?.updatedAt ?: 0L
            )

            val oldDeduct = oldTx.remainingKasbonAmount()
            if (oldDeduct > 0.0 && oldTx.status.equals("Kasbon", ignoreCase = true) && oldPelanggan != null) {
                val safeOldKasbon = if (oldPelanggan.sisa_kasbon.isFinite()) oldPelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                val rawRestored = (safeOldKasbon - oldDeduct).coerceAtLeast(0.0)
                val restoredKasbon = if (rawRestored < KasbonReconcileHelper.KASBON_EPSILON) 0.0 else rawRestored
                val updatedOldPelanggan = oldPelanggan.copy(sisa_kasbon = restoredKasbon, updatedAt = now)
                db.pelangganDao().update(updatedOldPelanggan)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedOldPelanggan.syncId, now)
            }

            val safeJumlah = jumlah.coerceAtLeast(1)
            val safeHarga = if (hargaSatuan.isFinite()) hargaSatuan.coerceAtLeast(0.0) else 0.0
            val safeUangMukaInput = uangMuka.coerceAtLeast(0L)
            val totalBelanja = (safeJumlah * safeHarga)
            val totalBelanjaLong = RepositorySyncSupport.safeRupiahToLong(totalBelanja)
            val oldTotalLong = RepositorySyncSupport.safeRupiahToLong(oldTx.total_harga)
            val oldDeductLong = RepositorySyncSupport.safeRupiahToLong(oldDeduct)
            val totalKomisi = if (preserveExistingCommission) {
                (oldTx.total_komisi.takeIf { it.isFinite() } ?: 0.0).coerceIn(0.0, totalBelanja)
            } else {
                val kurir = idKurir?.let { db.kurirDao().getById(it) }
                val breakdown = KomisiCalculator.calculateTransactionCommission(kurir, safeJumlah)
                breakdown.totalKomisi.coerceIn(0.0, totalBelanja)
            }
            val customerChanged = idPelanggan != oldTx.id_pelanggan
            val nonDpInstallmentCredit = if (!customerChanged && oldTx.status.equals("Kasbon", ignoreCase = true)) {
                (oldTotalLong - oldTx.uangMuka - oldDeductLong).coerceAtLeast(0L)
            } else {
                0L
            }
            val maxHistoricalPaidOnTx = (oldTotalLong - oldDeductLong).coerceAtLeast(0L)
            var loggedInstallmentSum = 0L
            var hasUnpricedMultiNoteRef = false
            if (!customerChanged) {
                val customerLogs = db.kasbonLogDao().getByPelangganIdOnce(oldTx.id_pelanggan)
                for (log in customerLogs) {
                    if (!log.jumlah_bayar.isFinite() || log.jumlah_bayar <= 0.0) continue
                    val syncAllocations = LaporanFinanceCalculator.extractReferencedSyncAllocations(log.transaksiSyncIds)
                    if (syncAllocations.isNotEmpty()) {
                        val matchingSync = syncAllocations.filter { it.first == oldTx.syncId }
                        if (matchingSync.isNotEmpty()) {
                            for ((_, allocAmt) in matchingSync) {
                                when {
                                    allocAmt != null -> loggedInstallmentSum += RepositorySyncSupport.safeRupiahToLong(allocAmt)
                                    syncAllocations.size == 1 -> loggedInstallmentSum += RepositorySyncSupport.safeRupiahToLong(log.jumlah_bayar)
                                    else -> hasUnpricedMultiNoteRef = true
                                }
                            }
                        }
                    } else {
                        val notaAllocations = LaporanFinanceCalculator.extractReferencedNotaAllocations(log.catatan)
                        val matchingNota = notaAllocations.filter { it.first == oldTx.id }
                        if (matchingNota.isNotEmpty()) {
                            for ((_, allocAmt) in matchingNota) {
                                when {
                                    allocAmt != null -> loggedInstallmentSum += RepositorySyncSupport.safeRupiahToLong(allocAmt)
                                    notaAllocations.size == 1 -> loggedInstallmentSum += RepositorySyncSupport.safeRupiahToLong(log.jumlah_bayar)
                                    else -> hasUnpricedMultiNoteRef = true
                                }
                            }
                        }
                    }
                }
            }
            val alreadyPaidViaInstallment = if (!customerChanged && oldTx.status.equals("Kasbon", ignoreCase = true) && maxHistoricalPaidOnTx > 0L) {
                when {
                    loggedInstallmentSum > 0L -> maxOf(loggedInstallmentSum, nonDpInstallmentCredit)
                        .coerceAtMost(maxHistoricalPaidOnTx)
                    hasUnpricedMultiNoteRef -> maxHistoricalPaidOnTx
                    else -> nonDpInstallmentCredit
                }
            } else {
                0L
            }
            val isBayarSebagian = PaymentMethodHelper.isPartialPayment(metodeBayar)
            val dpChannel = PaymentMethodHelper.extractChannel(
                if (isBayarSebagian) metodeBayar else oldTx.metode_bayar
            )
            val effectivePaid = when {
                isBayarSebagian -> safeUangMukaInput
                status.equals("Kasbon", ignoreCase = true) && safeUangMukaInput == 0L && alreadyPaidViaInstallment > 0L -> alreadyPaidViaInstallment
                else -> 0L
            }
            val isFullPaidByDp = (isBayarSebagian || (status.equals("Kasbon", ignoreCase = true) && effectivePaid > 0L)) &&
                effectivePaid >= totalBelanjaLong
            val statusVal = when {
                isFullPaidByDp -> "Lunas"
                isBayarSebagian -> "Kasbon"
                else -> status
            }
            val finalUangMuka = when {
                isFullPaidByDp -> totalBelanjaLong
                isBayarSebagian || (statusVal.equals("Kasbon", ignoreCase = true) && effectivePaid > 0L) -> {
                    effectivePaid.coerceIn(0L, totalBelanjaLong)
                }
                else -> 0L
            }
            val sisaKasbonVal: Long = when {
                isFullPaidByDp -> 0L
                statusVal.equals("Kasbon", ignoreCase = true) -> (totalBelanjaLong - finalUangMuka).coerceAtLeast(0L)
                else -> 0L
            }
            val finalMetode = when {
                isFullPaidByDp -> dpChannel
                isBayarSebagian -> PaymentMethodHelper.formatPartialStorageValue(dpChannel)
                statusVal.equals("Kasbon", ignoreCase = true) && finalUangMuka > 0L -> {
                    if (PaymentMethodHelper.isPartialPayment(oldTx.metode_bayar)) {
                        PaymentMethodHelper.formatPartialStorageValue(oldTx.metode_bayar)
                    } else {
                        PaymentMethodHelper.PARTIAL_PREFIX
                    }
                }
                statusVal.equals("Kasbon", ignoreCase = true) -> "-"
                else -> metodeBayar.ifBlank { "Cash" }
            }
            val tanggalBayarVal: Long? = when {
                statusVal.equals("Lunas", ignoreCase = true) -> {
                    if (oldTx.tanggalBayar == oldTx.tanggal) tanggal else oldTx.tanggalBayar ?: now
                }
                else -> null
            }

            if (customerChanged) {
                detachTransactionFromCustomerKasbonLogs(oldTx.id_pelanggan, oldTx, now)
            } else if (oldTx.status.equals("Lunas", ignoreCase = true) && statusVal.equals("Kasbon", ignoreCase = true)) {
                detachTransactionFromCustomerKasbonLogs(oldTx.id_pelanggan, oldTx, now)
            } else if (loggedInstallmentSum > 0L) {
                val maxAllowedLoggedCredit = if (statusVal.equals("Kasbon", ignoreCase = true)) {
                    finalUangMuka
                } else {
                    totalBelanjaLong
                }
                if (loggedInstallmentSum > maxAllowedLoggedCredit) {
                    trimCustomerKasbonLogsForTx(
                        pelangganId = oldTx.id_pelanggan,
                        tx = oldTx,
                        excessAmount = (loggedInstallmentSum - maxAllowedLoggedCredit).toDouble(),
                        now = now
                    )
                }
            }

            val updatedTx = oldTx.copy(
                tanggal = tanggal,
                id_pelanggan = idPelanggan,
                id_kurir = idKurir,
                id_produk = idProduk,
                jumlah = safeJumlah,
                harga_satuan = safeHarga,
                total_harga = totalBelanja,
                total_komisi = totalKomisi,
                metode_bayar = finalMetode,
                status = statusVal,
                uangMuka = finalUangMuka,
                sisaKasbon = sisaKasbonVal,
                tanggalBayar = tanggalBayarVal,
                updatedAt = now
            )
            db.transaksiDao().update(updatedTx)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, updatedTx.syncId, now)

            if (statusVal.equals("Kasbon", ignoreCase = true) && sisaKasbonVal > 0L) {
                val newPelanggan = db.pelangganDao().getById(idPelanggan)
                if (newPelanggan != null) {
                    val safeCurrent = if (newPelanggan.sisa_kasbon.isFinite()) newPelanggan.sisa_kasbon.coerceAtLeast(0.0) else 0.0
                    val newKasbon = safeCurrent + sisaKasbonVal.toDouble()
                    val updatedNewPelanggan = newPelanggan.copy(sisa_kasbon = newKasbon, updatedAt = now)
                    db.pelangganDao().update(updatedNewPelanggan)
                    RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedNewPelanggan.syncId, now)
                }
            }
            changed = true
        }
        if (changed) notifyLocalMutation()
    }

    private data class DecodedRestorePayment(
        val status: String,
        val metodeBayar: String,
        val uangMuka: Long,
        val sisaKasbon: Long
    )
}
