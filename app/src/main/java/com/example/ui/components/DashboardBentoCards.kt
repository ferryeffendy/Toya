package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.DashboardSevenDayTrend
import com.example.util.FormatUtils
import kotlin.math.abs

/**
 * Kartu Bento 1: Ringkasan Hari Ini bergaya bersih & lapang:
 * - Header minimalis: Judul "Ringkasan Hari Ini" di kiri + satu pil tren 7 hari (atau pil volume galon) di kanan.
 * - Dua kolom KPI sejajar (Laba Bersih / Komisi & Kas Masuk / Setoran) dengan pemisah vertikal tipis & split optik "Rp".
 * - Kurva sparkline Bezier 7 hari minimalis langsung di bagian bawah kartu dengan 7 titik interaktif yang bisa diketuk
 *   untuk melihat rincian galon & kas masuk per hari.
 */
@Composable
fun BentoTodayFinancialHeroCard(
    isKaryawan: Boolean,
    netProfitAmount: Double,
    revenueAmount: Double,
    todayGallons: Int,
    todayOrderCount: Int,
    marginPercentText: String,
    isProfitNegative: Boolean,
    trendDeltaPercent: Int?,
    hasTrendHistory: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sevenDayTrend: DashboardSevenDayTrend = DashboardSevenDayTrend(),
    showSevenDayTray: Boolean = !isKaryawan,
    isSpaciousVertical: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val cardPadH = if (isCompact) 14.dp else 16.dp
    val cardPadV = when {
        isCompact -> 8.dp
        isSpaciousVertical -> 14.dp
        else -> 9.dp
    }
    val showTrendPill = !isKaryawan && hasTrendHistory && trendDeltaPercent != null

    val fallbackPillText = when {
        !isKaryawan && marginPercentText.isNotBlank() -> stringResource(
            R.string.dashboard_bento_galon_margin_pill,
            todayGallons,
            marginPercentText
        )
        else -> stringResource(
            R.string.dashboard_bento_galon_orders_pill,
            todayGallons,
            todayOrderCount
        )
    }

    val cardCd = stringResource(
        if (isKaryawan) R.string.dashboard_summary_staff_cd else R.string.dashboard_summary_owner_cd
    )

    val profitValueColor = if (isProfitNegative) toyaColors.danger else MaterialTheme.colorScheme.onSurface
    val borderColor = if (isProfitNegative) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = cardShape,
        color = toyaColors.heroCardSurface,
        border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cardCd
            }
            .testTag("dashboard_summary_today_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cardPadH, vertical = cardPadV),
            verticalArrangement = Arrangement.spacedBy(
                when {
                    isCompact -> 6.dp
                    isSpaciousVertical -> 12.dp
                    else -> 7.dp
                }
            )
        ) {
            // Baris 1: Judul bersih di kiri + 1 pil status/tren di kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToyaAdaptiveSingleLineText(
                    text = if (isKaryawan) {
                        stringResource(R.string.dashboard_staff_summary_title)
                    } else {
                        stringResource(R.string.dashboard_bento_summary_title)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (isCompact) 15.sp else 16.5.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    minFontSize = 12.5.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(8.dp))

                HeroSingleHeaderPill(
                    showTrendPill = showTrendPill,
                    trendDeltaPercent = trendDeltaPercent,
                    fallbackPillText = fallbackPillText,
                    isProfitNegative = isProfitNegative
                )
            }

            // Baris 2: Dua kolom KPI berdampingan dengan garis pemisah tipis
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kolom Kiri: Laba Bersih / Komisi Hari Ini
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isKaryawan) {
                            stringResource(R.string.dashboard_staff_commission_today)
                        } else {
                            stringResource(R.string.dashboard_net_profit_label)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (isCompact) 12.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ToyaAdaptiveCurrencyText(
                        amount = netProfitAmount,
                        style = ToyaNumericTypography.kpiCard.copy(
                            fontSize = when {
                                isCompact -> 19.sp
                                isSpaciousVertical -> 23.sp
                                else -> 21.sp
                            }
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = profitValueColor,
                        minFontSize = 14.sp,
                        opticalPrefixSplit = true
                    )
                }

                VerticalDivider(
                    thickness = ToyaCardDefaults.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = 2.dp)
                )

                // Kolom Kanan: Kas Masuk / Setoran Tunai
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isKaryawan) {
                            stringResource(R.string.dashboard_hero_staff_deposit)
                        } else {
                            stringResource(R.string.dashboard_hero_owner_revenue)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (isCompact) 12.sp else 12.5.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ToyaAdaptiveCurrencyText(
                        amount = revenueAmount,
                        style = ToyaNumericTypography.kpiCard.copy(
                            fontSize = when {
                                isCompact -> 19.sp
                                isSpaciousVertical -> 23.sp
                                else -> 21.sp
                            }
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 14.sp,
                        opticalPrefixSplit = true
                    )
                }
            }

            // Baris 3: Kurva Sparkline Bezier 7 Hari Minimalis & Interaktif
            if (showSevenDayTray && sevenDayTrend.points.isNotEmpty()) {
                HeroMinimalSevenDaySparkline(
                    sevenDayTrend = sevenDayTrend,
                    isCompact = isCompact,
                    isSpaciousVertical = isSpaciousVertical
                )
            }
        }
    }
}

