package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.example.R
import com.example.data.entity.DepotProfile

enum class SupportCategory(
    val emailTag: String,
    @param:StringRes val labelRes: Int,
    @param:StringRes val shortDescRes: Int,
    val subjectTemplateResIds: List<Int>
) {
    BUG(
        emailTag = "BUG",
        labelRes = R.string.contact_dev_cat_bug,
        shortDescRes = R.string.contact_dev_cat_bug_desc,
        subjectTemplateResIds = listOf(
            R.string.contact_dev_tpl_bug_1,
            R.string.contact_dev_tpl_bug_2,
            R.string.contact_dev_tpl_bug_3
        )
    ),
    FEATURE(
        emailTag = "FITUR",
        labelRes = R.string.contact_dev_cat_feature,
        shortDescRes = R.string.contact_dev_cat_feature_desc,
        subjectTemplateResIds = listOf(
            R.string.contact_dev_tpl_feature_1,
            R.string.contact_dev_tpl_feature_2,
            R.string.contact_dev_tpl_feature_3
        )
    ),
    HELP(
        emailTag = "BANTUAN",
        labelRes = R.string.contact_dev_cat_question,
        shortDescRes = R.string.contact_dev_cat_question_desc,
        subjectTemplateResIds = listOf(
            R.string.contact_dev_tpl_help_1,
            R.string.contact_dev_tpl_help_2,
            R.string.contact_dev_tpl_help_3
        )
    ),
    OTHER(
        emailTag = "UMUM",
        labelRes = R.string.contact_dev_cat_other,
        shortDescRes = R.string.contact_dev_cat_other_desc,
        subjectTemplateResIds = listOf(
            R.string.contact_dev_tpl_other_1,
            R.string.contact_dev_tpl_other_2,
            R.string.contact_dev_tpl_other_3
        )
    )
}

enum class SupportImpact(
    val emailTag: String?,
    @param:StringRes val labelRes: Int
) {
    NORMAL(emailTag = null, labelRes = R.string.contact_dev_impact_normal),
    HIGH(emailTag = "PENTING", labelRes = R.string.contact_dev_impact_high),
    URGENT(emailTag = "MENDESAK", labelRes = R.string.contact_dev_impact_urgent)
}

@Immutable
data class SupportDiagnosticInfo(
    val appVersionName: String,
    val appVersionCode: Int,
    val androidRelease: String,
    val androidSdkInt: Int,
    val deviceModel: String,
    val depotName: String,
    val isOfflineMode: Boolean,
    val syncStatusLabel: String,
    val pendingSyncCount: Int,
    val failedSyncCount: Int
) {
    companion object {
        fun fromContext(
            context: Context,
            depotProfile: DepotProfile,
            isOfflineMode: Boolean,
            syncState: RealtimeSyncState
        ): SupportDiagnosticInfo {
            val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim()
            val readableModel = when {
                model.isBlank() -> manufacturer.ifBlank { "Android" }
                manufacturer.isNotBlank() && !model.startsWith(manufacturer, ignoreCase = true) ->
                    "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
                else -> model
            }
            val syncLabelRes = when (syncState.status) {
                SyncConnectionStatus.LIVE -> R.string.contact_dev_sync_status_live
                SyncConnectionStatus.SYNCING -> R.string.contact_dev_sync_status_syncing
                SyncConnectionStatus.CONNECTING -> R.string.contact_dev_sync_status_connecting
                SyncConnectionStatus.OFFLINE -> R.string.contact_dev_sync_status_offline
                SyncConnectionStatus.ERROR -> R.string.contact_dev_sync_status_error
                SyncConnectionStatus.REVOKED -> R.string.contact_dev_sync_status_revoked
                SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION -> R.string.contact_dev_sync_status_pending_role
            }
            return SupportDiagnosticInfo(
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { "?" },
                androidSdkInt = Build.VERSION.SDK_INT,
                deviceModel = readableModel,
                depotName = depotProfile.effectiveDepotName(),
                isOfflineMode = isOfflineMode,
                syncStatusLabel = context.getString(syncLabelRes),
                pendingSyncCount = syncState.pendingCount,
                failedSyncCount = syncState.failedCount
            )
        }
    }
}

