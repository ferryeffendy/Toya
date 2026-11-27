package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.paging.PagingSource
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.data.repository.ToyaRepository
import com.example.ui.screens.TransaksiScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.KaryawanScopeHelper
import com.example.util.TorenWaterCalculator
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TransaksiAuditUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: ToyaRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getInstance(app)
        repo = ToyaRepository(db, app)
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    @After
    fun tearDown() {
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    @Test
    fun `active and courier-scoped paging queries exclude deleted rows and enforce kurirId`() {
        runBlocking(Dispatchers.IO) {
        val custId = db.pelangganDao().insert(
            Pelanggan(nama = "Pak Budi", alamat = "Jl. Melati", no_hp = "081111111")
        ).toInt()
        val prodId = db.produkDao().insert(
            Produk(nama_produk = "Galon RO", harga = 6000.0)
        ).toInt()
        val kurir1Id = db.kurirDao().insert(
            Kurir(nama = "Andi", komisi_per_galon = 1000.0, email = "andi@depot.id")
        ).toInt()
        val kurir2Id = db.kurirDao().insert(
            Kurir(nama = "Bima", komisi_per_galon = 1000.0, email = "bima@depot.id")
        ).toInt()

        db.transaksiDao().insert(
            Transaksi(
                tanggal = 3_000L,
                id_pelanggan = custId,
                id_kurir = kurir1Id,
                id_produk = prodId,
                jumlah = 2,
                harga_satuan = 6000.0,
                total_harga = 12000.0,
                total_komisi = 2000.0,
                metode_bayar = "Cash",
                status = "Lunas"
            )
        )
        db.transaksiDao().insert(
            Transaksi(
                tanggal = 2_000L,
                id_pelanggan = custId,
                id_kurir = kurir2Id,
                id_produk = prodId,
                jumlah = 1,
                harga_satuan = 6000.0,
                total_harga = 6000.0,
                total_komisi = 1000.0,
                metode_bayar = "QRIS",
                status = "Lunas"
            )
        )
        db.transaksiDao().insert(
            Transaksi(
                tanggal = 1_000L,
                id_pelanggan = custId,
                id_kurir = kurir1Id,
                id_produk = prodId,
                jumlah = 3,
                harga_satuan = 6000.0,
                total_harga = 18000.0,
                total_komisi = 0.0,
                metode_bayar = "DEL:Andi|C",
                status = "Dihapus",
                isDeleted = true,
                deletedBy = "Andi"
            )
        )

        val activeResult = db.transaksiDao().getActiveTransaksiPaged().load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(2, activeResult.data.size)
        assertTrue(activeResult.data.none { KaryawanScopeHelper.isDeletedTransaksi(it) })

        val kurir1Result = db.transaksiDao().getActiveTransaksiByKurirPaged(kurir1Id).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(1, kurir1Result.data.size)
        assertEquals(kurir1Id, kurir1Result.data.first().id_kurir)
        assertEquals(2, kurir1Result.data.first().jumlah)
        }
    }

    @Test
    fun `markTransaksiLunas updates metode_bayar and full uangMuka and ignores deleted transactions`() {
        runBlocking(Dispatchers.IO) {
        val custId = db.pelangganDao().insert(
            Pelanggan(nama = "Bu Rina", alamat = "Jl. Kenanga", no_hp = "081234567", sisa_kasbon = 0.0)
        ).toInt()
        val prodId = db.produkDao().insert(
            Produk(nama_produk = "Galon RO", harga = 6000.0)
        ).toInt()

        val partialTxId = repo.recordTransaksi(
            tanggal = 10_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = prodId,
            jumlah = 5,
            hargaSatuan = 6000.0,
            metodeBayar = "Bayar Sebagian",
            status = "Kasbon",
            uangMuka = 10_000L,
            sisaKasbon = 20_000L
        ).toInt()

        repo.markTransaksiLunas(partialTxId, metodeBayar = "QRIS")

        val settled = db.transaksiDao().getDetailById(partialTxId)?.transaksi
        assertNotNull(settled)
        assertEquals("Lunas", settled!!.status)
        assertEquals("QRIS", settled.metode_bayar)
        assertEquals(30_000L, settled.uangMuka)
        assertEquals(0L, settled.sisaKasbon)
        assertNotNull(settled.tanggalBayar)

        val updatedCust = db.pelangganDao().getById(custId)!!
        assertEquals(0.0, updatedCust.sisa_kasbon, 0.01)

        val logs = db.kasbonLogDao().getByPelangganIdOnce(custId)
        assertEquals(1, logs.size)
        assertEquals("QRIS", logs.first().metode_bayar)
        assertEquals(20_000.0, logs.first().jumlah_bayar, 0.01)

        val deletedTxId = db.transaksiDao().insert(
            Transaksi(
                tanggal = 12_000L,
                id_pelanggan = custId,
                id_kurir = null,
                id_produk = prodId,
                jumlah = 2,
                harga_satuan = 6000.0,
                total_harga = 12_000.0,
                total_komisi = 0.0,
                metode_bayar = "DEL:Staff|K",
                status = "Dihapus",
                uangMuka = 0L,
                sisaKasbon = 12_000L,
                isDeleted = true,
                deletedBy = "Staff"
            )
        ).toInt()

        repo.markTransaksiLunas(deletedTxId, metodeBayar = "Cash")
        val afterGuard = db.transaksiDao().getDetailById(deletedTxId)?.transaksi!!
        assertEquals("Dihapus", afterGuard.status)
        assertTrue(afterGuard.isDeleted)
        assertEquals(1, db.kasbonLogDao().getByPelangganIdOnce(custId).size)
        }
    }

    @Test
    fun `soft delete and restore mineral transaction preserves QRIS metadata and computes exact toren stock deltas`() {
        runBlocking(Dispatchers.IO) {
        val custId = db.pelangganDao().insert(
            Pelanggan(nama = "Pak Hendra", alamat = "Jl. Anggrek", no_hp = "081999888")
        ).toInt()
        val prodId = db.produkDao().insert(
            Produk(nama_produk = "Galon Mineral 19L", harga = 5000.0)
        ).toInt()
        val kurirId = db.kurirDao().insert(
            Kurir(nama = "Deni", komisi_per_galon = 1000.0, email = "deni@depot.id")
        ).toInt()

        val txId = repo.recordTransaksi(
            tanggal = 20_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = prodId,
            jumlah = 4,
            hargaSatuan = 5000.0,
            metodeBayar = "QRIS",
            status = "Lunas",
            uangMuka = 0L,
            sisaKasbon = 0L,
            waterType = Transaksi.WATER_TYPE_MINERAL
        ).toInt()

        val preDeleteTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        repo.softDeleteTransaksiByKaryawan(preDeleteTx, "Deni")
        val postDeleteTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertTrue(postDeleteTx.isDeleted)
        assertEquals(76.0, TorenWaterCalculator.calculateDeltaStockForTransaksi(preDeleteTx, postDeleteTx), 0.001)

        // Repeated soft delete must yield 0.0 stock delta
        repo.softDeleteTransaksiByKaryawan(postDeleteTx, "Deni")
        val postSecondDeleteTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals(0.0, TorenWaterCalculator.calculateDeltaStockForTransaksi(postDeleteTx, postSecondDeleteTx), 0.001)

        // Restore must re-deduct -76.0 L and restore QRIS payment method
        repo.restoreTransaksi(postDeleteTx)
        val postRestoreTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals("Lunas", postRestoreTx.status)
        assertEquals("QRIS", postRestoreTx.metode_bayar)
            assertEquals(-76.0, TorenWaterCalculator.calculateDeltaStockForTransaksi(postDeleteTx, postRestoreTx), 0.001)
        }
    }

    @Test
    fun `renderReceiptBitmap expands canvas width for 80mm paper without right clipping`() {
        val cust = Pelanggan(id = 1, nama = "Ibu Sari", alamat = "Jl. Mawar No. 5", no_hp = "08123456789")
        val prod = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)
        val kurir = Kurir(id = 1, nama = "Budi", komisi_per_galon = 1000.0)
        val detail = TransaksiDetail(
            transaksi = Transaksi(
                id = 55,
                tanggal = 1_700_000_000_000L,
                id_pelanggan = cust.id,
                id_kurir = kurir.id,
                id_produk = prod.id,
                jumlah = 3,
                harga_satuan = 6000.0,
                total_harga = 18000.0,
                total_komisi = 3000.0,
                metode_bayar = "QRIS",
                status = "Lunas"
            ),
            pelanggan = cust,
            kurir = kurir,
            produk = prod
        )
        val profile = DepotProfile(depotName = "Depot Murni Jaya", subscriptionTier = DepotProfile.TIER_PRO)

        val text58 = ToyaReceiptHelper.generateSaleReceipt(detail, 0.0, profile, lineWidth = ToyaReceiptHelper.LINE_WIDTH)
        val text80 = ToyaReceiptHelper.generateSaleReceipt(detail, 0.0, profile, lineWidth = ToyaReceiptHelper.LINE_WIDTH_80MM)

        val bmp58 = ToyaReceiptHelper.renderReceiptBitmap(text58)
        val bmp80 = ToyaReceiptHelper.renderReceiptBitmap(text80)

        assertTrue("80mm bitmap (${bmp80.width}px) must be wider than 58mm bitmap (${bmp58.width}px)", bmp80.width > bmp58.width)
        bmp58.recycle()
        bmp80.recycle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `transaksiScreen renders compact tab switcher and visible CatatPenjualanTab form`() {
        val cust = Pelanggan(id = 1, nama = "Ibu Sari", alamat = "Jl. Mawar No. 5", no_hp = "08123456789")
        val prod = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)
        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    TransaksiScreen(
                        viewModel = viewModel,
                        transaksiViewModel = transaksiViewModel,
                        pelangganViewModel = pelangganViewModel,
                        transaksiList = emptyList(),
                        pelangganList = listOf(cust),
                        produkList = listOf(prod),
                        kurirList = emptyList(),
                        isKaryawan = false,
                        activeKaryawan = null
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        val tab0Bounds = composeTestRule.onNodeWithTag("tab_catat_penjualan")
            .assertIsDisplayed()
            .getBoundsInRoot()
        assertTrue("Tab 0 height (${tab0Bounds.height}) must be compact", tab0Bounds.height <= 96.dp)
        val tab1Bounds = composeTestRule.onNodeWithTag("tab_riwayat_penjualan")
            .assertIsDisplayed()
            .getBoundsInRoot()
        assertTrue("Tab 1 height (${tab1Bounds.height}) must be compact", tab1Bounds.height <= 96.dp)
        composeTestRule.onNodeWithTag("input_jumlah_galon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_simpan_transaksi").assertIsDisplayed()
    }

    @Test
    fun `audit atomicity guards soft-deleted edits, zero kasbon payment, restore tanggalBayar, commission, and tangki refill`() {
        runBlocking(Dispatchers.IO) {
            val custId = repo.insertPelanggan(
                Pelanggan(nama = "Pak Hendra", alamat = "Blok D", no_hp = "08190001")
            ).toInt()
            val prodId = repo.insertProduk(
                Produk(nama_produk = "Galon RO 19L", harga = 6_000.0)
            ).toInt()
            val kurirId = repo.insertKurir(
                Kurir(nama = "Rudi", komisi_per_galon = 1_000.0)
            ).toInt()

            // 1. bayarKasbonPelanggan on 0 balance or <= 0 payment must NOT insert spurious KasbonLog
            repo.bayarKasbonPelanggan(custId, 10_000.0, "Cash")
            assertTrue(db.kasbonLogDao().getAllOnce().isEmpty())

            // 2. recordTransaksi atomically syncs kasbon + commission
            val txId = repo.recordTransaksi(
                tanggal = 1_700_000_000_000L,
                idPelanggan = custId,
                idKurir = kurirId,
                idProduk = prodId,
                jumlah = 3,
                hargaSatuan = 6_000.0,
                metodeBayar = "-",
                status = "Kasbon",
                uangMuka = 0L,
                sisaKasbon = 18_000L
            ).toInt()

            assertEquals(18_000.0, db.pelangganDao().getById(custId)!!.sisa_kasbon, 0.01)
            assertEquals(3_000.0, db.transaksiDao().getDetailById(txId)!!.transaksi.total_komisi, 0.01)

            // 0-rupiah payment must NOT create KasbonLog
            repo.bayarKasbonPelanggan(custId, 0.0, "Cash")
            repo.bayarKasbonPelanggan(custId, -5_000.0, "Cash")
            assertTrue(db.kasbonLogDao().getAllOnce().isEmpty())

            // 3. Soft-delete Kasbon tx -> updateTransaksi on soft-deleted tx must be ignored
            val beforeSoftDelete = db.transaksiDao().getDetailById(txId)!!.transaksi
            repo.softDeleteTransaksiByKaryawan(beforeSoftDelete, "Rudi")
            val softDeletedTx = db.transaksiDao().getDetailById(txId)!!.transaksi
            assertEquals(0.0, db.pelangganDao().getById(custId)!!.sisa_kasbon, 0.01)

            repo.updateTransaksi(
                id = softDeletedTx.id,
                tanggal = 1_700_000_100_000L,
                idPelanggan = custId,
                idKurir = kurirId,
                idProduk = prodId,
                jumlah = 10,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L
            )
            val afterBlockedUpdate = db.transaksiDao().getDetailById(txId)!!.transaksi
            assertTrue(KaryawanScopeHelper.isDeletedTransaksi(afterBlockedUpdate))
            assertEquals(0.0, db.pelangganDao().getById(custId)!!.sisa_kasbon, 0.01)

            // 4. Restore Kasbon tx must clear tanggalBayar and re-add kasbon atomically
            repo.restoreTransaksi(afterBlockedUpdate)
            val restoredTx = db.transaksiDao().getDetailById(txId)!!.transaksi
            assertEquals("Kasbon", restoredTx.status)
            assertEquals(null, restoredTx.tanggalBayar)
            assertEquals(18_000.0, db.pelangganDao().getById(custId)!!.sisa_kasbon, 0.01)

            // 5. KomisiCalculator excludes soft-deleted transactions and clamps negative values
            val activeDetail = db.transaksiDao().getDetailById(txId)!!
            val deletedDetail = activeDetail.copy(
                transaksi = activeDetail.transaksi.copy(
                    id = 999,
                    status = KaryawanScopeHelper.STATUS_DIHAPUS,
                    isDeleted = true,
                    total_komisi = 9_000.0
                )
            )
            val summary = com.example.util.KomisiCalculator.summarizeCourierCompensation(
                kurir = activeDetail.kurir,
                transactions = listOf(activeDetail, deletedDetail)
            )
            assertEquals(1, summary.totalOrders)
            assertEquals(3, summary.totalGallons)
            assertEquals(3_000.0, summary.totalKomisi, 0.01)

            // 6. recordTangkiRefillWithExpense & deleteTangkiRefillWithExpense are atomic
            val refillId = repo.recordTangkiRefillWithExpense(
                volumeLiter = 5_000.0,
                totalHarga = 250_000.0,
                namaPemasok = "Sumber Gunung",
                catatan = "Pengiriman pagi",
                tanggal = 1_700_000_000_000L,
                catatKePengeluaran = true,
                expenseItemName = "Beli Air Tangki 5.000 L - Sumber Gunung"
            ).toInt()
            val savedRefill = db.tangkiRefillDao().getAllOnce().first { it.id == refillId }
            assertNotNull(savedRefill.pengeluaranSyncId)
            assertNotNull(db.pengeluaranDao().getBySyncId(savedRefill.pengeluaranSyncId!!))

            repo.deleteTangkiRefillWithExpense(savedRefill)
            assertTrue(db.tangkiRefillDao().getAllOnce().none { it.id == refillId })
            assertEquals(null, db.pengeluaranDao().getBySyncId(savedRefill.pengeluaranSyncId!!))
        }
    }
}
