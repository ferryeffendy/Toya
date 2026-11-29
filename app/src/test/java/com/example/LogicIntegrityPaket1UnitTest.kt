package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.repository.ToyaRepository
import com.example.util.ExportHelper
import com.example.util.FirestoreDocumentMapper
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.PaymentMethodHelper
import com.example.util.SyncCollections
import com.example.util.SyncOperations
import com.example.util.ToyaReceiptHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pengujian integritas logika Paket 1 (#1-#4):
 * 1. Rekonsiliasi & pembayaran kasbon aman terhadap drift LWW multi-perangkat.
 * 2. Konsistensi total_komisi <= total_harga pada tulis, edit, impor JSON, dan payload Firestore.
 * 3. Penghapusan permanen nota dalam KasbonLog multi-nota tanpa ghost cash.
 * 4. Pembersihan KasbonLog yatim saat updateTransaksi + dukungan DP Non-Tunai (QRIS/Transfer).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LogicIntegrityPaket1UnitTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: ToyaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ToyaRepository(db, context) {}
    }

    @After
    fun tearDown() {
        db.close()
    }

    // -------------------------------------------------------------------------
    // #1: Multi-device LWW kasbon drift must NEVER auto-settle unpaid notes
    // -------------------------------------------------------------------------

    @Test
    fun reconcileKasbonDiscrepancies_withoutKasbonLog_restoresPelangganBalanceInsteadOfSettlingNotes() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Pak Hendra", alamat = "Jl. Damai", no_hp = "0811")).toInt()

        val tx1Id = repo.recordTransaksi(
            tanggal = 1_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 12_000L
        ).toInt()
        val tx2Id = repo.recordTransaksi(
            tanggal = 2_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 18_000L
        ).toInt()

        // Simulasi LWW drift: perangkat lain menimpa sisa_kasbon pelanggan menjadi Rp 12.000
        // sementara KEDUA nota (12.000 + 18.000 = 30.000) valid & belum ada KasbonLog pembayaran sama sekali.
        db.pelangganDao().setKasbon(custId, 12_000.0)

        val reconciled = repo.reconcileKasbonDiscrepancies()
        assertEquals(1, reconciled)

        val tx1After = db.transaksiDao().getDetailById(tx1Id)!!.transaksi
        val tx2After = db.transaksiDao().getDetailById(tx2Id)!!.transaksi
        val custAfter = db.pelangganDao().getById(custId)!!

        // Kedua nota TIDAK boleh dilunasi paksa; saldo pelanggan dipulihkan ke Rp 30.000
        assertEquals("Kasbon", tx1After.status)
        assertEquals(12_000L, tx1After.sisaKasbon)
        assertEquals("Kasbon", tx2After.status)
        assertEquals(18_000L, tx2After.sisaKasbon)
        assertEquals(30_000.0, custAfter.sisa_kasbon, 0.01)
    }

    @Test
    fun bayarKasbonPelanggan_withMultiDeviceDrift_chargesAgainstTrueUnpaidTotalWithoutWriteOff() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Bu Rina", alamat = "Jl. Mawar", no_hp = "0812")).toInt()

        val tx1Id = repo.recordTransaksi(
            tanggal = 1_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 12_000L
        ).toInt()
        val tx2Id = repo.recordTransaksi(
            tanggal = 2_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 18_000L
        ).toInt()

        // Simulasi drift: pelanggan.sisa_kasbon tertinggal 12.000, padahal total nota 30.000 tanpa KasbonLog
        db.pelangganDao().setKasbon(custId, 12_000.0)

        // Pelanggan membayar Rp 12.000 -> hanya nota 1 yang lunas, nota 2 tetap Rp 18.000 (tidak hangus!)
        val breakdown = repo.bayarKasbonPelanggan(custId, 12_000.0, "Cash")
        assertNotNull(breakdown)
        assertEquals(12_000.0, breakdown!!.effectivePaid, 0.01)
        assertEquals(18_000.0, breakdown.remainingAfterPay, 0.01)

        val tx1After = db.transaksiDao().getDetailById(tx1Id)!!.transaksi
        val tx2After = db.transaksiDao().getDetailById(tx2Id)!!.transaksi
        val custAfter = db.pelangganDao().getById(custId)!!

        assertEquals("Lunas", tx1After.status)
        assertEquals(0L, tx1After.sisaKasbon)
        assertEquals("Kasbon", tx2After.status)
        assertEquals(18_000L, tx2After.sisaKasbon)
        assertEquals(18_000.0, custAfter.sisa_kasbon, 0.01)
    }

    // -------------------------------------------------------------------------
    // #2: total_komisi <= total_harga across write, update, import, and sync payload
    // -------------------------------------------------------------------------

    @Test
    fun totalKomisi_isClampedToTotalHargaAcrossRecordUpdateImportAndFirestorePayload() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon Promo", harga = 500.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Pak Promo", alamat = "Jl. Promo", no_hp = "0813", syncId = "cust_promo")).toInt()
        val kurirId = repo.insertKurir(Kurir(nama = "Kurir A", komisi_per_galon = 2_000.0, syncId = "kurir_a")).toInt()

        // 1. Transaksi gratis (harga 0) dengan kurir komisi Rp 2.000/galon -> komisi ter-clamp 0.0
        val freeTxId = repo.recordTransaksi(
            tanggal = 1_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 0.0,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L,
            sisaKasbon = 0L
        ).toInt()
        val freeTx = db.transaksiDao().getDetailById(freeTxId)!!.transaksi
        assertEquals(0.0, freeTx.total_harga, 0.01)
        assertEquals(0.0, freeTx.total_komisi, 0.01)

        // 2. Edit ke harga diskon Rp 1.000 x 2 = Rp 2.000 (komisi mentah Rp 4.000 -> clamp ke Rp 2.000)
        repo.updateTransaksi(
            id = freeTxId,
            tanggal = 1_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 1_000.0,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L
        )
        val editedTx = db.transaksiDao().getDetailById(freeTxId)!!.transaksi
        assertEquals(2_000.0, editedTx.total_harga, 0.01)
        assertEquals(2_000.0, editedTx.total_komisi, 0.01)

        // 3. Payload Firestore harus selalu menjamin total_komisi <= total_harga bahkan jika DB punya data lama korup
        val legacyCorruptTx = Transaksi(
            tanggal = 2_000L,
            id_pelanggan = custId,
            id_kurir = kurirId,
            id_produk = produkId,
            jumlah = 1,
            harga_satuan = 500.0,
            total_harga = 500.0,
            total_komisi = 5_000.0,
            metode_bayar = "Cash",
            status = "Lunas",
            syncId = "tx_legacy_corrupt"
        )
        db.transaksiDao().insert(legacyCorruptTx)
        val mapper = FirestoreDocumentMapper(db)
        val payload = mapper.buildDocumentPayload(
            PendingSyncEntity(
                collectionName = SyncCollections.TRANSAKSI,
                syncId = "tx_legacy_corrupt",
                operation = SyncOperations.UPSERT,
                updatedAt = 2_000L
            )
        )
        assertNotNull(payload)
        assertEquals(500.0, (payload!!["total_komisi"] as Number).toDouble(), 0.01)

        // 4. Impor JSON dengan total_komisi > total_harga harus ter-clamp otomatis
        val backupJson = """
            {
              "app": "TOYA",
              "data_pelanggan_nested": [
                {
                  "nama": "Pak Impor",
                  "alamat": "Jl. Impor",
                  "no_hp": "0899",
                  "riwayat_transaksi": [
                    {
                      "tanggal": 3000,
                      "produk": "Galon Promo",
                      "jumlah": 1,
                      "harga_satuan": 1000,
                      "total_harga": 1000,
                      "total_komisi": 3500,
                      "metode_bayar": "Cash",
                      "status": "Lunas",
                      "syncId": "tx_import_clamped"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        val importRes = ExportHelper.importJsonData(context, db, backupJson)
        assertTrue(importRes.success)
        val importedTx = db.transaksiDao().getBySyncId("tx_import_clamped")
        assertNotNull(importedTx)
        assertEquals(1_000.0, importedTx!!.total_komisi, 0.01)
    }

    // -------------------------------------------------------------------------
    // #3: permanentDeleteTransaksi on multi-note KasbonLog trims allocation with zero ghost cash
    // -------------------------------------------------------------------------

    @Test
    fun permanentDeleteTransaksi_onMultiNoteKasbonLog_trimsLogAndEliminatesGhostCash() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Pak Multi", alamat = "Blok M", no_hp = "0814")).toInt()

        val tx1Id = repo.recordTransaksi(
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 12_000L
        ).toInt()
        val tx2Id = repo.recordTransaksi(
            tanggal = 20_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 18_000L
        ).toInt()

        // Bayar Rp 20.000 -> FIFO mengalokasikan 12.000 ke Nota #1 (Lunas) & 8.000 ke Nota #2 (sisa 10.000)
        repo.bayarKasbonPelanggan(custId, 20_000.0, "Transfer")

        val tx1 = db.transaksiDao().getDetailById(tx1Id)!!.transaksi
        val tx2 = db.transaksiDao().getDetailById(tx2Id)!!.transaksi

        // Hapus permanen Nota #1 -> porsi Rp 12.000 harus dipangkas dari KasbonLog, tersisa Rp 8.000 milik Nota #2
        repo.permanentDeleteTransaksi(tx1)

        val logsAfter = db.kasbonLogDao().getByPelangganIdOnce(custId)
        assertEquals(1, logsAfter.size)
        val trimmedLog = logsAfter.first()
        assertEquals(8_000.0, trimmedLog.jumlah_bayar, 0.01)
        // Verifikasi matematika firestore.rules: sisa_kasbon_sesudah == sisa_kasbon_sebelum - jumlah_bayar
        assertEquals(
            trimmedLog.sisa_kasbon_sebelum - trimmedLog.jumlah_bayar,
            trimmedLog.sisa_kasbon_sesudah,
            0.01
        )
        assertFalse(trimmedLog.transaksiSyncIds.contains(tx1.syncId))
        assertTrue(trimmedLog.transaksiSyncIds.contains(tx2.syncId))

        // Antrean sync harus berisi UPSERT untuk KasbonLog yang diperbarui
        val pending = db.pendingSyncDao().getAllPending()
        assertTrue(
            pending.any {
                it.collectionName == SyncCollections.KASBON_LOGS &&
                    it.syncId == trimmedLog.syncId &&
                    it.operation == SyncOperations.UPSERT
            }
        )

        // Laporan Keuangan harus menunjukkan totalKasMasuk == Rp 8.000 (nol ghost cash dari Nota #1!)
        val allDetails = db.transaksiDao().getAllWithDetail().first()
        val allCustomers = db.pelangganDao().getAllOnce()
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allDetails,
            allPengeluaran = emptyList(),
            allKasbonLogs = logsAfter,
            allPelanggan = allCustomers,
            startTime = 0L,
            endTime = Long.MAX_VALUE
        )
        assertEquals(8_000.0, summary.totalKasMasuk, 0.01)
        assertEquals(8_000.0, summary.pelunasanKasbonPeriode, 0.01)
    }

    // -------------------------------------------------------------------------
    // #4A: updateTransaksi cleans up orphan KasbonLog on Lunas->Kasbon revert, customer switch, or total reduction
    // -------------------------------------------------------------------------

    @Test
    fun updateTransaksi_revertingSettledLunasToKasbon_detachesKasbonLogWithZeroGhostCash() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Bu Dewi", alamat = "Blok D", no_hp = "0815")).toInt()

        val txId = repo.recordTransaksi(
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 12_000L
        ).toInt()

        repo.markTransaksiLunas(txId, "Cash")
        assertEquals(1, db.kasbonLogDao().getByPelangganIdOnce(custId).size)

        // Edit balik dari Lunas menjadi Kasbon penuh -> KasbonLog harus dihapus agar tidak ada ghost cash Rp 12.000
        repo.updateTransaksi(
            id = txId,
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L
        )

        val logsAfter = db.kasbonLogDao().getByPelangganIdOnce(custId)
        assertTrue(logsAfter.isEmpty())
        val custAfter = db.pelangganDao().getById(custId)!!
        assertEquals(12_000.0, custAfter.sisa_kasbon, 0.01)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = db.transaksiDao().getAllWithDetail().first(),
            allPengeluaran = emptyList(),
            allKasbonLogs = logsAfter,
            allPelanggan = db.pelangganDao().getAllOnce(),
            startTime = 0L,
            endTime = Long.MAX_VALUE
        )
        assertEquals(0.0, summary.totalKasMasuk, 0.01)
    }

    @Test
    fun updateTransaksi_reducingTotalBelowLoggedInstallments_trimsKasbonLogWithoutGhostCash() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Pak Agus", alamat = "Blok E", no_hp = "0816")).toInt()

        val txId = repo.recordTransaksi(
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 18_000L
        ).toInt()

        // Cicil Rp 12.000 (sisa Rp 6.000)
        repo.bayarKasbonPelanggan(custId, 12_000.0, "Cash")

        // Edit jumlah galon dari 3 (Rp 18.000) turun menjadi 1 (Rp 6.000)
        repo.updateTransaksi(
            id = txId,
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 1,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L
        )

        val editedTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals("Lunas", editedTx.status)
        assertEquals(0L, editedTx.sisaKasbon)

        val logsAfter = db.kasbonLogDao().getByPelangganIdOnce(custId)
        assertEquals(1, logsAfter.size)
        assertEquals(6_000.0, logsAfter.first().jumlah_bayar, 0.01)
        assertEquals(
            logsAfter.first().sisa_kasbon_sebelum - logsAfter.first().jumlah_bayar,
            logsAfter.first().sisa_kasbon_sesudah,
            0.01
        )

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = db.transaksiDao().getAllWithDetail().first(),
            allPengeluaran = emptyList(),
            allKasbonLogs = logsAfter,
            allPelanggan = db.pelangganDao().getAllOnce(),
            startTime = 0L,
            endTime = Long.MAX_VALUE
        )
        assertEquals(6_000.0, summary.totalKasMasuk, 0.01)
    }

    // -------------------------------------------------------------------------
    // #4B: Non-cash DP (QRIS / Transfer) accounting, courier handover, soft-delete/restore, and receipt
    // -------------------------------------------------------------------------

    @Test
    fun nonCashDp_routesToNonCashRevenueExcludesCourierCashHandoverAndSurvivesRestore() = runBlocking {
        val produkId = repo.insertProduk(Produk(nama_produk = "Galon RO", harga = 6_000.0)).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Bu Santi", alamat = "Blok Q", no_hp = "0817")).toInt()
        val kurirId = repo.insertKurir(Kurir(nama = "Kurir Q", komisi_per_galon = 1_000.0)).toInt()
        val now = System.currentTimeMillis()

        // 1. Transaksi DP via QRIS (total 18.000, DP QRIS 10.000, sisa 8.000)
        val qrisDpTxId = repo.recordTransaksi(
            tanggal = now,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = PaymentMethodHelper.formatPartialStorageValue(PaymentMethodHelper.METHOD_QRIS),
            status = "Kasbon",
            uangMuka = 10_000L,
            sisaKasbon = 8_000L
        ).toInt()

        val savedQrisDp = db.transaksiDao().getDetailById(qrisDpTxId)!!
        assertEquals("Kasbon", savedQrisDp.transaksi.status)
        assertEquals("Bayar Sebagian (QRIS)", savedQrisDp.transaksi.metode_bayar)
        assertEquals(10_000L, savedQrisDp.transaksi.uangMuka)
        assertEquals(8_000L, savedQrisDp.transaksi.sisaKasbon)

        // Laporan: masuk kasTransferDariJual (Non-Tunai), BUKAN kasTunaiDariJual
        val allDetails = db.transaksiDao().getAllWithDetail().first()
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allDetails,
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            allPelanggan = db.pelangganDao().getAllOnce(),
            startTime = now - 60_000L,
            endTime = now + 60_000L
        )
        assertEquals(0.0, summary.kasTunaiDariJual, 0.01)
        assertEquals(10_000.0, summary.kasTransferDariJual, 0.01)
        assertEquals(10_000.0, summary.totalKasNonTunai, 0.01)

        // Setoran tunai kurir tidak boleh membebankan DP QRIS ke uang cash kurir
        val activeKurir = db.kurirDao().getById(kurirId)
        val staffMetrics = KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
            transaksiList = allDetails,
            activeKurir = activeKurir,
            nowMillis = now
        )
        assertEquals(0.0, staffMetrics.setoranTunaiHariIni, 0.01)

        // Struk menampilkan "Bayar Sebagian (QRIS)"
        val receipt = ToyaReceiptHelper.generateSaleReceipt(savedQrisDp, customerKasbon = 8_000.0)
        assertTrue(receipt.contains("Bayar Sebagian (QRIS)"))

        // Soft-delete -> Restore tetap mempertahankan kanal QRIS
        repo.deleteTransaksi(savedQrisDp.transaksi)
        val deletedTx = db.transaksiDao().getDetailById(qrisDpTxId)!!.transaksi
        repo.restoreTransaksi(deletedTx)
        val restoredTx = db.transaksiDao().getDetailById(qrisDpTxId)!!.transaksi
        assertEquals("Kasbon", restoredTx.status)
        assertEquals("Bayar Sebagian (QRIS)", restoredTx.metode_bayar)
        assertEquals(10_000L, restoredTx.uangMuka)
        assertEquals(8_000L, restoredTx.sisaKasbon)

        // 2. DP penuh (>= total) via Transfer harus langsung Lunas dengan metode_bayar = "Transfer"
        val fullTransferDpId = repo.recordTransaksi(
            tanggal = now,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = PaymentMethodHelper.formatPartialStorageValue(PaymentMethodHelper.METHOD_TRANSFER),
            status = "Kasbon",
            uangMuka = 12_000L,
            sisaKasbon = 0L
        ).toInt()
        val fullTransferTx = db.transaksiDao().getDetailById(fullTransferDpId)!!.transaksi
        assertEquals("Lunas", fullTransferTx.status)
        assertEquals("Transfer", fullTransferTx.metode_bayar)
        assertEquals(0L, fullTransferTx.sisaKasbon)
    }
}
