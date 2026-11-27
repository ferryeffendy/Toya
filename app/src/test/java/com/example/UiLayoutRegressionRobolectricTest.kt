package com.example

import android.app.Application
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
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
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.TangkiRefill
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.ReceiptDialog
import com.example.ui.navigation.ToyaNavIcons
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.PengeluaranScreen
import com.example.ui.screens.PerawatanScreen
import com.example.ui.screens.TransaksiScreen
import com.example.ui.screens.pelanggan.PelangganDetailContent
import com.example.ui.screens.transaksi.CatatPenjualanTab
import com.example.ui.theme.ToyaTheme
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.util.CustomerSpendStats
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.LaporanPeriode
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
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
class UiLayoutRegressionRobolectricTest {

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
    @Config(sdk = [36], qualifiers = "w360dp-h800dp")
    fun `transaksiScreen inside Scaffold with FloatingBottomNav renders compact tabs and visible POS form`() {
        runBlocking(Dispatchers.IO) {
            db.produkDao().insert(
                Produk(
                    nama_produk = "Air RO 19L",
                    harga = 7_000.0,
                    syncId = "prod_ui_reg_1"
                )
            )
            db.pelangganDao().insert(
                Pelanggan(
                    nama = "Pak Budi",
                    alamat = "Jl. Kenanga No. 8",
                    no_hp = "081234567890",
                    sisa_kasbon = 0.0,
                    syncId = "pel_ui_reg_1"
                )
            )
        }

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme {
                Scaffold(
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = ToyaScreen.TRANSAKSI,
                            onDestinationSelected = {}
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        TransaksiScreen(
                            viewModel = viewModel,
                            transaksiViewModel = transaksiViewModel,
                            pelangganViewModel = pelangganViewModel,
                            isOfflineMode = true
                        )
                    }
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("transaksi_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Segmented tabs must stay compact (<= 72dp) rather than stretching vertically
        val catatTabNode = composeTestRule.onNodeWithTag("tab_catat_penjualan")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTrue(
            "Expected tab_catat_penjualan height <= 72dp, was ${catatTabNode.getBoundsInRoot().height}",
            catatTabNode.getBoundsInRoot().height <= 72.dp
        )

        val riwayatTabNode = composeTestRule.onNodeWithTag("tab_riwayat_penjualan")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTrue(
            "Expected tab_riwayat_penjualan height <= 72dp, was ${riwayatTabNode.getBoundsInRoot().height}",
            riwayatTabNode.getBoundsInRoot().height <= 72.dp
        )

        // POS form must be immediately visible beneath tabs without scrolling past the tab bar
        composeTestRule.onNodeWithTag("input_cari_pelanggan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_quick_add_pelanggan").assertIsDisplayed()

        // Bottom nav touch target must meet >= 48dp
        composeTestRule.onNodeWithTag("floating_nav_transaksi")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Switching to Riwayat Penjualan must display history controls cleanly
        composeTestRule.onNodeWithTag("tab_riwayat_penjualan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_search_transaksi").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun `laporanScreen displays calendar button and all 5 period chips with 48dp touch targets`() {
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

        composeTestRule.onNodeWithTag("btn_laporan_calendar")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        listOf(
            "chip_periode_hari_ini",
            "chip_periode_minggu_ini",
            "chip_periode_bulan_ini",
            "chip_periode_tahun_ini",
            "chip_periode_semua"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp")
    fun `receiptDialog renders preview card and action buttons on narrow phone width without clipping`() {
        val now = System.currentTimeMillis()
        val detail = TransaksiDetail(
            transaksi = Transaksi(
                id = 101,
                tanggal = now,
                id_pelanggan = 1,
                id_kurir = 1,
                id_produk = 1,
                jumlah = 3,
                harga_satuan = 7_000.0,
                total_harga = 21_000.0,
                total_komisi = 4_500.0,
                metode_bayar = "Cash",
                status = "Lunas",
                syncId = "tx_receipt_ui_1",
                waterType = Transaksi.WATER_TYPE_RO
            ),
            pelanggan = Pelanggan(
                id = 1,
                nama = "Ibu Sari",
                alamat = "Perum Griya Indah Blok B2",
                no_hp = "081234567890",
                syncId = "pel_receipt_ui_1"
            ),
            kurir = Kurir(
                id = 1,
                nama = "Rudi Kurir",
                komisi_per_galon = 1_500.0,
                syncId = "kur_receipt_ui_1"
            ),
            produk = Produk(
                id = 1,
                nama_produk = "Air RO 19L",
                harga = 7_000.0,
                syncId = "prod_receipt_ui_1"
            )
        )
        val receiptData = ActiveReceiptDialog(
            title = "Nota Transaksi",
            receiptText = """
                DEPOT SANTOYA
                No. Nota: TRX-0101
                Tanggal: 25/11/2026
                Pelanggan: Ibu Sari
                TOTAL: Rp 21.000
                Status: LUNAS
            """.trimIndent(),
            customerPhone = "081234567890",
            data = detail
        )
        val depotProfile = DepotProfile(
            depotName = "Depot Santoya",
            address = "Jl. Merdeka No. 12",
            phoneNumber = "081234567890",
            subscriptionTier = DepotProfile.TIER_FREE
        )

        composeTestRule.setContent {
            ToyaTheme {
                ReceiptDialog(
                    dialogData = receiptData,
                    depotProfile = depotProfile,
                    isOwner = true,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_close_receipt_dialog")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("receipt_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_print_bluetooth")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("btn_share_wa_image")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("btn_share_wa_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    // =========================================================================
    // SKENARIO LAYAR SEMPIT (w360dp-h640dp-xxhdpi) + SKALA FONT BESAR (1.3f)
    // =========================================================================

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `dashboardScreen on 360x640 with fontScale 1_3f renders bento cards and action targets without clipping`() {
        val now = System.currentTimeMillis()
        val samplePelanggan = Pelanggan(
            id = 1,
            nama = "Warung Sumber Makmur Abadi",
            alamat = "Perum Griya Melati Indah Blok C12 No. 45",
            no_hp = "081234567890",
            sisa_kasbon = 85_000.0,
            syncId = "pel_dash_360"
        )
        val sampleKurir = Kurir(
            id = 1,
            nama = "Andi Pratama",
            komisi_per_galon = 1_500.0,
            syncId = "kur_dash_360"
        )
        val sampleProduk = Produk(
            id = 1,
            nama_produk = "Air RO Premium 19L",
            harga = 7_000.0,
            syncId = "prod_dash_360"
        )
        val sampleTx = TransaksiDetail(
            transaksi = Transaksi(
                id = 10,
                tanggal = now,
                id_pelanggan = 1,
                id_kurir = 1,
                id_produk = 1,
                jumlah = 12,
                harga_satuan = 7_000.0,
                total_harga = 84_000.0,
                total_komisi = 18_000.0,
                metode_bayar = "Cash",
                status = "Lunas",
                syncId = "tx_dash_360"
            ),
            pelanggan = samplePelanggan,
            kurir = sampleKurir,
            produk = sampleProduk
        )
        val uiModels = listOf(
            PelangganUiModel(
                pelanggan = samplePelanggan,
                estimatedIntervalDays = 4,
                crmPrediction = CrmOrderPrediction(
                    status = CrmOrderStatus.OVERDUE,
                    daysUntilExpected = -2,
                    averageIntervalDays = 4,
                    avgGallonsPerOrder = 5,
                    lastOrderMillis = now - 6 * 86_400_000L,
                    badgeText = "Telat 2 hr",
                    priorityScore = 90
                )
            )
        )
        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                Scaffold(
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = ToyaScreen.DASHBOARD,
                            onDestinationSelected = {}
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        DashboardScreen(
                            viewModel = viewModel,
                            transaksiViewModel = transaksiViewModel,
                            pelangganViewModel = pelangganViewModel,
                            laporanViewModel = laporanViewModel,
                            perawatanViewModel = perawatanViewModel,
                            transaksiList = listOf(sampleTx),
                            pelangganList = listOf(samplePelanggan),
                            pengeluaranList = emptyList(),
                            pelangganUiModels = uiModels,
                            isOfflineMode = true
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_wave_header")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_wave_header")
        composeTestRule.onNodeWithTag("dashboard_settings_button")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_settings_button", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("dashboard_summary_today_card")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_summary_today_card")
        composeTestRule.onNodeWithTag("dashboard_piutang_card")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_piutang_card")
        composeTestRule.onNodeWithTag("dashboard_bento_crm_jadwal_card")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_crm_jadwal_card")
        composeTestRule.onNodeWithTag("btn_pos_catat_nota_baru")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_pos_catat_nota_baru", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_tds_meter_bar")
        composeTestRule.onNodeWithTag("btn_dashboard_quick_tds")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_dashboard_quick_tds")

        listOf(
            "dashboard_bento_menu_produk",
            "dashboard_bento_menu_kurir",
            "dashboard_bento_menu_perawatan"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .performScrollTo()
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        // Pastikan ketiga kartu operasional tidak bertumpuk horizontal
        val produkBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_produk").getBoundsInRoot()
        val kurirBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_kurir").getBoundsInRoot()
        val rawatBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_perawatan").getBoundsInRoot()
        assertTrue(
            "Expected produk card right (${produkBounds.right}) <= kurir card left (${kurirBounds.left})",
            produkBounds.right <= kurirBounds.left + 1.dp
        )
        assertTrue(
            "Expected kurir card right (${kurirBounds.right}) <= rawat card left (${rawatBounds.left})",
            kurirBounds.right <= rawatBounds.left + 1.dp
        )

        // Navigasi bawah tetap >= 48dp dan tidak keluar layar
        composeTestRule.onNodeWithTag("floating_nav_dashboard")
            .assertIsDisplayed()
            .assertWithinViewport("floating_nav_dashboard", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("floating_nav_transaksi")
            .assertIsDisplayed()
            .assertWithinViewport("floating_nav_transaksi", minHeightDp = 48.dp)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `catatPenjualanTab on 360x640 with fontScale 1_3f keeps save CTA and payment chips within bounds`() {
        val sampleProdukList = listOf(
            Produk(id = 1, nama_produk = "Air RO Premium 19L", harga = 7_000.0, syncId = "p1"),
            Produk(id = 2, nama_produk = "Air Mineral Pegunungan 19L", harga = 6_000.0, syncId = "p2")
        )
        val sampleKurirList = listOf(
            Kurir(id = 1, nama = "Budi Santoso", komisi_per_galon = 1_500.0, syncId = "k1")
        )
        val samplePelangganList = listOf(
            Pelanggan(
                id = 1,
                nama = "Ibu Ratna Wulandari",
                alamat = "Jl. Cendrawasih Raya No. 28B RT 03/05",
                no_hp = "081298765432",
                sisa_kasbon = 42_000.0,
                harga_khusus = 6_500.0,
                id_kurir_langganan = 1,
                syncId = "c1"
            )
        )

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        transaksiViewModel.onPelangganSelected(1)
        transaksiViewModel.setTxProdukId(1, 6_500.0)
        transaksiViewModel.setTxJumlah(12)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                Scaffold(
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = ToyaScreen.TRANSAKSI,
                            onDestinationSelected = {}
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        CatatPenjualanTab(
                            transaksiViewModel = transaksiViewModel,
                            pelangganViewModel = pelangganViewModel,
                            pelangganList = samplePelangganList,
                            produkList = sampleProdukList,
                            kurirList = sampleKurirList,
                            effectiveKasbonByCustomer = mapOf(1 to 42_000.0)
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        // Tombol Simpan Transaksi sticky bottom bar harus tampil penuh, >= 48dp, tidak terpotong
        composeTestRule.onNodeWithTag("btn_simpan_transaksi")
            .assertIsDisplayed()
            .assertWithinViewport("btn_simpan_transaksi", minHeightDp = 48.dp)

        // Input cari pelanggan & aksi tambah pelanggan cepat
        composeTestRule.onNodeWithTag("input_cari_pelanggan")
            .assertIsDisplayed()
            .assertWithinViewport("input_cari_pelanggan")
        composeTestRule.onNodeWithTag("btn_quick_add_pelanggan")
            .assertIsDisplayed()
            .assertWithinViewport("btn_quick_add_pelanggan")

        // Pemilih tanggal & kurir
        composeTestRule.onNodeWithTag("btn_pos_date_picker")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_pos_date_picker", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_pos_courier_dropdown")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_pos_courier_dropdown", minHeightDp = 48.dp)

        // Stepper jumlah galon
        composeTestRule.onNodeWithTag("btn_minus_galon")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_minus_galon", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_plus_galon")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("btn_plus_galon", minHeightDp = 48.dp)

        // Chip metode bayar & status Lunas / Kasbon tetap >= 48dp dan tidak keluar batas 360dp
        listOf(
            "chip_metode_cash",
            "chip_metode_qris",
            "chip_metode_transfer",
            "chip_status_lunas",
            "chip_status_kasbon"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .performScrollTo()
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        // Beralih ke status Kasbon agar panel DP ikut teruji pada layar sempit
        composeTestRule.onNodeWithTag("chip_status_kasbon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_pos_dp")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("input_pos_dp")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `pelangganDetailScreen on 360x640 with fontScale 1_3f renders 3 tabs and action buttons cleanly`() {
        val now = System.currentTimeMillis()
        val pelanggan = Pelanggan(
            id = 42,
            nama = "Warung Makan Barokah Sejahtera",
            alamat = "Jl. Diponegoro No. 118 RT 04/02 Kelurahan Sukamaju",
            no_hp = "081234567890",
            sisa_kasbon = 65_000.0,
            harga_khusus = 6_000.0,
            id_kurir_langganan = 7,
            syncId = "pel_detail_360"
        )
        val kurir = Kurir(id = 7, nama = "Rudi Kurir", komisi_per_galon = 1_500.0, syncId = "kur_7")
        val produk = Produk(id = 1, nama_produk = "Air RO 19L", harga = 6_000.0, syncId = "prod_1")
        val uiModel = PelangganUiModel(
            pelanggan = pelanggan,
            estimatedIntervalDays = 4,
            crmPrediction = CrmOrderPrediction(
                status = CrmOrderStatus.DUE_SOON,
                daysUntilExpected = 0,
                averageIntervalDays = 4,
                avgGallonsPerOrder = 6,
                lastOrderMillis = now - 4 * 86_400_000L,
                isReliableCycle = true,
                badgeText = "Hari ini",
                priorityScore = 80
            )
        )
        val txs = (1..8).map { idx ->
            TransaksiDetail(
                transaksi = Transaksi(
                    id = idx,
                    tanggal = now - idx * 86_400_000L,
                    id_pelanggan = pelanggan.id,
                    id_kurir = kurir.id,
                    id_produk = produk.id,
                    jumlah = 5 + (idx % 3),
                    harga_satuan = 6_000.0,
                    total_harga = (5 + (idx % 3)) * 6_000.0,
                    total_komisi = (5 + (idx % 3)) * 1_500.0,
                    metode_bayar = if (idx == 1) "Bayar Sebagian" else "Cash",
                    status = if (idx <= 2) "Kasbon" else "Lunas",
                    uangMuka = if (idx == 1) 10_000L else 0L,
                    sisaKasbon = if (idx == 1) 26_000L else if (idx == 2) 39_000L else 0L,
                    syncId = "tx_detail_$idx"
                ),
                pelanggan = pelanggan,
                kurir = kurir,
                produk = produk
            )
        }
        val logs = listOf(
            KasbonLog(
                id = 1,
                id_pelanggan = pelanggan.id,
                tanggal = now - 2 * 86_400_000L,
                jumlah_bayar = 30_000.0,
                metode_bayar = "Cash",
                sisa_kasbon_sebelum = 95_000.0,
                sisa_kasbon_sesudah = 65_000.0,
                catatan = "Cicilan tahap pertama via kurir",
                syncId = "log_detail_1"
            )
        )
        val stats = CustomerSpendStats(
            totalOmzet = 288_000.0,
            totalGalon = 48,
            totalOrder = 8,
            lastOrderMillis = now - 86_400_000L
        )

        var backClicked = false

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                PelangganDetailContent(
                    pelangganUiModel = uiModel,
                    customerTransactions = txs,
                    kasbonLogs = logs,
                    stats = stats,
                    kurirList = listOf(kurir),
                    kurirById = mapOf(kurir.id to kurir.nama),
                    onBack = { backClicked = true },
                    onPesanGalon = {},
                    onBayarKasbon = {},
                    onEdit = {},
                    onPrintTagihan = {},
                    onShareTagihan = {},
                    onWhatsAppFollowUp = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // Layar penuh + TopAppBar tombol kembali & edit >= 48dp
        composeTestRule.onNodeWithTag("pelanggan_detail_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_detail_back")
            .assertIsDisplayed()
            .assertWithinViewport("btn_detail_back", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_detail_edit_pelanggan")
            .assertIsDisplayed()
            .assertWithinViewport("btn_detail_edit_pelanggan", minHeightDp = 48.dp)

        // 3 Tab ringkas (Ringkasan, Kasbon, Riwayat) >= 48dp dan masuk lebar 360dp
        listOf(
            "detail_tab_ringkasan",
            "detail_tab_kasbon",
            "detail_tab_riwayat"
        ).forEach { tabTag ->
            composeTestRule.onNodeWithTag(tabTag)
                .assertIsDisplayed()
                .assertWithinViewport(tabTag, minHeightDp = 48.dp)
        }

        // Sticky bottom CTA (Pesan Galon & Bayar Kasbon) >= 48dp dan tidak tumpang tindih
        val pesanNode = composeTestRule.onNodeWithTag("btn_detail_pesan_galon")
            .assertIsDisplayed()
        pesanNode.assertWithinViewport("btn_detail_pesan_galon", minHeightDp = 48.dp)
        val bayarNode = composeTestRule.onNodeWithTag("btn_detail_bayar_kasbon")
            .assertIsDisplayed()
        bayarNode.assertWithinViewport("btn_detail_bayar_kasbon", minHeightDp = 48.dp)
        assertTrue(
            "Expected Pesan Galon right <= Bayar Kasbon left",
            pesanNode.getBoundsInRoot().right <= bayarNode.getBoundsInRoot().left + 1.dp
        )

        // Tab 0: Ringkasan
        composeTestRule.onNodeWithTag("pelanggan_detail_tab_ringkasan_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pelanggan_detail_tab_ringkasan_content")
            .performScrollToKey("ringkasan_quick_actions")
        composeTestRule.waitForIdle()
        listOf(
            "btn_detail_whatsapp",
            "btn_detail_call",
            "btn_detail_quick_edit",
            "btn_detail_quick_order"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        // Tab 1: Kasbon
        composeTestRule.onNodeWithTag("detail_tab_kasbon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pelanggan_detail_tab_kasbon_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_detail_kasbon_pay")
            .assertIsDisplayed()
            .assertWithinViewport("btn_detail_kasbon_pay", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_detail_print_tagihan")
            .assertIsDisplayed()
            .assertWithinViewport("btn_detail_print_tagihan", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("btn_detail_share_tagihan")
            .assertIsDisplayed()
            .assertWithinViewport("btn_detail_share_tagihan", minHeightDp = 48.dp)

        // Tab 2: Riwayat (daftar scrollable penuh tanpa konflik nested scroll)
        composeTestRule.onNodeWithTag("detail_tab_riwayat").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pelanggan_detail_tab_riwayat_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pelanggan_detail_tab_riwayat_content")
            .performScrollToKey("tx_8_tx_detail_8")
        composeTestRule.waitForIdle()

        // Pastikan tombol kembali bekerja
        composeTestRule.onNodeWithTag("btn_detail_back").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Expected back callback to trigger", backClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `laporanScreen on 360x640 with fontScale 1_3f renders period filter, hero profit, and detail tabs cleanly`() {
        val now = System.currentTimeMillis()
        val pel = Pelanggan(
            id = 1,
            nama = "Ibu Dewi Lestari",
            alamat = "Desa Sukamaju RT 02",
            no_hp = "08123456789",
            sisa_kasbon = 28_000.0,
            syncId = "pel_lap_360"
        )
        val kur = Kurir(id = 1, nama = "Rudi", komisi_per_galon = 1_500.0, syncId = "kur_lap_360")
        val prod = Produk(id = 1, nama_produk = "Air RO 19L", harga = 7_000.0, syncId = "prod_lap_360")
        val txs = listOf(
            TransaksiDetail(
                transaksi = Transaksi(
                    id = 1,
                    tanggal = now - 3_600_000L,
                    id_pelanggan = 1,
                    id_kurir = 1,
                    id_produk = 1,
                    jumlah = 10,
                    harga_satuan = 7_000.0,
                    total_harga = 70_000.0,
                    total_komisi = 15_000.0,
                    metode_bayar = "Cash",
                    status = "Lunas",
                    syncId = "tx_lap_1"
                ),
                pelanggan = pel,
                kurir = kur,
                produk = prod
            ),
            TransaksiDetail(
                transaksi = Transaksi(
                    id = 2,
                    tanggal = now - 86_400_000L,
                    id_pelanggan = 1,
                    id_kurir = 1,
                    id_produk = 1,
                    jumlah = 4,
                    harga_satuan = 7_000.0,
                    total_harga = 28_000.0,
                    total_komisi = 6_000.0,
                    metode_bayar = "-",
                    status = "Kasbon",
                    sisaKasbon = 28_000L,
                    syncId = "tx_lap_2"
                ),
                pelanggan = pel,
                kurir = kur,
                produk = prod
            )
        )
        val expenses = listOf(
            Pengeluaran(
                id = 1,
                tanggal = now - 1_800_000L,
                kategori = "Operasional",
                nominal = 15_000.0,
                nama_item = "Token listrik mesin RO",
                syncId = "exp_lap_1"
            )
        )

        val viewModel = ToyaViewModel(app)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        laporanViewModel.setLaporanPeriode(LaporanPeriode.BULAN_INI)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.3f) {
                LaporanScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    transaksiList = txs,
                    pengeluaranList = expenses
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("laporan_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_laporan_calendar")
            .assertIsDisplayed()
            .assertWithinViewport("btn_laporan_calendar", minHeightDp = 48.dp)

        listOf(
            "chip_periode_hari_ini",
            "chip_periode_minggu_ini",
            "chip_periode_bulan_ini",
            "chip_periode_tahun_ini",
            "chip_periode_semua"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        // Gulir melewati Hero Profit, Sub-Tab Utama, Export, Analitik, dan Tab Rincian
        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_hero_profit")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_laporan_hero_quick_share")
            .assertIsDisplayed()
            .assertWithinViewport("btn_laporan_hero_quick_share", minHeightDp = 48.dp)

        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_section_tabs")
        composeTestRule.waitForIdle()

        listOf(
            "tab_laporan_section_ringkasan",
            "tab_laporan_section_analitik",
            "tab_laporan_section_rincian"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

        composeTestRule.onNodeWithTag("laporan_screen")
            .performScrollToKey("laporan_export_panel")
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
        composeTestRule.onNodeWithTag("btn_quick_save_pengeluaran")
            .assertIsDisplayed()
            .assertWithinViewport("btn_quick_save_pengeluaran", minHeightDp = 48.dp)

        // Uji ciutkan/perluas Catat Cepat
        composeTestRule.onNodeWithTag("btn_toggle_quick_add_pengeluaran").performClick()
        composeTestRule.waitForIdle()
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
    fun `perawatanScreen on 360x640 with fontScale 1_3f renders hero cards, bento tiles, schedule, history, ro, cip, and toren tabs cleanly`() {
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
            db.tangkiRefillDao().insert(
                TangkiRefill(
                    id = 1,
                    tanggal = now - oneDayMs,
                    volumeLiter = 5000.0,
                    totalHarga = 250_000.0,
                    namaPemasok = "Sumber Tirta",
                    catatan = "Pengisian rutin toren",
                    syncId = "refill_ui_1"
                )
            )
        }

        val viewModel = ToyaViewModel(app)
        viewModel.sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = "owner_ui_1",
            ownerName = "Pak Owner",
            depotName = "Depot Toya Murni",
            phoneNumber = "081234567890",
            address = "Jl. Sumber Air No. 1",
            receiptFooter = "Terima kasih",
            depotType = DepotProfile.TYPE_BOTH,
            tankCapacityLiters = 5000.0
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

        // 4 tab atas tampil rapi & memenuhi target sentuh >= 48dp
        listOf(
            "tab_jadwal_perawatan",
            "tab_riwayat_perawatan",
            "tab_cek_membran_perawatan",
            "tab_stok_toren_perawatan"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
        }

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

        // Tab 3: Stok Toren
        composeTestRule.onNodeWithTag("tab_stok_toren_perawatan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_toren_stock_indicator")
            .assertIsDisplayed()
            .assertWithinViewport("card_toren_stock_indicator")
    }
}
