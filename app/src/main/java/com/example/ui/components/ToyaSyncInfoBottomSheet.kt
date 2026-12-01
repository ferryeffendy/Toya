package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.Block
import com.example.ui.icons.CloudDone
import com.example.ui.icons.CloudOff
import com.example.ui.icons.CloudSync
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Settings
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.RealtimeSyncState
import com.example.util.SyncCollections
import com.example.util.SyncConnectionStatus

/**
 * Mengembalikan nama tampilan Bahasa Indonesia untuk setiap kunci koleksi sinkronisasi Cloud.
 */
@Composable
fun syncCollectionLabel(collectionKey: String): String {
    return when (collectionKey) {
        SyncCollections.PELANGGAN -> stringResource(R.string.sync_col_pelanggan)
        SyncCollections.TRANSAKSI -> stringResource(R.string.sync_col_transaksi)
        SyncCollections.KASBON_LOGS -> stringResource(R.string.sync_col_kasbon_logs)
        SyncCollections.PRODUK -> stringResource(R.string.sync_col_produk)
        SyncCollections.KURIR -> stringResource(R.string.sync_col_kurir)
        SyncCollections.PENGELUARAN -> stringResource(R.string.sync_col_pengeluaran)
        SyncCollections.PERAWATAN_JADWAL -> stringResource(R.string.sync_col_perawatan_jadwal)
        SyncCollections.PERAWATAN_LOG -> stringResource(R.string.sync_col_perawatan_log)
        SyncCollections.PROFIL -> stringResource(R.string.sync_col_profil)
        else -> collectionKey
    }
}

/**
 * Menampilkan deretan chip rincian antrean sinkronisasi per jenis data (mis. Transaksi, Pelanggan, Produk).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncQueueBreakdownChips(
    pendingByCollection: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val orderedEntries = remember(pendingByCollection) {
        val list = mutableListOf<Pair<String, Int>>()
        for (key in SyncCollections.ORDERED_DISPLAY_KEYS) {
            val count = pendingByCollection[key] ?: 0
            if (count > 0) {
                list.add(key to count)
            }
        }
        for ((k, v) in pendingByCollection) {
            if (v > 0 && k !in SyncCollections.ORDERED_DISPLAY_KEYS) {
                list.add(k to v)
            }
        }
        list
    }

    if (orderedEntries.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        orderedEntries.forEach { (colKey, count) ->
            val label = syncCollectionLabel(colKey)
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.warningContainer
            ) {
                Text(
                    text = stringResource(R.string.sync_col_chip_format, count, label),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = toyaColors.onWarningContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * Menampilkan kartu progres tahapan sinkronisasi aktif beserta persentase dan bilah kemajuan.
 */
