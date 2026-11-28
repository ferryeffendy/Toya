package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.RealtimeSyncStatusPill
import com.example.ui.components.SyncActiveStageProgressBox
import com.example.ui.components.SyncQueueBreakdownChips
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.ExportHelper
import com.example.util.FormatUtils
import com.example.util.RealtimeSyncState
import com.example.util.SyncConnectionStatus
import com.example.util.SyncSummary

@Composable
fun SettingsSyncCard(
    syncState: RealtimeSyncState,
    isOfflineMode: Boolean,
    isSyncingCloud: Boolean,
    activeSyncPushMode: Boolean?,
    cloudSyncError: String?,
    lastSyncSummary: SyncSummary?,
    isLinkingGoogle: Boolean,
    hasActiveUser: Boolean,
    onRetryPendingQueue: () -> Unit,
    onRetrySyncError: () -> Unit,
    onConnectGoogle: () -> Unit,
    onExitOfflineClick: () -> Unit,
    onResetOfflineClick: () -> Unit,
    onBackupToCloud: () -> Unit,
    onRestoreFromCloudClick: () -> Unit,
    onForcePushAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedDetails by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.pastelGreenCard,
                    border = BorderStroke(1.dp, toyaColors.success.copy(alpha = 0.28f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CloudSync,
                            contentDescription = null,
                            tint = toyaColors.success,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_sync_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOfflineMode) {
                            stringResource(R.string.offline_profile_subtitle)
                        } else {
                            stringResource(R.string.settings_sync_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                RealtimeSyncStatusPill(syncState = syncState, compact = true)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(ToyaRadius.xl),
                color = toyaColors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Shield,
                            contentDescription = null,
                            tint = if (isOfflineMode) MaterialTheme.toyaColors.warning else MaterialTheme.toyaColors.success,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOfflineMode) {
                                stringResource(R.string.offline_mode_badge)
                            } else {
                                stringResource(R.string.settings_sync_offline_note)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (isOfflineMode) {
                        Text(
                            text = stringResource(R.string.offline_connect_google_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (syncState.pendingCount > 0) {
                            Text(
                                text = stringResource(R.string.offline_sync_sheet_merge_ready, syncState.pendingCount),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.toyaColors.warning
                            )
                        }
                        if (syncState.pendingByCollection.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            SyncQueueBreakdownChips(pendingByCollection = syncState.pendingByCollection)
                        }
                    } else {
                        if (syncState.pendingCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_sync_pending_count, syncState.pendingCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.toyaColors.warning,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!isSyncingCloud) {
                                    TextButton(
                                        onClick = onRetryPendingQueue,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = ToyaSize.touchTarget)
                                            .testTag("btn_retry_pending_queue_now")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sync_btn_retry_queue_now),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        val lastSyncedAt = syncState.lastSyncedAt
                        if (lastSyncedAt != null) {
                            Text(
                                text = stringResource(
                                    R.string.settings_sync_last_synced,
                                    FormatUtils.formatDateTime(lastSyncedAt)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.settings_sync_realtime_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        lastSyncSummary?.let { summary ->
                            Text(
                                text = stringResource(
                                    R.string.settings_sync_summary_recap_full,
                                    summary.pelangganCount,
                                    summary.transaksiCount,
                                    summary.produkCount,
                                    summary.kurirCount,
                                    summary.pengeluaranCount
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val activeStageLabel = syncState.syncStageLabel?.takeIf { it.isNotBlank() }
                ?: if (isSyncingCloud) {
                    if (activeSyncPushMode == false) {
                        stringResource(R.string.settings_sync_pull_progress)
                    } else {
                        stringResource(R.string.settings_sync_push_progress)
                    }
                } else {
                    null
                }

            AnimatedVisibility(visible = isSyncingCloud || activeStageLabel != null) {
                SyncActiveStageProgressBox(
                    stageLabel = activeStageLabel ?: stringResource(R.string.settings_sync_push_progress),
                    progressFraction = syncState.syncProgressFraction,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .testTag("banner_sync_loading")
                )
            }

            val effectiveSyncError = cloudSyncError?.takeIf { it.isNotBlank() }
                ?: syncState.errorMessage?.takeIf { it.isNotBlank() }
            AnimatedVisibility(
                visible = !isSyncingCloud &&
                    (effectiveSyncError != null || syncState.status == SyncConnectionStatus.ERROR)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("banner_sync_error")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_sync_error_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = effectiveSyncError ?: stringResource(R.string.settings_sync_error_default),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        if (hasActiveUser) {
                            TextButton(
                                onClick = onRetrySyncError,
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_retry_sync_error")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_retry),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isOfflineMode) {
                Button(
                    onClick = onConnectGoogle,
                    enabled = !isLinkingGoogle,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_connect_google_offline")
                ) {
                    if (isLinkingGoogle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.offline_connect_google_btn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExitOfflineClick,
                        enabled = !isLinkingGoogle,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_exit_offline_to_auth")
                    ) {
                        Text(
                            text = stringResource(R.string.offline_exit_to_login_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onResetOfflineClick,
                        enabled = !isLinkingGoogle,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_reset_offline_data")
                    ) {
                        Text(
                            text = stringResource(R.string.offline_reset_data_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onBackupToCloud,
                        enabled = !isSyncingCloud && hasActiveUser,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_sync_to_cloud")
                    ) {
                        if (isSyncingCloud && activeSyncPushMode != false) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sync_status_syncing),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_sync_btn_backup),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onRestoreFromCloudClick,
                        enabled = !isSyncingCloud && hasActiveUser,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.pastelBlueCard,
                            contentColor = toyaColors.onPastelCard
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_restore_from_cloud")
                    ) {
                        if (isSyncingCloud && activeSyncPushMode == false) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_sync_btn_restoring),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_sync_btn_restore),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = { showAdvancedDetails = !showAdvancedDetails },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_toggle_sync_advanced")
                ) {
                    Text(
                        text = if (showAdvancedDetails) {
                            stringResource(R.string.settings_sync_advanced_hide)
                        } else {
                            stringResource(R.string.settings_sync_advanced_show)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (showAdvancedDetails) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                }

                AnimatedVisibility(visible = showAdvancedDetails) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        if (syncState.pendingByCollection.isNotEmpty()) {
                            SyncQueueBreakdownChips(pendingByCollection = syncState.pendingByCollection)
                        }

                        if (syncState.isAutoRetryScheduled && syncState.autoRetryAttempt > 0) {
                            Text(
                                text = stringResource(
                                    R.string.sync_auto_retry_scheduled_note,
                                    syncState.autoRetryAttempt,
                                    syncState.maxAutoRetryAttempts
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.toyaColors.warning
                            )
                        }

                        if (syncState.expectedListenerCount > 0) {
                            val isHealthy = syncState.activeListenerCount >= syncState.expectedListenerCount
                            val healthColor = if (isHealthy) {
                                MaterialTheme.toyaColors.success
                            } else {
                                MaterialTheme.toyaColors.warning
                            }
                            val healthNote = if (isHealthy) {
                                stringResource(R.string.sync_channel_health_healthy)
                            } else {
                                stringResource(R.string.sync_channel_health_degraded)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(color = healthColor, shape = CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${
                                        stringResource(
                                            R.string.sync_channel_health_format,
                                            syncState.activeListenerCount,
                                            syncState.expectedListenerCount
                                        )
                                    } • $healthNote",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onForcePushAllClick,
                            enabled = !isSyncingCloud && hasActiveUser,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_force_push_all_cloud")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sync_btn_force_push_all),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsBackupCard(
    autoBackupInfo: ExportHelper.AutoBackupFileInfo?,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJsonClick: () -> Unit,
    onRestoreAutoBackupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.FolderDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_section_backup),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.settings_backup_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = toyaColors.onPastelCard
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_export_json")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_backup_btn_json),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = onExportCsv,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelGreenCard,
                        contentColor = toyaColors.onPastelCard
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_export_csv")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.TableChart,
                        contentDescription = null,
                        tint = toyaColors.success,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.settings_backup_btn_excel),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FilledTonalButton(
                onClick = onImportJsonClick,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toyaColors.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_import_json")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.settings_backup_btn_restore_file),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (autoBackupInfo != null) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onRestoreAutoBackupClick,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.warningContainer,
                        contentColor = toyaColors.onWarningContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_restore_auto_backup")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.settings_backup_btn_restore_auto),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val sizeKb = ((autoBackupInfo.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                Text(
                    text = stringResource(
                        R.string.settings_backup_auto_meta,
                        FormatUtils.formatDateTime(autoBackupInfo.lastModifiedMillis),
                        "$sizeKb KB"
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SettingsAboutCard(
    isOfflineMode: Boolean,
    hasActiveUser: Boolean = false,
    onOpenPrivacyPolicy: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.settings_about_app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_about_app_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(ToyaRadius.xl),
                color = toyaColors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SystemInfoRow(
                        label = stringResource(R.string.settings_about_version_label),
                        value = "v${BuildConfig.VERSION_NAME}"
                    )
                    SystemInfoRow(
                        label = stringResource(R.string.settings_about_storage_label),
                        value = stringResource(R.string.settings_about_storage_value)
                    )
                    SystemInfoRow(
                        label = stringResource(R.string.settings_about_security_label),
                        value = stringResource(R.string.settings_about_security_value)
                    )
                    SystemInfoRow(
                        label = stringResource(R.string.settings_about_status_label),
                        value = if (isOfflineMode) {
                            stringResource(R.string.offline_mode_badge)
                        } else {
                            stringResource(R.string.settings_about_status_connected)
                        },
                        valueColor = if (isOfflineMode) {
                            MaterialTheme.toyaColors.warning
                        } else {
                            MaterialTheme.toyaColors.success
                        },
                        showStatusDot = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onOpenPrivacyPolicy,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toyaColors.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_open_privacy_policy")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_about_btn_privacy_policy),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isOfflineMode && hasActiveUser) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onDeleteAccountClick,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_delete_account_cloud")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_about_btn_delete_account),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

