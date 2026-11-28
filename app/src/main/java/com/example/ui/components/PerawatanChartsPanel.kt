package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaMonoFontFamily
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.ComponentCostShare
import com.example.util.FormatUtils
import com.example.util.MonthlyCostPoint
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.RoMembraneCalculator
import com.example.util.TdsTrendDirection
import com.example.util.TdsTrendPoint
import com.example.util.TdsWaterQuality
import kotlin.math.abs
import kotlin.math.max

/**
 * Panel Analitik & Tren interaktif untuk Tab Riwayat (dapat dilipat/dibuka).
 * Menampilkan 1 grafik aktif pada satu waktu (Tren TDS atau Tren Biaya 6 Bulan) lengkap dengan
 * kesimpulan bahasa sehari-hari, legenda warna, tooltip ketuk, dan empty state yang membimbing.
 */
@Composable
fun PerawatanAnalyticsPanel(
    tdsPoints: List<TdsTrendPoint>,
    tdsDirection: TdsTrendDirection,
    monthlyCosts: List<MonthlyCostPoint>,
    componentBreakdown: List<ComponentCostShare>,
    onStartMeasureTds: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var selectedChartIndex by rememberSaveable { mutableIntStateOf(0) }

    val totalSixMonthCost = remember(monthlyCosts) { monthlyCosts.sumOf { it.totalBiaya } }
    val latestTds = tdsPoints.lastOrNull()

    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("perawatan_analytics_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(vertical = 2.dp)
                    .testTag("btn_toggle_analytics_panel"),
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
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.perawatan_analytics_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!expanded) {
                            val collapsedSubtitle = if (latestTds != null) {
                                stringResource(
                                    R.string.perawatan_analytics_collapsed_tds,
                                    RoMembraneCalculator.formatDecimalId(latestTds.tdsJadiPpm, 1),
                                    FormatUtils.formatRupiah(totalSixMonthCost)
                                )
                            } else {
                                stringResource(
                                    R.string.perawatan_analytics_collapsed_cost,
                                    FormatUtils.formatRupiah(totalSixMonthCost)
                                )
                            }
                            Text(
                                text = collapsedSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.sizeIn(minWidth = 36.dp, minHeight = 36.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                        contentDescription = stringResource(R.string.perawatan_analytics_cd_toggle),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val tdsTabLabel = stringResource(R.string.perawatan_analytics_tab_tds)
                    val costTabLabel = stringResource(R.string.perawatan_analytics_tab_cost)
                    val chartTabs = remember(tdsTabLabel, costTabLabel) {
                        listOf(
                            ToyaTabPillItem(
                                label = tdsTabLabel,
                                testTag = "chart_switch_tds",
                                icon = IconixtoIcons.Linear.Science,
                                selectedIcon = IconixtoIcons.Linear.Science
                            ),
                            ToyaTabPillItem(
                                label = costTabLabel,
                                testTag = "chart_switch_cost",
                                icon = IconixtoIcons.Linear.Payments,
                                selectedIcon = IconixtoIcons.Linear.Payments
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            chartTabs.forEachIndexed { idx, tabItem ->
                                val isSelected = selectedChartIndex == idx
                                Surface(
                                    onClick = { selectedChartIndex = idx },
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .testTag(tabItem.testTag!!)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) tabItem.selectedIcon!! else tabItem.icon!!,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(ToyaIconSize.md)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tabItem.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedChartIndex == 0) {
                        TdsTrendChartSection(
                            points = tdsPoints,
                            direction = tdsDirection,
                            onStartMeasureTds = onStartMeasureTds
                        )
                    } else {
                        MonthlyCostChartSection(
                            monthlyCosts = monthlyCosts,
                            componentBreakdown = componentBreakdown
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TdsTrendChartSection(
    points: List<TdsTrendPoint>,
    direction: TdsTrendDirection,
    onStartMeasureTds: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    if (points.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.xl),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tds_chart_empty_state")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = stringResource(R.string.perawatan_tds_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.perawatan_tds_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onStartMeasureTds,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_empty_tds_start_measure")
                ) {
                    Text(
                        text = stringResource(R.string.perawatan_tds_empty_cta),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        return
    }

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val clampedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[clampedIndex]
    val latestPoint = points.last()

    val (dirBadgeBg, dirBadgeFg, dirLabelRes) = when (direction) {
        TdsTrendDirection.MEMBAIK -> Triple(
            toyaColors.successContainer,
            toyaColors.onSuccessContainer,
            R.string.perawatan_tds_trend_improving
        )
        TdsTrendDirection.STABIL -> Triple(
            toyaColors.infoContainer,
            toyaColors.onInfoContainer,
            R.string.perawatan_tds_trend_stable
        )
        TdsTrendDirection.MENINGKAT -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            R.string.perawatan_tds_trend_rising
        )
        TdsTrendDirection.BELUM_CUKUP_DATA -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            R.string.perawatan_tds_trend_insufficient
        )
    }

    val latestPpmText = RoMembraneCalculator.formatDecimalId(latestPoint.tdsJadiPpm, 1)
    val insightText = when (direction) {
        TdsTrendDirection.MEMBAIK -> stringResource(R.string.perawatan_tds_insight_improving, latestPpmText)
        TdsTrendDirection.STABIL -> stringResource(R.string.perawatan_tds_insight_stable, latestPpmText)
        TdsTrendDirection.MENINGKAT -> stringResource(R.string.perawatan_tds_insight_rising, latestPpmText)
        TdsTrendDirection.BELUM_CUKUP_DATA -> stringResource(R.string.perawatan_tds_insight_single, latestPpmText)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tds_trend_chart_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = dirBadgeBg
            ) {
                Text(
                    text = stringResource(dirLabelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = dirBadgeFg,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Text(
                text = insightText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive Canvas Line Chart
        val lineColor = MaterialTheme.colorScheme.primary
        val pureColor = toyaColors.success
        val warnColor = MaterialTheme.colorScheme.error
        val gridColor = MaterialTheme.colorScheme.outlineVariant
        val surfaceColor = toyaColors.sheetSurface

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
                val maxTds = max(
                    320.0,
                    (points.maxOfOrNull { it.tdsJadiPpm } ?: 50.0) * 1.25
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .padding(end = 6.dp, top = 8.dp, bottom = 8.dp)
                            .height(132.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = stringResource(R.string.ro_ppm_value_fmt, maxTds.toInt()),
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.perawatan_chart_tds_limit),
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = warnColor,
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.perawatan_chart_tds_safe),
                            style = ToyaNumericTypography.receiptValue,
                            fontWeight = FontWeight.Medium,
                            color = pureColor,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(148.dp)
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    if (points.size == 1) {
                                        selectedIndex = 0
                                    } else {
                                        val padH = 16.dp.toPx()
                                        val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                                        val stepX = usableW / (points.size - 1).toFloat()
                                        val nearest = points.indices.minByOrNull { idx ->
                                            val px = padH + idx * stepX
                                            abs(offset.x - px)
                                        } ?: points.lastIndex
                                        selectedIndex = nearest
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                        val padH = 16.dp.toPx()
                        val padV = 14.dp.toPx()
                        val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
                        val chartH = (size.height - padV * 2f).coerceAtLeast(1f)

                        fun yFor(ppm: Double): Float {
                            val norm = (ppm / maxTds).coerceIn(0.0, 1.0).toFloat()
                            return padV + chartH * (1f - norm)
                        }

                        // Zona RO Murni <= 50 ppm (hijau tipis)
                        val yPure = yFor(PerawatanAnalyticsEngine.TDS_PURE_MAX_PPM)
                        drawRect(
                            color = pureColor.copy(alpha = 0.08f),
                            topLeft = Offset(padH, yPure),
                            size = Size(chartW, (padV + chartH) - yPure)
                        )
                        drawLine(
                            color = pureColor.copy(alpha = 0.45f),
                            start = Offset(padH, yPure),
                            end = Offset(padH + chartW, yPure),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )

                        // Garis ambang Layak WHO 300 ppm (merah tipis)
                        val yWarn = yFor(PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM)
                        drawLine(
                            color = warnColor.copy(alpha = 0.4f),
                            start = Offset(padH, yWarn),
                            end = Offset(padH + chartW, yWarn),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )

                        // Garis dasar
                        drawLine(
                            color = gridColor,
                            start = Offset(padH, padV + chartH),
                            end = Offset(padH + chartW, padV + chartH),
                            strokeWidth = 1.dp.toPx()
                        )

                        val coords = points.mapIndexed { idx, pt ->
                            val x = if (points.size == 1) {
                                padH + chartW / 2f
                            } else {
                                padH + (idx.toFloat() / (points.size - 1).toFloat()) * chartW
                            }
                            Offset(x, yFor(pt.tdsJadiPpm))
                        }

                        if (coords.size >= 2) {
                            val areaPath = Path().apply {
                                moveTo(coords.first().x, padV + chartH)
                                coords.forEach { lineTo(it.x, it.y) }
                                lineTo(coords.last().x, padV + chartH)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                color = lineColor.copy(alpha = 0.11f)
                            )

                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }
                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        coords.forEachIndexed { idx, pt ->
                            val qualityColor = when (points[idx].quality) {
                                TdsWaterQuality.MURNI -> pureColor
                                TdsWaterQuality.LAYAK -> lineColor
                                TdsWaterQuality.PERLU_CEK -> warnColor
                            }
                            val isSelected = idx == clampedIndex
                            if (isSelected) {
                                drawCircle(
                                    color = qualityColor.copy(alpha = 0.24f),
                                    radius = 10.dp.toPx(),
                                    center = pt
                                )
                            }
                            drawCircle(
                                color = surfaceColor,
                                radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = qualityColor,
                                radius = if (isSelected) 4.dp.toPx() else 2.8.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                    }
                }

                // Tooltip detail titik terpilih dengan badge status WHO & tata letak anti-terpotong
                val dateText = FormatUtils.formatDateUi(selectedPoint.tanggalSelesai)
                val jadiText = RoMembraneCalculator.formatDecimalId(selectedPoint.tdsJadiPpm, 1)
                val tooltipText = if (selectedPoint.tdsBakuPpm != null && selectedPoint.rejectionPercent != null) {
                    stringResource(
                        R.string.perawatan_tds_tooltip_full,
                        dateText,
                        jadiText,
                        RoMembraneCalculator.formatDecimalId(selectedPoint.tdsBakuPpm, 0),
                        FormatUtils.formatPercent(selectedPoint.rejectionPercent, 1)
                    )
                } else {
                    stringResource(
                        R.string.perawatan_tds_tooltip_simple,
                        dateText,
                        jadiText,
                        selectedPoint.sourceName
                    )
                }
                val (pointBadgeLabel, pointBadgeBg, pointBadgeFg) = when (selectedPoint.quality) {
                    TdsWaterQuality.MURNI -> Triple(
                        stringResource(R.string.dashboard_water_status_pure),
                        toyaColors.successContainer,
                        toyaColors.onSuccessContainer
                    )
                    TdsWaterQuality.LAYAK -> Triple(
                        stringResource(R.string.dashboard_water_status_normal),
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TdsWaterQuality.PERLU_CEK -> Triple(
                        stringResource(R.string.dashboard_water_status_check),
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_water_tds_value_fmt, jadiText),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onPastelCard
                            )
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = pointBadgeBg
                            ) {
                                Text(
                                    text = pointBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pointBadgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = tooltipText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = toyaColors.onPastelCard
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.perawatan_tds_legend),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonthlyCostChartSection(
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