@Composable
private fun HeroSingleHeaderPill(
    showTrendPill: Boolean,
    trendDeltaPercent: Int?,
    fallbackPillText: String,
    isProfitNegative: Boolean
) {
    val toyaColors = MaterialTheme.toyaColors
    if (showTrendPill && trendDeltaPercent != null) {
        val isTrendUp = trendDeltaPercent > 0
        val isTrendDown = trendDeltaPercent < 0
        val trendText = when {
            isTrendUp -> stringResource(R.string.dashboard_bento_trend_up_pill, trendDeltaPercent)
            isTrendDown -> stringResource(R.string.dashboard_bento_trend_down_pill, abs(trendDeltaPercent))
            else -> stringResource(R.string.dashboard_bento_trend_flat_pill)
        }
        val trendCd = when {
            isTrendUp -> stringResource(R.string.dashboard_bento_trend_cd_up, trendDeltaPercent)
            isTrendDown -> stringResource(R.string.dashboard_bento_trend_cd_down, abs(trendDeltaPercent))
            else -> stringResource(R.string.dashboard_bento_trend_cd_flat)
        }
        val (trendBg, trendFg, trendBorder) = when {
            isTrendUp -> Triple(
                toyaColors.successContainer,
                toyaColors.onSuccessContainer,
                toyaColors.success.copy(alpha = 0.28f)
            )
            isTrendDown -> Triple(
                toyaColors.warningContainer,
                toyaColors.onWarningContainer,
                toyaColors.warning.copy(alpha = 0.30f)
            )
            else -> Triple(
                toyaColors.pastelBlueCard,
                MaterialTheme.colorScheme.onPrimaryContainer,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            )
        }
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = trendBg,
            border = BorderStroke(1.dp, trendBorder),
            modifier = Modifier.semantics { contentDescription = trendCd }
        ) {
            Text(
                text = trendText,
                style = ToyaOperationalTypography.statusLabel,
                fontWeight = FontWeight.SemiBold,
                color = trendFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    } else {
        val summaryBg = if (isProfitNegative) MaterialTheme.colorScheme.errorContainer else toyaColors.pastelBlueCard
        val summaryFg = if (isProfitNegative) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
        val summaryBorder = if (isProfitNegative) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.26f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        }
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = summaryBg,
            border = BorderStroke(1.dp, summaryBorder)
        ) {
            Text(
                text = fallbackPillText,
                style = ToyaOperationalTypography.statusLabel,
                fontWeight = FontWeight.SemiBold,
                color = summaryFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun HeroMinimalSevenDaySparkline(
    sevenDayTrend: DashboardSevenDayTrend,
    isCompact: Boolean,
    isSpaciousVertical: Boolean = false,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val points = sevenDayTrend.points
    val hasActivity = sevenDayTrend.totalGalon7d > 0 || sevenDayTrend.totalKasMasuk7d > 0.0
    val useCashMetric = remember(points) { points.any { it.kasMasuk > 0.0 } }
    val maxMetric = remember(points, useCashMetric) {
        val rawMax = if (useCashMetric) {
            points.maxOfOrNull { it.kasMasuk } ?: 0.0
        } else {
            points.maxOfOrNull { it.totalGalon.toDouble() } ?: 0.0
        }
        rawMax.coerceAtLeast(1.0)
    }
    val fractions = remember(points, useCashMetric, maxMetric, hasActivity) {
        points.map { pt ->
            val rawVal = if (useCashMetric) pt.kasMasuk else pt.totalGalon.toDouble()
            if (hasActivity && rawVal > 0.0) {
                (rawVal / maxMetric).toFloat().coerceIn(0.10f, 1f)
            } else {
                0f
            }
        }
    }

    var inspectedDayIndex by remember(points) { mutableIntStateOf(-1) }
    val inspectedPoint = points.getOrNull(inspectedDayIndex)

    val lineColor = MaterialTheme.colorScheme.primary
    val selectedColor = toyaColors.waterCyan
    val nodeHaloColor = toyaColors.heroCardSurface
    val emptyLineColor = MaterialTheme.colorScheme.outlineVariant
    val sparkHeight = when {
        isSpaciousVertical -> 32.dp
        isCompact -> 22.dp
        else -> 24.dp
    }
    val chartCd = stringResource(R.string.dashboard_bento_trend_7d_cd)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = chartCd }
            .testTag("dashboard_hero_7d_momentum_tray"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(sparkHeight)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val slotWidth = size.width.toFloat() / points.size.toFloat()
                            val tappedIndex = (offset.x / slotWidth)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            inspectedDayIndex = if (inspectedDayIndex == tappedIndex) -1 else tappedIndex
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sparkHeight)
            ) {
                val count = fractions.size
                if (count < 2) return@Canvas

                val horizontalPad = 10.dp.toPx()
                val usableWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
                val stepX = usableWidth / (count - 1).toFloat()
                val topPad = 5.dp.toPx()
                val bottomPad = 5.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                if (!hasActivity) {
                    val midY = size.height * 0.55f
                    drawLine(
                        color = emptyLineColor,
                        start = Offset(horizontalPad, midY),
                        end = Offset(size.width - horizontalPad, midY),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                    for (idx in 0 until count) {
                        val cx = horizontalPad + idx * stepX
                        drawCircle(
                            color = nodeHaloColor,
                            radius = 3.6.dp.toPx(),
                            center = Offset(cx, midY)
                        )
                        drawCircle(
                            color = emptyLineColor,
                            radius = 2.2.dp.toPx(),
                            center = Offset(cx, midY)
                        )
                    }
                    return@Canvas
                }

                val sparkPoints = fractions.mapIndexed { idx, frac ->
                    val cx = horizontalPad + idx * stepX
                    val cy = topPad + usableHeight * (1f - frac)
                    Offset(cx, cy)
                }

                val sparkPath = Path()
                val areaPath = Path()
                sparkPoints.forEachIndexed { idx, ptOffset ->
                    if (idx == 0) {
                        sparkPath.moveTo(ptOffset.x, ptOffset.y)
                        areaPath.moveTo(ptOffset.x, size.height)
                        areaPath.lineTo(ptOffset.x, ptOffset.y)
                    } else {
                        val prev = sparkPoints[idx - 1]
                        val controlX = (prev.x + ptOffset.x) / 2f
                        sparkPath.cubicTo(
                            controlX, prev.y,
                            controlX, ptOffset.y,
                            ptOffset.x, ptOffset.y
                        )
                        areaPath.cubicTo(
                            controlX, prev.y,
                            controlX, ptOffset.y,
                            ptOffset.x, ptOffset.y
                        )
                    }
                    if (idx == count - 1) {
                        areaPath.lineTo(ptOffset.x, size.height)
                        areaPath.close()
                    }
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = if (toyaColors.isDark) 0.16f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
                drawPath(
                    path = sparkPath,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                sparkPoints.forEachIndexed { idx, ptOffset ->
                    val isSelectedDay = idx == inspectedDayIndex
                    val dotColor = if (isSelectedDay) selectedColor else lineColor
                    if (isSelectedDay) {
                        drawCircle(
                            color = selectedColor.copy(alpha = 0.24f),
                            radius = 7.dp.toPx(),
                            center = ptOffset
                        )
                    }
                    drawCircle(
                        color = nodeHaloColor,
                        radius = if (isSelectedDay) 4.6.dp.toPx() else 3.8.dp.toPx(),
                        center = ptOffset
                    )
                    drawCircle(
                        color = dotColor,
                        radius = if (isSelectedDay) 3.1.dp.toPx() else 2.4.dp.toPx(),
                        center = ptOffset
                    )
                }
            }
        }

        // Tampilkan rincian ringkas saat pengguna mengetuk salah satu titik hari, atau teks kosong saat 0 aktivitas
        if (inspectedPoint != null) {
            ToyaAdaptiveSingleLineText(
                text = stringResource(
                    R.string.dashboard_bento_trend_7d_day_readout_fmt,
                    inspectedPoint.dayShortLabel,
                    FormatUtils.formatNumber(inspectedPoint.totalGalon),
                    FormatUtils.formatRupiah(inspectedPoint.kasMasuk)
                ),
                style = ToyaOperationalTypography.metaLabel,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                minFontSize = 10.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (!hasActivity) {
            Text(
                text = stringResource(R.string.dashboard_bento_trend_7d_empty),
                style = ToyaOperationalTypography.metaLabel.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
