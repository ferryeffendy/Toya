package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.FirestoreQuotaCalculator
import com.example.data.repository.SuperAdminDepotItem
import com.example.ui.icons.AccountBalanceWallet
import com.example.ui.icons.Close
import com.example.ui.icons.CloudSync
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.ErrorOutline
import com.example.ui.icons.History
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Inventory2
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.Mail
import com.example.ui.icons.Payments
import com.example.ui.icons.People
import com.example.ui.icons.Phone
import com.example.ui.icons.ReceiptLong
import com.example.ui.icons.Storefront
import com.example.ui.icons.WaterDrop
import com.example.ui.screens.settings.SettingsTelemetryTile
import com.example.ui.screens.settings.SystemInfoRow
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.viewmodel.SuperAdminDepotDetailState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperAdminDepotDetailSheet(
    state: SuperAdminDepotDetailState,
    onRetryStats: () -> Unit,
    onCopySummary: (SuperAdminDepotItem) -> Unit,
    onWhatsAppOwner: (String) -> Unit,
    onEmailOwner: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val depot = state.depot ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extendedColors = MaterialTheme.toyaColors
    val quota = state.quotaSummary
    val displayName = depot.depotName.ifBlank { stringResource(R.string.super_admin_unnamed_depot) }
    val monogram = remember(displayName) {
        val parts = displayName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.ROOT)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "DP"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop),
        containerColor = extendedColors.sheetSurface,
        modifier = Modifier.testTag("super_admin_depot_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ToyaSpacing.pageHorizontal)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Header Card bergaya Pure Azure & Leaf
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = extendedColors.heroCardSurface,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = ToyaCardDefaults.heroElevation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = extendedColors.pastelBlueCard,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = monogram,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.super_admin_detail_title),
                                    style = ToyaOperationalTypography.metaLabel,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        ToyaIconButton(
                            icon = IconixtoIcons.Linear.Close,
                            contentDescription = stringResource(R.string.super_admin_detail_close_cd),
                            onClick = onDismiss,
                            containerColor = extendedColors.surfaceContainerLow,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("btn_close_super_admin_detail")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuperAdminActivityBadge(status = depot.activityStatus)
                        if (quota != null) {
                            SuperAdminQuotaLevelBadge(level = quota.quotaLevel)
                        }
                        val isPro = depot.subscriptionTier.equals("PRO", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = if (isPro) extendedColors.warningContainer else extendedColors.pastelBlueCard,
                            border = BorderStroke(
                                1.dp,
                                if (isPro) {
                                    extendedColors.warning.copy(alpha = 0.30f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                }
                            )
                        ) {
                            Text(
                                text = depot.subscriptionTier,
                                style = ToyaOperationalTypography.statusLabel,
                                color = if (isPro) {
                                    extendedColors.onWarningContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Kartu Kuota Firestore & Rincian 8 Koleksi Cloud
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = extendedColors.surfaceContainerLowest,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToyaIconBadge(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            borderColor = MaterialTheme.colorScheme.primary,
                            size = 36.dp
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.super_admin_detail_quota_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    when {
                        state.isLoadingStats -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.super_admin_detail_usage_loading),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        state.errorMessage != null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.ErrorOutline,
                                        contentDescription = null,
                                        tint = extendedColors.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.super_admin_detail_usage_error),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extendedColors.danger
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRetryStats,
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
                                ) {
                                    Text(stringResource(R.string.super_admin_detail_usage_retry))
                                }
                            }
                        }

                        quota != null -> {
                            val levelAccent = quotaLevelAccentColor(quota.quotaLevel)
                            QuotaProgressRow(
                                label = stringResource(R.string.super_admin_quota_storage_label),
                                valueText = FirestoreQuotaCalculator.formatBytes(quota.estimatedStorageBytes),
                                limitText = stringResource(
                                    R.string.super_admin_detail_quota_spark_share,
                                    FirestoreQuotaCalculator.formatSparkPercent(quota.storagePercentOfSpark),
                                    stringResource(
                                        R.string.super_admin_docs_count_short,
                                        formatSuperAdminNumber(quota.totalDocuments)
                                    )
                                ),
                                progressFraction = (quota.storagePercentOfSpark / 100f).coerceIn(0f, 1f),
                                barColor = levelAccent
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuotaMiniMetricBox(
                                    label = stringResource(R.string.super_admin_quota_reads_label),
                                    value = "~${formatSuperAdminNumber(quota.estimatedDailyReads)}",
                                    dotColor = extendedColors.success,
                                    modifier = Modifier.weight(1f)
                                )
                                QuotaMiniMetricBox(
                                    label = stringResource(R.string.super_admin_quota_writes_label),
                                    value = "~${formatSuperAdminNumber(quota.estimatedDailyWrites)}",
                                    dotColor = extendedColors.waterCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.sm),
                                color = extendedColors.pastelBlueCard,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.CloudSync,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.super_admin_detail_initial_sync_reads,
                                            formatSuperAdminNumber(quota.initialSyncReads)
                                        ),
                                        style = ToyaOperationalTypography.metaLabel,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            Text(
                                text = stringResource(R.string.super_admin_detail_usage_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val stats = quota.stats
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.ReceiptLong,
                                        label = stringResource(R.string.super_admin_stat_transaksi),
                                        value = formatSuperAdminNumber(stats.transaksiCount),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.People,
                                        label = stringResource(R.string.super_admin_stat_pelanggan),
                                        value = formatSuperAdminNumber(stats.pelangganCount),
                                        tint = extendedColors.success,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.Inventory2,
                                        label = stringResource(R.string.super_admin_stat_produk),
                                        value = formatSuperAdminNumber(stats.produkCount),
                                        tint = extendedColors.info,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.LocalShipping,
                                        label = stringResource(R.string.super_admin_stat_kurir),
                                        value = formatSuperAdminNumber(stats.kurirCount),
                                        tint = extendedColors.warning,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.Payments,
                                        label = stringResource(R.string.super_admin_stat_kasbon),
                                        value = formatSuperAdminNumber(stats.kasbonLogCount),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.AccountBalanceWallet,
                                        label = stringResource(R.string.super_admin_stat_pengeluaran),
                                        value = formatSuperAdminNumber(stats.pengeluaranCount),
                                        tint = extendedColors.danger,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.WaterDrop,
                                        label = stringResource(R.string.super_admin_stat_perawatan_jadwal),
                                        value = formatSuperAdminNumber(stats.perawatanJadwalCount),
                                        tint = extendedColors.waterCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UsageStatTile(
                                        icon = IconixtoIcons.Linear.History,
                                        label = stringResource(R.string.super_admin_stat_perawatan_log),
                                        value = formatSuperAdminNumber(stats.perawatanLogCount),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Informasi Depot (Sorotan Telemetri 2x2 + Rincian Baris)
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = extendedColors.surfaceContainerLowest,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToyaIconBadge(
                            containerColor = extendedColors.pastelBlueCard,
                            borderColor = MaterialTheme.colorScheme.primary,
                            size = 36.dp
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.super_admin_detail_info_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsTelemetryTile(
                            label = stringResource(R.string.super_admin_detail_version),
                            value = depot.appVersion.ifBlank { stringResource(R.string.super_admin_version_unknown) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingsTelemetryTile(
                            label = stringResource(R.string.super_admin_detail_tier),
                            value = depot.subscriptionTier,
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsTelemetryTile(
                            label = stringResource(R.string.super_admin_detail_registered),
                            value = formatSuperAdminDateTime(depot.registeredAtMillis),
                            modifier = Modifier.weight(1f)
                        )
                        SettingsTelemetryTile(
                            label = stringResource(R.string.super_admin_detail_last_active),
                            value = formatSuperAdminDateTime(depot.lastActiveAtMillis),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SystemInfoRow(stringResource(R.string.super_admin_detail_depot_id), depot.depotId)
                        SystemInfoRow(stringResource(R.string.super_admin_detail_owner), depot.ownerName.ifBlank { "-" })
                        SystemInfoRow(stringResource(R.string.super_admin_detail_email), depot.ownerEmail.ifBlank { "-" })
                        SystemInfoRow(stringResource(R.string.super_admin_detail_phone), depot.phoneNumber.ifBlank { "-" })
                        SystemInfoRow(stringResource(R.string.super_admin_detail_address), depot.address.ifBlank { "-" })
                    }
                }
            }

            // Daftar Staff Tertaut
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = extendedColors.surfaceContainerLowest,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToyaIconBadge(
                            containerColor = extendedColors.pastelGreenCard,
                            borderColor = extendedColors.success,
                            size = 36.dp
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.People,
                                contentDescription = null,
                                tint = extendedColors.success,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.super_admin_detail_staff_title, depot.staffLinks.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (depot.staffLinks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                            color = extendedColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.super_admin_detail_staff_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            depot.staffLinks.forEach { link ->
                                val initial = link.email.trim().take(1).uppercase(Locale.ROOT).ifBlank { "S" }
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                                    color = extendedColors.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (link.active) extendedColors.pastelGreenCard else extendedColors.dangerContainer,
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = initial,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (link.active) {
                                                            extendedColors.onSuccessContainer
                                                        } else {
                                                            extendedColors.onDangerContainer
                                                        }
                                                    )
                                                }
                                            }
                                            Text(
                                                text = link.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = if (link.active) extendedColors.successContainer else extendedColors.dangerContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                if (link.active) {
                                                    extendedColors.success.copy(alpha = 0.28f)
                                                } else {
                                                    extendedColors.danger.copy(alpha = 0.28f)
                                                }
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (link.active) R.string.super_admin_detail_staff_active
                                                    else R.string.super_admin_detail_staff_revoked
                                                ),
                                                style = ToyaOperationalTypography.statusLabel,
                                                color = if (link.active) {
                                                    extendedColors.onSuccessContainer
                                                } else {
                                                    extendedColors.onDangerContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Actions: Salin, WhatsApp (Leaf Tonal), Email (Azure Tonal)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCopySummary(depot) },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_super_admin_copy_summary")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.super_admin_action_copy_summary),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (depot.phoneNumber.isNotBlank()) {
                    FilledTonalButton(
                        onClick = { onWhatsAppOwner(depot.phoneNumber) },
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = extendedColors.successContainer,
                            contentColor = extendedColors.onSuccessContainer
                        ),
                        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.28f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_super_admin_whatsapp_owner")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.super_admin_action_whatsapp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (depot.ownerEmail.isNotBlank()) {
                    FilledTonalButton(
                        onClick = { onEmailOwner(depot.ownerEmail) },
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = extendedColors.pastelBlueCard,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_super_admin_email_owner")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Mail,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.super_admin_action_email),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotaMiniMetricBox(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = extendedColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = ToyaOperationalTypography.metaLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = ToyaNumericTypography.kpiCard,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UsageStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = extendedColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            ToyaIconBadge(
                containerColor = tint.copy(alpha = if (extendedColors.isDark) 0.18f else 0.12f),
                borderColor = tint,
                size = 32.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = value,
                    style = ToyaNumericTypography.kpiCompact,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = ToyaOperationalTypography.metaLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