@Composable
fun SyncActiveStageProgressBox(
    stageLabel: String,
    progressFraction: Float?,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val clampedProgress = progressFraction?.coerceIn(0.04f, 1.0f)
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.pastelBlueCard,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = toyaColors.onPastelCard,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (clampedProgress != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.sync_progress_percent_format,
                            (clampedProgress * 100f).toInt().coerceIn(1, 100)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (clampedProgress != null) {
                LinearProgressIndicator(
                    progress = { clampedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = toyaColors.surfaceContainerLowest,
                    strokeCap = StrokeCap.Round
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = toyaColors.surfaceContainerLowest,
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Bottom sheet displaying detailed cloud sync status and manual sync trigger.
 */
@Composable
fun ToyaSyncInfoBottomSheet(
    syncState: RealtimeSyncState,
    onDismiss: () -> Unit,
    onSyncNow: () -> Unit,
    onForcePushAll: (() -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    onSwitchToStaffWaiting: (() -> Unit)? = null,
    isOfflineLocalMode: Boolean = false,
    onConnectGoogleAccount: (() -> Unit)? = null,
    onRetryFailedItems: (() -> Unit)? = null,
    onDismissFailedItems: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val isSyncing = !isOfflineLocalMode && (
        syncState.status == SyncConnectionStatus.SYNCING ||
            syncState.status == SyncConnectionStatus.CONNECTING
        )

    val (statusTitle, statusDesc, statusColor, statusBg, statusIcon) = if (isOfflineLocalMode) {
        SyncSheetTuple5(
            stringResource(R.string.offline_mode_badge),
            stringResource(R.string.offline_sync_sheet_desc),
            toyaColors.warning,
            toyaColors.warningContainer,
            IconixtoIcons.Linear.CloudOff
        )
    } else {
        when (syncState.status) {
            SyncConnectionStatus.LIVE -> SyncSheetTuple5(
                stringResource(R.string.sync_sheet_status_live_title),
                stringResource(R.string.sync_sheet_status_live_desc),
                toyaColors.success,
                toyaColors.successContainer,
                IconixtoIcons.Linear.CloudDone
            )
            SyncConnectionStatus.SYNCING, SyncConnectionStatus.CONNECTING -> SyncSheetTuple5(
                stringResource(R.string.sync_sheet_status_syncing_title),
                syncState.syncStageLabel?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.sync_sheet_status_syncing_desc),
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primaryContainer,
                IconixtoIcons.Linear.CloudSync
            )
            SyncConnectionStatus.OFFLINE -> SyncSheetTuple5(
                stringResource(R.string.sync_sheet_status_offline_title),
                stringResource(R.string.sync_sheet_status_offline_desc),
                toyaColors.warning,
                toyaColors.warningContainer,
                IconixtoIcons.Linear.CloudOff
            )
            SyncConnectionStatus.REVOKED, SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION -> SyncSheetTuple5(
                stringResource(R.string.sync_sheet_status_restricted_title),
                stringResource(R.string.sync_sheet_status_restricted_desc),
                MaterialTheme.colorScheme.error,
                MaterialTheme.colorScheme.errorContainer,
                IconixtoIcons.Linear.Block
            )
            SyncConnectionStatus.ERROR -> SyncSheetTuple5(
                stringResource(R.string.sync_sheet_status_error_title),
                syncState.errorMessage?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.error_network_disconnected),
                MaterialTheme.colorScheme.error,
                MaterialTheme.colorScheme.errorContainer,
                IconixtoIcons.Linear.CloudOff
            )
        }
    }

    val primaryActionLabel = when {
        isOfflineLocalMode && onConnectGoogleAccount != null ->
            stringResource(R.string.offline_connect_google_btn)
        isSyncing ->
            stringResource(R.string.sync_status_syncing)
        else ->
            stringResource(R.string.sync_sheet_btn_sync_now)
    }

    ToyaFormBottomSheet(
        title = stringResource(R.string.sync_sheet_title),
        headerIcon = statusIcon,
        headerAccent = statusColor,
        confirmLabel = primaryActionLabel,
        confirmEnabled = if (isOfflineLocalMode) onConnectGoogleAccount != null else !isSyncing,
        confirmContainerColor = MaterialTheme.colorScheme.primary,
        dismissLabel = stringResource(R.string.action_close),
        onDismiss = onDismiss,
        onConfirm = {
            if (isOfflineLocalMode && onConnectGoogleAccount != null) {
                onDismiss()
                onConnectGoogleAccount()
            } else {
                onSyncNow()
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.md),
            color = statusBg,
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.surfaceContainerLowest,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = statusDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val activeStage = syncState.syncStageLabel
        if (!isOfflineLocalMode && activeStage != null) {
            SyncActiveStageProgressBox(
                stageLabel = activeStage,
                progressFraction = syncState.syncProgressFraction
            )
        }

        Surface(
            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = ToyaElevation.none,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sync_sheet_queue_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = when {
                            isOfflineLocalMode && syncState.pendingCount > 0 ->
                                stringResource(R.string.offline_sync_sheet_merge_ready, syncState.pendingCount)
                            syncState.pendingCount > 0 ->
                                stringResource(R.string.sync_sheet_queue_pending, syncState.pendingCount)
                            else ->
                                stringResource(R.string.sync_sheet_queue_clear)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (syncState.pendingCount > 0) toyaColors.warning else toyaColors.success
                    )
                }

                if (syncState.pendingByCollection.isNotEmpty()) {
                    SyncQueueBreakdownChips(pendingByCollection = syncState.pendingByCollection)
                }

                if (!isOfflineLocalMode && syncState.expectedListenerCount > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.sync_channel_health_format,
                                syncState.activeListenerCount,
                                syncState.expectedListenerCount
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val isHealthy = syncState.activeListenerCount >= syncState.expectedListenerCount
                        Text(
                            text = stringResource(
                                if (isHealthy) R.string.sync_channel_health_healthy
                                else R.string.sync_channel_health_degraded
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isHealthy) toyaColors.success else toyaColors.warning
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sync_sheet_last_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = syncState.lastSyncedAt?.let { FormatUtils.formatDateTime(it) }
                            ?: stringResource(R.string.sync_sheet_last_never),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!isOfflineLocalMode && syncState.ownerEmail.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.sync_sheet_owner_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = syncState.ownerEmail,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isOfflineLocalMode && syncState.isAutoRetryScheduled && syncState.autoRetryAttempt > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = stringResource(
                            R.string.sync_auto_retry_scheduled_note,
                            syncState.autoRetryAttempt,
                            syncState.maxAutoRetryAttempts
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = toyaColors.warning
                    )
                }
            }
        }

        if (!isOfflineLocalMode && syncState.failedCount > 0) {
            SyncFailedDeadLetterCard(
                syncState = syncState,
                isSyncing = isSyncing,
                onRetryFailedItems = onRetryFailedItems,
                onDismissFailedItems = onDismissFailedItems
            )
        }

        if (!isOfflineLocalMode && onForcePushAll != null) {
            OutlinedButton(
                onClick = onForcePushAll,
                enabled = !isSyncing,
                shape = RoundedCornerShape(ToyaRadius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_sheet_force_push_all")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.CloudSync,
                    contentDescription = null,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sync_btn_force_push_all),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (onNavigateToSettings != null) {
            OutlinedButton(
                onClick = onNavigateToSettings,
                shape = RoundedCornerShape(ToyaRadius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_sync_sheet_open_settings")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sync_sheet_open_settings),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (!isOfflineLocalMode && onSwitchToStaffWaiting != null) {
            OutlinedButton(
                onClick = onSwitchToStaffWaiting,
                shape = RoundedCornerShape(ToyaRadius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_switch_to_staff_waiting")
            ) {
                Text(
                    text = stringResource(R.string.sync_sheet_switch_to_staff_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SyncFailedDeadLetterCard(
    syncState: RealtimeSyncState,
    isSyncing: Boolean,
    onRetryFailedItems: (() -> Unit)?,
    onDismissFailedItems: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_failed_dead_letter_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.sync_failed_section_title, syncState.failedCount),
                style = MaterialTheme.typography.titleSmall,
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
                        Button(
                            onClick = onRetryFailedItems,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_retry_failed_sync_items")
                        ) {
                            Text(
                                text = stringResource(R.string.sync_failed_btn_retry),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    if (onDismissFailedItems != null) {
                        OutlinedButton(
                            onClick = onDismissFailedItems,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_dismiss_failed_sync_items")
                        ) {
                            Text(
                                text = stringResource(R.string.sync_failed_btn_dismiss),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SyncSheetTuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

@Preview(name = "Sync Progress & Breakdown - Light", showBackground = true)
@Preview(
    name = "Sync Progress & Breakdown - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SyncSheetSectionsPreview() {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    ToyaTheme(darkTheme = isDark) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SyncActiveStageProgressBox(
                    stageLabel = "Mengirim Transaksi (3/5)",
                    progressFraction = 0.6f
                )
                SyncQueueBreakdownChips(
                    pendingByCollection = mapOf(
                        SyncCollections.TRANSAKSI to 3,
                        SyncCollections.PELANGGAN to 1
                    )
                )
            }
        }
    }
}
