package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AppPreferencesRepository
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.HelpCategory
import com.example.util.HelpCenterCatalog
import com.example.util.HelpLiveProgressSignals
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class HelpCenterScreenRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `helpCatalog evaluates owner and staff onboarding checklists deterministically`() {
        val ownerPartial = HelpCenterCatalog.evaluateChecklist(
            isKaryawan = false,
            signals = HelpLiveProgressSignals(
                hasConfiguredDepotName = true,
                produkCount = 2,
                pelangganCount = 0,
                transaksiCount = 0,
                kurirCount = 0,
                hasPerawatanOrTdsActivity = false
            ),
            manualCompletedSteps = setOf(HelpCenterCatalog.STEP_OWNER_KURIR)
        )
        assertEquals(6, ownerPartial.totalCount)
        assertEquals(3, ownerPartial.completedCount)
        assertFalse(ownerPartial.isAllCompleted)
        assertEquals(0.5f, ownerPartial.progressFraction, 0.001f)

        val ownerComplete = HelpCenterCatalog.evaluateChecklist(
            isKaryawan = false,
            signals = HelpLiveProgressSignals(
                hasConfiguredDepotName = true,
                produkCount = 3,
                pelangganCount = 5,
                transaksiCount = 1,
                kurirCount = 1,
                hasPerawatanOrTdsActivity = true
            ),
            manualCompletedSteps = emptySet()
        )
        assertEquals(6, ownerComplete.completedCount)
        assertTrue(ownerComplete.isAllCompleted)

        val staffSummary = HelpCenterCatalog.evaluateChecklist(
            isKaryawan = true,
            signals = HelpLiveProgressSignals(
                hasCompletedTour = true,
                pelangganCount = 4,
                transaksiCount = 0,
                hasCustomPrinter = false
            ),
            manualCompletedSteps = emptySet()
        )
        assertEquals(4, staffSummary.totalCount)
        assertEquals(2, staffSummary.completedCount)
        assertFalse(staffSummary.isAllCompleted)
    }

    @Test
    fun `helpCatalog scopes categories, tour slides, playbooks, and FAQs by role and query`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val resolver: (Int) -> String = { resId -> app.getString(resId) }

        val ownerCategories = HelpCenterCatalog.categoriesForRole(isKaryawan = false)
        val staffCategories = HelpCenterCatalog.categoriesForRole(isKaryawan = true)
        assertTrue(HelpCategory.MESIN_RO in ownerCategories)
        assertFalse(HelpCategory.MESIN_RO in staffCategories)

        val ownerSlides = HelpCenterCatalog.tourSlidesForRole(isKaryawan = false)
        val staffSlides = HelpCenterCatalog.tourSlidesForRole(isKaryawan = true)
        assertEquals(5, ownerSlides.size)
        assertEquals(3, staffSlides.size)

        val kasbonPlaybooks = HelpCenterCatalog.filterPlaybooks(
            isKaryawan = true,
            category = HelpCategory.ALL,
            query = "fifo",
            textResolver = resolver
        )
        assertEquals(listOf("pb_kasbon"), kasbonPlaybooks.map { it.id })

        val roForStaff = HelpCenterCatalog.filterPlaybooks(
            isKaryawan = true,
            category = HelpCategory.ALL,
            query = "membran",
            textResolver = resolver
        )
        assertTrue("Owner-only RO playbook must not appear for staff", roForStaff.isEmpty())

        val bluetoothFaqs = HelpCenterCatalog.filterFaqs(
            isKaryawan = true,
            category = HelpCategory.PRINTER_SYNC,
            query = "printer",
            textResolver = resolver
        )
        assertEquals(listOf("faq_4"), bluetoothFaqs.map { it.id })
    }

    @Test
    fun `appPreferencesRepository persists onboarding tour and checklist toggles`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "help_prefs.preferences_pb") }
        )
        val repo = AppPreferencesRepository(dataStore)

        val initial = repo.preferencesFlow.first()
        assertFalse(initial.hasCompletedFirstRunTour)
        assertTrue(initial.completedHelpSteps.isEmpty())

        repo.setFirstRunTourCompleted(true)
        repo.toggleHelpChecklistStep(HelpCenterCatalog.STEP_OWNER_KURIR)
        repo.markHelpChecklistStepDone(HelpCenterCatalog.STEP_OWNER_PROFILE)

        val updated = repo.preferencesFlow.first()
        assertTrue(updated.hasCompletedFirstRunTour)
        assertTrue(HelpCenterCatalog.STEP_OWNER_KURIR in updated.completedHelpSteps)
        assertTrue(HelpCenterCatalog.STEP_OWNER_PROFILE in updated.completedHelpSteps)

        repo.toggleHelpChecklistStep(HelpCenterCatalog.STEP_OWNER_KURIR)
        assertFalse(HelpCenterCatalog.STEP_OWNER_KURIR in repo.preferencesFlow.first().completedHelpSteps)
    }

    @Test
    fun `navigation allows HELP_CENTER for owner and preserves SETTINGS back stack`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)

        assertEquals(ToyaScreen.DASHBOARD, viewModel.currentScreen.value)
        viewModel.navigateTo(ToyaScreen.SETTINGS)
        assertEquals(ToyaScreen.SETTINGS, viewModel.currentScreen.value)

        viewModel.navigateTo(ToyaScreen.HELP_CENTER)
        assertEquals(ToyaScreen.HELP_CENTER, viewModel.currentScreen.value)

        viewModel.navigateBack()
        assertEquals(ToyaScreen.SETTINGS, viewModel.currentScreen.value)

        viewModel.navigateBack()
        assertEquals(ToyaScreen.DASHBOARD, viewModel.currentScreen.value)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xxhdpi")
    fun `helpCenterScreen renders hero, checklist, search, playbooks, FAQ and interactive tour on phone`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme(darkTheme = false) {
                HelpCenterScreen(
                    viewModel = viewModel,
                    perawatanViewModel = perawatanViewModel,
                    isKaryawan = false,
                    isOfflineMode = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_hero_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_help_start_tour").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_onboarding_checklist_card").assertIsDisplayed()

        // Open interactive tour and advance slide
        composeTestRule.onNodeWithTag("btn_help_start_tour").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_interactive_tour_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_tour_slide_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tour_skip").performClick()
        composeTestRule.waitForIdle()

        // Scroll to search & playbooks and open playbook detail
        composeTestRule.onNodeWithTag("help_center_list").performScrollToKey("pb_pb_kasbon")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_playbook_card_pb_kasbon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_playbook_detail_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_close_playbook_sheet").performClick()
        composeTestRule.waitForIdle()

        // Search empty state & reset
        composeTestRule.onNodeWithTag("help_center_list").performScrollToKey("help_search_bar")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("input_help_search").performTextInput("zzzz_tidak_ada_123")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_empty_search_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_help_reset_filter").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_hero_banner").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1000dp-xhdpi")
    fun `helpCenterScreen renders two-column executive layout in dark theme for staff`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = ToyaViewModel(app)
        val perawatanViewModel = PerawatanViewModel(app, viewModel.sharedDeps)

        composeTestRule.setContent {
            ToyaTheme(darkTheme = true) {
                HelpCenterScreen(
                    viewModel = viewModel,
                    perawatanViewModel = perawatanViewModel,
                    isKaryawan = true,
                    isOfflineMode = false
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("help_center_two_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_hero_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_onboarding_checklist_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_playbook_card_pb_kasir").assertIsDisplayed()
        composeTestRule.onNodeWithTag("help_playbook_card_pb_ro").assertDoesNotExist()
        composeTestRule.onNodeWithTag("help_faq_card").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h840dp-xxhdpi")
    fun `dashboardScreen displays help capsule button cleanly alongside Bento cards`() {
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
        composeTestRule.onNodeWithTag("dashboard_help_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_summary_today_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_bento_ops_section").assertIsDisplayed()
    }
}
