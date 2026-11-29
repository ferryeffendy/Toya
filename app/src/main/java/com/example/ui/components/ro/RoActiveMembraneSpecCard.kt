package com.example.ui.components.ro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.specApplicationLabel
import com.example.ui.icons.*
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoActiveMembraneSpecCard(
    spec: RoMembraneInternetSpec,
    tdsBakuInput: String,
    cachedSpecs: List<RoMembraneInternetSpec>,
    isCompared: Boolean,
    compareCount: Int,
    onSelectRecommendedAlternative: (RoMembraneInternetSpec) -> Unit,
    onToggleCompare: () -> Unit,
    onEditOrDuplicate: () -> Unit,
    onCopiedSpec: () -> Unit
) {
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    var showFullDetails by remember(spec.id) { mutableStateOf(false) }

    val gpdDouble = spec.gpdPerUnit.toDouble()
    val stdLpm = RoMembraneCalculator.convertGpdToLpm(gpdDouble)
    val fillDuration19L = RoMembraneSpecLookupService.format19LFillDuration(gpdDouble) ?: "-"
    val parsedTdsBaku = RoMembraneCalculator.parseDecimalInput(tdsBakuInput, allowThousandsDot = true)

    val idealPermeateTds = remember(parsedTdsBaku, spec.nominalRejectionPercent) {
        parsedTdsBaku?.let {
            RoMembraneSpecLookupService.estimateIdealPermeateTdsPpm(it, spec.nominalRejectionPercent)
        }
    }
    val healthyTdsThreshold = remember(parsedTdsBaku, spec.id, spec.minRejectionPercent) {
        parsedTdsBaku?.let {
            RoMembraneSpecLookupService.estimateHealthyTdsThresholdPpm(it, spec)
        }
    }
    val isFeedTdsExceeded = parsedTdsBaku != null && parsedTdsBaku > spec.maxFeedTdsPpm
    val recommendedAlternative = remember(spec, parsedTdsBaku, cachedSpecs) {
        if (parsedTdsBaku != null && isFeedTdsExceeded) {
            RoMembraneSpecLookupService.recommendAlternativeForHighTds(spec, parsedTdsBaku, cachedSpecs)
        } else {
            null
        }
    }

    val isCustom = spec.isCustomLocal || spec.isFromInternet

    Surface(
        shape = RoundedCornerShape(ToyaRadius.xxl),
        color = toyaColors.pastelBlueCard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ro_active_spec")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isCustom) IconixtoIcons.Linear.AutoAwesome else IconixtoIcons.Linear.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${spec.brand} • ${spec.modelCode}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.onPastelCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(
                            if (isCustom) R.string.ro_calc_spec_badge_custom else R.string.ro_calc_spec_badge_catalog
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = specApplicationLabel(spec.applicationType),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_capacity,
                            RoMembraneCalculator.formatDecimalId(gpdDouble, 0),
                            RoMembraneCalculator.formatDecimalId(stdLpm, 2)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(R.string.ro_calc_spec_metric_19l_time, fillDuration19L),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (spec.activeAreaSqFt != null && spec.activeAreaSqFt > 0) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.surfaceContainerLowest
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ro_calc_spec_metric_active_area,
                                RoMembraneCalculator.formatDecimalId(spec.activeAreaSqFt.toDouble(), 0)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.ro_calc_spec_metric_psi_rejection,
                    spec.psiHint,
                    RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1),
                    RoMembraneCalculator.formatDecimalId(spec.minRejectionPercent, 1)
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(R.string.ro_calc_spec_metric_max_tds, spec.maxFeedTdsHint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = { showFullDetails = !showFullDetails },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_ro_spec_toggle_details")
            ) {
                Icon(
                    imageVector = if (showFullDetails) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (showFullDetails) {
                            R.string.ro_calc_spec_toggle_detail_less
                        } else {
                            R.string.ro_calc_spec_toggle_detail_more
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = showFullDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_test_condition,
                            spec.resolvedTestConditionSummary
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_salt_passage,
                            RoMembraneCalculator.formatDecimalId(spec.saltPassagePercent, 1)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_dimensions),
                            value = spec.dimensionsLabel,
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_spacer),
                            value = stringResource(R.string.ro_calc_spec_value_spacer, spec.feedSpacerMil),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_delta_psi),
                            value = stringResource(R.string.ro_calc_spec_value_delta_psi, spec.maxDeltaPsi),
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_recovery),
                            value = stringResource(
                                R.string.ro_calc_spec_value_recovery,
                                spec.testRecoveryPercent,
                                spec.maxRecoveryPercent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_sdi),
                            value = stringResource(R.string.ro_calc_spec_value_sdi, spec.maxFeedSdi),
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_chlorine),
                            value = stringResource(
                                R.string.ro_spec_chlorine_limit_fmt,
                                RoMembraneCalculator.formatDecimalId(spec.freeChlorineMaxPpm, 2)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_cip_limits,
                            spec.operatingPhRange,
                            spec.cipSafePhRange,
                            spec.cipMaxTempCelsius
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_operating_limits,
                            spec.maxOperatingPressurePsi,
                            RoMembraneCalculator.formatDecimalId(spec.freeChlorineMaxPpm, 2)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (spec.notes.isNotBlank()) {
                        Text(
                            text = spec.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pratinjau Target TDS Air Jadi Ideal & Batas Sehat berdasarkan Rejeksi Pabrikan
            if (parsedTdsBaku != null && parsedTdsBaku > 0.0 && idealPermeateTds != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelGreenCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ro_calc_spec_ideal_permeate_preview,
                                RoMembraneCalculator.formatDecimalId(parsedTdsBaku, 0),
                                RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1),
                                RoMembraneCalculator.formatDecimalId(idealPermeateTds, 1)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onSuccessContainer
                        )
                        if (healthyTdsThreshold != null) {
                            Text(
                                text = stringResource(
                                    R.string.ro_calc_spec_healthy_tds_threshold,
                                    RoMembraneCalculator.formatDecimalId(healthyTdsThreshold, 1),
                                    RoMembraneCalculator.formatDecimalId(spec.minRejectionPercent, 1)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onSuccessContainer.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }

            // Peringatan Kecocokan TDS Air Baku & Rekomendasi Seri Tahan TDS Tinggi
            if (isFeedTdsExceeded) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.WarningAmber,
                                contentDescription = null,
                                tint = toyaColors.onWarningContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.ro_calc_spec_feed_tds_warning,
                                    RoMembraneCalculator.formatDecimalId(parsedTdsBaku, 0),
                                    spec.displayTitle,
                                    RoMembraneCalculator.formatDecimalId(spec.maxFeedTdsPpm.toDouble(), 0)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.onWarningContainer
                            )
                        }
                        if (recommendedAlternative != null) {
                            TextButton(
                                onClick = { onSelectRecommendedAlternative(recommendedAlternative) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_ro_apply_high_tds_alternative")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.ro_calc_spec_feed_tds_rec_cta,
                                        recommendedAlternative.displayTitle,
                                        RoMembraneCalculator.formatDecimalId(
                                            recommendedAlternative.maxFeedTdsPpm.toDouble(),
                                            0
                                        )
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Aksi cepat datasheet aktif: Salin, Bandingkan, Ubah/Duplikat
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val summary = RoMembraneSpecLookupService.formatSpecSummaryText(spec)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("ro_membrane_spec", summary))
                        onCopiedSpec()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_copy")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_spec_btn_copy),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                FilledTonalButton(
                    onClick = onToggleCompare,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_compare")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val label = if (isCompared) {
                        stringResource(R.string.ro_calc_spec_btn_compared_count_fmt, compareCount)
                    } else {
                        stringResource(R.string.ro_calc_spec_btn_compare)
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                FilledTonalButton(
                    onClick = onEditOrDuplicate,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_edit_duplicate")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_spec_btn_duplicate_edit),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
internal fun SpecKeyValueTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = MaterialTheme.toyaColors.surfaceContainerLowest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun roCategoryDisplayName(category: RoMembraneCategory): String {
    return when (category) {
        RoMembraneCategory.SIZE_4040 -> stringResource(R.string.ro_calc_size_4040)
        RoMembraneCategory.SIZE_4021 -> stringResource(R.string.ro_calc_size_4021)
        RoMembraneCategory.SIZE_8040 -> stringResource(R.string.ro_calc_size_8040)
        RoMembraneCategory.RUMAHAN -> stringResource(R.string.ro_calc_size_rumahan)
    }
}
