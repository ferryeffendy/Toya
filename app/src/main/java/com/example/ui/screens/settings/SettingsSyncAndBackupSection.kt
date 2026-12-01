package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.RealtimeSyncStatusPill
import com.example.ui.components.SyncActiveStageProgressBox
import com.example.ui.components.SyncQueueBreakdownChips
import com.example.ui.icons.CloudDone
import com.example.ui.icons.CloudDownload
import com.example.ui.icons.CloudQueue
import com.example.ui.icons.CloudUpload
import com.example.ui.icons.ErrorOutline
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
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
    modifier: Modifier = Modifier,
    onRetryFailedItems: (() -> Unit)? = null,
    onDismissFailedItems: (() -> Unit)? = null
) {
    var showAdvancedDetails by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Clean Top Status Header Row ("Status Sinkronisasi" + Soft Green Status Pill)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_sync_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))
                RealtimeSyncStatusPill(syncState = syncState, compact = true)
            }

            SettingsCardDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // 2. Signature Soft Ice-Blue Last-Synced Info Box
                val infoBoxColor = if (isOfflineMode) {
                    toyaColors.warningContainer.copy(alpha = if (toyaColors.isDark) 0.40f else 0.55f)
                } else {
                    toyaColors.pastelBlueCard
                }
                val infoBoxIcon = if (isOfflineMode || syncState.pendingCount > 0) {
                    IconixtoIcons.Linear.CloudQueue
                } else {
                    IconixtoIcons.Linear.CloudDone
                }
                val infoBoxIconTint = if (isOfflineMode) {
                    toyaColors.warning
                } else {
                    MaterialTheme.colorScheme.primary
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = infoBoxColor,
                    border = BorderStroke(
                        0.85.dp,
                        if (isOfflineMode) toyaColors.warning.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = infoBoxIcon,
                                contentDescription = null,
                                tint = infoBoxIconTint,
                                modifier = Modifier.size(24.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isOfflineMode) {
                                        stringResource(R.string.offline_mode_badge)
                                    } else {
                                        stringResource(R.string.settings_sync_last_synced_label)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                val lastSyncedAt = syncState.lastSyncedAt
                                val statusValueText = when {
                                    isOfflineMode -> stringResource(R.string.settings_sync_offline_note)
                                    lastSyncedAt != null -> FormatUtils.formatDateTime(lastSyncedAt)
                                    else -> stringResource(R.string.settings_sync_last_synced_ready)
                                }
                                Text(
                                    text = statusValueText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isOfflineMode) {
                            if (syncState.pendingCount > 0) {
                                Text(
                                    text = stringResource(R.string.offline_sync_sheet_merge_ready, syncState.pendingCount),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = toyaColors.warning
                                )
                            }
                            if (syncState.pendingByCollection.isNotEmpty()) {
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
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = toyaColors.warning,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!isSyncingCloud) {
                                        TextButton(
                                            onClick = onRetryPendingQueue,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Active Stage Progress Banner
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

                // 4. Failed Dead-Letter Banner
                AnimatedVisibility(
                    visible = !isSyncingCloud && !isOfflineMode && syncState.failedCount > 0
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("banner_sync_failed_dead_letter")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.sync_failed_section_title, syncState.failedCount),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(R.string.sync_failed_section_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (syncState.failedByCollection.isNotEmpty()) {
                                SyncQueueBreakdownChips(pendingByCollection = syncState.failedByCollection)
                            }
                            if (onRetryFailedItems != null || onDismissFailedItems != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onRetryFailedItems != null) {
                                        TextButton(
                                            onClick = onRetryFailedItems,
                                            modifier = Modifier
                                                .heightIn(min = ToyaSize.touchTarget)
                                                .testTag("btn_settings_retry_failed_sync")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.sync_failed_btn_retry),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    if (onDismissFailedItems != null) {
                                        TextButton(
                                            onClick = onDismissFailedItems,
                                            modifier = Modifier
                                                .heightIn(min = ToyaSize.touchTarget)
                                                .testTag("btn_settings_dismiss_failed_sync")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.sync_failed_btn_dismiss),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Sync Error Banner
                val effectiveSyncError = cloudSyncError?.takeIf { it.isNotBlank() }
                    ?: syncState.errorMessage?.takeIf { it.isNotBlank() }
                AnimatedVisibility(
                    visible = !isSyncingCloud &&
                        syncState.failedCount == 0 &&
                        (effectiveSyncError != null || syncState.status == SyncConnectionStatus.ERROR)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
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

                // 6. Primary Sync Action Pills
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
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.sync_status_syncing),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_sync_btn_backup),
                                    style = MaterialTheme.typography.labelLarge,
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
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_restore_from_cloud")
                        ) {
                            if (isSyncingCloud && activeSyncPushMode == false) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_sync_btn_restoring),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_sync_btn_restore),
                                    style = MaterialTheme.typography.labelLarge,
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
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (showAdvancedDetails) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showAdvancedDetails,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp)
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
                                        color = toyaColors.warning
                                    )
                                }

                                if (syncState.expectedListenerCount > 0) {
                                    val isHealthy = syncState.activeListenerCount >= syncState.expectedListenerCount
                                    val healthColor = if (isHealthy) toyaColors.success else toyaColors.warning
                                    val healthNote = if (isHealthy) {
                                        stringResource(R.string.sync_channel_health_healthy)
                                    } else {
                                        stringResource(R.string.sync_channel_health_degraded)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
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
                                        containerColor = toyaColors.surfaceContainerLowest,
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
                                        modifier = Modifier.size(18.dp)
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
    }
}