enum class SupportDispatchResult {
    LAUNCHED,
    COPIED_FALLBACK
}

/**
 * Utilitas murni untuk memformat pesan dukungan TOYA menuju [DEVELOPER_EMAIL],
 * membentuk blok diagnostik aman (non-PII), serta meluncurkan aplikasi email
 * dengan mekanisme salin otomatis ke clipboard apabila aplikasi email tidak tersedia.
 */
object DeveloperSupportFormatter {

    const val DEVELOPER_EMAIL = "airminumsantoya@gmail.com"
    const val MAX_SUBJECT_LENGTH = 100
    const val MAX_MESSAGE_LENGTH = 1000

    fun buildEmailSubject(
        category: SupportCategory,
        impact: SupportImpact,
        rawSubject: String,
        appVersionName: String
    ): String {
        val cleanSubject = rawSubject.trim().replace(Regex("\\s+"), " ")
        val tagPart = if (category == SupportCategory.BUG && impact.emailTag != null) {
            "${category.emailTag} • ${impact.emailTag}"
        } else {
            category.emailTag
        }
        val versionPart = appVersionName.trim().ifBlank { "1.0" }
        return "[TOYA v$versionPart] [$tagPart] $cleanSubject"
    }

    fun buildDiagnosticBlock(info: SupportDiagnosticInfo): String {
        val modeLabel = if (info.isOfflineMode) "Mode Offline Lokal" else "Online (${info.syncStatusLabel})"
        val safeDepot = info.depotName.trim().ifBlank { "-" }
        return buildString {
            appendLine("--- Info Aplikasi & Perangkat ---")
            appendLine("Aplikasi  : TOYA v${info.appVersionName} (${info.appVersionCode})")
            appendLine("Perangkat : ${info.deviceModel} (Android ${info.androidRelease} / API ${info.androidSdkInt})")
            appendLine("Depot     : $safeDepot")
            appendLine("Mode      : $modeLabel")
            append("Antrean   : ${info.pendingSyncCount} tertunda, ${info.failedSyncCount} gagal")
        }
    }

    fun buildEmailBody(
        rawMessage: String,
        includeDiagnostics: Boolean,
        diagnosticInfo: SupportDiagnosticInfo
    ): String {
        val cleanMessage = rawMessage.trim()
        if (!includeDiagnostics) return cleanMessage
        return buildString {
            append(cleanMessage)
            append("\n\n")
            append(buildDiagnosticBlock(diagnosticInfo))
        }
    }

    fun buildMailtoUri(
        recipient: String = DEVELOPER_EMAIL,
        subject: String,
        body: String
    ): Uri {
        val encodedSubject = Uri.encode(subject)
        val encodedBody = Uri.encode(body)
        return Uri.parse("mailto:$recipient?subject=$encodedSubject&body=$encodedBody")
    }

