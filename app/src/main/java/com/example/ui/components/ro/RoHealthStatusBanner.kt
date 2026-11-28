package com.example.ui.components.ro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.R
import com.example.data.entity.PerawatanLog
import com.example.ui.components.PerawatanVisualArcGauge
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneStatus

/**
 * Kartu banner ringkasan kesehatan membran RO (Stateless):
 * Menampilkan judul & gauge busur rejeksi garam visual, normalisasi debit,
 * serta status peringatan ambang batas CIP dari hasil diagnosis aktif, diikuti log cek terakhir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoHealthStatusBanner(
    result: RoMembraneResult?,
    latestMembraneCheckLog: PerawatanLog?,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Utama Pure Azure + Gelombang Lembut + Gauge Rejeksi Visual
        Surface(
            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_ro_health_status_banner")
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (result != null) {
                        val gaugeAccent = when (result.status) {
                            RoMembraneStatus.SEHAT -> toyaColors.success
                            RoMembraneStatus.WASPADA -> toyaColors.warning
                            RoMembraneStatus.KRITIS -> MaterialTheme.colorScheme.error
                        }
                        PerawatanVisualArcGauge(
                            progress = (result.rejectionPercent / 100.0).toFloat().coerceIn(0f, 1f),
                            centerValueText = FormatUtils.formatPercent(result.rejectionPercent, 0),
                            captionText = stringResource(R.string.ro_wizard_gauge_rejection_caption),
                            accentColor = gaugeAccent,
                            trackColor = toyaColors.surfaceContainerHigh,
                            size = 66.dp,
                            strokeWidth = 6.dp,
                            modifier = Modifier.testTag("gauge_ro_membrane_rejection")
                        )
                    } else {
                        ToyaIconBadge(
                            containerColor = toyaColors.pastelBlueCard,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                            size = 44.dp,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.SpeedGauge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ro_calc_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.ro_calc_brand_type_section_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Ringkasan cepat status rejeksi garam, normalisasi debit, dan peringatan CIP
                if (result != null) {
                    val statusContainer = when (result.status) {
                        RoMembraneStatus.SEHAT -> toyaColors.successContainer
                        RoMembraneStatus.WASPADA -> toyaColors.warningContainer
                        RoMembraneStatus.KRITIS -> MaterialTheme.colorScheme.errorContainer
                    }
                    val statusContent = when (result.status) {
                        RoMembraneStatus.SEHAT -> toyaColors.onSuccessContainer
                        RoMembraneStatus.WASPADA -> toyaColors.onWarningContainer
                        RoMembraneStatus.KRITIS -> MaterialTheme.colorScheme.onErrorContainer
                    }
                    val statusIcon = when (result.status) {
                        RoMembraneStatus.SEHAT -> IconixtoIcons.Linear.CheckCircle
                        RoMembraneStatus.WASPADA -> IconixtoIcons.Linear.WarningAmber
                        RoMembraneStatus.KRITIS -> IconixtoIcons.Linear.ErrorOutline
                    }
                    val statusLabel = when (result.status) {
                        RoMembraneStatus.SEHAT -> stringResource(R.string.ro_calc_status_sehat)
                        RoMembraneStatus.WASPADA -> stringResource(R.string.ro_calc_status_waspada)
                        RoMembraneStatus.KRITIS -> stringResource(R.string.ro_calc_status_kritis)
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Pill Status Ambang CIP
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = statusContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusContent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusContent
                                )
                            }
                        }

                        // Pill Persentase Rejeksi Garam
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.pastelBlueCard
                        ) {
                            Text(
                                text = "${stringResource(R.string.ro_calc_metric_rejection)}: ${FormatUtils.formatPercent(result.rejectionPercent, 1)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onPastelCard,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        // Pill Normalisasi Debit / Flow Drop (jika dihitung)
                        if (result.flowDropPercent != null) {
                            val flowLabel = if (result.isFlowNormalized && result.correctedStandardFlowLpm != null && result.actualFlowLpm != null) {
                                stringResource(
                                    R.string.ro_calc_result_flow_normalized_pair,
                                    RoMembraneCalculator.formatDecimalId(result.correctedStandardFlowLpm, 2),
                                    RoMembraneCalculator.formatDecimalId(result.actualFlowLpm, 2)
                                )
                            } else {
                                "${stringResource(R.string.ro_calc_metric_flow_drop)}: ${FormatUtils.formatPercent(result.flowDropPercent, 1)}"
                            }
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = flowLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ringkasan Riwayat Cek Membran Terakhir (ringkas Bento)
        RoLastCheckSummaryCard(latestLog = latestMembraneCheckLog)
    }
}

@Composable
private fun RoLastCheckSummaryCard(latestLog: PerawatanLog?) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ro_last_check")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.ro_calc_last_check_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (latestLog != null) {
                    Text(
                        text = "• " + stringResource(
                            R.string.ro_calc_last_check_date,
                            FormatUtils.formatDateUi(latestLog.tanggalSelesai)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = latestLog?.catatan?.ifBlank { "-" }
                    ?: stringResource(R.string.ro_calc_last_check_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Kartu panduan ambang batas diagnosis & peringatan CIP yang dapat dibuka-tutup (Stateless).
 */
@Composable
fun RoThresholdGuideCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_ro_threshold_guide")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.ro_calc_guide_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.ro_calc_guide_green),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.success
                    )
                    Text(
                        text = stringResource(R.string.ro_calc_guide_yellow),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.warning
                    )
                    Text(
                        text = stringResource(R.string.ro_calc_guide_red),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
