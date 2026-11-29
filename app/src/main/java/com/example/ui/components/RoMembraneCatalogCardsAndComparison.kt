package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ui.icons.*
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RoComparisonMetric
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoSpecComparisonWinner

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CatalogSpecItemCard(
    spec: RoMembraneInternetSpec,
    isActive: Boolean,
    isCompared: Boolean,
    onUse: () -> Unit,
    onToggleCompare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val fill19L = RoMembraneSpecLookupService.format19LFillDuration(spec.gpdPerUnit.toDouble()) ?: "-"
    Surface(
        shape = RoundedCornerShape(ToyaRadius.xxl),
        color = if (isActive) {
            toyaColors.pastelBlueCard
        } else {
            toyaColors.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_catalog_spec_${spec.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${spec.brand} • ${spec.modelCode}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${specCategoryLabel(spec.category)} • ${specApplicationLabel(spec.applicationType)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (spec.isCustomLocal || spec.isFromInternet) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.infoContainer
                    ) {
                        Text(
                            text = stringResource(R.string.ro_calc_spec_badge_custom),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onInfoContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CatalogChipBadge(
                    text = stringResource(
                        R.string.ro_catalog_chip_gpd_19l_fmt,
                        RoMembraneCalculator.formatDecimalId(spec.gpdPerUnit.toDouble(), 0),
                        fill19L
                    )
                )
                CatalogChipBadge(text = spec.psiHint)
                CatalogChipBadge(
                    text = stringResource(
                        R.string.ro_catalog_chip_tds_fmt,
                        RoMembraneCalculator.formatDecimalId(spec.maxFeedTdsPpm.toDouble(), 0)
                    )
                )
                CatalogChipBadge(
                    text = stringResource(
                        R.string.ro_catalog_chip_rej_fmt,
                        RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1)
                    )
                )
                CatalogChipBadge(
                    text = stringResource(R.string.ro_catalog_chip_spacer_fmt, spec.feedSpacerMil)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onUse,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_catalog_use_${spec.id}")
                ) {
                    if (isActive) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = stringResource(
                            if (isActive) R.string.ro_catalog_btn_active_spec else R.string.ro_catalog_btn_use_spec
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                FilledTonalButton(
                    onClick = onToggleCompare,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isCompared) toyaColors.pastelGreenCard else toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_catalog_compare_${spec.id}")
                ) {
                    Text(
                        text = stringResource(
                            if (isCompared) R.string.ro_catalog_btn_compare_remove else R.string.ro_catalog_btn_compare_add
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_catalog_edit_${spec.id}")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Edit,
                        contentDescription = stringResource(R.string.ro_catalog_btn_edit_custom),
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (spec.isCustomLocal || spec.isFromInternet) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_catalog_delete_${spec.id}")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Delete,
                            contentDescription = stringResource(R.string.ro_catalog_btn_delete_custom),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatalogChipBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = MaterialTheme.toyaColors.surfaceContainerLowest
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun CompareHeaderSpecCard(
    spec: RoMembraneInternetSpec,
    isActive: Boolean,
    onUse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.xl),
        color = toyaColors.pastelBlueCard,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = spec.brand,
                style = MaterialTheme.typography.labelSmall,
                color = toyaColors.onPastelCardMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.modelCode,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = toyaColors.onPastelCard,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FilledTonalButton(
                onClick = onUse,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toyaColors.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_catalog_compare_use_${spec.id}")
            ) {
                Text(
                    text = stringResource(
                        if (isActive) R.string.ro_catalog_btn_active_spec else R.string.ro_catalog_btn_use_spec
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun ComparisonMetricRowCard(
    metricLabel: String,
    leftValue: String,
    rightValue: String,
    winner: RoSpecComparisonWinner
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.xl),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = metricLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (winner == RoSpecComparisonWinner.LEFT) {
                        toyaColors.successContainer
                    } else {
                        toyaColors.softInputSurface
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = leftValue,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (winner == RoSpecComparisonWinner.LEFT) FontWeight.Bold else FontWeight.Medium,
                        color = if (winner == RoSpecComparisonWinner.LEFT) {
                            toyaColors.onSuccessContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (winner == RoSpecComparisonWinner.RIGHT) {
                        toyaColors.successContainer
                    } else {
                        toyaColors.softInputSurface
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = rightValue,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (winner == RoSpecComparisonWinner.RIGHT) FontWeight.Bold else FontWeight.Medium,
                        color = if (winner == RoSpecComparisonWinner.RIGHT) {
                            toyaColors.onSuccessContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun comparisonMetricLabel(metric: RoComparisonMetric): String {
    return when (metric) {
        RoComparisonMetric.CATEGORY -> stringResource(R.string.ro_catalog_compare_metric_category)
        RoComparisonMetric.APPLICATION -> stringResource(R.string.ro_custom_field_app_type)
        RoComparisonMetric.GPD -> stringResource(R.string.ro_catalog_compare_metric_gpd)
        RoComparisonMetric.LPM_AND_19L -> stringResource(R.string.ro_catalog_compare_metric_lpm)
        RoComparisonMetric.TEST_PRESSURE -> stringResource(R.string.ro_catalog_compare_metric_test_psi)
        RoComparisonMetric.MAX_PRESSURE -> stringResource(R.string.ro_catalog_compare_metric_max_psi)
        RoComparisonMetric.MAX_FEED_TDS -> stringResource(R.string.ro_catalog_compare_metric_max_tds)
        RoComparisonMetric.NOMINAL_REJECTION -> stringResource(R.string.ro_catalog_compare_metric_nom_rej)
        RoComparisonMetric.MIN_REJECTION -> stringResource(R.string.ro_catalog_compare_metric_min_rej)
        RoComparisonMetric.ACTIVE_AREA -> stringResource(R.string.ro_catalog_compare_metric_area)
        RoComparisonMetric.TEST_RECOVERY -> stringResource(R.string.ro_catalog_compare_metric_recovery)
        RoComparisonMetric.MAX_DELTA_PSI -> stringResource(R.string.ro_catalog_compare_metric_delta_psi)
        RoComparisonMetric.FEED_SPACER -> stringResource(R.string.ro_calc_spec_label_spacer)
        RoComparisonMetric.CIP_PH_RANGE -> stringResource(R.string.ro_custom_field_cip_ph)
        RoComparisonMetric.CIP_MAX_TEMP -> stringResource(R.string.ro_catalog_compare_metric_cip_temp)
        RoComparisonMetric.DIMENSIONS -> stringResource(R.string.ro_catalog_compare_metric_dims)
    }
}

@Composable
fun specCategoryLabel(category: RoMembraneCategory): String {
    return when (category) {
        RoMembraneCategory.SIZE_4040 -> stringResource(R.string.ro_calc_size_4040)
        RoMembraneCategory.SIZE_4021 -> stringResource(R.string.ro_calc_size_4021)
        RoMembraneCategory.SIZE_8040 -> stringResource(R.string.ro_calc_size_8040)
        RoMembraneCategory.RUMAHAN -> stringResource(R.string.ro_calc_size_rumahan)
    }
}

@Composable
fun specApplicationLabel(applicationType: RoMembraneApplicationType): String {
    return when (applicationType) {
        RoMembraneApplicationType.ULTRA_LOW_PRESSURE -> stringResource(R.string.ro_calc_spec_app_ulp)
        RoMembraneApplicationType.BRACKISH -> stringResource(R.string.ro_calc_spec_app_brackish)
        RoMembraneApplicationType.FOULING_RESISTANT -> stringResource(R.string.ro_calc_spec_app_fr)
        RoMembraneApplicationType.SEAWATER -> stringResource(R.string.ro_calc_spec_app_seawater)
        RoMembraneApplicationType.RESIDENTIAL -> stringResource(R.string.ro_calc_size_rumahan)
    }
}
