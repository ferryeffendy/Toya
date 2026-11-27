package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.CipCleaningMode

/**
 * Infografis alur sirkulasi & perendaman CIP 4 tahap beserta timeline proporsi waktu siklus.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CipProcessInfographicCard(
    activeMode: CipCleaningMode,
    effectiveMaxTempCelsius: Int = activeMode.maxTemperatureCelsius,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val stepColors = listOf(
        toyaColors.info,
        MaterialTheme.colorScheme.primary,
        toyaColors.warning,
        toyaColors.success
    )
    val stepOnColors = listOf(
        toyaColors.onInfo,
        MaterialTheme.colorScheme.onPrimary,
        toyaColors.onWarning,
        toyaColors.onSuccess
    )

    val steps = listOf(
        CipStepData(
            number = 1,
            title = stringResource(R.string.cip_infographic_step1_title),
            badge1 = stringResource(R.string.cip_infographic_step1_badge_temp, effectiveMaxTempCelsius),
            badge2 = stringResource(R.string.cip_infographic_step1_badge_ph, activeMode.targetPhRange),
            desc = stringResource(R.string.cip_infographic_step1_desc),
            accent = stepColors[0],
            onAccent = stepOnColors[0]
        ),
        CipStepData(
            number = 2,
            title = stringResource(R.string.cip_infographic_step2_title),
            badge1 = stringResource(R.string.cip_infographic_step2_badge_time),
            badge2 = stringResource(R.string.cip_infographic_step2_badge_state),
            desc = stringResource(R.string.cip_infographic_step2_desc),
            accent = stepColors[1],
            onAccent = stepOnColors[1]
        ),
        CipStepData(
            number = 3,
            title = stringResource(R.string.cip_infographic_step3_title),
            badge1 = stringResource(R.string.cip_infographic_step3_badge_time),
            badge2 = stringResource(R.string.cip_infographic_step3_badge_state),
            desc = stringResource(R.string.cip_infographic_step3_desc),
            accent = stepColors[2],
            onAccent = stepOnColors[2]
        ),
        CipStepData(
            number = 4,
            title = stringResource(R.string.cip_infographic_step4_title),
            badge1 = stringResource(R.string.cip_infographic_step4_badge_time),
            badge2 = stringResource(R.string.cip_infographic_step4_badge_state),
            desc = stringResource(R.string.cip_infographic_step4_desc),
            accent = stepColors[3],
            onAccent = stepOnColors[3]
        )
    )

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_cip_infographic")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToyaIconBadge(
                    containerColor = toyaColors.pastelBlueCard,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    size = 38.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cip_infographic_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.cip_infographic_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Proportional Timeline Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.cip_infographic_timeline_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(modifier = Modifier.weight(0.12f).height(10.dp).background(stepColors[0]))
                    Box(modifier = Modifier.weight(0.28f).height(10.dp).background(stepColors[1]))
                    Box(modifier = Modifier.weight(0.45f).height(10.dp).background(stepColors[2]))
                    Box(modifier = Modifier.weight(0.15f).height(10.dp).background(stepColors[3]))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val phaseLabels = listOf(
                        R.string.cip_infographic_phase_mix to stepColors[0],
                        R.string.cip_infographic_phase_circulate to stepColors[1],
                        R.string.cip_infographic_phase_soak to stepColors[2],
                        R.string.cip_infographic_phase_flush to stepColors[3]
                    )
                    phaseLabels.forEach { (resId, color) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = stringResource(resId),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            steps.forEach { step ->
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = step.accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, step.accent.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(step.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step.number.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = step.onAccent
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = toyaColors.surfaceContainerLowest
                                ) {
                                    Text(
                                        text = step.badge1,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = step.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = toyaColors.surfaceContainerLowest
                                ) {
                                    Text(
                                        text = step.badge2,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = step.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu panduan prosedur & keselamatan bahan kimia CIP yang dapat dibuka-tutup.
 */
@Composable
fun CipSafetyGuideCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = MaterialTheme.toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_cip_safety_guide")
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 34.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.cip_calc_guide_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GuideBullet(
                        title = stringResource(R.string.cip_calc_guide_duration_title),
                        body = stringResource(R.string.cip_calc_guide_duration)
                    )
                    GuideBullet(
                        title = stringResource(R.string.cip_calc_guide_dissolve_title),
                        body = stringResource(R.string.cip_calc_guide_dissolve)
                    )
                    GuideBullet(
                        title = stringResource(R.string.cip_calc_guide_sequence_title),
                        body = stringResource(R.string.cip_calc_guide_sequence)
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.cip_calc_guide_prohibited_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = stringResource(R.string.cip_calc_guide_prohibited),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                    GuideBullet(
                        title = stringResource(R.string.cip_calc_guide_specialty_rec_title),
                        body = stringResource(R.string.cip_calc_guide_specialty_rec)
                    )
                    Text(
                        text = stringResource(R.string.cip_calc_guide_footer_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideBullet(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class CipStepData(
    val number: Int,
    val title: String,
    val badge1: String,
    val badge2: String,
    val desc: String,
    val accent: Color,
    val onAccent: Color
)
