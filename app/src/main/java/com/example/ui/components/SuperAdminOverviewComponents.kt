package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.FirestoreQuotaCalculator
import com.example.data.repository.SuperAdminDepotItem
import com.example.data.repository.SuperAdminDepotQuotaSummary
import com.example.data.repository.SuperAdminGlobalQuotaSummary
import com.example.data.repository.SuperAdminOverview
import com.example.ui.icons.Analytics
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.CloudSync
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Refresh
import com.example.ui.icons.Shield
import com.example.ui.icons.TrendingUp
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val overviewLocale = Locale.forLanguageTag("id-ID")

/**
 * Kartu Hero Pusat Kendali Super Admin bergaya Pure Azure & Leaf:
 * permukaan putih bersih (atau navy terangkat di Dark Mode), gelombang Pure Azure lembut,
 * ringkasan KPI berdampingan, panel metrik aktivitas 3 kolom, dan pil telemetri terstruktur.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminHeroCard(
    overview: SuperAdminOverview,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val updatedTimeText = remember(overview.fetchedAtMillis) {
        SimpleDateFormat("HH:mm", overviewLocale).format(Date(overview.fetchedAtMillis))
    }

    Surface(
        shape = cardShape,
        color = extendedColors.heroCardSurface,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("super_admin_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Badge Ikon + Judul + Pil Read-Only + Tombol Segarkan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary,
                        size = 42.dp
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.super_admin_hero_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = extendedColors.successContainer,
                                border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(extendedColors.success, CircleShape)
                                    )
                                    Text(
                                        text = stringResource(R.string.super_admin_live_badge),
                                        style = ToyaOperationalTypography.statusLabel.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 0.4.sp
                                        ),
                                        color = extendedColors.onSuccessContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.super_admin_last_updated, updatedTimeText),
                                style = ToyaOperationalTypography.metaLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_super_admin_refresh")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = extendedColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                        modifier = Modifier.size(ToyaSize.iconButtonVisual)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Refresh,
                                    contentDescription = stringResource(R.string.super_admin_refresh_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = ToyaCardDefaults.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Baris Utama: Total Depot & Total Akun berdampingan (selaras BentoTodayFinancialHeroCard)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = stringResource(R.string.super_admin_metric_depots),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatSuperAdminNumber(overview.totalDepots),
                        style = ToyaNumericTypography.kpiLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.super_admin_new_7d_chip, overview.newDepots7dCount),
                        style = ToyaOperationalTypography.metaLabel,
                        color = extendedColors.success,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                VerticalDivider(
                    thickness = ToyaCardDefaults.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(extendedColors.waterCyan)
                        )
                        Text(
                            text = stringResource(R.string.super_admin_metric_users),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatSuperAdminNumber(overview.totalUsers),
                        style = ToyaNumericTypography.kpiLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(
                            R.string.super_admin_breakdown_roles,
                            overview.ownerCount,
                            overview.staffCount
                        ),
                        style = ToyaOperationalTypography.metaLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Panel Recessed 3 Kolom: Aktif 24 Jam, Aktif 7 Hari, Retensi DAU/WAU
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroRecessedKpiTile(
                    label = stringResource(R.string.super_admin_metric_active_24h),
                    value = formatSuperAdminNumber(overview.active24hCount),
                    dotColor = extendedColors.success,
                    valueColor = extendedColors.success,
                    modifier = Modifier.weight(1f)
                )
                HeroRecessedKpiTile(
                    label = stringResource(R.string.super_admin_metric_active_7d),
                    value = formatSuperAdminNumber(overview.active7dCount),
                    dotColor = extendedColors.waterCyan,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                HeroRecessedKpiTile(
                    label = stringResource(R.string.super_admin_metric_dau_wau),
                    value = "${overview.dauWauStickinessPercent}%",
                    dotColor = MaterialTheme.colorScheme.primary,
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Pil Ringkasan Paket & Multi-Staff
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroOutlinePill(
                    text = stringResource(
                        R.string.super_admin_breakdown_tiers,
                        overview.freeTierCount,
                        overview.proTierCount
                    ),
                    containerColor = extendedColors.pastelBlueCard,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
                HeroOutlinePill(
                    text = stringResource(R.string.super_admin_multi_staff_chip, overview.multiStaffDepotCount),
                    containerColor = extendedColors.pastelGreenCard,
                    contentColor = extendedColors.onSuccessContainer,
                    borderColor = extendedColors.success.copy(alpha = 0.24f)
                )
                HeroOutlinePill(
                    text = stringResource(
                        R.string.super_admin_stickiness_label,
                        overview.dauWauStickinessPercent
                    ),
                    containerColor = extendedColors.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun HeroRecessedKpiTile(
    label: String,
    value: String,
    dotColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = extendedColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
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
                style = ToyaNumericTypography.kpiCard.copy(fontSize = 18.sp),
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroOutlinePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = ToyaOperationalTypography.chipLabel,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Kartu Estimasi Kuota Firestore Global bergaya Pure Azure Hydro-Instrument:
 * menampilkan 3 busur indikator Spark Plan (Storage, Read/Hari, Write/Hari),
 * total dokumen cloud, biaya read sesi panel, serta tombol pindai pil.
 */
