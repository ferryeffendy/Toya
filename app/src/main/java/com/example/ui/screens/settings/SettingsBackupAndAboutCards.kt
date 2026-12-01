package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.icons.Delete
import com.example.ui.icons.Description
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Restore
import com.example.ui.icons.TableChart
import com.example.ui.icons.UploadFile
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.ExportHelper
import com.example.util.FormatUtils

/**
 * Airy Data Export & Local Backup Card:
 * Two clean soft-tinted export pills (JSON & Excel) paired with circular-badge restore rows below.
 */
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
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BackupExportTile(
                    title = stringResource(R.string.settings_backup_btn_json),
                    icon = IconixtoIcons.Linear.Description,
                    tileContainerColor = toyaColors.pastelBlueCard,
                    iconContainerColor = toyaColors.surfaceContainerLowest,
                    accentColor = MaterialTheme.colorScheme.primary,
                    contentColor = toyaColors.onPastelCard,
                    onClick = onExportJson,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_export_json")
                )

                BackupExportTile(
                    title = stringResource(R.string.settings_backup_btn_excel),
                    icon = IconixtoIcons.Linear.TableChart,
                    tileContainerColor = toyaColors.pastelGreenCard,
                    iconContainerColor = toyaColors.surfaceContainerLowest,
                    accentColor = toyaColors.success,
                    contentColor = toyaColors.onPastelCard,
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_export_csv")
                )
            }

            SettingsCardDivider()

            SettingsMenuRow(
                title = stringResource(R.string.settings_backup_btn_restore_file),
                subtitle = "",
                icon = IconixtoIcons.Linear.UploadFile,
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = toyaColors.pastelBlueCard,
                iconContentColor = MaterialTheme.colorScheme.primary,
                onClick = onImportJsonClick,
                modifier = Modifier.testTag("btn_import_json")
            )

            if (autoBackupInfo != null) {
                SettingsInsetDivider()
                val sizeKb = ((autoBackupInfo.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                val autoMeta = stringResource(
                    R.string.settings_backup_auto_meta,
                    FormatUtils.formatDateTime(autoBackupInfo.lastModifiedMillis),
                    "$sizeKb KB"
                )
                SettingsMenuRow(
                    title = stringResource(R.string.settings_backup_btn_restore_auto),
                    subtitle = autoMeta,
                    icon = IconixtoIcons.Linear.Restore,
                    iconColor = toyaColors.warning,
                    iconContainerColor = toyaColors.warningContainer,
                    iconContentColor = toyaColors.onWarningContainer,
                    onClick = onRestoreAutoBackupClick,
                    modifier = Modifier.testTag("btn_restore_auto_backup")
                )
            }
        }
    }
}

@Composable
private fun BackupExportTile(
    title: String,
    icon: ImageVector,
    tileContainerColor: Color,
    iconContainerColor: Color,
    accentColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = tileContainerColor,
        border = BorderStroke(0.85.dp, accentColor.copy(alpha = 0.20f)),
        modifier = modifier.heightIn(min = ToyaSize.touchTarget)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsIconSquircle(
                containerColor = iconContainerColor,
                size = 34.dp,
                cornerRadius = ToyaRadius.pill
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Airy About, System Telemetry Grid & Privacy/Security Card:
 * Circular Santoya emblem strip + recessed 2x2 telemetry tiles + circular-badge Privacy & Danger rows.
 */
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
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Brand Identity Strip with Circular Santoya Logo + Version Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (toyaColors.isDark) toyaColors.surfaceContainer else toyaColors.surfaceContainerLow,
                        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(7.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_santoya),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_about_app_name),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.settings_about_app_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.pastelBlueCard
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // 2x2 Recessed Telemetry Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsTelemetryTile(
                            label = stringResource(R.string.settings_about_storage_label),
                            value = stringResource(R.string.settings_about_storage_value),
                            modifier = Modifier.weight(1f)
                        )
                        SettingsTelemetryTile(
                            label = stringResource(R.string.settings_about_status_label),
                            value = if (isOfflineMode) {
                                stringResource(R.string.offline_mode_badge)
                            } else {
                                stringResource(R.string.settings_about_status_connected)
                            },
                            valueColor = if (isOfflineMode) toyaColors.warning else toyaColors.success,
                            showStatusDot = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsTelemetryTile(
                            label = stringResource(R.string.settings_about_security_label),
                            value = stringResource(R.string.settings_about_security_value),
                            modifier = Modifier.weight(1f)
                        )
                        SettingsTelemetryTile(
                            label = stringResource(R.string.settings_about_version_label),
                            value = "v${BuildConfig.VERSION_NAME}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SettingsCardDivider()

            // Grouped Legal Row (Circular Blue Document Icon)
            SettingsMenuRow(
                title = stringResource(R.string.settings_about_btn_privacy_policy),
                subtitle = "",
                icon = IconixtoIcons.Linear.Description,
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = toyaColors.pastelBlueCard,
                iconContentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenPrivacyPolicy,
                modifier = Modifier.testTag("btn_open_privacy_policy")
            )

            // Restrained Destructive Danger Row
            if (!isOfflineMode && hasActiveUser) {
                SettingsInsetDivider()
                SettingsMenuRow(
                    title = stringResource(R.string.settings_about_btn_delete_account),
                    subtitle = stringResource(R.string.settings_about_delete_account_sub),
                    icon = IconixtoIcons.Linear.Delete,
                    iconColor = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    iconContentColor = MaterialTheme.colorScheme.error,
                    onClick = onDeleteAccountClick,
                    modifier = Modifier.testTag("btn_delete_account_cloud")
                )
            }
        }
    }
}