    fun buildClipboardBackupText(
        recipient: String = DEVELOPER_EMAIL,
        subject: String,
        body: String
    ): String = buildString {
        appendLine("Kepada: $recipient")
        appendLine("Subjek: $subject")
        appendLine()
        append(body)
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String
    ): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        return try {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    private const val GMAIL_PACKAGE = "com.google.android.gm"

    @Suppress("DEPRECATION")
    private fun queryIntentActivitiesCompat(
        packageManager: android.content.pm.PackageManager,
        intent: Intent
    ): List<android.content.pm.ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                android.content.pm.PackageManager.ResolveInfoFlags.of(
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY.toLong()
                )
            )
        } else {
            packageManager.queryIntentActivities(
                intent,
                android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
            )
        }
    }

    internal fun resolveEmailAppPackages(context: Context): List<String> {
        val mailtoIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        return queryIntentActivitiesCompat(context.packageManager, mailtoIntent)
            .mapNotNull { it.activityInfo?.packageName?.takeIf(String::isNotBlank) }
            .distinct()
            .sortedWith(compareByDescending { it == GMAIL_PACKAGE })
    }

    internal fun buildSupportEmailLaunchIntent(
        context: Context,
        subject: String,
        body: String,
        screenshotUri: Uri?,
        chooserTitle: String
    ): Intent? {
        if (screenshotUri == null) {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = buildMailtoUri(
                    recipient = DEVELOPER_EMAIL,
                    subject = subject,
                    body = body
                )
            }
            if (resolveEmailAppPackages(context).isEmpty() &&
                mailtoIntent.resolveActivity(context.packageManager) == null
            ) {
                return null
            }
            return Intent.createChooser(mailtoIntent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }

        val imageMimeType = runCatching {
            context.contentResolver.getType(screenshotUri)
        }.getOrNull()?.takeIf { it.startsWith("image/") } ?: "image/*"

        val emailPackages = resolveEmailAppPackages(context)
        val imageSendPackages = queryIntentActivitiesCompat(
            context.packageManager,
            Intent(Intent.ACTION_SEND).apply { type = imageMimeType }
        )
            .mapNotNull { it.activityInfo?.packageName?.takeIf(String::isNotBlank) }
            .toSet()

        val targetedEmailIntents = emailPackages
            .filter { it in imageSendPackages }
            .map { pkg ->
                Intent(Intent.ACTION_SEND).apply {
                    setPackage(pkg)
                    type = imageMimeType
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    putExtra(Intent.EXTRA_STREAM, screenshotUri)
                    clipData = ClipData.newRawUri("screenshot", screenshotUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }

        val gmailIntent = targetedEmailIntents.firstOrNull { it.`package` == GMAIL_PACKAGE }
        val launchIntent = when {
            gmailIntent != null -> gmailIntent
            targetedEmailIntents.size == 1 -> targetedEmailIntents.first()
            targetedEmailIntents.size > 1 -> {
                Intent.createChooser(targetedEmailIntents.first(), chooserTitle).apply {
                    putExtra(
                        Intent.EXTRA_INITIAL_INTENTS,
                        targetedEmailIntents.drop(1).toTypedArray()
                    )
                    clipData = ClipData.newRawUri("screenshot", screenshotUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            emailPackages.isNotEmpty() -> {
                Intent(Intent.ACTION_SEND).apply {
                    selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                    type = imageMimeType
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    putExtra(Intent.EXTRA_STREAM, screenshotUri)
                    clipData = ClipData.newRawUri("screenshot", screenshotUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.takeIf { it.resolveActivity(context.packageManager) != null }
            }
            else -> null
        } ?: return null

        if (context !is android.app.Activity) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntent
    }

    fun launchSupportEmail(
        context: Context,
        subject: String,
        body: String,
        screenshotUri: Uri?,
        chooserTitle: String
    ): SupportDispatchResult {
        val launchIntent = buildSupportEmailLaunchIntent(
            context = context,
            subject = subject,
            body = body,
            screenshotUri = screenshotUri,
            chooserTitle = chooserTitle
        )

        if (launchIntent != null) {
            try {
                context.startActivity(launchIntent)
                return SupportDispatchResult.LAUNCHED
            } catch (_: ActivityNotFoundException) {
                // Fallback ke clipboard otomatis di bawah
            } catch (_: SecurityException) {
                // Fallback ke clipboard otomatis di bawah
            }
        }

        val backupText = buildClipboardBackupText(
            recipient = DEVELOPER_EMAIL,
            subject = subject,
            body = body
        )
        copyToClipboard(context = context, label = subject, text = backupText)
        return SupportDispatchResult.COPIED_FALLBACK
    }

    /**
     * Membentuk body email feedback dengan lampiran otomatis model perangkat,
     * versi OS Android, dan versi aplikasi TOYA.
     */
    fun buildFeedbackEmailBody(
        userMessage: String = "",
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        androidRelease: String = Build.VERSION.RELEASE.orEmpty(),
        androidSdkInt: Int = Build.VERSION.SDK_INT,
        appVersionName: String = BuildConfig.VERSION_NAME,
        appVersionCode: Int = BuildConfig.VERSION_CODE
    ): String {
        val cleanManufacturer = manufacturer.trim()
        val cleanModel = model.trim()
        val deviceName = when {
            cleanModel.isBlank() -> cleanManufacturer.ifBlank { "Android" }
            cleanManufacturer.isNotBlank() && !cleanModel.startsWith(cleanManufacturer, ignoreCase = true) ->
                "${cleanManufacturer.replaceFirstChar { it.uppercase() }} $cleanModel"
            else -> cleanModel
        }
        val safeRelease = androidRelease.trim().ifBlank { "?" }
        val cleanMessage = userMessage.trim()

        return buildString {
            if (cleanMessage.isNotEmpty()) {
                appendLine(cleanMessage)
                appendLine()
            }
            appendLine("--- Info Perangkat & Aplikasi ---")
            appendLine("Model Perangkat : $deviceName")
            appendLine("Sistem Operasi  : Android $safeRelease (API $androidSdkInt)")
            append("Versi Aplikasi  : TOYA v$appVersionName ($appVersionCode)")
        }
    }

    /**
     * Membuat [Intent.ACTION_SENDTO] menuju [DEVELOPER_EMAIL] dengan body pesan
     * berisi feedback pengguna + data perangkat & versi aplikasi otomatis.
     */
    fun buildFeedbackEmailIntent(
        subject: String,
        userMessage: String = ""
    ): Intent {
        val cleanSubject = subject.trim().ifBlank { "[TOYA v${BuildConfig.VERSION_NAME}] Masukan Pengguna" }
        val body = buildFeedbackEmailBody(userMessage = userMessage)
        return Intent(Intent.ACTION_SENDTO).apply {
            data = buildMailtoUri(
                recipient = DEVELOPER_EMAIL,
                subject = cleanSubject,
                body = body
            )
        }
    }

    /**
     * Memicu [Intent.ACTION_SENDTO] untuk mengirim feedback ke [DEVELOPER_EMAIL]
     * dengan data perangkat (model, OS, versi aplikasi) otomatis di body pesan.
     */
    fun sendFeedbackEmail(
        context: Context,
        subject: String,
        userMessage: String = "",
        chooserTitle: String = context.getString(R.string.contact_dev_email_chooser_title)
    ): SupportDispatchResult {
        val cleanSubject = subject.trim().ifBlank { "[TOYA v${BuildConfig.VERSION_NAME}] Masukan Pengguna" }
        val body = buildFeedbackEmailBody(userMessage = userMessage)
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = buildMailtoUri(
                recipient = DEVELOPER_EMAIL,
                subject = cleanSubject,
                body = body
            )
        }

        try {
            val chooser = Intent.createChooser(emailIntent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            return SupportDispatchResult.LAUNCHED
        } catch (_: ActivityNotFoundException) {
            // Fallback ke clipboard otomatis di bawah
        } catch (_: SecurityException) {
            // Fallback ke clipboard otomatis di bawah
        }

        val backupText = buildClipboardBackupText(
            recipient = DEVELOPER_EMAIL,
            subject = cleanSubject,
            body = body
        )
        copyToClipboard(context = context, label = cleanSubject, text = backupText)
        return SupportDispatchResult.COPIED_FALLBACK
    }

    fun resolveAttachmentDisplayName(context: Context, uri: Uri): String {
        val fallbackName = context.getString(R.string.contact_dev_screenshot_default_name)
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)?.takeIf { it.isNotBlank() } ?: fallbackName
                } else {
                    fallbackName
                }
            } ?: fallbackName
        } catch (_: Exception) {
            fallbackName
        }
    }

    fun loadDownsampledThumbnail(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 240
    ): Bitmap? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return null

            var sampleSize = 1
            while ((srcWidth / sampleSize) > maxDimensionPx * 2 || (srcHeight / sampleSize) > maxDimensionPx * 2) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun launchGmailWeb(
        context: Context,
        subject: String,
        body: String
    ) {
        val encodedSubject = Uri.encode(subject)
        val encodedBody = Uri.encode(body)
        val url = "https://mail.google.com/mail/?view=cm&to=$DEVELOPER_EMAIL&su=$encodedSubject&body=$encodedBody"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {}
    }
}
