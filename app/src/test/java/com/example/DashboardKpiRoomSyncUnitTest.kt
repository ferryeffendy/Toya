package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.data.repository.ToyaRepository
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
import com.example.viewmodel.DashboardSummaryUiState
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardKpiRoomSyncUnitTest {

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

    private fun awaitSummaryState(
        viewModel: ToyaViewModel,
        timeoutMs: Long = 5_000L,
        predicate: (DashboardSummaryUiState) -> Boolean
    ): DashboardSummaryUiState {
        val latest = AtomicReference(viewModel.dashboardSummaryUiState.value)
        val collectJob = CoroutineScope(Dispatchers.Main.immediate).launch {
            viewModel.dashboardSummaryUiState.collect { latest.set(it) }
        }
        try {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val current = latest.get()
                if (predicate(current)) {
                    return current
                }
                Thread.sleep(20L)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val finalState = latest.get()
            assertTrue(
                "Timeout menunggu sinkronisasi dashboardSummaryUiState dengan Room. State terakhir: $finalState",
                predicate(finalState)
            )
            return finalState
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `dashboardSummaryUiState synchronizes KPI calculations with Room transactions kasbon settlements expenses and master counts`() {
        val now = System.currentTimeMillis()
        val todayStart = FormatUtils.getStartOfDay(now)
        val todayEnd = FormatUtils.getEndOfDay(now)
        val monthStart = FormatUtils.getStartOfMonth(now)
        val hasEarlierDayInMonth = todayStart > monthStart
        val earlierThisMonthTs = monthStart + 3_600_000L
        val lastMonthTs = monthStart - 86_400_000L
        val todayNoon = todayStart + (todayEnd - todayStart) / 2L

        var activeKurirId = 0
        var pelangganBudiId = 0
        var produkRoId = 0

        runBlocking(Dispatchers.IO) {
            produkRoId = db.produkDao().insert(
                Produk(nama_produk = "Galon Air RO 19L", harga = 6_000.0, syncId = "prod_kpi_ro")
            ).toInt()
            db.produkDao().insert(
                Produk(nama_produk = "Galon Air Mineral 19L", harga = 5_000.0, syncId = "prod_kpi_min")
            )

            activeKurirId = db.kurirDao().insert(
                Kurir(
                    nama = "Andi Kurir",
                    komisi_per_galon = 1_000.0,
                    akses_aktif = true,
                    isDeleted = false,
                    syncId = "kur_kpi_1"
                )
            ).toInt()
            db.kurirDao().insert(
                Kurir(
                    nama = "Budi Nonaktif",
                    komisi_per_galon = 1_000.0,
                    akses_aktif = false,
                    isDeleted = false,
                    syncId = "kur_kpi_2"
                )
            )
            db.kurirDao().insert(
                Kurir(
                    nama = "Kurir Terhapus",
                    komisi_per_galon = 1_000.0,
                    akses_aktif = true,
                    isDeleted = true,
                    syncId = "kur_kpi_3"
                )
            )

            val pelSitiId = db.pelangganDao().insert(
                Pelanggan(
                    nama = "Ibu Siti",
                    alamat = "Desa Sukamaju",
                    no_hp = "0811111111",
                    sisa_kasbon = 0.0,
                    syncId = "pel_kpi_1"
                )
            ).toInt()
            pelangganBudiId = db.pelangganDao().insert(
                Pelanggan(
                    nama = "Pak Budi",
                    alamat = "Desa Mekarsari",
                    no_hp = "0822222222",
                    sisa_kasbon = 0.0,
                    syncId = "pel_kpi_2"
                )
            ).toInt()
            // Pelanggan soft-deleted dengan hutang lama tidak boleh masuk ke KPI piutang aktif
            db.pelangganDao().insert(
                Pelanggan(
                    nama = "Pelanggan Dihapus",
                    alamat = "[DIHAPUS:Pemilik] Desa Lama",
                    no_hp = "0833333333",
                    sisa_kasbon = 999_000.0,
                    isDeleted = true,
                    syncId = "pel_kpi_del"
                )
            )

            // 1. Transaksi hari ini Lunas Cash: 10 galon * 6.000 = 60.000 (komisi 10.000)
            repo.recordTransaksi(
                tanggal = todayNoon - 60_000L,
                idPelanggan = pelSitiId,
                idKurir = activeKurirId,
                idProduk = produkRoId,
                jumlah = 10,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )

            // 2. Transaksi hari ini Kasbon dengan DP: 5 galon * 6.000 = 30.000, DP 10.000, sisa 20.000 (komisi 5.000)
            repo.recordTransaksi(
                tanggal = todayNoon - 30_000L,
                idPelanggan = pelangganBudiId,
                idKurir = activeKurirId,
                idProduk = produkRoId,
                jumlah = 5,
                hargaSatuan = 6_000.0,
                metodeBayar = "Bayar Sebagian",
                status = "Kasbon",
                uangMuka = 10_000L,
                sisaKasbon = 20_000L
            )

            // 3. Pelunasan sebagian kasbon hari ini via Transfer Rp 15.000 (sisa piutang jadi 5.000, tidak boleh double count DP)
            repo.bayarKasbonPelanggan(
                pelangganId = pelangganBudiId,
                nominalBayar = 15_000.0,
                metodeBayar = "Transfer"
            )

            // 4. Transaksi terhapus (soft delete): 50 galon — wajib diabaikan
            db.transaksiDao().insert(
                Transaksi(
                    tanggal = todayNoon,
                    id_pelanggan = pelSitiId,
                    id_kurir = activeKurirId,
                    id_produk = produkRoId,
                    jumlah = 50,
                    harga_satuan = 6_000.0,
                    total_harga = 300_000.0,
                    total_komisi = 50_000.0,
                    metode_bayar = "Cash",
                    status = KaryawanScopeHelper.STATUS_DIHAPUS,
                    isDeleted = true,
                    syncId = "tx_kpi_deleted"
                )
            )

            // 5. Transaksi bulan lalu (wajib diabaikan dari todayGallons & monthGallons)
            repo.recordTransaksi(
                tanggal = lastMonthTs,
                idPelanggan = pelSitiId,
                idKurir = activeKurirId,
                idProduk = produkRoId,
                jumlah = 25,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )

            // 6. Jika hari ini bukan tanggal 1, tambah transaksi awal bulan ini (masuk monthGallons, bukan todayGallons)
            if (hasEarlierDayInMonth) {
                repo.recordTransaksi(
                    tanggal = earlierThisMonthTs,
                    idPelanggan = pelSitiId,
                    idKurir = activeKurirId,
                    idProduk = produkRoId,
                    jumlah = 8,
                    hargaSatuan = 6_000.0,
                    metodeBayar = "Cash",
                    status = "Lunas",
                    uangMuka = 0L,
                    sisaKasbon = 0L
                )
            }

            // 7. Pengeluaran hari ini Rp 20.000 + pengeluaran bulan lalu Rp 50.000
            repo.insertPengeluaran(
                Pengeluaran(
                    tanggal = todayNoon,
                    nama_item = "Token Listrik",
                    kategori = "Listrik & Air",
                    nominal = 20_000.0,
                    syncId = "exp_kpi_today"
                )
            )
            repo.insertPengeluaran(
                Pengeluaran(
                    tanggal = lastMonthTs,
                    nama_item = "Servis Bulan Lalu",
                    kategori = "Lainnya",
                    nominal = 50_000.0,
                    syncId = "exp_kpi_last_month"
                )
            )
        }

        val expectedMonthGallons = 15 + if (hasEarlierDayInMonth) 8 else 0
        val expectedActiveTxCount = 3 + if (hasEarlierDayInMonth) 1 else 0

        val viewModel = ToyaViewModel(app)
        val summary = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == expectedActiveTxCount &&
                it.activePelangganCount == 2 &&
                it.produkCount == 2 &&
                it.activeKurirCount == 1 &&
                it.todayKasMasuk > 0.0 &&
                it.totalPiutangAktif > 0.0
        }

        // Cross-check langsung terhadap data aktual Room via DAO snapshot
        val dbDetails = runBlocking(Dispatchers.IO) {
            val kurirs = db.kurirDao().getAllOnce().associateBy { it.id }
            val pelanggans = db.pelangganDao().getAllOnce().associateBy { it.id }
            val produks = db.produkDao().getAllOnce().associateBy { it.id }
            db.transaksiDao().getAllOnce().map { tx ->
                TransaksiDetail(
                    transaksi = tx,
                    pelanggan = pelanggans[tx.id_pelanggan],
                    kurir = tx.id_kurir?.let { kurirs[it] },
                    produk = tx.id_produk?.let { produks[it] }
                )
            }
        }
        val dbExpenses = runBlocking(Dispatchers.IO) { db.pengeluaranDao().getAllOnce() }
        val dbKasbonLogs = runBlocking(Dispatchers.IO) { db.kasbonLogDao().getAllOnce() }
        val dbActivePelanggan = runBlocking(Dispatchers.IO) {
            db.pelangganDao().getAllOnce().filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
        }

        val expectedTodaySummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = dbDetails,
            allPengeluaran = dbExpenses,
            allKasbonLogs = dbKasbonLogs,
            allPelanggan = dbActivePelanggan,
            startTime = todayStart,
            endTime = todayEnd
        )
        val (expectedMonthGalonCalc, expectedProjectedGalonCalc) =
            LaporanFinanceCalculator.calculateMonthlyGallonProjection(allTransaksi = dbDetails, nowMillis = now)

        assertEquals(85_000.0, summary.todayKasMasuk, 0.01)
        assertEquals(expectedTodaySummary.totalKasMasuk, summary.todayKasMasuk, 0.01)

        assertEquals(20_000.0, summary.todayPengeluaran, 0.01)
        assertEquals(expectedTodaySummary.totalPengeluaran, summary.todayPengeluaran, 0.01)

        // Laba bersih = Kas Masuk (85.000) - [Komisi Hari Ini (15.000) + Pengeluaran Hari Ini (20.000)] = 50.000
        assertEquals(50_000.0, summary.todayLabaBersih, 0.01)
        assertEquals(expectedTodaySummary.labaBersih, summary.todayLabaBersih, 0.01)

        val expectedMarginInt = ((50_000.0 / 85_000.0) * 100.0).roundToInt().coerceIn(0, 100)
        assertEquals(expectedMarginInt, summary.ownerMarginPercent)
        assertEquals(FormatUtils.formatPercent((50_000.0 / 85_000.0) * 100.0, decimals = 0), summary.marginPercentText)

        assertEquals(15, summary.todayGallons)
        assertEquals(2, summary.todayOrderCount)
        assertEquals(expectedMonthGallons, summary.monthGallons)
        assertEquals(expectedMonthGalonCalc, summary.monthGallons)
        assertEquals(expectedProjectedGalonCalc, summary.projectedMonthGallons)

        assertEquals(5_000.0, summary.totalPiutangAktif, 0.01)
        assertEquals(dbActivePelanggan.sumOf { it.sisa_kasbon }, summary.totalPiutangAktif, 0.01)
        assertEquals("2", summary.customerCountText)
        assertEquals(1, summary.activeKurirCount)
        assertEquals(2, summary.produkCount)

        val expectedKaryawanMetrics = KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
            transaksiList = dbDetails,
            activeKurir = null,
            nowMillis = now,
            kasbonLogs = dbKasbonLogs
        )
        // Setoran tunai = Cash 60.000 + DP tunai 10.000 = 70.000 (cicilan Transfer 15.000 tidak dihitung tunai)
        assertEquals(70_000.0, summary.karyawanMetrics.setoranTunaiHariIni, 0.01)
        assertEquals(expectedKaryawanMetrics.setoranTunaiHariIni, summary.karyawanMetrics.setoranTunaiHariIni, 0.01)
        assertEquals(15, summary.karyawanMetrics.galonHariIni)
        assertEquals(2, summary.karyawanMetrics.pesananHariIni)
        assertEquals(15_000.0, summary.karyawanMetrics.komisiHariIni, 0.01)
    }

    @Test
    fun `dashboardSummaryUiState reacts dynamically when Room records sales kasbon repayments expenses and deletions`() {
        val now = System.currentTimeMillis()
        val viewModel = ToyaViewModel(app)

        // 1. Kondisi awal Room kosong
        val emptyState = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == 0 && it.activePelangganCount == 0 && it.todayKasMasuk == 0.0
        }
        assertEquals(0.0, emptyState.todayKasMasuk, 0.01)
        assertEquals(0.0, emptyState.todayLabaBersih, 0.01)
        assertEquals(0.0, emptyState.todayPengeluaran, 0.01)
        assertEquals(0, emptyState.todayGallons)
        assertEquals(0, emptyState.todayOrderCount)
        assertEquals(0, emptyState.monthGallons)
        assertEquals(0.0, emptyState.totalPiutangAktif, 0.01)
        assertEquals(0, emptyState.ownerMarginPercent)
        assertEquals("", emptyState.marginPercentText)

        // 2. Tambah pelanggan, produk, dan 1 transaksi Kasbon penuh (4 galon * 6.000 = 24.000)
        var pelangganId = 0
        var txId = 0
        runBlocking(Dispatchers.IO) {
            val produkId = repo.insertProduk(
                Produk(nama_produk = "Galon RO 19L", harga = 6_000.0, syncId = "prod_dyn_1")
            ).toInt()
            pelangganId = repo.insertPelanggan(
                Pelanggan(nama = "Warung Maju", alamat = "Blok A", no_hp = "081234", syncId = "pel_dyn_1")
            ).toInt()
            txId = repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelangganId,
                idKurir = null,
                idProduk = produkId,
                jumlah = 4,
                hargaSatuan = 6_000.0,
                metodeBayar = "-",
                status = "Kasbon",
                uangMuka = 0L,
                sisaKasbon = 24_000L
            ).toInt()
        }

        val afterKasbonTx = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == 1 && it.todayOrderCount == 1 && it.totalPiutangAktif == 24_000.0
        }
        assertEquals(4, afterKasbonTx.todayGallons)
        assertEquals(1, afterKasbonTx.todayOrderCount)
        assertEquals(4, afterKasbonTx.monthGallons)
        assertEquals(0.0, afterKasbonTx.todayKasMasuk, 0.01)
        assertEquals(24_000.0, afterKasbonTx.totalPiutangAktif, 0.01)

        // 3. Lunasi kasbon via Room repository -> Kas Masuk & Laba Bersih naik, Piutang jadi 0
        runBlocking(Dispatchers.IO) {
            repo.bayarKasbonPelanggan(pelangganId = pelangganId, nominalBayar = 24_000.0, metodeBayar = "Cash")
        }

        val afterSettlement = awaitSummaryState(viewModel) {
            it.todayKasMasuk == 24_000.0 && it.totalPiutangAktif == 0.0
        }
        assertEquals(24_000.0, afterSettlement.todayLabaBersih, 0.01)
        assertEquals(100, afterSettlement.ownerMarginPercent)
        assertEquals("100%", afterSettlement.marginPercentText)

        // 4. Tambah pengeluaran Rp 6.000 -> Laba Bersih turun menjadi Rp 18.000 & margin menjadi 75%
        runBlocking(Dispatchers.IO) {
            repo.insertPengeluaran(
                Pengeluaran(
                    tanggal = now,
                    nama_item = "Segel Galon",
                    kategori = "Tisu & Segel Galon",
                    nominal = 6_000.0,
                    syncId = "exp_dyn_1"
                )
            )
        }

        val afterExpense = awaitSummaryState(viewModel) {
            it.todayPengeluaran == 6_000.0 && it.todayLabaBersih == 18_000.0
        }
        assertEquals(75, afterExpense.ownerMarginPercent)
        assertEquals("75%", afterExpense.marginPercentText)

        // 5. Hapus transaksi di Room -> galon, jumlah pesanan, dan activeTransaksiCount kembali 0
        runBlocking(Dispatchers.IO) {
            val savedTx = db.transaksiDao().getDetailById(txId)!!.transaksi
            repo.deleteTransaksi(savedTx, deletedByName = "Pemilik")
        }

        val afterDelete = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == 0 && it.todayGallons == 0
        }
        assertEquals(0, afterDelete.todayOrderCount)
        assertEquals(0, afterDelete.monthGallons)
    }

    @Test
    fun `dashboardSummaryUiState clamps negative profit margin to zero while preserving negative labaBersih`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            val produkId = db.produkDao().insert(
                Produk(nama_produk = "Galon RO", harga = 6_000.0, syncId = "prod_neg_1")
            ).toInt()
            val kurirId = db.kurirDao().insert(
                Kurir(nama = "Kurir Neg", komisi_per_galon = 1_000.0, syncId = "kur_neg_1")
            ).toInt()
            val pelId = db.pelangganDao().insert(
                Pelanggan(nama = "Pak Ali", alamat = "Desa Barat", no_hp = "0819", syncId = "pel_neg_1")
            ).toInt()

            // Penjualan Cash Rp 12.000 (2 galon), komisi Rp 2.000
            repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelId,
                idKurir = kurirId,
                idProduk = produkId,
                jumlah = 2,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )
            // Pengeluaran Rp 30.000 -> Laba Bersih = 12.000 - (2.000 + 30.000) = -20.000
            repo.insertPengeluaran(
                Pengeluaran(
                    tanggal = now,
                    nama_item = "Ganti Filter RO",
                    kategori = "Perawatan Mesin",
                    nominal = 30_000.0,
                    syncId = "exp_neg_1"
                )
            )
        }

        val viewModel = ToyaViewModel(app)
        val summary = awaitSummaryState(viewModel) {
            it.todayKasMasuk == 12_000.0 && it.todayPengeluaran == 30_000.0
        }

        assertEquals(-20_000.0, summary.todayLabaBersih, 0.01)
        assertEquals(0, summary.ownerMarginPercent)
        assertTrue(summary.marginPercentText.startsWith("-"))
    }

    @Test
    fun `dashboardScreen renders KPI values synchronized with Room database`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            val produkId = db.produkDao().insert(
                Produk(nama_produk = "Galon RO 19L", harga = 6_000.0, syncId = "prod_ui_1")
            ).toInt()
            val pelId = db.pelangganDao().insert(
                Pelanggan(nama = "Ibu Rina", alamat = "Desa Timur", no_hp = "081555", syncId = "pel_ui_1")
            ).toInt()

            // 7 galon * 6.000 = 42.000 Tunai Lunas, Pengeluaran = 10.000 -> Laba Bersih = 32.000
            repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelId,
                idKurir = null,
                idProduk = produkId,
                jumlah = 7,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )
            repo.insertPengeluaran(
                Pengeluaran(
                    tanggal = now,
                    nama_item = "Tisu Galon",
                    kategori = "Tisu & Segel Galon",
                    nominal = 10_000.0,
                    syncId = "exp_ui_1"
                )
            )
        }

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)
        composeTestRule.setContent {
            ToyaTheme {
                DashboardScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganViewModel = pelangganViewModel,
                    laporanViewModel = laporanViewModel,
                    perawatanViewModel = perawatanViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Rp 32.000").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_wave_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_summary_today_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rp 32.000", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_piutang_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_ocean_hero_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_water_quality_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_est_month_gallon_cell").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_trend_7d_card").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `dashboardScreen streamlined bento layout displays KPI pair quick ops and CTA without removed cards`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            val produkId = db.produkDao().insert(
                Produk(nama_produk = "Galon RO 19L", harga = 7_000.0, syncId = "prod_bento_1")
            ).toInt()
            val pelId = db.pelangganDao().insert(
                Pelanggan(nama = "Pak Hendra", alamat = "Desa Barat", no_hp = "081234", syncId = "pel_bento_1")
            ).toInt()

            // Jadwal perawatan mendekati jatuh tempo (H-2)
            db.perawatanDao().insert(
                com.example.data.entity.PerawatanItem(
                    nama = "Filter Sedimen RO",
                    intervalHari = 30,
                    terakhirSelesai = now - 28L * 86_400_000L,
                    jadwalBerikutnya = now + 2L * 86_400_000L,
                    syncId = "perawatan_due_soon_1"
                )
            )

            // Hari ini: 5 galon * 7.000 = 35.000
            repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelId,
                idKurir = null,
                idProduk = produkId,
                jumlah = 5,
                hargaSatuan = 7_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )
        }

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)
        composeTestRule.setContent {
            ToyaTheme {
                DashboardScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganViewModel = pelangganViewModel,
                    laporanViewModel = laporanViewModel,
                    perawatanViewModel = perawatanViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Rp 35.000").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // 1. KPI pair & quick TDS action >= 48dp visible above the fold
        composeTestRule.onNodeWithTag("dashboard_summary_today_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_piutang_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_dashboard_quick_tds")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // 2. Redesigned floating capsule header elements (hydro droplet badge, maintenance dot, date-only subtitle, identity area)
        val expectedDateOnly = FormatUtils.formatHeaderDate()
        composeTestRule.onNodeWithTag("dashboard_wave_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_header_hydro_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_header_maintenance_dot", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_header_date_subtitle", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText(expectedDateOnly, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_header_identity_area")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // 3. Single-screen 4-section Bento layout (Hero, Perlu Perhatian, Kondisi Air, and 3 Operational Menus) visible without scrolling
        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_bento_crm_jadwal_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_dashboard_quick_tds").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_ops_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_menu_produk").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_menu_kurir").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_menu_perawatan").assertIsDisplayed()

        // 4. Removed quick-ops and legacy dashboard cards must not appear on Dashboard
        composeTestRule.onNodeWithTag("dashboard_quick_ops_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_ops_pelanggan").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_expense_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_ops_produk").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_ops_kurir").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_ocean_hero_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_trend_7d_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_water_quality_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dashboard_est_month_gallon_cell").assertDoesNotExist()
    }

    @Test
    fun `computeTdsBarMarkerFraction maps pure acceptable and alert zones proportionally`() {
        val pure25 = com.example.ui.components.computeTdsBarMarkerFraction(25.0)
        val pure50 = com.example.ui.components.computeTdsBarMarkerFraction(50.0)
        val acceptable175 = com.example.ui.components.computeTdsBarMarkerFraction(175.0)
        val acceptable300 = com.example.ui.components.computeTdsBarMarkerFraction(300.0)
        val alert450 = com.example.ui.components.computeTdsBarMarkerFraction(450.0)

        org.junit.Assert.assertTrue(pure25 in 0.18f..0.20f)
        org.junit.Assert.assertEquals(0.38f, pure50, 0.005f)
        org.junit.Assert.assertTrue(acceptable175 in 0.55f..0.58f)
        org.junit.Assert.assertEquals(0.75f, acceptable300, 0.005f)
        org.junit.Assert.assertTrue(alert450 > 0.85f)
    }

    @Test
    fun `resolveDashboardTdsSnapshot preserves measuredAtMillis and computes calendar day age accurately`() {
        val zone = java.time.ZoneId.of("Asia/Jakarta")
        val nowMillis = java.time.LocalDateTime.of(2026, 11, 30, 9, 0)
            .atZone(zone).toInstant().toEpochMilli()
        val yesterdayLate = java.time.LocalDateTime.of(2026, 11, 29, 22, 0)
            .atZone(zone).toInstant().toEpochMilli()
        val tenDaysAgo = java.time.LocalDateTime.of(2026, 11, 20, 14, 0)
            .atZone(zone).toInstant().toEpochMilli()

        val point = com.example.util.TdsTrendPoint(
            tanggalSelesai = tenDaysAgo,
            tdsJadiPpm = 50.0,
            tdsBakuPpm = 1_200.0,
            rejectionPercent = 95.8,
            quality = com.example.util.TdsWaterQuality.MURNI,
            sourceName = "Cek Membran RO",
            logSyncId = "tds_log_age_1"
        )
        val snapshot = com.example.ui.components.resolveDashboardTdsSnapshot(latestTdsPoint = point)
        assertEquals(tenDaysAgo, snapshot.measuredAtMillis)

        assertEquals(0L, com.example.ui.components.computeTdsMeasurementAgeDays(nowMillis, nowMillis, zone))
        assertEquals(1L, com.example.ui.components.computeTdsMeasurementAgeDays(yesterdayLate, nowMillis, zone))
        val staleAge = com.example.ui.components.computeTdsMeasurementAgeDays(snapshot.measuredAtMillis, nowMillis, zone)
        assertEquals(10L, staleAge)
        assertTrue((staleAge ?: 0L) > com.example.ui.components.TDS_STALE_THRESHOLD_DAYS)
    }

    @Test
    fun `multi-note FIFO settlement and deleting settled tx stay exact in Room dashboardSummaryUiState`() {
        val now = System.currentTimeMillis()
        val yesterday = now - 24 * 3_600_000L
        lateinit var tx1IdBox: Array<Int>
        var pelId = 0

        runBlocking(Dispatchers.IO) {
            val prodId = db.produkDao().insert(
                Produk(nama_produk = "Galon RO", harga = 6_000.0, syncId = "prod_audit_1")
            ).toInt()
            pelId = db.pelangganDao().insert(
                Pelanggan(nama = "Warung Audit", alamat = "Desa Tengah", no_hp = "08123", syncId = "pel_audit_1")
            ).toInt()

            // Nota #1 kemarin: Rp 30.000, DP 10.000 (sisa 20.000)
            val tx1Id = repo.recordTransaksi(
                tanggal = yesterday,
                idPelanggan = pelId,
                idKurir = null,
                idProduk = prodId,
                jumlah = 5,
                hargaSatuan = 6_000.0,
                metodeBayar = "Bayar Sebagian",
                status = "Kasbon",
                uangMuka = 10_000L,
                sisaKasbon = 20_000L
            ).toInt()
            tx1IdBox = arrayOf(tx1Id)

            // Nota #2 hari ini: Rp 30.000, DP 0 (sisa 30.000)
            repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelId,
                idKurir = null,
                idProduk = prodId,
                jumlah = 5,
                hargaSatuan = 6_000.0,
                metodeBayar = "-",
                status = "Kasbon",
                uangMuka = 0L,
                sisaKasbon = 30_000L
            )

            // Pelanggan bayar Rp 25.000 hari ini (lunasi #1 sisa 20.000 + cicil #2 5.000)
            repo.bayarKasbonPelanggan(pelangganId = pelId, nominalBayar = 25_000.0, metodeBayar = "Cash")
        }

        val viewModel = ToyaViewModel(app)
        val afterPay = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == 2 && it.todayKasMasuk > 0.0
        }
        // Tidak boleh double-count jadi Rp 30.000; harus tepat Rp 25.000
        assertEquals(25_000.0, afterPay.todayKasMasuk, 0.01)
        assertEquals(25_000.0, afterPay.todayLabaBersih, 0.01)

        // Pelanggan kedua: nota hari ini dilunasi lalu dihapus (soft-delete) -> tidak boleh meninggalkan ghost cash
        runBlocking(Dispatchers.IO) {
            val pel2Id = db.pelangganDao().insert(
                Pelanggan(nama = "Pak Ghost", alamat = "Desa Utara", no_hp = "08199", syncId = "pel_ghost_1")
            ).toInt()
            val txGhostId = repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pel2Id,
                idKurir = null,
                idProduk = null,
                jumlah = 2,
                hargaSatuan = 6_000.0,
                metodeBayar = "-",
                status = "Kasbon",
                uangMuka = 0L,
                sisaKasbon = 12_000L
            ).toInt()
            repo.bayarKasbonPelanggan(pelangganId = pel2Id, nominalBayar = 12_000.0, metodeBayar = "Cash")
            val savedGhostTx = db.transaksiDao().getDetailById(txGhostId)!!.transaksi
            repo.deleteTransaksi(savedGhostTx, deletedByName = "Pemilik")
        }

        val afterGhostDelete = awaitSummaryState(viewModel) {
            it.activeTransaksiCount == 2 && it.todayKasMasuk == 25_000.0
        }
        assertEquals(25_000.0, afterGhostDelete.todayKasMasuk, 0.01)

        // Permanent delete juga menghapus KasbonLog tunggal yang yatim
        runBlocking(Dispatchers.IO) {
            val allTxs = db.transaksiDao().getAllOnce()
            val softDeletedGhost = allTxs.first { it.isDeleted }
            repo.permanentDeleteTransaksi(softDeletedGhost)
            val remainingGhostLogs = db.kasbonLogDao().getByPelangganIdOnce(softDeletedGhost.id_pelanggan)
            assertEquals(0, remainingGhostLogs.size)
        }
    }

    @Test
    fun `dashboard keeps Kas Masuk column visible when laba equals kasMasuk and staff click requests HARI_INI filter`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            val produkId = db.produkDao().insert(
                Produk(nama_produk = "Galon RO", harga = 6_000.0, syncId = "prod_col_1")
            ).toInt()
            val pelId = db.pelangganDao().insert(
                Pelanggan(nama = "Ibu Sari", alamat = "Desa Selatan", no_hp = "081444", syncId = "pel_col_1")
            ).toInt()
            // Tanpa komisi & tanpa pengeluaran -> Laba Bersih == Kas Masuk == Rp 18.000
            repo.recordTransaksi(
                tanggal = now,
                idPelanggan = pelId,
                idKurir = null,
                idProduk = produkId,
                jumlah = 3,
                hargaSatuan = 6_000.0,
                metodeBayar = "Cash",
                status = "Lunas",
                uangMuka = 0L,
                sisaKasbon = 0L
            )
        }

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme {
                DashboardScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganViewModel = pelangganViewModel,
                    laporanViewModel = laporanViewModel,
                    perawatanViewModel = perawatanViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Rp 18.000", useUnmergedTree = true)
                .fetchSemanticsNodes().size >= 2
        }
        composeTestRule.waitForIdle()

        // Label kolom kanan kini konsisten "Kas Masuk" dan tetap tampil meski laba == kasMasuk
        composeTestRule.onNodeWithText("Laba Bersih", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Kas Masuk", useUnmergedTree = true).assertIsDisplayed()
        val rpNodes = composeTestRule.onAllNodesWithText("Rp 18.000", useUnmergedTree = true)
        rpNodes[0].assertIsDisplayed()
        rpNodes[1].assertIsDisplayed()

        // Verifikasi helper navigasi staff membuka tab Riwayat dengan filter HARI_INI
        transaksiViewModel.openRiwayatHariIni()
        assertEquals(1, transaksiViewModel.transaksiTab.value)
        assertTrue(transaksiViewModel.pendingRiwayatFilterToday.value)
        transaksiViewModel.consumePendingRiwayatFilterToday()
        org.junit.Assert.assertFalse(transaksiViewModel.pendingRiwayatFilterToday.value)
    }
}

