package com.example

import android.app.Application
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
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
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaSectionBanner
import com.example.ui.navigation.ToyaNavIcons
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.PelangganScreen
import com.example.ui.screens.PengeluaranScreen
import com.example.ui.screens.PerawatanScreen
import com.example.ui.screens.TransaksiScreen
import com.example.ui.screens.pelanggan.PelangganDetailContent
import com.example.ui.screens.settings.SettingsSectionTitle
import com.example.ui.screens.transaksi.CatatPenjualanTab
import com.example.ui.screens.transaksi.components.PosStickyCheckoutBar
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
import org.robolectric.annotation.GraphicsMode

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
                bounds.height >= minHeightDp - 0.1.dp
            )
        }
    }

    private fun SemanticsNodeInteraction.assertNoTextOverflow(label: String) {
        val node = fetchSemanticsNode()
        val layoutResults = mutableListOf<TextLayoutResult>()
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)
        assertTrue("Expected $label to expose GetTextLayoutResult", action != null)
        val invoked = action?.action?.invoke(layoutResults) ?: false
        assertTrue(
            "Expected GetTextLayoutResult to succeed for $label",
            invoked && layoutResults.isNotEmpty()
        )
        val layoutResult = layoutResults.first()
        val bounds = getBoundsInRoot()
        val lineCount = layoutResult.lineCount
        assertTrue("Expected $label to lay out at least 1 line", lineCount > 0)
        val lineRight = layoutResult.getLineRight(0)
        val lineEllipsized = layoutResult.isLineEllipsized(0)
        val maxW = layoutResult.layoutInput.constraints.maxWidth
        assertTrue(
            "Expected $label not to clip or overflow width (bounds=${bounds.width}x${bounds.height}, size=${layoutResult.size}, lineRight=$lineRight, maxW=$maxW, didExceedMaxLines=${layoutResult.multiParagraph.didExceedMaxLines}, didOverflowHeight=${layoutResult.didOverflowHeight}, ellipsized=$lineEllipsized)",
            !lineEllipsized &&
                !layoutResult.didOverflowHeight &&
                !layoutResult.multiParagraph.didExceedMaxLines &&
                lineRight <= layoutResult.size.width + 1f &&
                layoutResult.size.width <= maxW
        )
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
                syncId = "tx_receipt_ui_1"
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
        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun `dashboardScreen on 360x740 normal phone fits all bento sections above FloatingBottomNav without scrolling`() {
        val now = System.currentTimeMillis()
        val samplePelanggan = Pelanggan(
            id = 1,
            nama = "Warung Sumber Makmur",
            alamat = "Jl. Melati No. 10",
            no_hp = "081234567890",
            sisa_kasbon = 42_000.0,
            syncId = "pel_dash_740"
        )
        val sampleKurir = Kurir(
            id = 1,
            nama = "Andi Pratama",
            komisi_per_galon = 1_500.0,
            syncId = "kur_dash_740"
        )
        val sampleProduk = Produk(
            id = 1,
            nama_produk = "Air RO 19L",
            harga = 7_000.0,
            syncId = "prod_dash_740"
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
                syncId = "tx_dash_740"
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
                    status = CrmOrderStatus.DUE_SOON,
                    daysUntilExpected = 0,
                    averageIntervalDays = 4,
                    avgGallonsPerOrder = 5,
                    lastOrderMillis = now - 4 * 86_400_000L,
                    badgeText = "Hari ini",
                    priorityScore = 80
                )
            )
        )
        val viewModel = ToyaViewModel(app)
        viewModel.sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = "owner_fit_740",
            ownerName = "Pak Owner",
            depotName = "Depot Toya Murni",
            phoneNumber = "081234567890",
            address = "Jl. Tirta No. 1",
            receiptFooter = "Terima kasih"
        )
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme {
                Scaffold(
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = ToyaScreen.DASHBOARD,
                            onDestinationSelected = {},
                            modifier = Modifier.testTag("test_floating_bottom_nav")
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

        // Seluruh bagian Dashboard wajib tampil penuh tanpa performScrollTo()
        val headerBounds = composeTestRule.onNodeWithTag("dashboard_wave_header")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_wave_header") }
            .getBoundsInRoot()
        val heroBounds = composeTestRule.onNodeWithTag("dashboard_summary_today_card")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_summary_today_card") }
            .getBoundsInRoot()
        composeTestRule.onNodeWithTag("dashboard_hero_7d_momentum_tray", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_hero_7d_momentum_tray")

        // Kartu Kasir di Beranda dihapus karena sudah berpindah ke tombol tengah FloatingBottomNav
        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("floating_nav_transaksi")
            .assertIsDisplayed()
            .assertWithinViewport("floating_nav_transaksi", minHeightDp = 48.dp)

        val piutangBounds = composeTestRule.onNodeWithTag("dashboard_piutang_card")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_piutang_card") }
            .getBoundsInRoot()
        val jadwalBounds = composeTestRule.onNodeWithTag("dashboard_bento_crm_jadwal_card")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_bento_crm_jadwal_card") }
            .getBoundsInRoot()
        assertTrue(
            "Expected 2-col Piutang & Jadwal cards to share height (${piutangBounds.height} vs ${jadwalBounds.height})",
            abs(piutangBounds.height.value - jadwalBounds.height.value) <= 1f
        )
        assertTrue(
            "Expected Piutang right (${piutangBounds.right}) <= Jadwal left (${jadwalBounds.left})",
            piutangBounds.right <= jadwalBounds.left + 1.dp
        )

        composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar")
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_tds_meter_bar")
        composeTestRule.onNodeWithTag("btn_dashboard_quick_tds")
            .assertIsDisplayed()
            .assertWithinViewport("btn_dashboard_quick_tds", minHeightDp = 48.dp)

        val opsBounds = composeTestRule.onNodeWithTag("dashboard_bento_ops_section")
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_bento_ops_section") }
            .getBoundsInRoot()
        val opsCardBounds = listOf(
            "dashboard_bento_menu_produk",
            "dashboard_bento_menu_kurir",
            "dashboard_bento_menu_perawatan"
        ).map { tag ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .also { it.assertWithinViewport(tag, minHeightDp = 48.dp) }
                .getBoundsInRoot()
        }
        assertTrue(
            "Expected all 3 operational cards to share height",
            abs(opsCardBounds[0].height.value - opsCardBounds[1].height.value) <= 1f &&
                abs(opsCardBounds[1].height.value - opsCardBounds[2].height.value) <= 1f
        )
        assertTrue(
            "Expected Produk right <= Kurir left",
            opsCardBounds[0].right <= opsCardBounds[1].left + 1.dp
        )
        assertTrue(
            "Expected Kurir right <= Rawat RO left",
            opsCardBounds[1].right <= opsCardBounds[2].left + 1.dp
        )

        val bottomNavBounds = composeTestRule.onNodeWithTag("test_floating_bottom_nav")
            .assertIsDisplayed()
            .getBoundsInRoot()

        assertTrue(
            "Expected Hero below WaveHeader (${headerBounds.bottom} <= ${heroBounds.top})",
            headerBounds.bottom <= heroBounds.top + 1.dp
        )
        assertTrue(
            "Expected bottom Ops section (${opsBounds.bottom}) to sit completely above FloatingBottomNav (${bottomNavBounds.top})",
            opsBounds.bottom <= bottomNavBounds.top + 1.dp
        )

        // Pastikan seluruh judul & subjudul pada kartu Operasional Depot tampil utuh di dalam kartu (tidak collapse 0dp)
        listOf(
            "Produk" to opsCardBounds[0],
            "Kurir" to opsCardBounds[1],
            "Rawat RO" to opsCardBounds[2],
            "Aman" to opsCardBounds[2]
        ).forEach { (label, cardBounds) ->
            val labelNode = composeTestRule.onNodeWithText(label, useUnmergedTree = true)
                .assertIsDisplayed()
                .also { it.assertNoTextOverflow("ops_fit_text_$label") }
            val labelBounds = labelNode.getBoundsInRoot()
            assertTrue(
                "Expected '$label' text height >= 10dp, was ${labelBounds.height}",
                labelBounds.height >= 10.dp
            )
            assertTrue(
                "Expected '$label' text (${labelBounds.top}..${labelBounds.bottom}) inside card (${cardBounds.top}..${cardBounds.bottom})",
                labelBounds.top >= cardBounds.top - 1.dp && labelBounds.bottom <= cardBounds.bottom + 1.dp
            )
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w393dp-h850dp-xxhdpi")
    fun `dashboardScreen on 393x850 with realistic status and nav bar insets renders all operational texts clearly`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            db.produkDao().insert(Produk(nama_produk = "Air RO 19L", harga = 7_000.0, syncId = "prod_insets_1"))
            db.kurirDao().insert(Kurir(nama = "Andi", komisi_per_galon = 1_500.0, syncId = "kur_insets_1"))
            db.perawatanLogDao().insert(
                PerawatanLog(
                    perawatanSyncId = "perawatan_tds_insets",
                    namaPerawatan = "Cek TDS",
                    tanggalSelesai = now,
                    catatan = "Rejeksi TDS: 95,8% (Baku 1200,0 ppm -> Jadi 50,0 ppm)",
                    syncId = "log_tds_insets_1"
                )
            )
        }
        val viewModel = ToyaViewModel(app)
        viewModel.sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = "owner_insets",
            ownerName = "Pak Owner",
            depotName = "SANTOYA",
            phoneNumber = "081234567890",
            address = "Jl. Tirta No. 1",
            receiptFooter = "Terima kasih"
        )
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme {
                // Simulasikan system status bar (34dp) & navigation bar (48dp) seperti perangkat Android asli
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 34.dp, bottom = 48.dp)
                ) {
                    Scaffold(
                        bottomBar = {
                            FloatingBottomNav(
                                destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                                currentScreen = ToyaScreen.DASHBOARD,
                                onDestinationSelected = {},
                                modifier = Modifier.testTag("test_floating_bottom_nav_insets")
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
                                isOfflineMode = true
                            )
                        }
                    }
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("dashboard_bento_menu_produk")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        val produkBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_produk")
            .assertIsDisplayed()
            .getBoundsInRoot()
        val kurirBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_kurir")
            .assertIsDisplayed()
            .getBoundsInRoot()
        val rawatBounds = composeTestRule.onNodeWithTag("dashboard_bento_menu_perawatan")
            .assertIsDisplayed()
            .getBoundsInRoot()

        listOf(
            "Produk" to produkBounds,
            "1 item" to produkBounds,
            "Kurir" to kurirBounds,
            "1 aktif" to kurirBounds,
            "Rawat RO" to rawatBounds,
            "Aman" to rawatBounds
        ).forEach { (label, cardBounds) ->
            val textBounds = composeTestRule.onNodeWithText(label, useUnmergedTree = true)
                .assertIsDisplayed()
                .also { it.assertNoTextOverflow("insets_ops_text_$label") }
                .getBoundsInRoot()
            assertTrue(
                "Expected '$label' text height >= 10dp, was ${textBounds.height}",
                textBounds.height >= 10.dp
            )
            assertTrue(
                "Expected '$label' (${textBounds.top}..${textBounds.bottom}) inside card (${cardBounds.top}..${cardBounds.bottom})",
                textBounds.top >= cardBounds.top - 1.dp && textBounds.bottom <= cardBounds.bottom + 1.dp
            )
        }

        val opsBounds = composeTestRule.onNodeWithTag("dashboard_bento_ops_section")
            .assertIsDisplayed()
            .getBoundsInRoot()
        composeTestRule.onNodeWithTag("dashboard_bento_kasir_card").assertDoesNotExist()
        val navBounds = composeTestRule.onNodeWithTag("test_floating_bottom_nav_insets")
            .assertIsDisplayed()
            .getBoundsInRoot()
        composeTestRule.onNodeWithTag("floating_nav_transaksi")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTrue(
            "Expected bottom Ops section (${opsBounds.bottom}) above FloatingBottomNav (${navBounds.top})",
            opsBounds.bottom <= navBounds.top + 1.dp
        )
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun `dashboardScreen and FloatingBottomNav on 360dp with fontScale 1_15f render Pelanggan and Bento cards without overflow or duplicate rejection`() {
        val now = System.currentTimeMillis()
        runBlocking(Dispatchers.IO) {
            db.perawatanLogDao().insert(
                PerawatanLog(
                    perawatanSyncId = "perawatan_tds_reg",
                    namaPerawatan = "Cek TDS",
                    tanggalSelesai = now,
                    catatan = "Rejeksi TDS: 95,8% (Baku 1200,0 ppm -> Jadi 50,0 ppm)",
                    syncId = "log_tds_reg_1"
                )
            )
        }

        val sampleProduk = Produk(
            id = 1,
            nama_produk = "Air RO 19L",
            harga = 7_000.0,
            syncId = "prod_reg_115"
        )
        val sampleKurir = Kurir(
            id = 1,
            nama = "Andi",
            komisi_per_galon = 1_500.0,
            syncId = "kur_reg_115"
        )
        val pelangganList = (1..67).map { idx ->
            Pelanggan(
                id = idx,
                nama = "Pelanggan $idx",
                alamat = "Jl. Tirta No. $idx",
                no_hp = "08120000${idx.toString().padStart(4, '0')}",
                sisa_kasbon = if (idx <= 3) 20_000.0 else 0.0,
                syncId = "pel_reg_115_$idx"
            )
        }
        val uiModels = pelangganList.mapIndexed { index, pelanggan ->
            val avgGallons = if (index == 66) 17 else 8 // 66 * 8 + 17 = 545 gln
            PelangganUiModel(
                pelanggan = pelanggan,
                estimatedIntervalDays = 4,
                crmPrediction = CrmOrderPrediction(
                    status = CrmOrderStatus.DUE_SOON,
                    daysUntilExpected = 0,
                    averageIntervalDays = 4,
                    avgGallonsPerOrder = avgGallons,
                    lastOrderMillis = now - 4 * 86_400_000L,
                    badgeText = "Hari ini",
                    priorityScore = 80
                )
            )
        }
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
                syncId = "tx_reg_115"
            ),
            pelanggan = pelangganList.first(),
            kurir = sampleKurir,
            produk = sampleProduk
        )

        val viewModel = ToyaViewModel(app)
        viewModel.sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = "owner_115",
            ownerName = "Pak Owner",
            depotName = "Depot Santoya RO",
            phoneNumber = "081234567890",
            address = "Jl. Tirta No. 1",
            receiptFooter = "Terima kasih"
        )
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val laporanViewModel = LaporanViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        var selectedNavScreen by mutableStateOf(ToyaScreen.DASHBOARD)

        composeTestRule.setContent {
            NarrowLargeFontWrapper(fontScale = 1.15f) {
                Scaffold(
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = selectedNavScreen,
                            onDestinationSelected = { selectedNavScreen = it.screen },
                            modifier = Modifier.testTag("test_floating_bottom_nav_115")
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
                            pelangganList = pelangganList,
                            pengeluaranList = emptyList(),
                            pelangganUiModels = uiModels,
                            isOfflineMode = true
                        )
                    }
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("dashboard_tds_rejection_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // 1. Seluruh 5 label FloatingBottomNav (khususnya "Pelanggan") utuh tanpa overflow saat tab Beranda aktif maupun saat Pelanggan aktif (bold)
        val navTags = listOf(
            "floating_nav_dashboard" to "Beranda",
            "floating_nav_pelanggan" to "Pelanggan",
            "floating_nav_transaksi" to "Kasir",
            "floating_nav_pengeluaran" to "Biaya",
            "floating_nav_laporan" to "Laporan"
        )
        navTags.forEach { (tag, label) ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = 48.dp)
            composeTestRule.onNodeWithText(label, useUnmergedTree = true)
                .assertIsDisplayed()
                .also { it.assertWithinViewport("nav_label_$label") }
                .assertNoTextOverflow("nav_label_$label")
        }

        composeTestRule.onNodeWithTag("floating_nav_pelanggan").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pelanggan", useUnmergedTree = true)
            .assertIsDisplayed()
            .also { it.assertWithinViewport("nav_label_Pelanggan_selected") }
            .assertNoTextOverflow("nav_label_Pelanggan_selected")
        composeTestRule.onNodeWithTag("floating_nav_dashboard").performClick()
        composeTestRule.waitForIdle()

        // 2. Grid 2 kolom ("Piutang Aktif" & "Jadwal Isi Ulang") sama tinggi dan subteks "67 belum • ~545 gln" tidak terpotong
        val piutangCard = composeTestRule.onNodeWithTag("dashboard_piutang_card")
            .performScrollTo()
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_piutang_card") }
            .getBoundsInRoot()
        val jadwalCard = composeTestRule.onNodeWithTag("dashboard_bento_crm_jadwal_card")
            .performScrollTo()
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_bento_crm_jadwal_card") }
            .getBoundsInRoot()
        assertTrue(
            "Expected equal height between Piutang (${piutangCard.height}) and Jadwal (${jadwalCard.height})",
            abs(piutangCard.height.value - jadwalCard.height.value) <= 1f
        )
        assertTrue(
            "Expected Piutang right (${piutangCard.right}) <= Jadwal left (${jadwalCard.left})",
            piutangCard.right <= jadwalCard.left + 1.dp
        )
        val jadwalFooterBounds = composeTestRule.onNodeWithText("67 belum • ~545 gln", useUnmergedTree = true)
            .assertIsDisplayed()
            .also { it.assertNoTextOverflow("jadwal_footer_67_belum") }
            .getBoundsInRoot()
        assertTrue(
            "Expected Jadwal footer right (${jadwalFooterBounds.right}) inside card right (${jadwalCard.right})",
            jadwalFooterBounds.right <= jadwalCard.right
        )

        // 3. TDS Meter Air RO: badge atas Rej 95,8% dipertahankan & baris bawah tidak menduplikasi persentase rejeksi
        composeTestRule.onNodeWithTag("dashboard_bento_tds_meter_bar")
            .performScrollTo()
            .assertIsDisplayed()
            .assertWithinViewport("dashboard_bento_tds_meter_bar")
        composeTestRule.onNodeWithTag("btn_dashboard_quick_tds")
            .assertIsDisplayed()
            .assertWithinViewport("btn_dashboard_quick_tds", minHeightDp = 48.dp)
        composeTestRule.onNodeWithTag("dashboard_tds_rejection_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Rej 95,8%", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertNoTextOverflow("tds_rejection_badge_text")
        val tdsMetaNode = composeTestRule.onNodeWithTag("dashboard_tds_meta_row", useUnmergedTree = true)
            .assertIsDisplayed()
            .also { it.assertWithinViewport("dashboard_tds_meta_row") }
            .also { it.assertNoTextOverflow("dashboard_tds_meta_row") }
        val tdsMetaText = tdsMetaNode.fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text)
            ?.joinToString { it.text }
            .orEmpty()
        assertTrue("Expected TDS bottom metadata to show Air baku, was '$tdsMetaText'", tdsMetaText.contains("Air baku 1.200 ppm"))
        assertTrue("Expected TDS bottom metadata NOT to duplicate Rejeksi, was '$tdsMetaText'", !tdsMetaText.contains("Rejeksi", ignoreCase = true) && !tdsMetaText.contains("%"))

        // 4. Operasional Depot: 3 kartu vertikal sejajar dengan tinggi seragam & tanpa overlap atau overflow teks
        val produkNode = composeTestRule.onNodeWithTag("dashboard_bento_menu_produk")
            .performScrollTo()
            .assertIsDisplayed()
        val kurirNode = composeTestRule.onNodeWithTag("dashboard_bento_menu_kurir")
            .performScrollTo()
            .assertIsDisplayed()
        val rawatNode = composeTestRule.onNodeWithTag("dashboard_bento_menu_perawatan")
            .performScrollTo()
            .assertIsDisplayed()
        val produkBounds = produkNode.also { it.assertWithinViewport("dashboard_bento_menu_produk", minHeightDp = 48.dp) }.getBoundsInRoot()
        val kurirBounds = kurirNode.also { it.assertWithinViewport("dashboard_bento_menu_kurir", minHeightDp = 48.dp) }.getBoundsInRoot()
        val rawatBounds = rawatNode.also { it.assertWithinViewport("dashboard_bento_menu_perawatan", minHeightDp = 48.dp) }.getBoundsInRoot()
        assertTrue(
            "Expected equal height across 3 vertical Operasional cards",
            abs(produkBounds.height.value - kurirBounds.height.value) <= 1f &&
                abs(kurirBounds.height.value - rawatBounds.height.value) <= 1f
        )
        assertTrue(
            "Expected Produk right (${produkBounds.right}) <= Kurir left (${kurirBounds.left})",
            produkBounds.right <= kurirBounds.left + 1.dp
        )
        assertTrue(
            "Expected Kurir right (${kurirBounds.right}) <= Rawat RO left (${rawatBounds.left})",
            kurirBounds.right <= rawatBounds.left + 1.dp
        )
        listOf("Produk", "Kurir", "Rawat RO", "Aman").forEach { text ->
            composeTestRule.onNodeWithText(text, useUnmergedTree = true)
                .assertIsDisplayed()
                .assertNoTextOverflow("ops_text_$text")
        }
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
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun `transaksiScreen on 360x740 fits entire Catat Nota cockpit on 1 screen without scrolling`() {
        val sampleProdukList = listOf(
            Produk(id = 1, nama_produk = "Air RO 19L", harga = 7_000.0, syncId = "p_fit_1"),
            Produk(id = 2, nama_produk = "Air Mineral", harga = 6_000.0, syncId = "p_fit_2"),
            Produk(id = 3, nama_produk = "Galon Baru", harga = 45_000.0, syncId = "p_fit_3"),
            Produk(id = 4, nama_produk = "Tutup Galon", harga = 500.0, syncId = "p_fit_4")
        )
        val sampleKurirList = listOf(
            Kurir(id = 1, nama = "Budi Santoso", komisi_per_galon = 1_500.0, syncId = "k_fit_1")
        )
        val samplePelangganList = listOf(
            Pelanggan(
                id = 1,
                nama = "Ibu Ratna Wulandari",
                alamat = "Jl. Cendrawasih No. 28",
                no_hp = "081298765432",
                sisa_kasbon = 28_000.0,
                harga_khusus = 6_500.0,
                id_kurir_langganan = 1,
                syncId = "c_fit_1"
            )
        )

        val viewModel = ToyaViewModel(app)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        transaksiViewModel.onPelangganSelected(1)
        transaksiViewModel.setTxProdukId(1, 6_500.0)
        transaksiViewModel.setTxJumlah(4)

        composeTestRule.setContent {
            ToyaTheme {
                Scaffold(
                    topBar = {
                        Box(
                            modifier = Modifier
                                .padding(top = 64.dp)
                                .testTag("test_transaksi_topbar")
                        )
                    },
                    bottomBar = {
                        FloatingBottomNav(
                            destinations = ToyaNavIcons.bottomDestinations(isKaryawan = false),
                            currentScreen = ToyaScreen.TRANSAKSI,
                            onDestinationSelected = {},
                            modifier = Modifier.testTag("test_transaksi_bottom_nav")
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
                            transaksiList = emptyList(),
                            pelangganList = samplePelangganList,
                            produkList = sampleProdukList,
                            kurirList = sampleKurirList,
                            isKaryawan = false,
                            isOfflineMode = true
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        // Seluruh kontrol POS harus tampil 1 layar penuh TANPA performScrollTo()
        listOf(
            "tab_catat_penjualan" to 48.dp,
            "input_cari_pelanggan" to 48.dp,
            "btn_quick_add_pelanggan" to 48.dp,
            "btn_pos_date_picker" to 48.dp,
            "btn_pos_courier_dropdown" to 48.dp,
            "tile_pos_produk_1" to 48.dp,
            "btn_minus_galon" to 48.dp,
            "btn_plus_galon" to 48.dp,
            "preset_qty_1" to 48.dp,
            "chip_status_lunas" to 48.dp,
            "chip_status_kasbon" to 48.dp,
            "chip_metode_cash" to 48.dp,
            "btn_pos_calc_change" to 48.dp,
            "btn_simpan_transaksi" to 48.dp
        ).forEach { (tag, minH) ->
            composeTestRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWithinViewport(tag, minHeightDp = minH)
        }

        // Pastikan baris metode bayar (elemen paling bawah form) duduk rapi di atas sticky checkout bar
        val cashChipBounds = composeTestRule.onNodeWithTag("chip_metode_cash").getBoundsInRoot()
        val stickyBarBounds = composeTestRule.onNodeWithTag("pos_sticky_checkout_bar")
            .assertIsDisplayed()
            .getBoundsInRoot()
        val navBounds = composeTestRule.onNodeWithTag("test_transaksi_bottom_nav")
            .assertIsDisplayed()
            .getBoundsInRoot()

        assertTrue(
            "Expected chip_metode_cash bottom (${cashChipBounds.bottom}) <= pos_sticky_checkout_bar top (${stickyBarBounds.top})",
            cashChipBounds.bottom <= stickyBarBounds.top + 1.dp
        )
        assertTrue(
            "Expected pos_sticky_checkout_bar bottom (${stickyBarBounds.bottom}) <= FloatingBottomNav top (${navBounds.top})",
            stickyBarBounds.bottom <= navBounds.top + 1.dp
        )

        // Uji fitur baru: Kalkulator Kembalian Tunai
        composeTestRule.onNodeWithTag("btn_pos_calc_change").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pos_cash_change_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_close_cash_calc").performClick()
        composeTestRule.waitForIdle()

        // Uji fitur baru: Ubah Harga Satuan cepat (khusus Owner)
        composeTestRule.onNodeWithTag("btn_pos_edit_price")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_pos_quick_price").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_pos_apply_price").assertIsDisplayed()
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
}
