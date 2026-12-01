package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.ui.icons.Close
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Mail
import com.example.ui.icons.Send
import com.example.ui.icons.Warning
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.DeveloperSupportFormatter
import com.example.util.RealtimeSyncState
import com.example.util.SupportCategory
import com.example.util.SupportDiagnosticInfo
import com.example.util.SupportDispatchResult
import com.example.util.SupportImpact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Modal Bottom Sheet Hubungi Pengembang TOYA:
 * - Bahasa visual Soft Organic Air serasi dengan DepotProfileEditSheet
 * - Grid kategori 2x2 + tingkat dampak Bug dinamis + template subjek cepat
 * - Lampiran screenshot tanpa izin via Android Photo Picker
 * - Blok info diagnostik aplikasi & sinkronisasi (opt-in, non-PII) + pratinjau email utuh
 * - Pengiriman via aplikasi email (dengan perbaikan Android 11+ <queries>) + salin cadangan otomatis
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDeveloperBottomSheet(
    initialCategory: SupportCategory = SupportCategory.BUG,
    depotProfile: DepotProfile = DepotProfile(),
    isOfflineMode: Boolean = false,
    syncState: RealtimeSyncState = RealtimeSyncState(),
    onShowSnackbar: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val toyaColors = MaterialTheme.toyaColors
    val fieldColors = ToyaFieldDefaults.softOutlinedColors()

    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedImpact by remember { mutableStateOf(SupportImpact.NORMAL) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var includeDiagnostics by remember { mutableStateOf(true) }
    var showEmailPreview by remember { mutableStateOf(false) }
    var showSubjectError by remember { mutableStateOf(false) }
    var showMessageError by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showNoEmailAppDialog by remember { mutableStateOf(false) }

    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var screenshotName by remember { mutableStateOf("") }
    var screenshotThumbnail by remember { mutableStateOf<Bitmap?>(null) }

    val diagnosticInfo = remember(depotProfile, isOfflineMode, syncState) {
        SupportDiagnosticInfo.fromContext(
            context = context,
            depotProfile = depotProfile,
            isOfflineMode = isOfflineMode,
            syncState = syncState
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            screenshotUri = uri
            screenshotName = DeveloperSupportFormatter.resolveAttachmentDisplayName(context, uri)
        }
    }

    LaunchedEffect(screenshotUri) {
        val activeUri = screenshotUri
        screenshotThumbnail = if (activeUri != null) {
            withContext(Dispatchers.IO) {
                DeveloperSupportFormatter.loadDownsampledThumbnail(context, activeUri)
            }
        } else {
            null
        }
    }

    val isDirty by remember {
        derivedStateOf {
            subject.isNotBlank() || message.isNotBlank() || screenshotUri != null
        }
    }

    val formattedSubject by remember(diagnosticInfo) {
        derivedStateOf {
            DeveloperSupportFormatter.buildEmailSubject(
                category = selectedCategory,
                impact = selectedImpact,
                rawSubject = subject.ifBlank { "..." },
                appVersionName = diagnosticInfo.appVersionName
            )
        }
    }

    val formattedBody by remember(diagnosticInfo) {
        derivedStateOf {
            DeveloperSupportFormatter.buildEmailBody(
                rawMessage = message.ifBlank { "..." },
                includeDiagnostics = includeDiagnostics,
                diagnosticInfo = diagnosticInfo
            )
        }
    }

    val handleRequestClose: () -> Unit = {
        if (isDirty) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = handleRequestClose,
        sheetState = sheetState,
        sheetMaxWidth = ToyaBreakpoint.sheetMaxWidth,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop),
        containerColor = toyaColors.surfaceContainerLowest,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("sheet_contact_developer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ToyaSpacing.xl)
                .padding(bottom = ToyaSpacing.listBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + tombol tutup 48dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Bulk.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.contact_dev_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = handleRequestClose,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_close_contact_sheet")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            // Pill alamat email tujuan (ketuk untuk salin)
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    DeveloperSupportFormatter.copyToClipboard(
                        context = context,
                        label = context.getString(R.string.contact_dev_dialog_title),
                        text = DeveloperSupportFormatter.DEVELOPER_EMAIL
                    )
                    onShowSnackbar(context.getString(R.string.contact_dev_email_copied))
                },
                shape = RoundedCornerShape(ToyaRadius.md),
                color = toyaColors.pastelBlueCard.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_sheet_copy_email")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Mail,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.sm)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = DeveloperSupportFormatter.DEVELOPER_EMAIL,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = stringResource(R.string.settings_support_email_copy_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ToyaIconSize.xs)
                    )
                }
            }

            // Pemilih Kategori 2x2
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.contact_dev_category_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SupportCategoryGrid(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { newCategory ->
                        if (selectedCategory != newCategory) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedCategory = newCategory
                        }
                    }
                )
            }

            // Tingkat dampak operasional (khusus Bug)
            AnimatedVisibility(
                visible = selectedCategory == SupportCategory.BUG,
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                BugImpactSelector(
                    selectedImpact = selectedImpact,
                    onSelectImpact = { impact ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedImpact = impact
                    }
                )
            }

            // Template subjek cepat dinamis sesuai kategori
            val subjectTemplates = selectedCategory.subjectTemplateResIds.map { stringResource(it) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.contact_dev_templates_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectTemplates.forEachIndexed { idx, templateText ->
                        val isTemplateSelected = subject.trim().equals(templateText, ignoreCase = true)
                        ToyaFilterPill(
                            label = templateText,
                            selected = isTemplateSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                subject = templateText
                                if (showSubjectError) showSubjectError = false
                            },
                            modifier = Modifier.testTag("chip_contact_template_$idx")
                        )
                    }
                }
            }

            // Input Subjek
            OutlinedTextField(
                value = subject,
                onValueChange = {
                    subject = it.take(DeveloperSupportFormatter.MAX_SUBJECT_LENGTH)
                    if (showSubjectError && it.isNotBlank()) showSubjectError = false
                },
                label = { Text(stringResource(R.string.contact_dev_subject_label)) },
                placeholder = { Text(stringResource(R.string.contact_dev_subject_hint)) },
                trailingIcon = if (subject.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { subject = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.contact_dev_clear_field_cd),
                                modifier = Modifier.size(ToyaIconSize.sm)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                isError = showSubjectError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showSubjectError) {
                                stringResource(R.string.contact_dev_subject_required)
                            } else {
                                ""
                            }
                        )
                        Text(
                            text = stringResource(
                                R.string.contact_dev_char_counter,
                                subject.length,
                                DeveloperSupportFormatter.MAX_SUBJECT_LENGTH
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_subject_input")
            )

            // Input Detail Pesan
            OutlinedTextField(
                value = message,
                onValueChange = {
                    message = it.take(DeveloperSupportFormatter.MAX_MESSAGE_LENGTH)
                    if (showMessageError && it.isNotBlank()) showMessageError = false
                },
                label = { Text(stringResource(R.string.contact_dev_message_label)) },
                placeholder = { Text(stringResource(R.string.contact_dev_message_hint)) },
                trailingIcon = if (message.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { message = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.contact_dev_clear_field_cd),
                                modifier = Modifier.size(ToyaIconSize.sm)
                            )
                        }
                    }
                } else null,
                minLines = 4,
                maxLines = 7,
                isError = showMessageError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showMessageError) {
                                stringResource(R.string.contact_dev_message_required)
                            } else {
                                ""
                            }
                        )
                        Text(
                            text = stringResource(
                                R.string.contact_dev_char_counter,
                                message.length,
                                DeveloperSupportFormatter.MAX_MESSAGE_LENGTH
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_message_input")
            )

            // Lampiran Screenshot (Zero-Permission Photo Picker)
            ScreenshotAttachmentCard(
                screenshotUri = screenshotUri,
                screenshotName = screenshotName,
                thumbnail = screenshotThumbnail,
                onPickScreenshot = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemoveScreenshot = {
                    screenshotUri = null
                    screenshotName = ""
                    screenshotThumbnail = null
                }
            )

            // Kartu Info Diagnostik + Pratinjau Email Lengkap
            DiagnosticAndPreviewCard(
                includeDiagnostics = includeDiagnostics,
                onToggleDiagnostics = { includeDiagnostics = it },
                showEmailPreview = showEmailPreview,
                onToggleEmailPreview = { showEmailPreview = !showEmailPreview },
                previewSubject = formattedSubject,
                previewBody = formattedBody
            )

            // Tombol Aksi Utama & Sekunder
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val subjectBlank = subject.trim().isEmpty()
                        val messageBlank = message.trim().isEmpty()
                        showSubjectError = subjectBlank
                        showMessageError = messageBlank
                        if (subjectBlank || messageBlank) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            return@Button
                        }

                        val finalSubject = DeveloperSupportFormatter.buildEmailSubject(
                            category = selectedCategory,
                            impact = selectedImpact,
                            rawSubject = subject,
                            appVersionName = diagnosticInfo.appVersionName
                        )
                        val finalBody = DeveloperSupportFormatter.buildEmailBody(
                            rawMessage = message,
                            includeDiagnostics = includeDiagnostics,
                            diagnosticInfo = diagnosticInfo
                        )

                        val dispatchResult = DeveloperSupportFormatter.launchSupportEmail(
                            context = context,
                            subject = finalSubject,
                            body = finalBody,
                            screenshotUri = screenshotUri,
                            chooserTitle = context.getString(R.string.contact_dev_email_chooser_title)
                        )
                        when (dispatchResult) {
                            SupportDispatchResult.LAUNCHED -> {
                                onShowSnackbar(context.getString(R.string.contact_dev_email_opened_snackbar))
                                onDismiss()
                            }
                            SupportDispatchResult.COPIED_FALLBACK -> {
                                showNoEmailAppDialog = true
                            }
                        }
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("contact_send_button")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Send,
                        contentDescription = null,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (screenshotUri != null) {
                                R.string.contact_dev_send_with_image_btn
                            } else {
                                R.string.contact_dev_send_btn
                            }
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val finalSubject = DeveloperSupportFormatter.buildEmailSubject(
                            category = selectedCategory,
                            impact = selectedImpact,
                            rawSubject = subject.ifBlank { context.getString(selectedCategory.labelRes) },
                            appVersionName = diagnosticInfo.appVersionName
                        )
                        val finalBody = DeveloperSupportFormatter.buildEmailBody(
                            rawMessage = message,
                            includeDiagnostics = includeDiagnostics,
                            diagnosticInfo = diagnosticInfo
                        )
                        val backupText = DeveloperSupportFormatter.buildClipboardBackupText(
                            subject = finalSubject,
                            body = finalBody
                        )
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        DeveloperSupportFormatter.copyToClipboard(
                            context = context,
                            label = finalSubject,
                            text = backupText
                        )
                        onShowSnackbar(context.getString(R.string.contact_dev_copied_format_snackbar))
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_copy_contact_format")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(ToyaIconSize.sm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.contact_dev_copy_format_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (showDiscardDialog) {
        ToyaConfirmDialog(
            title = stringResource(R.string.contact_dev_discard_title),
            message = stringResource(R.string.contact_dev_discard_msg),
            confirmLabel = stringResource(R.string.contact_dev_discard_confirm),
            dismissLabel = stringResource(R.string.contact_dev_discard_keep),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Warning,
            confirmTestTag = "btn_discard_contact_draft",
            dismissTestTag = "btn_keep_contact_draft",
            onDismiss = { showDiscardDialog = false },
            onConfirm = {
                showDiscardDialog = false
                onDismiss()
            }
        )
    }

    if (showNoEmailAppDialog) {
        NoEmailAppFallbackDialog(
            subject = formattedSubject,
            body = formattedBody,
            hasScreenshot = screenshotUri != null,
            onCopyEmailOnly = {
                DeveloperSupportFormatter.copyToClipboard(
                    context = context,
                    label = context.getString(R.string.contact_dev_dialog_title),
                    text = DeveloperSupportFormatter.DEVELOPER_EMAIL
                )
                onShowSnackbar(context.getString(R.string.contact_dev_email_copied))
            },
            onDismiss = {
                showNoEmailAppDialog = false
                onDismiss()
            }
        )
    }
}
