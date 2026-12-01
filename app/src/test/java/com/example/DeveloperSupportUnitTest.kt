package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.entity.DepotProfile
import com.example.ui.components.ContactDeveloperBottomSheet
import com.example.ui.screens.settings.SettingsSupportCard
import com.example.ui.theme.ToyaTheme
import com.example.util.DeveloperSupportFormatter
import com.example.util.RealtimeSyncState
import com.example.util.SupportCategory
import com.example.util.SupportDiagnosticInfo
import com.example.util.SupportImpact
import com.example.util.SyncConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class DeveloperSupportUnitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleDiag = SupportDiagnosticInfo(
        appVersionName = "2.1.0",
        appVersionCode = 21,
        androidRelease = "15",
        androidSdkInt = 35,
        deviceModel = "Samsung SM-A546E",
        depotName = "Santoya RO Pusat",
        isOfflineMode = false,
        syncStatusLabel = "Terhubung",
        pendingSyncCount = 2,
        failedSyncCount = 0
    )

    @Test
    fun formatter_buildsStructuredSubjectWithOptionalBugPriority() {
        val urgentBugSubject = DeveloperSupportFormatter.buildEmailSubject(
            category = SupportCategory.BUG,
            impact = SupportImpact.URGENT,
            rawSubject = "  Printer   Bluetooth gagal cetak  ",
            appVersionName = "2.1.0"
        )
        assertEquals("[TOYA v2.1.0] [BUG • MENDESAK] Printer Bluetooth gagal cetak", urgentBugSubject)

        val normalBugSubject = DeveloperSupportFormatter.buildEmailSubject(
            category = SupportCategory.BUG,
            impact = SupportImpact.NORMAL,
            rawSubject = "Tombol agak kecil",
            appVersionName = "2.1.0"
        )
        assertEquals("[TOYA v2.1.0] [BUG] Tombol agak kecil", normalBugSubject)

        // Impact tag should not leak into non-BUG categories
        val featureSubject = DeveloperSupportFormatter.buildEmailSubject(
            category = SupportCategory.FEATURE,
            impact = SupportImpact.URGENT,
            rawSubject = "Laporan mingguan PDF",
            appVersionName = "2.1.0"
        )
        assertEquals("[TOYA v2.1.0] [FITUR] Laporan mingguan PDF", featureSubject)
    }

    @Test
    fun formatter_buildsBodyWithAndWithoutDiagnosticsAndEncodesMailtoUri() {
        val bodyWithDiag = DeveloperSupportFormatter.buildEmailBody(
            rawMessage = "Mohon bantu cek sinkronisasi.",
            includeDiagnostics = true,
            diagnosticInfo = sampleDiag
        )
        assertTrue(bodyWithDiag.contains("Mohon bantu cek sinkronisasi."))
        assertTrue(bodyWithDiag.contains("TOYA v2.1.0 (21)"))
        assertTrue(bodyWithDiag.contains("Santoya RO Pusat"))
        assertTrue(bodyWithDiag.contains("2 tertunda, 0 gagal"))

        val bodyWithoutDiag = DeveloperSupportFormatter.buildEmailBody(
            rawMessage = "Mohon bantu cek sinkronisasi.",
            includeDiagnostics = false,
            diagnosticInfo = sampleDiag
        )
        assertEquals("Mohon bantu cek sinkronisasi.", bodyWithoutDiag)
        assertFalse(bodyWithoutDiag.contains("Info Aplikasi"))

        val uri = DeveloperSupportFormatter.buildMailtoUri(
            subject = "[TOYA v2.1.0] [BUG] Cek struk",
            body = "Halo tim TOYA"
        )
        val uriString = uri.toString()
        assertTrue(uriString.startsWith("mailto:airminumsantoya@gmail.com?"))
        assertTrue(uriString.contains("subject=%5BTOYA%20v2.1.0%5D"))
        assertTrue(uriString.contains("body=Halo%20tim%20TOYA"))

        val backup = DeveloperSupportFormatter.buildClipboardBackupText(
            subject = "[TOYA v2.1.0] [BANTUAN] Tanya",
            body = "Isi pesan"
        )
        assertTrue(backup.contains("Kepada: airminumsantoya@gmail.com"))
        assertTrue(backup.contains("Subjek: [TOYA v2.1.0] [BANTUAN] Tanya"))
    }

    @Test
    fun formatter_buildsActionSendToFeedbackIntentWithAutoDeviceMetadata() {
        val body = DeveloperSupportFormatter.buildFeedbackEmailBody(
            userMessage = "Mohon tambah filter laporan harian.",
            manufacturer = "xiaomi",
            model = "23078PND5G",
            androidRelease = "15",
            androidSdkInt = 35,
            appVersionName = "2.1.0",
            appVersionCode = 21
        )
        assertTrue(body.contains("Mohon tambah filter laporan harian."))
        assertTrue(body.contains("Model Perangkat : Xiaomi 23078PND5G"))
        assertTrue(body.contains("Sistem Operasi  : Android 15 (API 35)"))
        assertTrue(body.contains("Versi Aplikasi  : TOYA v2.1.0 (21)"))

        val intent = DeveloperSupportFormatter.buildFeedbackEmailIntent(
            subject = "Saran Fitur Kasir",
            userMessage = "Mantap aplikasinya"
        )
        assertEquals(android.content.Intent.ACTION_SENDTO, intent.action)
        val rawUri = intent.data?.toString().orEmpty()
        assertTrue(rawUri.startsWith("mailto:airminumsantoya@gmail.com?"))
        assertTrue(rawUri.contains("subject=Saran%20Fitur%20Kasir"))
        assertTrue(rawUri.contains("Model%20Perangkat"))
        assertTrue(rawUri.contains("Sistem%20Operasi"))
        assertTrue(rawUri.contains("Versi%20Aplikasi"))
    }

    @Test
    fun settingsSupportCard_rendersCleanlyOnNarrowPhoneAndExpandsMiniFaq() {
        var openedCategory: SupportCategory? = null
        var copiedEmail: String? = null

        composeRule.setContent {
            ToyaTheme(darkTheme = false) {
                SettingsSupportCard(
                    onOpenContactDeveloper = { openedCategory = it },
                    onCopyDeveloperEmail = { copiedEmail = it }
                )
            }
        }

        composeRule.onNodeWithTag("card_settings_support").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_copy_support_email").performClick()
        assertEquals(DeveloperSupportFormatter.DEVELOPER_EMAIL, copiedEmail)

        composeRule.onNodeWithTag("btn_support_quick_feature").performClick()
        assertEquals(SupportCategory.FEATURE, openedCategory)

        composeRule.onNodeWithTag("support_faq_item_0").performClick()
        composeRule.onNodeWithText("Pastikan Bluetooth HP aktif", substring = true).assertIsDisplayed()
    }

    @Test
    fun contactDeveloperSheet_switchesCategoryTemplatesTogglesPreviewAndValidatesEmptySubmit() {
        composeRule.setContent {
            ToyaTheme(darkTheme = false) {
                ContactDeveloperBottomSheet(
                    initialCategory = SupportCategory.BUG,
                    depotProfile = DepotProfile(depotName = "Depot Santoya"),
                    isOfflineMode = false,
                    syncState = RealtimeSyncState(status = SyncConnectionStatus.LIVE, pendingCount = 1),
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("sheet_contact_developer").assertIsDisplayed()
        // Bug impact selector visible on BUG category
        composeRule.onNodeWithTag("support_impact_urgent").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("support_impact_urgent").performClick()

        // Tap quick subject template fills subject input
        composeRule.onNodeWithTag("chip_contact_template_0").performScrollTo().performClick()

        // Switch to FEATURE hides Bug impact selector
        composeRule.onNodeWithTag("support_cat_feature").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("support_impact_urgent").assertDoesNotExist()

        // Fill message and toggle full email preview
        composeRule.onNodeWithTag("contact_message_input").performScrollTo().performTextInput("Tolong tambah filter mingguan.")
        composeRule.onNodeWithTag("btn_toggle_email_preview").performScrollTo().performClick()
        composeRule.onNodeWithTag("box_email_preview").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun buildSupportEmailLaunchIntent_withScreenshot_targetsGmailDirectlyAndExcludesShareApps() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        val mailtoFilter = android.content.IntentFilter(android.content.Intent.ACTION_SENDTO).apply {
            addCategory(android.content.Intent.CATEGORY_DEFAULT)
            addDataScheme("mailto")
        }
        val imageSendFilter = android.content.IntentFilter(android.content.Intent.ACTION_SEND).apply {
            addCategory(android.content.Intent.CATEGORY_DEFAULT)
            addDataType("image/*")
        }

        // Register OEM/other email app (email + image send)
        val outlookComponent = android.content.ComponentName("com.microsoft.office.outlook", "com.microsoft.office.outlook.MainActivity")
        shadowPm.addActivityIfNotPresent(outlookComponent)
        shadowPm.addIntentFilterForActivity(outlookComponent, mailtoFilter)
        shadowPm.addIntentFilterForActivity(outlookComponent, imageSendFilter)

        // Register Gmail (email + image send)
        val gmailComponent = android.content.ComponentName("com.google.android.gm", "com.google.android.gm.ComposeActivityGmailExternal")
        shadowPm.addActivityIfNotPresent(gmailComponent)
        shadowPm.addIntentFilterForActivity(gmailComponent, mailtoFilter)
        shadowPm.addIntentFilterForActivity(gmailComponent, imageSendFilter)

        // Register WhatsApp (image share ONLY, NOT an email app)
        val waComponent = android.content.ComponentName("com.whatsapp", "com.whatsapp.ContactPicker")
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(waComponent, imageSendFilter)

        val screenshotUri = android.net.Uri.parse("content://media/picker/0/com.android.providers.media.photopicker/media/123")
        val launchIntent = DeveloperSupportFormatter.buildSupportEmailLaunchIntent(
            context = context,
            subject = "[TOYA v1.5] [BUG] Kendala",
            body = "Mohon dicek",
            screenshotUri = screenshotUri,
            chooserTitle = "Pilih Aplikasi Email"
        )

        assertTrue(launchIntent != null)
        assertEquals(android.content.Intent.ACTION_SEND, launchIntent?.action)
        assertEquals("com.google.android.gm", launchIntent?.`package`)
        val streamUri = androidx.core.content.IntentCompat.getParcelableExtra(
            launchIntent!!,
            android.content.Intent.EXTRA_STREAM,
            android.net.Uri::class.java
        )
        assertEquals(screenshotUri, streamUri)
        assertTrue((launchIntent.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
    }

    @Test
    fun buildSupportEmailLaunchIntent_withMultipleNonGmailEmailApps_createsEmailOnlyChooser() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        val mailtoFilter = android.content.IntentFilter(android.content.Intent.ACTION_SENDTO).apply {
            addCategory(android.content.Intent.CATEGORY_DEFAULT)
            addDataScheme("mailto")
        }
        val imageSendFilter = android.content.IntentFilter(android.content.Intent.ACTION_SEND).apply {
            addCategory(android.content.Intent.CATEGORY_DEFAULT)
            addDataType("image/*")
        }

        val outlookComponent = android.content.ComponentName("com.microsoft.office.outlook", "com.microsoft.office.outlook.MainActivity")
        shadowPm.addActivityIfNotPresent(outlookComponent)
        shadowPm.addIntentFilterForActivity(outlookComponent, mailtoFilter)
        shadowPm.addIntentFilterForActivity(outlookComponent, imageSendFilter)

        val yahooComponent = android.content.ComponentName("com.yahoo.mobile.client.android.mail", "com.yahoo.mobile.client.android.mail.activity.MainActivity")
        shadowPm.addActivityIfNotPresent(yahooComponent)
        shadowPm.addIntentFilterForActivity(yahooComponent, mailtoFilter)
        shadowPm.addIntentFilterForActivity(yahooComponent, imageSendFilter)

        val waComponent = android.content.ComponentName("com.whatsapp", "com.whatsapp.ContactPicker")
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(waComponent, imageSendFilter)

        val screenshotUri = android.net.Uri.parse("content://media/picker/0/com.android.providers.media.photopicker/media/456")
        val launchIntent = DeveloperSupportFormatter.buildSupportEmailLaunchIntent(
            context = context,
            subject = "[TOYA v1.5] [BUG] Kendala",
            body = "Mohon dicek",
            screenshotUri = screenshotUri,
            chooserTitle = "Pilih Aplikasi Email"
        )

        assertEquals(android.content.Intent.ACTION_CHOOSER, launchIntent?.action)
        val primaryTarget = androidx.core.content.IntentCompat.getParcelableExtra(
            launchIntent!!,
            android.content.Intent.EXTRA_INTENT,
            android.content.Intent::class.java
        )
        val extraIntents = androidx.core.content.IntentCompat.getParcelableArrayExtra(
            launchIntent,
            android.content.Intent.EXTRA_INITIAL_INTENTS,
            android.content.Intent::class.java
        )?.filterIsInstance<android.content.Intent>().orEmpty()
        val allPackages = listOfNotNull(primaryTarget?.`package`) + extraIntents.mapNotNull { it.`package` }
        assertEquals(2, allPackages.size)
        assertTrue("com.microsoft.office.outlook" in allPackages)
        assertTrue("com.yahoo.mobile.client.android.mail" in allPackages)
        assertFalse("com.whatsapp" in allPackages)
    }

    @Test
    fun launchSupportEmail_withScreenshotAndNoEmailApp_fallsBackToClipboardInsteadOfShareSheet() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        // Only WhatsApp (image share) is installed, NO email app
        val imageSendFilter = android.content.IntentFilter(android.content.Intent.ACTION_SEND).apply {
            addCategory(android.content.Intent.CATEGORY_DEFAULT)
            addDataType("image/*")
        }
        val waComponent = android.content.ComponentName("com.whatsapp", "com.whatsapp.ContactPicker")
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(waComponent, imageSendFilter)

        val screenshotUri = android.net.Uri.parse("content://media/picker/0/com.android.providers.media.photopicker/media/789")
        val result = DeveloperSupportFormatter.launchSupportEmail(
            context = context,
            subject = "[TOYA v1.5] [BUG] Kendala",
            body = "Mohon dicek",
            screenshotUri = screenshotUri,
            chooserTitle = "Pilih Aplikasi Email"
        )

        assertEquals(com.example.util.SupportDispatchResult.COPIED_FALLBACK, result)
    }
}
