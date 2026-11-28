package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.RoDiagnosisCause
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneStatus
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Kartu hasil diagnosis kesehatan membran RO dengan metrik Rejeksi TDS, Penurunan Flow,
 * peringatan spesifikasi, tombol salin hasil, simpan ke Riwayat, serta pintasan ke Kalkulator CIP.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoMembraneResultCard(
    result: RoMembraneResult,
    isSavedToHistory: Boolean,
    onSaveToHistory: (namaPerawatan: String, statusLabel: String, diagnosisText: String, linkToSchedule: Boolean) -> Unit,
    onOpenCip: (RoMembraneResult) -> Unit,
    onCopiedResult: () -> Unit,
    linkedCekTdsSchedule: com.example.data.entity.PerawatanItem? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    var linkToSchedule by remember(linkedCekTdsSchedule?.syncId, isSavedToHistory) {
        mutableStateOf(linkedCekTdsSchedule != null)
    }

    val (accentColor, containerColor, onContainerColor, statusIcon) = when (result.status) {
        RoMembraneStatus.SEHAT -> QuadrupleColors(
            toyaColors.success,
            toyaColors.successContainer,
            toyaColors.onSuccessContainer,
            IconixtoIcons.Linear.CheckCircle
        )
        RoMembraneStatus.WASPADA -> QuadrupleColors(
            toyaColors.warning,
            toyaColors.warningContainer,
            toyaColors.onWarningContainer,
            IconixtoIcons.Linear.WarningAmber
        )
        RoMembraneStatus.KRITIS -> QuadrupleColors(
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            IconixtoIcons.Linear.ErrorOutline
        )
    }

    val tdsAccentColor = when (result.tdsStatus) {
        RoMembraneStatus.SEHAT -> toyaColors.success
        RoMembraneStatus.WASPADA -> toyaColors.warning
        RoMembraneStatus.KRITIS -> MaterialTheme.colorScheme.error
    }

    val flowAccentColor = when (result.flowStatus ?: result.status) {
        RoMembraneStatus.SEHAT -> toyaColors.success
        RoMembraneStatus.WASPADA -> toyaColors.warning
        RoMembraneStatus.KRITIS -> MaterialTheme.colorScheme.error
    }

    val statusLabel = when (result.status) {
        RoMembraneStatus.SEHAT -> stringResource(R.string.ro_calc_status_sehat)
        RoMembraneStatus.WASPADA -> stringResource(R.string.ro_calc_status_waspada)
        RoMembraneStatus.KRITIS -> stringResource(R.string.ro_calc_status_kritis)
    }

    val diagnosisText = when (result.status) {
        RoMembraneStatus.SEHAT -> stringResource(R.string.ro_calc_diag_sehat)
        RoMembraneStatus.WASPADA -> when (result.diagnosisCause) {
            RoDiagnosisCause.FLOW_DEGRADED -> stringResource(R.string.ro_calc_diag_waspada_flow)
            RoDiagnosisCause.TDS_DEGRADED -> stringResource(R.string.ro_calc_diag_waspada_tds)
            RoDiagnosisCause.BOTH_DEGRADED -> stringResource(R.string.ro_calc_diag_waspada_both)
            RoDiagnosisCause.OPTIMAL -> stringResource(R.string.ro_calc_diag_waspada)
        }
        RoMembraneStatus.KRITIS -> when (result.diagnosisCause) {
            RoDiagnosisCause.FLOW_DEGRADED -> stringResource(R.string.ro_calc_diag_kritis_flow)
            RoDiagnosisCause.TDS_DEGRADED -> stringResource(R.string.ro_calc_diag_kritis_tds)
            RoDiagnosisCause.BOTH_DEGRADED -> stringResource(R.string.ro_calc_diag_kritis_both)
            RoDiagnosisCause.OPTIMAL -> stringResource(R.string.ro_calc_diag_kritis)
        }
    }

    val logName = stringResource(R.string.ro_calc_banner_title)

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_ro_diagnosis_result")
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
                Text(
                    text = stringResource(R.string.ro_calc_result_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = containerColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = onContainerColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = onContainerColor
                        )
                    }
                }
            }

            Text(
                text = diagnosisText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ro_calc_metric_rejection),
                            style = MaterialTheme.typography.labelSmall,
                            color = toyaColors.onPastelCardMuted
                        )
                        Text(
                            text = FormatUtils.formatPercent(result.rejectionPercent, 1),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = tdsAccentColor
                        )
                        Text(
                            text = stringResource(
                                R.string.ro_calc_result_tds_pair,
                                RoMembraneCalculator.formatDecimalId(result.tdsBakuPpm, 1),
                                RoMembraneCalculator.formatDecimalId(result.tdsJadiPpm, 1)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = toyaColors.onPastelCardMuted
                        )
                        if (result.nominalRejectionPercent != null && result.minRejectionPercent != null) {
                            Text(
                                text = stringResource(
                                    R.string.ro_calc_result_datasheet_rejection,
                                    RoMembraneCalculator.formatDecimalId(result.nominalRejectionPercent, 1),
                                    RoMembraneCalculator.formatDecimalId(result.minRejectionPercent, 1)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onPastelCardMuted
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ro_calc_metric_flow_drop),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val dropPct = result.flowDropPercent
                        val stdLpm = result.standardFlowLpm
                        val refLpm = result.correctedStandardFlowLpm ?: stdLpm
                        val actualLpm = result.actualFlowLpm
                        if (dropPct != null && refLpm != null && actualLpm != null) {
                            Text(
                                text = FormatUtils.formatPercent(dropPct, 1),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = flowAccentColor
                            )
                            Text(
                                text = stringResource(
                                    if (result.isFlowNormalized) {
                                        R.string.ro_calc_result_flow_normalized_pair
                                    } else {
                                        R.string.ro_calc_result_flow_pair
                                    },
                                    RoMembraneCalculator.formatDecimalId(refLpm, 2),
                                    RoMembraneCalculator.formatDecimalId(actualLpm, 2)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "-",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = ToyaNumericFontFamily
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.ro_calc_metric_flow_ignored),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (result.totalGpd != null && result.presetTypeName != null) {
                Text(
                    text = stringResource(
                        R.string.ro_calc_result_config_summary,
                        result.parallelCount,
                        result.presetTypeName,
                        RoMembraneCalculator.formatDecimalId(result.totalGpd, 0)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (result.isFlowNormalized && result.standardFlowLpm != null && result.correctedStandardFlowLpm != null) {
                val psiDisplay = result.actualOperatingPsi?.let {
                    RoMembraneCalculator.formatDecimalId(it, 0)
                } ?: "-"
                val tempDisplay = RoMembraneCalculator.formatDecimalId(result.feedTempCelsius ?: 25.0, 1)
                val tcfDisplay = RoMembraneCalculator.formatDecimalId(result.temperatureCorrectionFactor ?: 1.0, 2)
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_flow_normalized")
                ) {
                    Text(
                        text = stringResource(
                            if (result.isNormalizedFlowCapped) {
                                R.string.ro_calc_result_flow_norm_detail_capped
                            } else {
                                R.string.ro_calc_result_flow_norm_detail
                            },
                            RoMembraneCalculator.formatDecimalId(result.standardFlowLpm, 2),
                            RoMembraneCalculator.formatDecimalId(result.correctedStandardFlowLpm, 2),
                            psiDisplay,
                            tempDisplay,
                            tcfDisplay
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = toyaColors.onPastelCard,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isFeedTdsAbovePresetLimit && result.presetMaxFeedTdsPpm != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_warning_feed_tds_limit,
                            RoMembraneCalculator.formatDecimalId(result.tdsBakuPpm, 0),
                            result.presetTypeName ?: "",
                            RoMembraneCalculator.formatDecimalId(result.presetMaxFeedTdsPpm.toDouble(), 0)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.onWarningContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isFeedTempAboveSpecLimit && result.specMaxTempCelsius != null && result.feedTempCelsius != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_feed_temp_limit")
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_warning_feed_temp_limit,
                            RoMembraneCalculator.formatDecimalId(result.feedTempCelsius, 1),
                            result.presetTypeName ?: "",
                            result.specMaxTempCelsius
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isOperatingPsiAboveSpecLimit && result.specMaxOperatingPsi != null && result.actualOperatingPsi != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_operating_psi_limit")
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_warning_operating_psi_limit,
                            RoMembraneCalculator.formatDecimalId(result.actualOperatingPsi, 0),
                            result.presetTypeName ?: "",
                            RoMembraneCalculator.formatDecimalId(result.specMaxOperatingPsi.toDouble(), 0)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isOperatingPsiBelowOsmotic && result.actualOperatingPsi != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_operating_psi_below_osmotic")
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_warning_operating_psi_below_osmotic,
                            RoMembraneCalculator.formatDecimalId(result.actualOperatingPsi, 0)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.onWarningContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isTdsJadiHigherThanBaku) {
                Text(
                    text = stringResource(R.string.ro_calc_note_tds_inverted),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (result.isFlowAbnormallyHigh) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_flow_abnormally_high")
                ) {
                    Text(
                        text = stringResource(R.string.ro_calc_warning_flow_abnormally_high),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.onWarningContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (result.isFlowAboveStandard) {
                Text(
                    text = stringResource(R.string.ro_calc_note_flow_above),
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.success
                )
            } else if (result.isWithinManufacturerTolerance && result.flowDropPercent != null && result.flowDropPercent > 0.0) {
                Text(
                    text = stringResource(R.string.ro_calc_note_flow_tolerance),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (linkedCekTdsSchedule != null && !isSavedToHistory) {
                val previewNextDue = remember(linkedCekTdsSchedule.intervalHari) {
                    com.example.util.PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = System.currentTimeMillis(),
                        intervalHari = linkedCekTdsSchedule.intervalHari
                    )
                }
                Surface(
                    onClick = { linkToSchedule = !linkToSchedule },
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = if (linkToSchedule) toyaColors.pastelBlueCard else toyaColors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_link_ro_to_tds_schedule")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = linkToSchedule,
                            onCheckedChange = { linkToSchedule = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.perawatan_link_tds_schedule_title,
                                    linkedCekTdsSchedule.nama
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.perawatan_link_tds_schedule_preview,
                                    FormatUtils.formatDateUi(previewNextDue)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onSaveToHistory(logName, statusLabel, diagnosisText, linkToSchedule) },
                    enabled = !isSavedToHistory,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_save_ro_history")
                ) {
                    Icon(
                        imageVector = if (isSavedToHistory) IconixtoIcons.Linear.BookmarkAdded else IconixtoIcons.Linear.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isSavedToHistory) R.string.ro_calc_btn_saved_history else R.string.ro_calc_btn_save_history
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val copyText = RoMembraneCalculator.buildHistoryNote(
                            result = result,
                            statusLabel = statusLabel,
                            diagnosisText = diagnosisText
                        )
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText(logName, copyText))
                        onCopiedResult()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_copy_ro_result")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_btn_copy_result),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            FilledTonalButton(
                onClick = { onOpenCip(result) },
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toyaColors.pastelGreenCard,
                    contentColor = toyaColors.onPastelCard
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_open_cip_shortcut")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.CleaningServices,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ro_calc_btn_open_cip_shortcut),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private class StopwatchTimerHolder {
    var isRunning by mutableStateOf(false)
    var elapsedMillis by mutableLongStateOf(0L)
}

/**
 * Dialog konversi Stopwatch ke LPM dilengkapi Stopwatch Langsung (Mulai / Berhenti / Ulang)
 * dan preset wadah cepat (1 L, 5 L, 19 L Galon).
 *
 * State detak timer (`elapsedMillis`) diisolasi di [StopwatchLiveTimerCard] dan
 * [StopwatchLiveSecondsAndPreview] sehingga pembaruan waktu tidak merekomposisi
 * chip preset volume, kolom volume, judul dialog, ataupun form input utama di belakangnya.
 */
@Composable
fun StopwatchToLpmDialog(
    onDismiss: () -> Unit,
    onApplyLpm: (String) -> Unit
) {
    val timerHolder = remember { StopwatchTimerHolder() }
    var volumeInput by remember { mutableStateOf("19") }
    var manualSecondsInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    AlertDialog(
        onDismissRequest = {
            timerHolder.isRunning = false
            onDismiss()
        },
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.ro_calc_stopwatch_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Scope 1 Terisolasi: Stopwatch Live & ticker coroutine
                StopwatchLiveTimerCard(
                    timerHolder = timerHolder,
                    onStoppedWithSeconds = { formattedSecs ->
                        manualSecondsInput = formattedSecs
                        showError = false
                    },
                    onReset = {
                        manualSecondsInput = ""
                        showError = false
                    }
                )

                // Kontrol Volume Wadah (tidak membaca elapsedMillis -> bebas rekomposisi saat timer berjalan)
                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_preset_volume),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickVols = remember {
                        listOf(
                            "1" to R.string.ro_calc_stopwatch_vol_1,
                            "5" to R.string.ro_calc_stopwatch_vol_5,
                            "19" to R.string.ro_calc_stopwatch_vol_19
                        )
                    }
                    quickVols.forEach { (valStr, labelRes) ->
                        ToyaFilterPill(
                            label = stringResource(labelRes),
                            selected = volumeInput.trim() == valStr,
                            onClick = {
                                volumeInput = valStr
                                showError = false
                            },
                            modifier = Modifier.testTag("chip_stopwatch_vol_$valStr")
                        )
                    }
                }

                OutlinedTextField(
                    value = volumeInput,
                    onValueChange = {
                        volumeInput = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.ro_calc_stopwatch_volume_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_stopwatch_volume")
                )

                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_or_manual),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Scope 2 Terisolasi: Input detik & pratinjau LPM yang membaca timer saat aktif
                StopwatchLiveSecondsAndPreview(
                    timerHolder = timerHolder,
                    volumeInput = volumeInput,
                    manualSecondsInput = manualSecondsInput,
                    onManualSecondsChange = {
                        manualSecondsInput = it
                        showError = false
                    }
                )

                if (showError) {
                    Text(
                        text = stringResource(R.string.ro_calc_stopwatch_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedVolume = RoMembraneCalculator.parseDecimalInput(volumeInput)
                    val activeSecondsText = if (timerHolder.isRunning || (manualSecondsInput.isBlank() && timerHolder.elapsedMillis > 0L)) {
                        RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
                    } else {
                        manualSecondsInput
                    }
                    val parsedSeconds = RoMembraneCalculator.parseDecimalInput(
                        activeSecondsText,
                        allowThousandsDot = true
                    )
                    val computedLpm = if (parsedVolume != null && parsedSeconds != null) {
                        RoMembraneCalculator.calculateFlowLpmFromStopwatch(parsedVolume, parsedSeconds)
                    } else {
                        null
                    }
                    if (computedLpm != null) {
                        timerHolder.isRunning = false
                        onApplyLpm(RoMembraneCalculator.formatPlainDecimalId(computedLpm, 2))
                    } else {
                        showError = true
                    }
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_stopwatch_apply")
            ) {
                Text(stringResource(R.string.ro_calc_stopwatch_apply))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    timerHolder.isRunning = false
                    onDismiss()
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun StopwatchLiveTimerCard(
    timerHolder: StopwatchTimerHolder,
    onStoppedWithSeconds: (String) -> Unit,
    onReset: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val isRunning = timerHolder.isRunning

    LaunchedEffect(isRunning) {
        if (isRunning) {
            var lastTickMillis = System.currentTimeMillis()
            while (timerHolder.isRunning) {
                delay(100L)
                val now = System.currentTimeMillis()
                timerHolder.elapsedMillis += (now - lastTickMillis).coerceAtLeast(0L)
                lastTickMillis = now
            }
        }
    }

    val elapsedMillis = timerHolder.elapsedMillis
    val minutesPart = (elapsedMillis / 60000L).toInt()
    val secondsPart = ((elapsedMillis % 60000L) / 1000.0)
    val timerDisplay = String.format(Locale.forLanguageTag("id-ID"), "%02d:%04.1f", minutesPart, secondsPart)

    Surface(
        shape = RoundedCornerShape(ToyaRadius.xl),
        color = toyaColors.pastelBlueCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.ro_calc_stopwatch_live_title),
                style = MaterialTheme.typography.labelMedium,
                color = toyaColors.onPastelCardMuted
            )
            Text(
                text = timerDisplay,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val nextRunning = !timerHolder.isRunning
                        timerHolder.isRunning = nextRunning
                        if (!nextRunning && timerHolder.elapsedMillis > 0L) {
                            onStoppedWithSeconds(
                                RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
                            )
                        }
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        contentColor = if (isRunning) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_stopwatch_toggle")
                ) {
                    Icon(
                        imageVector = if (isRunning) IconixtoIcons.Linear.Stop else IconixtoIcons.Linear.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isRunning) R.string.ro_calc_stopwatch_stop else R.string.ro_calc_stopwatch_start
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        timerHolder.isRunning = false
                        timerHolder.elapsedMillis = 0L
                        onReset()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_stopwatch_reset")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Refresh,
                        contentDescription = stringResource(R.string.ro_calc_stopwatch_reset),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StopwatchLiveSecondsAndPreview(
    timerHolder: StopwatchTimerHolder,
    volumeInput: String,
    manualSecondsInput: String,
    onManualSecondsChange: (String) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    val displayedSeconds = if (timerHolder.isRunning) {
        RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
    } else {
        manualSecondsInput
    }
    val parsedVolume = RoMembraneCalculator.parseDecimalInput(volumeInput)
    val parsedSeconds = RoMembraneCalculator.parseDecimalInput(displayedSeconds, allowThousandsDot = true)
    val computedLpm = if (parsedVolume != null && parsedSeconds != null) {
        RoMembraneCalculator.calculateFlowLpmFromStopwatch(parsedVolume, parsedSeconds)
    } else {
        null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = displayedSeconds,
            onValueChange = {
                if (!timerHolder.isRunning) {
                    onManualSecondsChange(it)
                }
            },
            label = { Text(stringResource(R.string.ro_calc_stopwatch_seconds_label)) },
            placeholder = { Text(stringResource(R.string.ro_calc_operating_psi_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = softFieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_stopwatch_seconds")
        )

        if (computedLpm != null) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.successContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        R.string.ro_calc_stopwatch_preview,
                        RoMembraneCalculator.formatDecimalId(computedLpm, 2)
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.onSuccessContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

private data class QuadrupleColors<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
