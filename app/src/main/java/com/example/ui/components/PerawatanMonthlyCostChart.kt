package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaMonoFontFamily
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.ComponentCostShare
import com.example.util.FormatUtils
import com.example.util.MonthlyCostPoint
import kotlin.math.max

@Composable
internal fun MonthlyCostChartSection(
    monthlyCosts: List<MonthlyCostPoint>,
    componentBreakdown: List<ComponentCostShare>
) {
    val totalSixMonthCost = remember(monthlyCosts) { monthlyCosts.sumOf { it.totalBiaya } }
    val hasAnyCost = totalSixMonthCost > 0.0

    val toyaColors = MaterialTheme.toyaColors
    if (!hasAnyCost) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.xl),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cost_chart_empty_state")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.perawatan_cost_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.perawatan_cost_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    var selectedBarIndex by remember(monthlyCosts) {
        mutableIntStateOf(
            monthlyCosts.indexOfLast { it.totalBiaya > 0.0 }.takeIf { it >= 0 } ?: monthlyCosts.lastIndex
        )
    }
    val safeIndex = selectedBarIndex.coerceIn(0, monthlyCosts.lastIndex.coerceAtLeast(0))
    val activeMonth = monthlyCosts.getOrNull(safeIndex)
    val topComp = componentBreakdown.firstOrNull()

    val insightText = if (topComp != null) {
        stringResource(
            R.string.perawatan_cost_chart_insight_top,
            FormatUtils.formatRupiah(totalSixMonthCost),
            topComp.componentName,
            FormatUtils.formatRupiah(topComp.totalBiaya)
        )
    } else {
        stringResource(R.string.perawatan_cost_chart_insight_zero)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_cost_chart_section")
    ) {
        Text(
            text = insightText,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface
        )

        val barActiveColor = MaterialTheme.colorScheme.tertiary
        val barMutedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        val barEmptyColor = MaterialTheme.colorScheme.surfaceVariant

        Surface(
            shape = RoundedCornerShape(ToyaRadius.xl),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val maxCost = (monthlyCosts.maxOfOrNull { it.totalBiaya } ?: 1.0).coerceAtLeast(1.0)
                val millionSuffix = stringResource(R.string.laporan_axis_million_suffix)
                val thousandSuffix = stringResource(R.string.laporan_axis_thousand_suffix)
                val maxCostLabel = remember(maxCost, millionSuffix, thousandSuffix) {
                    formatCompactCostAxis(maxCost, millionSuffix, thousandSuffix)
                }
                val midCostLabel = remember(maxCost, millionSuffix, thousandSuffix) {
                    formatCompactCostAxis(maxCost * 0.5, millionSuffix, thousandSuffix)
                }
                val zeroCostLabel = stringResource(R.string.laporan_chart_axis_zero)
                val costGridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .height(116.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = maxCostLabel,
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = midCostLabel,
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                        Text(
                            text = zeroCostLabel,
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .pointerInput(monthlyCosts) {
                                    detectTapGestures { offset ->
                                        if (monthlyCosts.isNotEmpty()) {
                                            val slotW = size.width / monthlyCosts.size.toFloat()
                                            val idx = (offset.x / slotW).toInt().coerceIn(0, monthlyCosts.lastIndex)
                                            selectedBarIndex = idx
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val count = monthlyCosts.size.coerceAtLeast(1)
                                val slotW = size.width / count.toFloat()
                                val barW = (slotW * 0.48f).coerceIn(12.dp.toPx(), 34.dp.toPx())
                                val topPad = 10.dp.toPx()
                                val bottomPad = 6.dp.toPx()
                                val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                                val midY = topPad + usableH * 0.5f
                                drawLine(
                                    color = costGridColor,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 0.8.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                )

                                monthlyCosts.forEachIndexed { idx, monthPoint ->
                                    val ratio = (monthPoint.totalBiaya / maxCost).toFloat().coerceIn(0f, 1f)
                                    val barH = if (monthPoint.totalBiaya > 0.0) {
                                        max(8.dp.toPx(), usableH * ratio)
                                    } else {
                                        4.dp.toPx()
                                    }
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    val top = topPad + (usableH - barH)
                                    val color = when {
                                        monthPoint.totalBiaya <= 0.0 -> barEmptyColor
                                        idx == safeIndex -> barActiveColor
                                        else -> barMutedColor
                                    }
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(left, top),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            monthlyCosts.forEachIndexed { idx, point ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .semantics { selected = idx == safeIndex }
                                        .clickable(role = Role.RadioButton) { selectedBarIndex = idx }
                                        .testTag("btn_cost_chart_month_$idx")
                                ) {
                                    Text(
                                        text = point.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ToyaMonoFontFamily
                                        ),
                                        fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Medium,
                                        color = if (idx == safeIndex) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                activeMonth?.let { month ->
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        color = toyaColors.pastelBlueCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                R.string.perawatan_cost_tooltip,
                                "${month.shortLabel} ${month.year}",
                                FormatUtils.formatRupiah(month.totalBiaya),
                                month.logCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onPastelCard,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (componentBreakdown.isNotEmpty()) {
            Text(
                text = stringResource(R.string.perawatan_cost_breakdown_title),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                componentBreakdown.forEach { share ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = share.componentName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.formatRupiah(share.totalBiaya),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { share.ratio },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = toyaColors.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactCostAxis(
    value: Double,
    millionSuffix: String,
    thousandSuffix: String
): String {
    return when {
        value >= 1_000_000.0 -> String.format(
            java.util.Locale.forLanguageTag("id-ID"),
            "%.1f%s",
            value / 1_000_000.0,
            millionSuffix
        )
        value >= 1_000.0 -> "${kotlin.math.round(value / 1_000.0).toInt()}$thousandSuffix"
        else -> kotlin.math.round(value).toInt().toString()
    }
}