@Composable
fun SuperAdminGlobalQuotaCard(
    globalQuota: SuperAdminGlobalQuotaSummary,
    isScanning: Boolean,
    scanDone: Int,
    scanTotal: Int,
    sessionEstimatedReads: Long,
    onScanAll: (forceRescan: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val allScanned = globalQuota.totalDepotCount > 0 &&
        globalQuota.scannedDepotCount >= globalQuota.totalDepotCount

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("super_admin_global_quota_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary,
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.super_admin_quota_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.super_admin_quota_scanned_progress,
                                globalQuota.scannedDepotCount,
                                globalQuota.totalDepotCount
                            ),
                            style = ToyaOperationalTypography.metaLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                SuperAdminQuotaLevelBadge(level = globalQuota.overallLevel)
            }

            // 3-Column Spark Radial Gauge Trio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SparkRadialGaugeTile(
                    title = stringResource(R.string.super_admin_quota_storage_short),
                    valueText = FirestoreQuotaCalculator.formatBytes(globalQuota.totalStorageBytes),
                    percentText = FirestoreQuotaCalculator.formatSparkPercent(globalQuota.storagePercentOfSpark),
                    limitText = stringResource(R.string.super_admin_quota_limit_storage_short),
                    progressFraction = (globalQuota.storagePercentOfSpark / 100f).coerceIn(0f, 1f),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SparkRadialGaugeTile(
                    title = stringResource(R.string.super_admin_quota_reads_short),
                    valueText = formatSuperAdminNumber(globalQuota.totalEstimatedDailyReads),
                    percentText = FirestoreQuotaCalculator.formatSparkPercent(globalQuota.readsPercentOfSpark),
                    limitText = stringResource(R.string.super_admin_quota_limit_reads_short),
                    progressFraction = (globalQuota.readsPercentOfSpark / 100f).coerceIn(0f, 1f),
                    accentColor = extendedColors.success,
                    modifier = Modifier.weight(1f)
                )
                SparkRadialGaugeTile(
                    title = stringResource(R.string.super_admin_quota_writes_short),
                    valueText = formatSuperAdminNumber(globalQuota.totalEstimatedDailyWrites),
                    percentText = FirestoreQuotaCalculator.formatSparkPercent(globalQuota.writesPercentOfSpark),
                    limitText = stringResource(R.string.super_admin_quota_limit_writes_short),
                    progressFraction = (globalQuota.writesPercentOfSpark / 100f).coerceIn(0f, 1f),
                    accentColor = extendedColors.waterCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            // Panel Total Dokumen Cloud + Biaya Read Sesi
            Surface(
                shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                color = extendedColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.super_admin_quota_total_docs_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatSuperAdminNumber(globalQuota.totalDocuments),
                            style = ToyaNumericTypography.kpiCompact,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.super_admin_quota_self_cost,
                            formatSuperAdminNumber(sessionEstimatedReads)
                        ),
                        style = ToyaOperationalTypography.metaLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tombol Pindai Kuota berbentuk Pil standar TOYA
            Button(
                onClick = { onScanAll(allScanned) },
                enabled = !isScanning && globalQuota.totalDepotCount > 0,
                shape = RoundedCornerShape(ToyaRadius.pill),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_super_admin_scan_quotas")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.super_admin_quota_scanning_btn, scanDone, scanTotal),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (allScanned) R.string.super_admin_quota_rescan_btn
                            else R.string.super_admin_quota_scan_all_btn
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SparkRadialGaugeTile(
    title: String,
    valueText: String,
    percentText: String,
    limitText: String,
    progressFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val trackColor = extendedColors.waterTrack
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "spark_radial_gauge"
    )

    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = extendedColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = ToyaOperationalTypography.metaLabel,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(54.dp)
            ) {
                Canvas(modifier = Modifier.size(54.dp)) {
                    val strokePx = 5.5.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val visualSweep = if (animatedProgress > 0f) {
                        (animatedProgress * 270f).coerceAtLeast(10f)
                    } else {
                        0f
                    }
                    if (visualSweep > 0f) {
                        drawArc(
                            color = accentColor,
                            startAngle = 135f,
                            sweepAngle = visualSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                ToyaAdaptiveSingleLineText(
                    text = percentText,
                    style = ToyaNumericTypography.badgeCounter.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    minFontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            ToyaAdaptiveSingleLineText(
                text = valueText,
                style = ToyaNumericTypography.metricCompact,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = limitText,
                style = ToyaOperationalTypography.metaLabel.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun QuotaProgressRow(
    label: String,
    valueText: String,
    limitText: String,
    progressFraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = 8.dp
) {
    val extendedColors = MaterialTheme.toyaColors
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "quota_bar_progress"
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(ToyaRadius.pill))
                .background(extendedColors.waterTrack)
        ) {
            val visualWidth = if (animatedProgress > 0f) animatedProgress.coerceAtLeast(0.04f) else 0f
            if (visualWidth > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(visualWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(barColor, barColor.copy(alpha = 0.78f))
                            )
                        )
                )
            }
        }
        Text(
            text = limitText,
            style = ToyaOperationalTypography.metaLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Kartu Adopsi Versi Play Store bergaya Pure Azure dengan bilah distribusi tersegmentasi
 * dan lencana versi terbaru.
 */
@Composable
fun SuperAdminVersionAdoptionCard(
    overview: SuperAdminOverview,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val total = overview.totalUsers.coerceAtLeast(1)
    val topStats = remember(overview.versionStats) { overview.versionStats.take(5) }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToyaIconBadge(
                        containerColor = extendedColors.successContainer,
                        borderColor = extendedColors.success,
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.TrendingUp,
                            contentDescription = null,
                            tint = extendedColors.success,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.super_admin_version_section),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (overview.latestDetectedVersion.isNotBlank()) {
                            Text(
                                text = stringResource(
                                    R.string.super_admin_version_adoption_sub,
                                    overview.latestVersionAdoptionPercent,
                                    overview.latestDetectedVersion
                                ),
                                style = ToyaOperationalTypography.metaLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (overview.latestDetectedVersion.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = extendedColors.successContainer,
                        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "${overview.latestVersionAdoptionPercent}%",
                            style = ToyaNumericTypography.badgeCounter,
                            color = extendedColors.onSuccessContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Bilah Proporsi Tersegmentasi (selaras LaporanHeroProfitCard)
            if (topStats.isNotEmpty()) {
                val segmentPalette = listOf(
                    extendedColors.success,
                    MaterialTheme.colorScheme.primary,
                    extendedColors.waterCyan,
                    extendedColors.warning,
                    MaterialTheme.colorScheme.outline
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .background(extendedColors.waterTrack),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    topStats.forEachIndexed { idx, stat ->
                        val isLatest = stat.version.isNotBlank() && stat.version == overview.latestDetectedVersion
                        val share = (stat.count.toFloat() / total.toFloat()).coerceAtLeast(0.03f)
                        val color = if (isLatest) extendedColors.success else segmentPalette[(idx + 1) % segmentPalette.size]
                        Box(
                            modifier = Modifier
                                .weight(share)
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                topStats.forEach { stat ->
                    val pct = ((stat.count.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
                    val isLatest = stat.version.isNotBlank() && stat.version == overview.latestDetectedVersion
                    val versionLabel = if (stat.version.isBlank()) {
                        stringResource(R.string.super_admin_version_unknown)
                    } else {
                        stringResource(R.string.super_admin_version_chip, stat.version)
                    }
                    val barTint = if (isLatest) {
                        extendedColors.success
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = versionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isLatest) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isLatest) extendedColors.success else MaterialTheme.colorScheme.onSurface
                                )
                                if (isLatest) {
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.pill),
                                        color = extendedColors.successContainer,
                                        border = BorderStroke(1.dp, extendedColors.success.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.super_admin_version_latest_badge),
                                            style = ToyaOperationalTypography.statusLabel.copy(fontSize = 11.sp),
                                            color = extendedColors.onSuccessContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.super_admin_version_users_count, stat.count, pct),
                                style = ToyaNumericTypography.chartAxis,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .background(extendedColors.waterTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((stat.count.toFloat() / total.toFloat()).coerceIn(0.04f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(barTint, barTint.copy(alpha = 0.72f))
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu Peringkat Pemakai Kuota Terbesar dengan lencana medali Podium TOYA
 * dan baris kartu recessed yang interaktif.
 */
@Composable
fun SuperAdminTopQuotaCard(
    topQuotaDepots: List<Pair<SuperAdminDepotItem, SuperAdminDepotQuotaSummary>>,
    onSelectDepot: (SuperAdminDepotItem) -> Unit,
    onViewAllDepots: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("super_admin_top_quota_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToyaIconBadge(
                        containerColor = extendedColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary,
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.super_admin_top_quota_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.super_admin_top_quota_subtitle),
                            style = ToyaOperationalTypography.metaLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                FilledTonalButton(
                    onClick = onViewAllDepots,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = extendedColors.pastelBlueCard,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
                ) {
                    Text(
                        text = stringResource(R.string.super_admin_filter_all),
                        style = ToyaOperationalTypography.statusLabel,
                        maxLines = 1
                    )
                }
            }

            if (topQuotaDepots.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                    color = extendedColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.super_admin_top_quota_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val maxBytes = topQuotaDepots.maxOf { it.second.estimatedStorageBytes }.coerceAtLeast(1L)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topQuotaDepots.forEachIndexed { idx, (depot, quota) ->
                        val displayName = depot.depotName.ifBlank {
                            stringResource(R.string.super_admin_unnamed_depot)
                        }
                        val (_, levelFg) = quotaLevelColorPair(quota.quotaLevel)
                        val (rankBg, rankFg, rankBorder) = when (idx) {
                            0 -> Triple(
                                extendedColors.warningContainer,
                                extendedColors.rankGold,
                                extendedColors.rankGold.copy(alpha = 0.35f)
                            )
                            1 -> Triple(
                                extendedColors.pastelBlueCard,
                                extendedColors.rankSilver,
                                extendedColors.rankSilver.copy(alpha = 0.30f)
                            )
                            2 -> Triple(
                                extendedColors.warningContainer.copy(alpha = 0.65f),
                                extendedColors.rankBronze,
                                extendedColors.rankBronze.copy(alpha = 0.30f)
                            )
                            else -> Triple(
                                extendedColors.surfaceContainer,
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                MaterialTheme.colorScheme.outlineVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                            color = extendedColors.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ToyaRadius.DEFAULT))
                                .pressClickEffect(
                                    role = Role.Button,
                                    onClickLabel = displayName,
                                    onClick = { onSelectDepot(depot) }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = rankBg,
                                    border = BorderStroke(1.dp, rankBorder),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = ToyaNumericTypography.badgeCounter,
                                            color = rankFg
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = FirestoreQuotaCalculator.formatBytes(quota.estimatedStorageBytes),
                                            style = ToyaNumericTypography.metricCompact,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = levelFg
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.super_admin_depot_quota_inline,
                                            formatSuperAdminNumber(quota.totalDocuments),
                                            FirestoreQuotaCalculator.formatSparkPercent(quota.storagePercentOfSpark),
                                            formatSuperAdminNumber(quota.estimatedDailyReads)
                                        ),
                                        style = ToyaOperationalTypography.metaLabel,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                            .background(extendedColors.waterTrack)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(
                                                    (quota.estimatedStorageBytes.toFloat() / maxBytes.toFloat()).coerceIn(0.06f, 1f)
                                                )
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                                .background(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(levelFg, levelFg.copy(alpha = 0.72f))
                                                    )
                                                )
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
