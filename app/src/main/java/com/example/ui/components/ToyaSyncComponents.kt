package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.Block
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.CloudDone
import com.example.ui.icons.CloudOff
import com.example.ui.icons.CloudSync
import com.example.ui.icons.CloudUpload
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Refresh
import com.example.ui.icons.SyncProblem
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.toyaColors
import com.example.util.RealtimeSyncState
import com.example.util.SyncConnectionStatus

/**
 * Real-time Cloud Firestore Sync Status Pill shared across Dashboard, TopAppBar, & Settings.
 * - 4 distinct visual states: Synced, Pending Queue, Syncing, Failed/Offline
 * - Battery-safe: infinite rotation clock only runs while actively SYNCING/CONNECTING
 * - Accessible: guaranteed 48dp minimum touch target when clickable & WCAG AA contrast
 */
@Composable
fun RealtimeSyncStatusPill(
    syncState: RealtimeSyncState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val isCompact = compact || LocalDensity.current.fontScale >= 1.15f
    val isRotating = syncState.status == SyncConnectionStatus.SYNCING ||
        syncState.status == SyncConnectionStatus.CONNECTING

    val rotation = if (isRotating) {
        val infiniteTransition = rememberInfiniteTransition(label = "sync_rotation")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sync_icon_spin"
        )
        animated
    } else {
        0f
    }

    val liveLabel = stringResource(R.string.sync_status_live)
    val pendingCountLabel = stringResource(R.string.sync_status_pending_count, syncState.pendingCount)
    val syncingCountLabel = stringResource(R.string.sync_status_syncing_count, syncState.pendingCount)
    val syncingLabel = stringResource(R.string.sync_status_syncing)
    val offlineCountLabel = stringResource(R.string.sync_status_offline_count, syncState.pendingCount)
    val offlineLabel = stringResource(R.string.sync_status_offline)
    val restrictedLabel = stringResource(R.string.sync_status_restricted)
    val errorRetryLabel = stringResource(R.string.sync_status_error_retry)

    val (icon, label, contentColor, bgColor, borderColor) = when {
        syncState.status == SyncConnectionStatus.LIVE && syncState.pendingCount > 0 -> SyncTuple5(
            IconixtoIcons.Linear.CloudUpload,
            pendingCountLabel,
            toyaColors.onWarningContainer,
            toyaColors.warningContainer,
            toyaColors.warning.copy(alpha = 0.45f)
        )
        syncState.status == SyncConnectionStatus.LIVE -> SyncTuple5(
            IconixtoIcons.Linear.CloudDone,
            liveLabel,
            toyaColors.onSuccessContainer,
            toyaColors.successContainer,
            toyaColors.success.copy(alpha = 0.38f)
        )
        syncState.status == SyncConnectionStatus.SYNCING || syncState.status == SyncConnectionStatus.CONNECTING -> SyncTuple5(
            IconixtoIcons.Linear.CloudSync,
            if (syncState.pendingCount > 0) syncingCountLabel else syncingLabel,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        )
        syncState.status == SyncConnectionStatus.OFFLINE -> SyncTuple5(
            IconixtoIcons.Linear.CloudOff,
            if (syncState.pendingCount > 0) offlineCountLabel else offlineLabel,
            toyaColors.onWarningContainer,
            toyaColors.warningContainer,
            toyaColors.warning.copy(alpha = 0.48f)
        )
        syncState.status == SyncConnectionStatus.REVOKED ||
            syncState.status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION -> SyncTuple5(
            IconixtoIcons.Linear.Block,
            restrictedLabel,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error.copy(alpha = 0.48f)
        )
        else -> SyncTuple5(
            IconixtoIcons.Linear.SyncProblem,
            errorRetryLabel,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error.copy(alpha = 0.52f)
        )
    }

    val shape = RoundedCornerShape(ToyaRadius.pill)
    val containerModifier = if (onClick != null) {
        modifier
            .heightIn(min = ToyaSize.touchTarget)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier
    }

    val ledColor = when {
        syncState.status == SyncConnectionStatus.LIVE && syncState.pendingCount > 0 -> toyaColors.warning
        syncState.status == SyncConnectionStatus.LIVE -> toyaColors.success
        syncState.status == SyncConnectionStatus.SYNCING || syncState.status == SyncConnectionStatus.CONNECTING -> MaterialTheme.colorScheme.primary
        syncState.status == SyncConnectionStatus.OFFLINE -> toyaColors.warning
        else -> MaterialTheme.colorScheme.error
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = if (isCompact) 8.dp else 12.dp,
                    vertical = if (isCompact) 5.5.dp else 7.dp
                )
            ) {
                if (isRotating) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(if (isCompact) 13.dp else 15.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                } else {
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = ledColor,
                        modifier = Modifier.size(if (isCompact) 6.5.dp else 8.dp)
                    ) {}
                }
                Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 7.dp))
                Text(
                    text = label,
                    style = ToyaNumericTypography.badgeCounter,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Persistent top-level sync failure banner shown below the TopAppBar when Cloud sync is in ERROR state,
 * giving cashiers an immediate 1-tap Retry without navigating to Settings.
 */
@Composable
fun ToyaGlobalSyncErrorBanner(
    pendingCount: Int,
    onRetry: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    failedCount: Int = 0,
    outerPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
) {
    val bannerShape = RoundedCornerShape(ToyaRadius.md)
    Surface(
        shape = bannerShape,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.48f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(outerPadding)
            .clip(bannerShape)
            .clickable(role = Role.Button, onClick = onOpenDetails)
            .testTag("global_sync_error_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill))
                    .background(MaterialTheme.colorScheme.error)
            )
            Icon(
                imageVector = IconixtoIcons.Linear.SyncProblem,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(ToyaIconSize.md)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sync_global_error_banner_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        failedCount > 0 -> stringResource(R.string.sync_global_error_banner_failed, failedCount)
                        pendingCount > 0 -> stringResource(R.string.sync_global_error_banner_pending, pendingCount)
                        else -> stringResource(R.string.sync_global_error_banner_desc)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(ToyaRadius.sm),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_global_sync_retry")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

private data class SyncTuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

/**
 * Unified Local Storage & Cloud Status Pill shared by Dashboard & sub-screen TopAppBars.
 */
@Composable
fun LocalStorageStatusPill(
    modifier: Modifier = Modifier,
    isCloudActive: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val isConnected = isCloudActive
    Surface(
        shape = RoundedCornerShape(ToyaRadius.chip),
        color = if (isConnected) toyaColors.pastelBlueCard else toyaColors.pastelGreenCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = if (isConnected) IconixtoIcons.Linear.CloudDone else IconixtoIcons.Linear.CheckCircle,
                contentDescription = if (isConnected) {
                    stringResource(R.string.storage_pill_online_cd)
                } else {
                    stringResource(R.string.storage_pill_local)
                },
                tint = if (isConnected) MaterialTheme.colorScheme.primary else toyaColors.success,
                modifier = Modifier.size(ToyaIconSize.md)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isConnected) {
                    stringResource(R.string.storage_pill_online)
                } else {
                    stringResource(R.string.storage_pill_local)
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isConnected) MaterialTheme.colorScheme.onPrimaryContainer else toyaColors.onSuccessContainer
            )
        }
    }
}

/**
 * Unified top status banner for active background/mutation operations (save, sync, import).
 */
@Composable
fun ToyaBusyStatusBanner(
    isBusy: Boolean,
    message: String?,
    modifier: Modifier = Modifier
) {
    var displayMessage by remember { mutableStateOf("") }
    if (!message.isNullOrBlank()) {
        displayMessage = message
    }

    AnimatedVisibility(
        visible = isBusy && !message.isNullOrBlank(),
        enter = fadeIn(tween(180)) + expandVertically(),
        exit = fadeOut(tween(160)) + shrinkVertically(),
        modifier = modifier
    ) {
        val toyaColors = MaterialTheme.toyaColors
        val infiniteTransition = rememberInfiniteTransition(label = "busy_banner_spin")
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "busy_icon_rotation"
        )

        Surface(
            shape = RoundedCornerShape(ToyaRadius.md),
            color = toyaColors.dockSurface,
            border = BorderStroke(1.dp, toyaColors.dockBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .background(toyaColors.warning)
                )
                Icon(
                    imageVector = IconixtoIcons.Linear.CloudSync,
                    contentDescription = null,
                    tint = toyaColors.warning,
                    modifier = Modifier
                        .size(ToyaIconSize.md)
                        .graphicsLayer { rotationZ = rotation }
                )
                Text(
                    text = displayMessage,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = toyaColors.dockActiveContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(name = "Sync Components - Light", showBackground = true)
@Preview(
    name = "Sync Components - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ToyaSyncComponentsPreview() {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    ToyaTheme(darkTheme = isDark) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RealtimeSyncStatusPill(
                        syncState = RealtimeSyncState(status = SyncConnectionStatus.LIVE)
                    )
                    RealtimeSyncStatusPill(
                        syncState = RealtimeSyncState(
                            status = SyncConnectionStatus.OFFLINE,
                            pendingCount = 3
                        )
                    )
                }
                ToyaGlobalSyncErrorBanner(
                    pendingCount = 2,
                    failedCount = 1,
                    onRetry = {},
                    onOpenDetails = {}
                )
            }
        }
    }
}
