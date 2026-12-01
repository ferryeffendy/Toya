package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.entity.DepotProfile
import com.example.data.repository.AppPreferencesRepository
import com.example.data.repository.AppPreferencesState
import com.example.data.repository.ReceiptPaperWidth
import com.example.data.repository.ToyaThemeMode
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.ExportHelper
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppPreferencesAndSettingsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `appPreferencesRepository persists thermal printer preferences cleanly`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "test_prefs.preferences_pb") }
        )
        val repo = AppPreferencesRepository(dataStore)

        val initial = repo.preferencesFlow.first()
        assertNull(initial.printerAddress)
        assertNull(initial.printerName)
        assertEquals(ReceiptPaperWidth.PAPER_58MM, initial.paperWidth)
        assertFalse(initial.hasCustomPrinter())

        repo.setPrinter("00:11:22:33:44:55", "RPP02N Kasir")
        repo.setPaperWidth(ReceiptPaperWidth.PAPER_80MM)

        val updated = repo.preferencesFlow.first()
        assertEquals("00:11:22:33:44:55", updated.printerAddress)
        assertEquals("RPP02N Kasir", updated.printerName)
        assertTrue(updated.hasCustomPrinter())
        assertEquals(ReceiptPaperWidth.PAPER_80MM, updated.paperWidth)

        // Clearing printer resets back to auto
        repo.setPrinter(null, null)

        val reset = repo.preferencesFlow.first()
        assertNull(reset.printerAddress)
        assertNull(reset.printerName)
        assertFalse(reset.hasCustomPrinter())
        assertEquals(ToyaThemeMode.LIGHT, reset.themeMode)

        repo.setThemeMode(ToyaThemeMode.DARK)
        assertEquals(ToyaThemeMode.DARK, repo.preferencesFlow.first().themeMode)

        repo.setThemeMode(ToyaThemeMode.SYSTEM)
        assertEquals(ToyaThemeMode.SYSTEM, repo.preferencesFlow.first().themeMode)
    }

    @Test
    fun `settingsScreen omits Tampilan dan Alur Kasir section and defaults POS payment to Cash`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        assertEquals(AppPreferencesState.DEFAULT_PAYMENT_CASH, transaksiViewModel.txMetodeBayar.value)

        composeTestRule.setContent {
            ToyaTheme {
                SettingsScreen(
                    viewModel = viewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    perawatanViewModel = perawatanViewModel,
                    isOfflineMode = true
                )
            }
        }

        composeTestRule.waitForIdle()

        // Tampilan & Alur Kasir section and all of its controls must not exist
        composeTestRule.onNodeWithText(app.getString(R.string.settings_section_preferences)).assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_theme_system").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_theme_light").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_theme_dark").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_default_payment_cash").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_default_payment_transfer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chip_default_payment_qris").assertDoesNotExist()
        composeTestRule.onNodeWithTag("switch_auto_show_receipt").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_open_icon_diagnostic").assertDoesNotExist()

        // Appearance selector controls exist in SettingsScreen
        composeTestRule.onNodeWithTag("settings_list")
            .performScrollToKey("settings_appearance")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_theme_mode_system").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_theme_mode_light").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_theme_mode_dark").assertIsDisplayed()
    }

    @Test
    fun `dashboardScreen omits manual theme toggle button in header`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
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
                    perawatanViewModel = perawatanViewModel,
                    isOfflineMode = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_theme_toggle_button").assertDoesNotExist()
    }

    @Test
    fun `generateTestReceipt respects depot profile and 58mm vs 80mm paper widths`() {
        val profile = DepotProfile(
            depotName = "Tirta Sejuk RO",
            address = "Jl. Melati No. 12",
            phoneNumber = "0812-1111-2222",
            receiptFooter = "Terima kasih pelanggan setia",
            subscriptionTier = DepotProfile.TIER_PRO
        )

        val receipt58 = ToyaReceiptHelper.generateTestReceipt(
            depotProfile = profile,
            printerName = "RPP02N",
            lineWidth = ReceiptPaperWidth.PAPER_58MM.columns
        )
        assertTrue(receipt58.contains("TIRTA SEJUK RO"))
        assertTrue(receipt58.contains("UJI CETAK PRINTER"))
        assertTrue(receipt58.contains("58mm (32 kol)"))
        assertTrue(receipt58.contains("RPP02N"))
        assertTrue(receipt58.contains("-".repeat(32)))
        assertFalse(receipt58.contains("-".repeat(48)))

        val receipt80 = ToyaReceiptHelper.generateTestReceipt(
            depotProfile = profile,
            printerName = null,
            lineWidth = ReceiptPaperWidth.PAPER_80MM.columns
        )
        assertTrue(receipt80.contains("80mm (48 kol)"))
        assertTrue(receipt80.contains("Otomatis"))
        assertTrue(receipt80.contains("-".repeat(48)))
    }

    @Test
    fun `exportHelper getAutoBackupInfo returns metadata when auto backup file exists`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupFile = File(context.filesDir, "auto_backup_before_import.json")
        if (backupFile.exists()) backupFile.delete()

        assertNull(ExportHelper.getAutoBackupInfo(context))

        backupFile.writeText("""{"version":1,"pelanggan":[]}""", Charsets.UTF_8)
        val info = ExportHelper.getAutoBackupInfo(context)
        assertNotNull(info)
        assertTrue((info?.sizeBytes ?: 0L) > 0L)
        assertTrue((info?.lastModifiedMillis ?: 0L) > 0L)

        backupFile.delete()
    }

    @Test
    fun `deleteCloudAccountAndLocalData fails fast without wiping local data when offline or cloud fails`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(app, com.example.data.database.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = com.example.data.repository.ToyaRepository(
                db = db,
                context = app
            )
            repository.insertPelanggan(
                com.example.data.entity.Pelanggan(
                    nama = "Pelanggan Penting",
                    alamat = "Jl. Merdeka",
                    no_hp = "08123456789"
                )
            )
            assertEquals(1, db.pelangganDao().count())

            // Cloud user (non-offline UID) when cloud provider fails must fail fast and preserve local data
            val engineOffline = com.example.util.RealtimeSyncEngine(
                context = app,
                db = db,
                firestoreProvider = { throw IllegalStateException("Firestore unavailable in offline unit test") }
            )
            val result = engineOffline.deleteCloudAccountAndLocalData(
                uid = "cloud_uid_123"
            )
            assertTrue("Expected failure when cloud deletion fails", result.isFailure)
            assertEquals(
                "Local data must NOT be wiped when cloud deletion fails",
                1,
                db.pelangganDao().count()
            )
            assertEquals(8, com.example.util.SyncCollections.ALL_DEPOT_COLLECTIONS.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `privacy policy resources include Crashlytics, retention, and web URL disclosures`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val crashlyticsTitle = context.getString(R.string.privacy_policy_section_crashlytics_title)
        val crashlyticsBody = context.getString(R.string.privacy_policy_section_crashlytics_body)
        val retentionBody = context.getString(R.string.privacy_policy_section_retention_body)
        val privacyUrl = context.getString(R.string.privacy_policy_web_url)
        val deleteUrl = context.getString(R.string.account_deletion_web_url)

        assertTrue(crashlyticsTitle.contains("Crashlytics", ignoreCase = true))
        assertTrue(crashlyticsBody.contains("Firebase Crashlytics", ignoreCase = true))
        assertTrue(retentionBody.contains("Google LLC", ignoreCase = true))
        assertTrue(privacyUrl.startsWith("https://"))
        assertTrue(deleteUrl.startsWith("https://"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
    fun `redesigned settingsScreen renders all executive sections cleanly on narrow phone`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme(darkTheme = false) {
                SettingsScreen(
                    viewModel = viewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    perawatanViewModel = perawatanViewModel,
                    isOfflineMode = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_depot_profile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_edit_depot_profile").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_operations")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_nav_produk_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_nav_kurir_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_nav_perawatan_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_backup")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_export_json").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_export_csv").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_import_json").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_about")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_open_privacy_policy").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1000dp-xhdpi")
    fun `redesigned settingsScreen renders balanced two-column layout on tablet`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)
        val pelangganViewModel = PelangganViewModel(app, viewModel.sharedDeps)
        val transaksiViewModel = TransaksiViewModel(app, viewModel.sharedDeps)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme(darkTheme = true) {
                SettingsScreen(
                    viewModel = viewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    perawatanViewModel = perawatanViewModel,
                    isOfflineMode = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_depot_profile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_connect_google_offline").assertIsDisplayed()
    }
}


