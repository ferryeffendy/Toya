package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.icons.Delete
import com.example.ui.icons.Description
import com.example.ui.icons.FolderDownload
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Info
import com.example.ui.icons.Restore
import com.example.ui.icons.Shield
import com.example.ui.icons.TableChart
import com.example.ui.icons.UploadFile
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.ExportHelper
import com.example.util.FormatUtils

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
