package com.example

import android.app.Application
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaSectionBanner
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PelangganScreen
import com.example.ui.screens.PengeluaranScreen
import com.example.ui.screens.PerawatanScreen
import com.example.ui.screens.settings.SettingsSectionTitle
import com.example.ui.screens.transaksi.components.PosStickyCheckoutBar
import com.example.ui.theme.ToyaTheme
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiResponsiveAndPerawatanRobolectricTest {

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

    @Composable
    private fun NarrowLargeFontWrapper(
        fontScale: Float = 1.3f,
        content: @Composable () -> Unit
    ) {
        val baseDensity = LocalDensity.current
        val baseConfig = LocalConfiguration.current
        val scaledConfig = Configuration(baseConfig).apply {
            this.fontScale = fontScale
        }
        CompositionLocalProvider(
            LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale),
            LocalConfiguration provides scaledConfig
        ) {
            ToyaTheme {
                content()
            }
        }
    }

    private fun SemanticsNodeInteraction.assertWithinViewport(
        tag: String,
        maxWidthDp: Dp = 360.dp,
        minHeightDp: Dp? = null
    ) {
        val bounds = getBoundsInRoot()
        assertTrue(
            "Expected $tag width > 0dp, was ${bounds.width}",
            bounds.width > 0.dp
        )
        assertTrue(
            "Expected $tag height > 0dp, was ${bounds.height}",
            bounds.height > 0.dp
        )
        assertTrue(
            "Expected $tag left >= -1dp, was ${bounds.left}",
            bounds.left >= (-1).dp
        )
        assertTrue(
            "Expected $tag right <= ${maxWidthDp + 1.dp}, was ${bounds.right}",
            bounds.right <= maxWidthDp + 1.dp
        )
        if (minHeightDp != null) {
            assertTrue(
                "Expected $tag height >= $minHeightDp, was ${bounds.height}",
                bounds.height >= minHeightDp
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `pengeluaranScreen on 360x640 with fontScale 1_3f renders hero summary, collapsible quick add, proportion card, and items cleanly`() {
        val now = System.currentTimeMillis()
        val expenses = listOf(
            Pengeluaran(
                id = 1,
                tanggal = now - 1_800_000L,
                kategori = "Listrik & Air",
                nominal = 120_000.0,
                nama_item = "Token Listrik Pompa RO",
                syncId = "exp_ui_1"
            ),
            Pengeluaran(
                id = 2,
                tanggal = now - 7_200_000L,
                kategori = "Bensin & Transport",
                nominal = 35_000.0,
                nama_item = "Bensin Kurir Antar Galon",
                syncId = "exp_ui_2"
            )
        )

        val viewModel = ToyaViewModel(app)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                PengeluaranScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel,
                    pengeluaranList = expenses
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("pengeluaran_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Filter periode dan kategori >= 48dp dan dalam viewport 360dp
        listOf(
            "filter_date_semua",
            "filter_date_hari_ini",
            "filter_date_minggu_ini",
            "filter_date_bulan_ini",
            "filter_date_rentang"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        // Kartu Hero Ringkasan di atas Catat Cepat
        val heroNode = composeTestRule.onNodeWithTag("pengeluaran_summary_hero_card")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("pengeluaran_hero_top_category")
            .assertIsDisplayed()

        // Kartu Catat Cepat di bawah Hero & tombol aksi >= 48dp
        val quickCard = composeTestRule.onNodeWithTag("card_quick_add_pengeluaran")
            .assertIsDisplayed()
        assertTrue(
            "Expected Hero summary card above Quick Add card",
            heroNode.getBoundsInRoot().top < quickCard.getBoundsInRoot().top
        )
        composeTestRule.onNodeWithTag("btn_pengeluaran_open_full_form")
            .assertIsDisplayed()
            .assertWithinViewport("btn_pengeluaran_open_full_form", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_toggle_quick_add_pengeluaran")
            .assertIsDisplayed()
            .assertWithinViewport("btn_toggle_quick_add_pengeluaran", minHeightDp = 48.dp)

        // Uji perluas Catat Cepat (default diciutkan agar daftar pengeluaran langsung terlihat)
        composeTestRule.onNodeWithTag("btn_toggle_quick_add_pengeluaran").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_quick_save_pengeluaran")
            .assertIsDisplayed()
            .assertWithinViewport("btn_quick_save_pengeluaran", minHeightDp = 48.dp)

        // Uji ciutkan kembali Catat Cepat
        composeTestRule.onNodeWithTag("btn_toggle_quick_add_pengeluaran").performClick()
        composeTestRule.waitForIdle()

        // Gulir ke Proporsi Kategori dan kartu Item Pengeluaran
        composeTestRule.onNodeWithTag("pengeluaran_grid")
            .performScrollToKey("proportion_card")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pengeluaran_proportion_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pengeluaran_grid")
            .performScrollToKey("exp_ui_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_edit_pengeluaran_1")
            .assertIsDisplayed()
            .assertWithinViewport("btn_edit_pengeluaran_1", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_delete_pengeluaran_1")
            .assertIsDisplayed()
            .assertWithinViewport("btn_delete_pengeluaran_1", minHeightDp = 48.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `perawatanScreen on 360x640 with fontScale 1_3f renders hero cards, bento tiles, schedule, history, ro, and cip tabs cleanly`() {
        val now = System.currentTimeMillis()
        val oneDayMs = 86_400_000L
        runBlocking(Dispatchers.IO) {
            db.perawatanDao().insert(
                PerawatanItem(
                    id = 1,
                    nama = "Cek TDS Air Baku & Produk",
                    intervalHari = 7,
                    terakhirSelesai = now - 10 * oneDayMs,
                    jadwalBerikutnya = now - 3 * oneDayMs,
                    syncId = "default_perawatan_cek_tds"
                )
            )
            db.perawatanDao().insert(
                PerawatanItem(
                    id = 2,
                    nama = "Cuci / CIP Membran RO",
                    intervalHari = 90,
                    terakhirSelesai = now - 10 * oneDayMs,
                    jadwalBerikutnya = now + 80 * oneDayMs,
                    syncId = "default_perawatan_membran_ro"
                )
            )
            db.perawatanLogDao().insert(
                PerawatanLog(
                    id = 1,
                    perawatanSyncId = "default_perawatan_cek_tds",
                    namaPerawatan = "Cek TDS Air Baku & Produk",
                    tanggalSelesai = now - 2 * oneDayMs,
                    biaya = 45_000.0,
                    catatan = "TDS produk 12 ppm, membran normal",
                    pengeluaranSyncId = "exp_perawatan_1",
                    syncId = "log_ui_1"
                )
            )
            Unit
        }

        val viewModel = ToyaViewModel(app)
        viewModel.sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = "owner_ui_1",
            ownerName = "Pak Owner",
            depotName = "Depot Toya Murni",
            phoneNumber = "081234567890",
            address = "Jl. Sumber Air No. 1",
            receiptFooter = "Terima kasih"
        )
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                PerawatanScreen(
                    viewModel = viewModel,
                    perawatanViewModel = perawatanViewModel
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("perawatan_screen")
                .fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithTag("perawatan_summary_banner")
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // 3 tab atas khusus RO tampil rapi & memenuhi target sentuh >= 48dp (tab Stok Toren sudah dihapus)
        listOf(
            "tab_jadwal_perawatan",
            "tab_riwayat_perawatan",
            "tab_cek_membran_perawatan"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }
        composeTestRule.onNodeWithTag("tab_stok_toren_perawatan").assertDoesNotExist()

        // Tab 0: Jadwal — Hero Overview + Panduan + Kartu Jadwal
        composeTestRule.onNodeWithTag("perawatan_summary_banner")
            .assertIsDisplayed()
            .assertWithinViewport("perawatan_summary_banner")
        composeTestRule.onNodeWithTag("btn_panduan_perawatan")
            .assertIsDisplayed()
            .assertWithinViewport("btn_panduan_perawatan", minHeightDp = 48.dp)

        composeTestRule.onNodeWithTag("perawatan_jadwal_grid")
            .performScrollToKey("default_perawatan_cek_tds")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perawatan_card_default_perawatan_cek_tds")
            .assertIsDisplayed()
            .assertWithinViewport("perawatan_card_default_perawatan_cek_tds")
        composeTestRule.onNodeWithTag("btn_selesai_perawatan_1")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_selesai_perawatan_1", minHeightDp = 48.dp)

        // Tab 1: Riwayat — Grafik Analitik, Ringkasan Hero & Daftar Log
        composeTestRule.onNodeWithTag("tab_riwayat_perawatan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perawatan_riwayat_grid")
            .performScrollToKey("history_summary")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perawatan_history_summary_banner")
            .assertIsDisplayed()
            .assertWithinViewport("perawatan_history_summary_banner")

        composeTestRule.onNodeWithTag("perawatan_riwayat_grid")
            .performScrollToKey("log_ui_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perawatan_log_card_log_ui_1")
            .assertIsDisplayed()
            .assertWithinViewport("perawatan_log_card_log_ui_1")

        // Tab 2: Cek Membran (RO Health & Kalkulator CIP)
        composeTestRule.onNodeWithTag("tab_cek_membran_perawatan").performClick()
        composeTestRule.waitForIdle()
        listOf("subtab_ro_health", "subtab_ro_cip").forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }
        composeTestRule.onNodeWithTag("card_ro_health_status_banner")
            .assertIsDisplayed()
            .assertWithinViewport("card_ro_health_status_banner")

        composeTestRule.onNodeWithTag("subtab_ro_cip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_cip_hero_banner")
            .assertIsDisplayed()
            .assertWithinViewport("card_cip_hero_banner")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1024dp")
    fun `dashboardScreen on 840dp tablet renders two-column bento layout without overlap or clipping`() {
        val now = System.currentTimeMillis()
        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        val samplePelanggan = Pelanggan(
            id = 201,
            nama = "Warung Sumber Makmur",
            alamat = "Jl. Merpati No. 12",
            no_hp = "081211112222",
            sisa_kasbon = 28_000.0,
            syncId = "pel_bento_201"
        )
        val sampleKurir = Kurir(
            id = 1,
            nama = "Andi",
            komisi_per_galon = 1_500.0,
            syncId = "kur_bento_1"
        )
        val sampleProduk = Produk(
            id = 1,
            nama_produk = "Air RO 19L",
            harga = 7_000.0,
            syncId = "prod_bento_1"
        )
        val sampleTransaksi = listOf(
            TransaksiDetail(
                transaksi = Transaksi(
                    id = 301,
                    tanggal = now,
                    id_pelanggan = 201,
                    id_kurir = 1,
                    id_produk = 1,
                    jumlah = 6,
                    harga_satuan = 7_000.0,
                    total_harga = 42_000.0,
                    total_komisi = 9_000.0,
                    metode_bayar = "Cash",
                    status = "Lunas",
                    syncId = "tx_bento_301"
                ),
                pelanggan = samplePelanggan,
                kurir = sampleKurir,
                produk = sampleProduk
            )
        )
        val sampleUiModels = listOf(
            PelangganUiModel(
                pelanggan = samplePelanggan,
                estimatedIntervalDays = 4,
                crmPrediction = CrmOrderPrediction(
                    status = CrmOrderStatus.DUE_SOON,
                    daysUntilExpected = 1,
                    averageIntervalDays = 4,
                    avgGallonsPerOrder = 6,
                    lastOrderMillis = now - 3 * 86_400_000L,
                    badgeText = "Besok pesan",
                    priorityScore = 70
                )
            )
        )

        composeTestRule.setContent {
            ToyaTheme {
                DashboardScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganViewModel = pelangganViewModel,
                    laporanViewModel = laporanViewModel,
                    perawatanViewModel = perawatanViewModel,
                    transaksiList = sampleTransaksi,
                    pelangganList = listOf(samplePelanggan),
                    pengeluaranList = emptyList(),
                    pelangganUiModels = sampleUiModels,
                    isOfflineMode = true,
                    isKaryawan = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_bento_two_column")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_two_column", maxWidthDp = 840.dp)

        val leftHeroBounds = composeTestRule.onNodeWithTag("dashboard_summary_today_card")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_summary_today_card", maxWidthDp = 840.dp) }
            .getBoundsInRoot()

        val rightTdsBounds = composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_bento_tds_meter_bar", maxWidthDp = 840.dp) }
            .getBoundsInRoot()

        assertTrue(
            "Expected left hero column (${leftHeroBounds.right}) to sit strictly left of right TDS column (${rightTdsBounds.left})",
            leftHeroBounds.right <= rightTdsBounds.left
        )

        composeTestRule.onNodeWithTag("dashboard_hero_7d_momentum_tray", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_hero_7d_momentum_tray", maxWidthDp = 840.dp)

        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dashboard_bento_ops_section")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_ops_section", maxWidthDp = 840.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `dashboardScreen in darkTheme renders 7d momentum tray inside hero card and all bento sections within viewport`() {
        val now = System.currentTimeMillis()
        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        val pelanggan = Pelanggan(
            id = 501,
            nama = "Depot Mitra Jaya",
            alamat = "Jl. Tirta No. 8",
            no_hp = "081233334444",
            sisa_kasbon = 0.0,
            syncId = "pel_dark_501"
        )
        val produk = Produk(
            id = 1,
            nama_produk = "Air RO 19L",
            harga = 8_000.0,
            syncId = "prod_dark_1"
        )
        val txList = listOf(
            TransaksiDetail(
                transaksi = Transaksi(
                    id = 502,
                    tanggal = now,
                    id_pelanggan = pelanggan.id,
                    id_kurir = null,
                    id_produk = produk.id,
                    jumlah = 4,
                    harga_satuan = 8_000.0,
                    total_harga = 32_000.0,
                    total_komisi = 0.0,
                    metode_bayar = "Cash",
                    status = "Lunas",
                    syncId = "tx_dark_502"
                ),
                pelanggan = pelanggan,
                kurir = null,
                produk = produk
            )
        )

        composeTestRule.setContent {
            ToyaTheme(darkTheme = true) {
                DashboardScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganViewModel = pelangganViewModel,
                    laporanViewModel = laporanViewModel,
                    perawatanViewModel = perawatanViewModel,
                    transaksiList = txList,
                    pelangganList = listOf(pelanggan),
                    pengeluaranList = emptyList(),
                    isOfflineMode = true,
                    isKaryawan = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_wave_header")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_wave_header", maxWidthDp = 411.dp)

        composeTestRule.onNodeWithTag("dashboard_summary_today_card")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_summary_today_card", maxWidthDp = 411.dp)

        composeTestRule.onNodeWithTag("dashboard_hero_7d_momentum_tray", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_hero_7d_momentum_tray", maxWidthDp = 411.dp)

        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_tds_meter_bar", maxWidthDp = 411.dp)

        composeTestRule.onNodeWithTag("dashboard_bento_ops_section")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_ops_section", maxWidthDp = 411.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h800dp")
    fun `pelangganScreen on 960dp tablet renders canonical list-detail split pane and updates detail live on selection`() {
        val now = System.currentTimeMillis()
        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)

        val pelanggan = Pelanggan(
            id = 401,
            nama = "Ibu Rina Santoso",
            alamat = "Jl. Melati Indah No. 25",
            no_hp = "081299998888",
            sisa_kasbon = 36_000.0,
            syncId = "pel_split_401"
        )
        val kurir = Kurir(
            id = 2,
            nama = "Budi",
            komisi_per_galon = 1_500.0,
            syncId = "kur_split_2"
        )
        val produk = Produk(
            id = 1,
            nama_produk = "Air RO 19L",
            harga = 9_000.0,
            syncId = "prod_split_1"
        )
        val txList = listOf(
            TransaksiDetail(
                transaksi = Transaksi(
                    id = 402,
                    tanggal = now - 86_400_000L,
                    id_pelanggan = pelanggan.id,
                    id_kurir = kurir.id,
                    id_produk = produk.id,
                    jumlah = 4,
                    harga_satuan = 9_000.0,
                    total_harga = 36_000.0,
                    total_komisi = 6_000.0,
                    metode_bayar = "Cash",
                    status = "Kasbon",
                    syncId = "tx_split_402"
                ),
                pelanggan = pelanggan,
                kurir = kurir,
                produk = produk
            )
        )
        val uiModels = listOf(
            PelangganUiModel(
                pelanggan = pelanggan,
                estimatedIntervalDays = 5,
                crmPrediction = CrmOrderPrediction(
                    status = CrmOrderStatus.DUE_SOON,
                    daysUntilExpected = 1,
                    averageIntervalDays = 5,
                    avgGallonsPerOrder = 4,
                    lastOrderMillis = now - 4 * 86_400_000L,
                    badgeText = "Besok pesan",
                    priorityScore = 50
                )
            )
        )

        composeTestRule.setContent {
            ToyaTheme {
                PelangganScreen(
                    viewModel = viewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    pelangganUiModels = uiModels,
                    transaksiList = txList,
                    isKaryawan = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pelanggan_list_detail_layout")
            .assertIsDisplayed()
            .assertWithinViewport("pelanggan_list_detail_layout", maxWidthDp = 960.dp)

        val splitPaneBounds = composeTestRule.onNodeWithTag("pelanggan_split_detail_pane")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("pelanggan_split_detail_pane", maxWidthDp = 960.dp) }
            .getBoundsInRoot()

        assertTrue(
            "Expected split detail pane to occupy right side of 960dp viewport, left was ${splitPaneBounds.left}",
            splitPaneBounds.left >= 300.dp
        )

        // Sebelum ada pelanggan dipilih, panel kanan menampilkan empty selection state
        val emptySelectionTitle = app.getString(R.string.pelanggan_list_detail_empty_title)
        composeTestRule.onNodeWithText(emptySelectionTitle).assertIsDisplayed()

        // Ketuk pelanggan di daftar kiri -> panel detail langsung terisi di sebelah kanan
        composeTestRule.onNodeWithText("Ibu Rina Santoso").performClick()
        composeTestRule.waitForIdle()

        val detailBounds = composeTestRule.onNodeWithTag("pelanggan_detail_screen")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("pelanggan_detail_screen", maxWidthDp = 960.dp) }
            .getBoundsInRoot()

        assertTrue(
            "Expected live detail view inside right pane (left >= 300dp), was ${detailBounds.left}",
            detailBounds.left >= 300.dp
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `posStickyCheckoutBar status pill and TalkBack semantics cover Lunas, Kasbon, DP, heading, liveRegion, and stateDescription`() {
        var metodeBayar by mutableStateOf("Cash")
        var status by mutableStateOf("Lunas")
        var uangMuka by mutableStateOf(0L)
        var filterSelected by mutableStateOf(true)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.25f) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ToyaSectionBanner(
                        title = "Katalog Produk",
                        subtitle = "Daftar harga isi ulang",
                        badgeText = "4 item",
                        accentColor = MaterialTheme.colorScheme.primary,
                        onAccentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    SettingsSectionTitle(
                        title = "Keamanan & Cadangan",
                        modifier = Modifier.testTag("settings_section_heading_test")
                    )
                    ToyaFilterPill(
                        label = "Semua",
                        selected = filterSelected,
                        onClick = { filterSelected = !filterSelected },
                        modifier = Modifier.testTag("a11y_filter_pill_test")
                    )
                    PosStickyCheckoutBar(
                        jumlahProvider = { 5 },
                        totalHargaProvider = { 35_000.0 },
                        isBusyAction = false,
                        onSaveClick = {},
                        metodeBayar = metodeBayar,
                        status = status,
                        uangMuka = uangMuka
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verifikasi TalkBack heading semantics pada banner & header pengaturan
        val isHeadingMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        composeTestRule.onNodeWithText("Katalog Produk").assert(isHeadingMatcher)
        composeTestRule.onNodeWithTag("settings_section_heading_test").assert(isHeadingMatcher)

        // 2. Verifikasi TalkBack stateDescription pada pil filter sebelum & sesudah toggle
        val selectedDesc = app.getString(R.string.a11y_state_selected)
        val unselectedDesc = app.getString(R.string.a11y_state_not_selected)
        composeTestRule.onNodeWithTag("a11y_filter_pill_test")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, selectedDesc))
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("a11y_filter_pill_test")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, unselectedDesc))

        // 3. Verifikasi LiveRegion Polite pada ringkasan checkout POS & status pil Lunas / Kasbon / DP
        composeTestRule.onNodeWithTag("pos_checkout_summary")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        composeTestRule.onNodeWithTag("pos_checkout_status_pill")
            .assertIsDisplayed()
            .assertTextContains("Tunai • Lunas")
        composeTestRule.onNodeWithTag("btn_simpan_transaksi")
            .assertIsDisplayed()
            .assertWithinViewport("btn_simpan_transaksi", maxWidthDp = 360.dp, minHeightDp = 48.dp)

        // Ubah ke Kasbon penuh
        composeTestRule.runOnIdle {
            status = "Kasbon"
            uangMuka = 0L
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_checkout_status_pill")
            .assertIsDisplayed()
            .assertTextContains("Kasbon")

        // Ubah ke DP sebagian (uang muka Rp 20.000 dari Rp 35.000 -> sisa Rp 15.000)
        composeTestRule.runOnIdle {
            status = "Kasbon"
            metodeBayar = "Cash"
            uangMuka = 20_000L
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_checkout_status_pill")
            .assertIsDisplayed()
            .assertTextContains("DP • Sisa", substring = true)
            .assertTextContains("15.000", substring = true)
    }
}
