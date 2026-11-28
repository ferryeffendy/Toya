package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.DepotHealthLevel
import com.example.util.DepotHealthSummary
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanScheduler
import com.example.util.RoMembraneCalculator
import com.example.util.TdsWaterQuality

/**
 * Efek gelombang ganda Pure Azure yang lembut untuk latar Kartu Hero menu Perawatan.
 */
internal fun Modifier.pureAzureHeroWaves(waveTint: Color): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val waveBack = waveTint.copy(alpha = 0.04f)
    val waveFront = waveTint.copy(alpha = 0.075f)
    val backWave = Path().apply {
        moveTo(0f, h * 0.66f)
        cubicTo(
            w * 0.28f, h * 0.54f,
            w * 0.68f, h * 0.80f,
            w, h * 0.60f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = backWave, color = waveBack)
    val frontWave = Path().apply {
        moveTo(0f, h * 0.80f)
        cubicTo(
            w * 0.34f, h * 0.90f,
            w * 0.66f, h * 0.70f,
            w, h * 0.78f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = frontWave, color = waveFront)
}

/**
 * Kartu Ringkasan Kesehatan Mesin Depot RO (0-100) dengan busur visual, kesimpulan bahasa sehari-hari,
 * chip pintas status (jadwal / TDS), tombol panduan singkat (?), serta status sinkronisasi.
 */
@Composable
fun PerawatanHealthOverviewCard(
    health: DepotHealthSummary,
    missingTemplateCount: Int,
    pendingSyncCount: Int,
    onOpenGuide: () -> Unit,
    onFilterUrgentClick: () -> Unit,
    onJumpCekMembran: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val (accentColor, badgeBg, badgeFg, levelLabelRes) = when (health.level) {
        DepotHealthLevel.PRIMA -> QuadStatusStyle(
            accent = toyaColors.success,
            bg = toyaColors.successContainer,
            fg = toyaColors.onSuccessContainer,
            labelRes = R.string.perawatan_health_level_prima
        )
        DepotHealthLevel.PERLU_PERHATIAN -> QuadStatusStyle(
            accent = toyaColors.warning,
            bg = toyaColors.warningContainer,
            fg = toyaColors.onWarningContainer,
            labelRes = R.string.perawatan_health_level_perhatian
        )
        DepotHealthLevel.SEGERA_CEK -> QuadStatusStyle(
            accent = MaterialTheme.colorScheme.error,
            bg = MaterialTheme.colorScheme.errorContainer,
            fg = MaterialTheme.colorScheme.onErrorContainer,
            labelRes = R.string.perawatan_health_level_kritis
        )
    }

    val plainSummaryText = when {
        health.overdueCount > 0 -> stringResource(
            R.string.perawatan_health_summary_overdue,
            health.overdueCount
        )
        health.latestTdsPoint?.quality == TdsWaterQuality.PERLU_CEK -> stringResource(
            R.string.perawatan_health_summary_tds_warn,
            RoMembraneCalculator.formatDecimalId(health.latestTdsPoint.tdsJadiPpm, 1)
        )
        health.dueActionCount > 0 -> stringResource(
            R.string.perawatan_health_summary_due,
            health.dueActionCount
        )
        else -> stringResource(R.string.perawatan_health_summary_prima)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PerawatanVisualArcGauge(
                    progress = health.score / 100f,
                    centerValueText = health.score.toString(),
                    captionText = stringResource(R.string.perawatan_health_score_suffix),
                    accentColor = accentColor,
                    trackColor = toyaColors.waterTrack,
                    size = 78.dp,
                    strokeWidth = 7.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.perawatan_health_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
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
                                    color = badgeBg,
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                                ) {
                                    Text(
                                        text = stringResource(levelLabelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeFg,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (health.totalCount > 0) {
                                    Text(
                                        text = stringResource(
                                            R.string.perawatan_health_metric_schedule,
                                            health.scheduleScore
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenGuide,
                            modifier = Modifier
                                .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
                                .testTag("btn_panduan_perawatan")
                        ) {
                            ToyaIconBadge(
                                containerColor = toyaColors.pastelBlueCard,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                size = 36.dp,
                                cornerRadius = 18.dp
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.HelpOutline,
                                    contentDescription = stringResource(R.string.perawatan_cd_quick_guide),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = plainSummaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val miniTiles = buildList {
                if (health.overdueCount > 0) {
                    add(
                        PerawatanMiniTileSpec(
                            title = stringResource(R.string.perawatan_tile_schedule_title),
                            value = stringResource(R.string.perawatan_health_pill_overdue, health.overdueCount),
                            accentColor = MaterialTheme.colorScheme.error,
                            wellColor = MaterialTheme.colorScheme.errorContainer,
                            icon = IconixtoIcons.Linear.WarningAmber,
                            testTag = "pill_health_overdue",
                            onClick = onFilterUrgentClick
                        )
                    )
                } else if (health.totalCount > 0) {
                    add(
                        PerawatanMiniTileSpec(
                            title = stringResource(R.string.perawatan_tile_schedule_title),
                            value = stringResource(
                                R.string.perawatan_health_pill_schedule,
                                health.safeCount,
                                health.totalCount
                            ),
                            accentColor = toyaColors.success,
                            wellColor = toyaColors.successContainer,
                            icon = IconixtoIcons.Linear.CheckCircle,
                            testTag = "pill_health_schedule",
                            onClick = onFilterUrgentClick
                        )
                    )
                }

                val tdsPoint = health.latestTdsPoint
                val (tdsAccent, tdsWell) = when (tdsPoint?.quality) {
                    TdsWaterQuality.MURNI -> toyaColors.success to toyaColors.successContainer
                    TdsWaterQuality.LAYAK -> toyaColors.info to toyaColors.infoContainer
                    TdsWaterQuality.PERLU_CEK -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
                    null -> MaterialTheme.colorScheme.onSurfaceVariant to toyaColors.surfaceContainerLow
                }
                add(
                    PerawatanMiniTileSpec(
                        title = stringResource(R.string.perawatan_tile_tds_title),
                        value = if (tdsPoint != null) {
                            stringResource(
                                R.string.perawatan_health_pill_tds,
                                RoMembraneCalculator.formatDecimalId(tdsPoint.tdsJadiPpm, 1)
                            )
                        } else {
                            stringResource(R.string.perawatan_health_pill_tds_empty)
                        },
                        accentColor = tdsAccent,
                        wellColor = tdsWell,
                        icon = IconixtoIcons.Linear.Science,
                        testTag = "pill_health_tds",
                        onClick = onJumpCekMembran
                    )
                )
            }

            if (miniTiles.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    miniTiles.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tile ->
                                PerawatanStatusBentoTile(
                                    spec = tile,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            if (pendingSyncCount > 0) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_perawatan_pending_sync")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudUpload,
                                contentDescription = null,
                                tint = toyaColors.onInfoContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.perawatan_sync_pending_banner, pendingSyncCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onInfoContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onRetrySync,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_retry_sync_perawatan")
                        ) {
                            Text(
                                text = stringResource(R.string.sync_btn_retry_queue_now),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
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

private data class PerawatanMiniTileSpec(
    val title: String,
    val value: String,
    val accentColor: Color,
    val wellColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun PerawatanStatusBentoTile(
    spec: PerawatanMiniTileSpec,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(ToyaRadius.md)
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        onClick = spec.onClick,
        shape = shape,
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = ToyaSize.touchTarget)
            .clip(shape)
            .testTag(spec.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaIconBadge(
                containerColor = spec.wellColor,
                borderColor = spec.accentColor.copy(alpha = 0.24f),
                size = 32.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = spec.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Pita aksi cepat yang muncul bila terdapat >= 2 jadwal mendesak agar pemilik bisa menyelesaikan sekaligus.
 */
@Composable
fun PerawatanBatchActionBanner(
    urgentCount: Int,
    onOpenBatchSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.warningContainer,
        border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.35f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("banner_batch_complete_perawatan")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyaIconBadge(
                containerColor = toyaColors.surfaceContainerLowest.copy(alpha = 0.72f),
                borderColor = toyaColors.warning.copy(alpha = 0.32f),
                size = 36.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.DoneAll,
                    contentDescription = null,
                    tint = toyaColors.warning,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.perawatan_batch_banner_title, urgentCount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.onWarningContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.perawatan_batch_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.onWarningContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onOpenBatchSheet,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.buttonColors(
                    containerColor = toyaColors.warning,
                    contentColor = toyaColors.onWarning
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_buka_selesai_massal")
            ) {
                Text(
                    text = stringResource(R.string.perawatan_batch_banner_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Dialog panduan singkat berbahasa sehari-hari untuk menjelaskan arti warna, skor, dan 3 langkah pakai.
 */
@Composable
fun PerawatanQuickGuideDialog(
    onDismiss: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.md
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.perawatan_guide_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.perawatan_guide_colors_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                GuideColorRow(
                    dotColor = toyaColors.success,
                    text = stringResource(R.string.perawatan_guide_color_green)
                )
                GuideColorRow(
                    dotColor = toyaColors.warning,
                    text = stringResource(R.string.perawatan_guide_color_yellow)
                )
                GuideColorRow(
                    dotColor = MaterialTheme.colorScheme.error,
                    text = stringResource(R.string.perawatan_guide_color_red)
                )

                Text(
                    text = stringResource(R.string.perawatan_guide_steps_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = stringResource(R.string.perawatan_guide_step_1),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.perawatan_guide_step_2),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.perawatan_guide_step_3),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.perawatan_guide_score_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_tutup_panduan_perawatan")
            ) {
                Text(
                    text = stringResource(R.string.perawatan_guide_btn_close),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun GuideColorRow(
    dotColor: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = dotColor,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(10.dp)
        ) {}
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Lembar penyelesaian massal jadwal mendesak (biaya Rp 0) dalam satu transaksi atomik.
 */
@Composable
fun BatchCompletePerawatanBottomSheet(
    urgentEvaluations: List<PerawatanEvaluation>,
    onDismiss: () -> Unit,
    onConfirm: (selectedItems: List<PerawatanItem>, catatan: String) -> Unit
) {
    var selectedSyncIds by remember(urgentEvaluations) {
        mutableStateOf(urgentEvaluations.map { it.item.syncId }.toSet())
    }
    var catatan by remember { mutableStateOf("") }
    var showNoneError by remember { mutableStateOf(false) }

    val selectedItems = remember(urgentEvaluations, selectedSyncIds) {
        urgentEvaluations.map { it.item }.filter { it.syncId in selectedSyncIds }
    }
    val allSelected = selectedSyncIds.size == urgentEvaluations.size && urgentEvaluations.isNotEmpty()

    ToyaFormBottomSheet(
        title = stringResource(R.string.perawatan_batch_sheet_title),
        subtitle = stringResource(R.string.perawatan_batch_sheet_subtitle),
        headerAccent = MaterialTheme.toyaColors.success,
        headerContentColor = MaterialTheme.toyaColors.onSuccess,
        headerIconContent = {
            Icon(
                imageVector = IconixtoIcons.Linear.DoneAll,
                contentDescription = null,
                tint = MaterialTheme.toyaColors.success,
                modifier = Modifier.size(20.dp)
            )
        },
        confirmLabel = stringResource(R.string.perawatan_batch_btn_confirm, selectedItems.size),
        dismissLabel = stringResource(R.string.action_cancel),
        confirmContainerColor = MaterialTheme.toyaColors.success,
        confirmContentColor = MaterialTheme.toyaColors.onSuccess,
        confirmTestTag = "btn_konfirmasi_batch_perawatan",
        onDismiss = onDismiss,
        onConfirm = {
            if (selectedItems.isEmpty()) {
                showNoneError = true
            } else {
                onConfirm(selectedItems, catatan.trim())
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ToyaSize.touchTarget)
                .clip(RoundedCornerShape(ToyaRadius.md))
                .clickable(role = Role.Checkbox) {
                    selectedSyncIds = if (allSelected) {
                        emptySet()
                    } else {
                        urgentEvaluations.map { it.item.syncId }.toSet()
                    }
                    showNoneError = false
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = allSelected,
                onCheckedChange = { checked ->
                    selectedSyncIds = if (checked) {
                        urgentEvaluations.map { it.item.syncId }.toSet()
                    } else {
                        emptySet()
                    }
                    showNoneError = false
                }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.perawatan_batch_select_all, urgentEvaluations.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val toyaColors = MaterialTheme.toyaColors
            urgentEvaluations.forEach { eval ->
                val isChecked = eval.item.syncId in selectedSyncIds
                Surface(
                    onClick = {
                        selectedSyncIds = if (isChecked) {
                            selectedSyncIds - eval.item.syncId
                        } else {
                            selectedSyncIds + eval.item.syncId
                        }
                        showNoneError = false
                    },
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = if (isChecked) {
                        toyaColors.pastelBlueCard
                    } else {
                        toyaColors.sheetSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedSyncIds = if (checked) {
                                    selectedSyncIds + eval.item.syncId
                                } else {
                                    selectedSyncIds - eval.item.syncId
                                }
                                showNoneError = false
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = eval.item.nama,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = PerawatanScheduler.formatStatusBadge(eval),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = IconixtoIcons.Linear.CheckCircle,
                            contentDescription = null,
                            tint = if (isChecked) toyaColors.success else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = catatan,
            onValueChange = { catatan = it.take(300) },
            label = { Text(stringResource(R.string.perawatan_batch_note_label)) },
            placeholder = { Text(stringResource(R.string.perawatan_batch_note_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_batch_catatan_perawatan")
        )

        if (showNoneError) {
            Text(
                text = stringResource(R.string.perawatan_batch_err_none_selected),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

private data class QuadStatusStyle(
    val accent: Color,
    val bg: Color,
    val fg: Color,
    val labelRes: Int
)
