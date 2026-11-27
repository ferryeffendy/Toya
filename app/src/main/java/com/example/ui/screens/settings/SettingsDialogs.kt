package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    AlertDialog(
        onDismissRequest = {
            if (!isFlushingBeforeExit) onDismiss()
        },
        shape = RoundedCornerShape(ToyaRadius.lg),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        title = {
            Text(
                text = if (pendingCount > 0) {
                    stringResource(R.string.sign_out_pending_warning_title, pendingCount)
                } else {
                    stringResource(R.string.settings_sign_out_title)
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (pendingCount > 0) {
                        stringResource(R.string.sign_out_pending_warning_msg, pendingCount)
                    } else {
                        stringResource(R.string.settings_sign_out_msg)
                    }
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
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isFlushingBeforeExit,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_cancel_sign_out")
            ) {
                Text(stringResource(R.string.action_cancel))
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
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.lg),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        title = {
            Text(text = title, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(text = message)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag(confirmTag)
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag(dismissTag)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
