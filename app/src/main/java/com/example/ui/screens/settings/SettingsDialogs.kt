package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SyncQueueBreakdownChips
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaIconBadge
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RealtimeSyncState

@Composable
fun SettingsSignOutDialog(
    syncState: RealtimeSyncState,
    onDismiss: () -> Unit,
    onExportEmergencyBackup: () -> Unit,
    onFlushPendingBeforeSignOut: ((Int) -> Unit) -> Unit,
    onFlushFailedMessage: (Int) -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val pendingCount = syncState.pendingCount
    var isFlushingBeforeExit by remember { mutableStateOf(false) }
    val accentColor = if (pendingCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = {
            if (!isFlushingBeforeExit) onDismiss()
        },
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = accentColor.copy(alpha = 0.10f),
                borderColor = accentColor.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = if (pendingCount > 0) IconixtoIcons.Linear.Warning else IconixtoIcons.Linear.Logout,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = if (pendingCount > 0) {
                    stringResource(R.string.sign_out_pending_warning_title, pendingCount)
                } else {
                    stringResource(R.string.settings_sign_out_title)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (pendingCount > 0) {
                        stringResource(R.string.sign_out_pending_warning_msg, pendingCount)
                    } else {
                        stringResource(R.string.settings_sign_out_msg)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pendingCount > 0) {
                    if (syncState.pendingByCollection.isNotEmpty()) {
                        SyncQueueBreakdownChips(pendingByCollection = syncState.pendingByCollection)
                    }
                    FilledTonalButton(
                        onClick = onExportEmergencyBackup,
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_sign_out_backup_json")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_out_btn_backup_json),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            isFlushingBeforeExit = true
                            onFlushPendingBeforeSignOut { remaining ->
                                isFlushingBeforeExit = false
                                if (remaining == 0) {
                                    onDismiss()
                                    onConfirmSignOut()
                                } else {
                                    onFlushFailedMessage(remaining)
                                }
                            }
                        },
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_sign_out_sync_first")
                    ) {
                        if (isFlushingBeforeExit) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_out_flushing_pending_msg))
                        } else {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sign_out_btn_sync_and_exit),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSignOut,
                enabled = !isFlushingBeforeExit,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_confirm_sign_out")
            ) {
                Text(
                    text = if (pendingCount > 0) {
                        stringResource(R.string.sign_out_btn_force_exit)
                    } else {
                        stringResource(R.string.action_sign_out)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isFlushingBeforeExit,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_cancel_sign_out")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
fun SettingsConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmTag: String,
    dismissTag: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ToyaConfirmDialog(
        title = title,
        message = message,
        confirmLabel = confirmText,
        isDestructive = isDestructive,
        icon = if (isDestructive) IconixtoIcons.Linear.Warning else IconixtoIcons.Linear.Info,
        confirmTestTag = confirmTag,
        dismissTestTag = dismissTag,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
fun SettingsPrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val privacyWebUrl = stringResource(R.string.privacy_policy_web_url)
    val deleteWebUrl = stringResource(R.string.account_deletion_web_url)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.privacy_policy_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag("privacy_policy_dialog_content"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_summary_title),
                    body = stringResource(R.string.privacy_policy_section_summary_body)
                )
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_cloud_title),
                    body = stringResource(R.string.privacy_policy_section_cloud_body)
                )
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_permissions_title),
                    body = stringResource(R.string.privacy_policy_section_permissions_body)
                )
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_crashlytics_title),
                    body = stringResource(R.string.privacy_policy_section_crashlytics_body)
                )
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_retention_title),
                    body = stringResource(R.string.privacy_policy_section_retention_body)
                )
                PrivacyPolicySectionItem(
                    title = stringResource(R.string.privacy_policy_section_deletion_title),
                    body = stringResource(R.string.privacy_policy_section_deletion_body)
                )
                FilledTonalButton(
                    onClick = { runCatching { uriHandler.openUri(privacyWebUrl) } },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_open_privacy_policy_web")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.privacy_policy_btn_open_web),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = { runCatching { uriHandler.openUri(deleteWebUrl) } },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_open_delete_account_web")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.privacy_policy_btn_open_delete_web),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_close_privacy_policy")
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun PrivacyPolicySectionItem(
    title: String,
    body: String
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


