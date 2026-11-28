package com.example

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.ui.components.LaporanFinancialOverviewSection
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.screens.LaporanScreen
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.toyaColors
import com.example.util.LaporanFinanceCalculator
import com.example.viewmodel.LaporanPeriode
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaporanScreenRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getInstance(app)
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
    fun `laporanFinancialOverviewSection renders populated bento cards and large currency inside IntrinsicSize Max without crash`() {
        val now = System.currentTimeMillis()
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = emptyList(),
            allPengeluaran = listOf(
                Pengeluaran(
                    id = 1,
                    tanggal = now,
                    nama_item = "Listrik Depot",
                    kategori = "Listrik & Air",
                    nominal = 50_000.0,
                    syncId = "exp_bento_1"
                )
            ),
            allKasbonLogs = listOf(
                KasbonLog(
                    id = 1,
                    id_pelanggan = 1,
                    tanggal = now,
                    jumlah_bayar = 987_654_321.0,
                    sisa_kasbon_sebelum = 987_654_321.0,
                    sisa_kasbon_sesudah = 0.0,
                    metode_bayar = "Cash",
                    syncId = "log_bento_1"
                )
            ),
            allPelanggan = emptyList(),
            startTime = 0L,
            endTime = now + 86_400_000L
        )
        val monthlyComparison = LaporanFinanceCalculator.calculateMonthlyComparison(
            allTransaksi = emptyList(),
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            allPelanggan = emptyList(),
            nowMillis = now
        )

        composeTestRule.setContent {
            ToyaTheme {
                Box(modifier = Modifier.width(380.dp).padding(16.dp)) {
                    LaporanFinancialOverviewSection(
                        summary = summary,
                        monthlyComparison = monthlyComparison,
                        showMonthlyComparison = true,
                        profitColor = MaterialTheme.toyaColors.success,
                        lossColor = MaterialTheme.toyaColors.danger,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `toyaAdaptiveCurrencyText supports IntrinsicSize Max row without subcompose crash`() {
        composeTestRule.setContent {
            ToyaTheme {
                Row(
                    modifier = Modifier
                        .width(260.dp)
                        .height(IntrinsicSize.Max)
                ) {
                    ToyaAdaptiveCurrencyText(
                        amount = 999_888_777.0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    ToyaAdaptiveCurrencyText(
                        amount = 15_000.0,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `laporanScreen opens with populated transactions expenses kasbon logs and switches tabs without crash`() {
        val now = System.currentTimeMillis()
        val yesterday = now - 86_400_000L

        runBlocking(Dispatchers.IO) {
            val pelangganId = db.pelangganDao().insert(
                Pelanggan(
                    nama = "Pak Budi",
                    alamat = "Desa Sukamaju",
                    no_hp = "081234567890",
                    sisa_kasbon = 35_000.0,
                    syncId = "pel_lap_1"
                )
            ).toInt()
            val kurirId = db.kurirDao().insert(
                Kurir(
                    nama = "Andi Kurir",
                    komisi_per_galon = 1_500.0,
                    syncId = "kur_lap_1"
                )
            ).toInt()
            val produkId = db.produkDao().insert(
                Produk(
                    nama_produk = "Air RO 19L",
                    harga = 7_000.0,
                    syncId = "prod_lap_1"
                )
            ).toInt()

            db.transaksiDao().insert(
                Transaksi(
                    tanggal = now - 10_000L,
                    id_pelanggan = pelangganId,
                    id_kurir = kurirId,
                    id_produk = produkId,
                    jumlah = 10,
                    harga_satuan = 7_000.0,
                    total_harga = 70_000.0,
                    total_komisi = 15_000.0,
                    metode_bayar = "Cash",
                    status = "Lunas",
                    syncId = "tx_lap_1"
                )
            )
            db.transaksiDao().insert(
                Transaksi(
                    tanggal = yesterday,
                    id_pelanggan = pelangganId,
                    id_kurir = kurirId,
                    id_produk = produkId,
                    jumlah = 5,
                    harga_satuan = 7_000.0,
                    total_harga = 35_000.0,
                    total_komisi = 7_500.0,
                    metode_bayar = "Cash",
                    status = "Kasbon",
                    sisaKasbon = 35_000L,
                    syncId = "tx_lap_2"
                )
            )
            db.pengeluaranDao().insert(
                Pengeluaran(
                    tanggal = now - 5_000L,
                    nama_item = "Tisu Galon",
                    kategori = "Tisu & Segel Galon",
                    nominal = 20_000.0,
                    syncId = "exp_lap_1"
                )
            )
            db.kasbonLogDao().insert(
                KasbonLog(
                    id_pelanggan = pelangganId,
                    tanggal = now - 2_000L,
                    jumlah_bayar = 15_000.0,
                    sisa_kasbon_sebelum = 50_000.0,
                    sisa_kasbon_sesudah = 35_000.0,
                    metode_bayar = "Transfer",
                    syncId = "log_lap_1"
                )
            )
        }

        val viewModel = ToyaViewModel(app)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        laporanViewModel.setLaporanPeriode(LaporanPeriode.BULAN_INI)

        composeTestRule.setContent {
            ToyaTheme {
                LaporanScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("laporan_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("laporan_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_laporan_calendar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_laporan_period_summary_metrics").assertIsDisplayed()

        // Verify all 5 period tabs are rendered in a single horizontal row
        val chipTags = listOf(
            "chip_periode_hari_ini",
            "chip_periode_minggu_ini",
            "chip_periode_bulan_ini",
            "chip_periode_tahun_ini",
            "chip_periode_semua"
        )
        val chipTopCoords = chipTags.map { tag ->
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
        }
        org.junit.Assert.assertTrue(
            "All 5 period tabs must align on a single horizontal row",
            chipTopCoords.distinct().size == 1
        )

        // Switch periods, sub-tabs, and scroll down through cards + detail tabs
        composeTestRule.onNodeWithTag("chip_periode_hari_ini").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chip_periode_bulan_ini").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_section_tabs")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_laporan_section_analitik").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_laporan_section_rincian").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_detail_tabs_header")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_laporan_pelunasan").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_laporan_pengeluaran").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_laporan_transaksi").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_section_tabs")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_laporan_section_ringkasan").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `laporanScreen renders empty period state cleanly without crash`() {
        val viewModel = ToyaViewModel(app)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        laporanViewModel.setLaporanPeriode(LaporanPeriode.HARI_INI)

        composeTestRule.setContent {
            ToyaTheme {
                LaporanScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("laporan_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("laporan_screen").assertIsDisplayed()
    }
}
