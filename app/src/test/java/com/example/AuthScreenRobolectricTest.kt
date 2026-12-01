package com.example

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.DepotRole
import com.example.util.LastSessionInfo
import com.example.util.OfflineLocalSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthScreenRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun authScreen_freshState_rendersHeroPillarsAndInteractiveControls() {
        var offlineEntered = false
        var themeToggledCount = 0

        composeTestRule.setContent {
            ToyaTheme(darkTheme = false) {
                AuthScreen(
                    onAuthSuccess = {},
                    onEnterOfflineMode = { offlineEntered = true },
                    offlineSummary = OfflineLocalSummary(),
                    onToggleThemeMode = { themeToggledCount++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_hero_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_slogan_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_feature_pillars_row").assertIsDisplayed()

        // Verifikasi area sentuh minimum 48dp pada tombol utilitas atas
        composeTestRule.onNodeWithTag("auth_theme_toggle_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, themeToggledCount)

        composeTestRule.onNodeWithTag("auth_help_guide_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        // Verifikasi tombol CTA utama & offline
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onNodeWithTag("offline_login_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(offlineEntered)
    }

    @Test
    fun authScreen_withLocalDataAndLastSession_displaysResumeAndSessionCards() {
        composeTestRule.setContent {
            ToyaTheme(darkTheme = true) {
                AuthScreen(
                    onAuthSuccess = {},
                    onEnterOfflineMode = {},
                    offlineSummary = OfflineLocalSummary(
                        pelangganCount = 12,
                        transaksiCount = 34,
                        pendingCount = 2
                    ),
                    lastSession = LastSessionInfo(
                        uid = "uid-1",
                        email = "owner@toya.id",
                        displayName = "Owner Toya",
                        isOfflineLocal = false,
                        role = DepotRole.OWNER,
                        lastActiveAt = 1_700_000_000_000L
                    ),
                    onToggleThemeMode = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_last_session_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_resume_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun authScreen_helpGuideAndPrivacyPolicy_openAndDismissCleanly() {
        composeTestRule.setContent {
            ToyaTheme(darkTheme = false) {
                AuthScreen(
                    onAuthSuccess = {},
                    onEnterOfflineMode = {},
                    onToggleThemeMode = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_help_guide_button").performClick()
        composeTestRule.onNodeWithTag("sheet_auth_access_guide").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_close_auth_guide").performClick()

        composeTestRule.onNodeWithTag("auth_privacy_policy_button")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("privacy_policy_dialog_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_close_privacy_policy").performClick()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h640dp")
    fun authScreen_expandedTabletLayout_rendersShowcaseAndActionDeckSideBySide() {
        composeTestRule.setContent {
            ToyaTheme(darkTheme = false) {
                AuthScreen(
                    onAuthSuccess = {},
                    onEnterOfflineMode = {},
                    onToggleThemeMode = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_hero_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_feature_pillars_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_theme_toggle_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("offline_login_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }
}
