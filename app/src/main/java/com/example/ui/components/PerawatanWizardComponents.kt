package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors

/**
 * Gauge busur visual beresolusi tinggi dengan animasi sweep, halo track lembut,
 * serta angka tabular di tengah untuk Skor Kesehatan RO maupun Persentase Rejeksi Membran.
 */
@Composable
fun PerawatanVisualArcGauge(
    progress: Float,
    centerValueText: String,
    captionText: String,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    strokeWidth: Dp = 7.dp
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "perawatan_visual_arc_gauge"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 280),
        label = "perawatan_visual_arc_accent"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(
                width = (this.size.width - inset * 2f).coerceAtLeast(1f),
                height = (this.size.height - inset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(inset, inset)

            // Lapisan halo tipis di belakang busur untuk kesan instrumen modern
            drawArc(
                color = animatedAccent.copy(alpha = 0.12f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx + 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Jalur latar
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Busur aktif dengan gradien halus
            if (animatedSweep > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = 0.78f),
                            animatedAccent,
                            animatedAccent
                        )
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerValueText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum",
                    fontSize = if (size >= 72.dp) 21.sp else 16.sp,
                    lineHeight = if (size >= 72.dp) 23.sp else 18.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = animatedAccent,
                maxLines = 1
            )
            Text(
                text = captionText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 14.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Header pengelompokan jadwal perawatan berdasarkan urgensi (Perlu Tindakan vs Jadwal Aman).
 */
@Composable
fun PerawatanUrgencySectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(color = accentColor, shape = CircleShape)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = badgeContainerColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f))
        ) {
            Text(
                text = stringResource(R.string.perawatan_group_count_badge, count),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = badgeContentColor,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Immutable
data class PerawatanWizardStepSpec(
    val label: String,
    val isCompleted: Boolean = false,
    val hasError: Boolean = false,
    val testTag: String
)

/**
 * Bilah navigasi langkah wizard 3 tahap (non-blocking) untuk Cek Membran RO & Kalkulator CIP.
 * Semua tombol langkah memenuhi standar sentuh >= 48dp dan aman pada layar sempit 360dp + font 1.3x.
 */
@Composable
fun PerawatanWizardStepperBar(
    steps: List<PerawatanWizardStepSpec>,
    currentStep: Int,
    onSelectStep: (Int) -> Unit,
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
            .testTag("perawatan_wizard_stepper_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, step ->
                val isSelected = index == currentStep
                val bgColor by animateColorAsState(
                    targetValue = when {
                        step.hasError -> MaterialTheme.colorScheme.errorContainer
                        isSelected -> MaterialTheme.colorScheme.primary
                        step.isCompleted -> toyaColors.pastelBlueCard
                        else -> Color.Transparent
                    },
                    animationSpec = tween(200),
                    label = "wizard_step_bg_$index"
                )
                val contentColor by animateColorAsState(
                    targetValue = when {
                        step.hasError -> MaterialTheme.colorScheme.onErrorContainer
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        step.isCompleted -> toyaColors.onPastelCard
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(200),
                    label = "wizard_step_fg_$index"
                )
                val badgeBg = when {
                    step.hasError -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.20f)
                    step.isCompleted -> toyaColors.success
                    else -> toyaColors.surfaceContainerHigh
                }
                val badgeFg = when {
                    step.hasError -> MaterialTheme.colorScheme.onError
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    step.isCompleted -> toyaColors.onSuccess
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                val stepStateDesc = stringResource(
                    when {
                        step.hasError -> R.string.a11y_step_error
                        isSelected -> R.string.a11y_step_active
                        step.isCompleted -> R.string.a11y_step_completed
                        else -> R.string.a11y_step_pending
                    }
                )

                Surface(
                    onClick = { onSelectStep(index) },
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .semantics {
                            selected = isSelected
                            stateDescription = stepStateDesc
                        }
                        .testTag(step.testTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .background(color = badgeBg, shape = CircleShape)
                        ) {
                            if (step.isCompleted && !isSelected && !step.hasError) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Check,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontSize = 12.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tombol navigasi Kembali / Lanjut yang konsisten untuk setiap langkah Wizard RO & CIP.
 */
@Composable
fun PerawatanWizardNavFooter(
    showBack: Boolean,
    onBack: () -> Unit,
    nextLabel: String? = null,
    onNext: (() -> Unit)? = null,
    nextTestTag: String? = null,
    backTestTag: String = "btn_wizard_prev_step",
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            FilledTonalButton(
                onClick = onBack,
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = toyaColors.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.perawatan_wizard_step_prev),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        if (nextLabel != null && onNext != null) {
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(ToyaRadius.pill),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .let { base -> if (nextTestTag != null) base.testTag(nextTestTag) else base }
            ) {
                Text(
                    text = nextLabel,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = IconixtoIcons.Linear.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Kartu keadaan kosong yang ramah saat pengguna mengetuk langkah Hasil sebelum menghitung.
 */
@Composable
fun PerawatanWizardEmptyResultCard(
    title: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyaIconBadge(
                containerColor = toyaColors.pastelBlueCard,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                size = 48.dp,
                cornerRadius = ToyaRadius.md
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Button(
                onClick = onCtaClick,
                shape = RoundedCornerShape(ToyaRadius.pill),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(
                    text = ctaLabel,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
