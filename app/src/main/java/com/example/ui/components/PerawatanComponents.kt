package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.PerawatanLog
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PerawatanComponentMetrics
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanHistorySummary
import com.example.util.PerawatanScheduleStats
import com.example.util.PerawatanScheduler
import com.example.util.PerawatanStatus

/**
 * Banner ringkasan kesehatan seluruh jadwal perawatan mesin RO beserta rasio kepatuhan
 * dan tombol opsional pemulihan templat standar yang belum terdaftar.
 */
@Composable
fun PerawatanSummaryBanner(
    stats: PerawatanScheduleStats,
    missingTemplateCount: Int,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val accentColor = when {
        stats.overdueCount > 0 -> MaterialTheme.colorScheme.error
        stats.dueTodayCount > 0 || stats.soonCount > 0 -> toyaColors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    val complianceBg = when {
        stats.overdueCount > 0 -> MaterialTheme.colorScheme.errorContainer
        stats.dueActionCount > 0 -> toyaColors.warningContainer
        else -> toyaColors.successContainer
    }
    val complianceFg = when {
        stats.overdueCount > 0 -> MaterialTheme.colorScheme.onErrorContainer
        stats.dueActionCount > 0 -> toyaColors.onWarningContainer
        else -> toyaColors.onSuccessContainer
    }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("perawatan_summary_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val (badgeBg, badgeFg) = when {
                        stats.overdueCount > 0 -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.onError
                        stats.dueTodayCount > 0 || stats.soonCount > 0 -> toyaColors.warning to toyaColors.onWarning
                        else -> toyaColors.squircleBlue to MaterialTheme.colorScheme.primary
                    }
                    ToyaIconBadge(
                        containerColor = badgeBg,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        size = 42.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        if (stats.overdueCount > 0) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.WarningAmber,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            HydroMaintenanceWrenchIcon(
                                tint = badgeFg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                stats.overdueCount > 0 -> stringResource(
                                    R.string.perawatan_banner_overdue_title,
                                    stats.overdueCount
                                )
                                stats.dueActionCount > 0 -> stringResource(
                                    R.string.perawatan_banner_soon_title,
                                    stats.dueActionCount
                                )
                                else -> stringResource(R.string.perawatan_banner_safe_title)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.perawatan_banner_subtitle,
                                stats.totalCount,
                                stats.dueActionCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (stats.totalCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = complianceBg
                    ) {
                        Text(
                            text = stringResource(
                                R.string.perawatan_banner_compliance_badge,
                                stats.safeCount,
                                stats.totalCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = complianceFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (stats.totalCount > 0) {
                val animatedCompliance by animateFloatAsState(
                    targetValue = stats.complianceRatio,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "perawatan_compliance_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedCompliance },
                    color = accentColor,
                    trackColor = toyaColors.waterTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                )
            }

            if (missingTemplateCount > 0) {
                FilledTonalButton(
                    onClick = onRestoreDefaults,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_pulihkan_templat_perawatan")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.perawatan_btn_restore_templates,
                            missingTemplateCount
                        ),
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

/**
 * Kartu Hero ringkasan biaya dan frekuensi riwayat perawatan mesin RO sesuai filter aktif.
 */
@Composable
fun PerawatanHistorySummaryBanner(
    summary: PerawatanHistorySummary,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("perawatan_history_summary_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 38.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.perawatan_history_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                ) {
                    Text(
                        text = stringResource(R.string.perawatan_history_count_badge, summary.totalLogs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.onPastelCard,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            ToyaAdaptiveCurrencyText(
                amount = summary.totalBiaya,
                style = ToyaNumericTypography.kpiLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 16.sp,
                opticalPrefixSplit = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (summary.paidLogsCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    summary.topComponentName?.let { topName ->
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.perawatan_history_top_component_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = topName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = FormatUtils.formatRupiah(summary.topComponentBiaya),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.md),
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.perawatan_history_avg_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = FormatUtils.formatRupiah(summary.averageBiaya),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.perawatan_history_no_cost),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Kartu jadwal komponen mesin RO bergaya Bento ringkas yang dapat dibuka-tutup (expandable).
 * Keadaan ringkas menampilkan ikon, nama, status, bilah umur siklus, serta aksi 1-ketuk Selesai & Tunda.
 * Keadaan terbuka menampilkan rincian riwayat, catatan terakhir, alat cepat (TDS/CIP), serta Ubah/Hapus.
 */
@Composable
fun PerawatanScheduleCard(
    evaluation: PerawatanEvaluation,
    metrics: PerawatanComponentMetrics?,
    searchQuery: String,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isExpanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    quickToolLabel: String? = null,
    onQuickToolClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val item = evaluation.item
    val toyaColors = MaterialTheme.toyaColors
    val (statusColor, statusContainer, statusOnContainer) = when (evaluation.status) {
        PerawatanStatus.TERLAMBAT -> Triple(
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        PerawatanStatus.HARI_INI, PerawatanStatus.MENDEKATI -> Triple(
            toyaColors.warning,
            toyaColors.warningContainer,
            toyaColors.onWarningContainer
        )
        PerawatanStatus.AMAN -> Triple(
            toyaColors.success,
            toyaColors.successContainer,
            toyaColors.onSuccessContainer
        )
    }

    val (badgeFill, badgeBorder, badgeTint) = when (evaluation.status) {
        PerawatanStatus.TERLAMBAT -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.error
        )
        PerawatanStatus.HARI_INI, PerawatanStatus.MENDEKATI -> Triple(
            toyaColors.warningContainer,
            toyaColors.warning.copy(alpha = 0.30f),
            toyaColors.warning
        )
        PerawatanStatus.AMAN -> Triple(
            toyaColors.squircleGreen,
            toyaColors.success.copy(alpha = 0.25f),
            toyaColors.success
        )
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "perawatan_card_chevron"
    )

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(
            width = ToyaCardDefaults.borderWidth,
            color = if (evaluation.status == PerawatanStatus.TERLAMBAT) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("perawatan_card_${item.syncId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Baris Header Ringkas (dapat diketuk untuk buka/tutup rincian)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ToyaRadius.sm))
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .testTag("btn_toggle_expand_perawatan_${item.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = badgeFill,
                        borderColor = badgeBorder,
                        size = 38.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        PerawatanComponentIcon(
                            syncId = item.syncId,
                            nama = item.nama,
                            tint = badgeTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedSearchText(
                            text = item.nama,
                            query = searchQuery,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isExpanded) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.perawatan_card_interval, item.intervalHari) +
                                " • " +
                                stringResource(
                                    R.string.perawatan_card_next_short,
                                    FormatUtils.formatDateUi(item.jadwalBerikutnya)
                                ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = statusContainer
                    ) {
                        Text(
                            text = PerawatanScheduler.formatStatusBadge(evaluation),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusOnContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.sizeIn(minWidth = 36.dp, minHeight = ToyaSize.touchTarget)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ExpandMore,
                            contentDescription = stringResource(
                                if (isExpanded) {
                                    R.string.perawatan_card_collapse_cd
                                } else {
                                    R.string.perawatan_card_expand_cd
                                },
                                item.nama
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            // Bilah Umur Pakai Siklus Tipis
            val wearProgress = PerawatanScheduler.calculateCycleWearProgress(evaluation)
            val wearLabel = when {
                evaluation.daysRemaining < 0 -> stringResource(
                    R.string.perawatan_cycle_wear_overdue,
                    -evaluation.daysRemaining,
                    item.intervalHari
                )
                evaluation.daysRemaining == 0 -> stringResource(
                    R.string.perawatan_cycle_wear_today,
                    item.intervalHari
                )
                else -> stringResource(
                    R.string.perawatan_cycle_wear_remaining,
                    evaluation.daysRemaining.coerceAtMost(item.intervalHari),
                    item.intervalHari
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = wearLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = if (evaluation.isReminderDue) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val animatedWear by animateFloatAsState(
                    targetValue = wearProgress,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                    label = "perawatan_wear_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedWear },
                    color = statusColor,
                    trackColor = toyaColors.waterTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                )
            }

            // Aksi Utama 1-Ketuk: Selesai & Tunda
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val completeBtnContentColor = if (evaluation.isReminderDue) {
                    when (evaluation.status) {
                        PerawatanStatus.TERLAMBAT -> MaterialTheme.colorScheme.onError
                        PerawatanStatus.HARI_INI, PerawatanStatus.MENDEKATI -> toyaColors.onWarning
                        PerawatanStatus.AMAN -> toyaColors.onSuccess
                    }
                } else {
                    MaterialTheme.colorScheme.onPrimary
                }
                Button(
                    onClick = onComplete,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (evaluation.isReminderDue) statusColor else MaterialTheme.colorScheme.primary,
                        contentColor = completeBtnContentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_selesai_perawatan_${item.id}")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.perawatan_btn_complete),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_tunda_perawatan_${item.id}")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Snooze,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.perawatan_btn_snooze),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            // Area Rincian Expandable (Servis terakhir, total biaya riwayat, catatan, alat cepat, Ubah/Hapus)
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.perawatan_card_last_done_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (item.terakhirSelesai != null) {
                                        FormatUtils.formatDateUi(item.terakhirSelesai)
                                    } else {
                                        stringResource(R.string.perawatan_card_never_done)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (metrics != null && metrics.logCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.md),
                                color = toyaColors.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.perawatan_card_history_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (metrics.totalBiaya > 0.0) {
                                            stringResource(
                                                R.string.perawatan_card_history_cost_badge,
                                                metrics.logCount,
                                                FormatUtils.formatRupiah(metrics.totalBiaya)
                                            )
                                        } else {
                                            stringResource(
                                                R.string.perawatan_card_history_free_badge,
                                                metrics.logCount
                                            )
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (metrics != null && metrics.lastNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.perawatan_card_last_note, metrics.lastNote),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!quickToolLabel.isNullOrBlank() && onQuickToolClick != null) {
                        FilledTonalButton(
                            onClick = onQuickToolClick,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.pastelBlueCard,
                                contentColor = toyaColors.onPastelCard
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_quick_tool_perawatan_${item.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = quickToolLabel,
                                color = toyaColors.onPastelCard,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onEdit,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_edit_perawatan_${item.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = stringResource(
                                    R.string.perawatan_cd_edit_schedule,
                                    item.nama
                                ),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.perawatan_card_btn_edit_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        FilledTonalButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_hapus_perawatan_${item.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Delete,
                                contentDescription = stringResource(
                                    R.string.perawatan_cd_delete_schedule,
                                    item.nama
                                ),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.perawatan_card_btn_delete_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu riwayat pelaksanaan perawatan bergaya Bento ringkas dengan biaya terformat,
 * lencana integrasi Pengeluaran, catatan pengerjaan, serta aksi ubah dan hapus riwayat.
 */
@Composable
fun PerawatanHistoryCard(
    log: PerawatanLog,
    searchQuery: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasExpense = log.biaya > 0.0
    val badgeFill = if (hasExpense) toyaColors.pastelBlueCard else toyaColors.squircleGreen
    val badgeBorder = if (hasExpense) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    } else {
        toyaColors.success.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("perawatan_log_card_${log.syncId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = badgeFill,
                        borderColor = badgeBorder,
                        size = 38.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        PerawatanComponentIcon(
                            syncId = log.perawatanSyncId,
                            nama = log.namaPerawatan,
                            tint = if (hasExpense) MaterialTheme.colorScheme.primary else toyaColors.success,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedSearchText(
                            text = log.namaPerawatan,
                            query = searchQuery,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = FormatUtils.formatDateUi(log.tanggalSelesai),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (hasExpense) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f) else toyaColors.successContainer
                ) {
                    Text(
                        text = if (hasExpense) {
                            FormatUtils.formatRupiah(log.biaya)
                        } else {
                            stringResource(R.string.perawatan_history_no_cost)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasExpense) MaterialTheme.colorScheme.onErrorContainer else toyaColors.onSuccessContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (log.catatan.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HighlightedSearchText(
                        text = log.catatan,
                        query = searchQuery,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (hasExpense) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.chip),
                        color = toyaColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.ReceiptLong,
                                contentDescription = null,
                                tint = toyaColors.onPastelCard,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.perawatan_history_expense_synced),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.onPastelCard,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
                            .testTag("btn_edit_log_perawatan_${log.id}")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Edit,
                            contentDescription = stringResource(R.string.perawatan_cd_edit_log),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
                            .testTag("btn_hapus_log_perawatan_${log.id}")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Delete,
                            contentDescription = stringResource(R.string.perawatan_cd_delete_log),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
