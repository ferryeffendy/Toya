package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.ArrowForward
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.ReceiptLong
import com.example.ui.icons.Schedule
import com.example.ui.icons.Timeline
import com.example.ui.theme.OnRankBronze
import com.example.ui.theme.OnRankGold
import com.example.ui.theme.OnRankSilver
import com.example.ui.theme.RankBronzeContainer
import com.example.ui.theme.RankGoldContainer
import com.example.ui.theme.RankSilverContainer
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FinancialTrendPoint
import com.example.util.FormatUtils
import com.example.util.KasbonAgingSummary
import com.example.util.KasbonLogDetail
import com.example.util.LaporanFinanceCalculator
import com.example.util.RankingEntryUi
import com.example.util.RankingMetricsHelper
import com.example.util.RankingSortMode
import kotlin.math.roundToInt

private enum class LaporanTrendChartMode {
    CASHFLOW,
    VOLUME
}

/**
 * Grafik batang interaktif Tren Arus Kas & Volume Galon (Harian atau Bulanan) bergaya Pure Azure & Toska
 * dengan mode switcher (Arus Kas / Galon), garis bantu horizontal, batang bergradien vertikal,
 * lencana puncak/rata-rata, serta kartu rincian titik terpilih.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaporanTrendChartCard(
    trendPoints: List<FinancialTrendPoint>,
    isMonthly: Boolean,
    profitColor: Color,
    lossColor: Color
) {
    if (trendPoints.size < 2) return

    val toyaColors = MaterialTheme.toyaColors
    val primaryAzure = MaterialTheme.colorScheme.primary
    val waterToska = toyaColors.waterCyan
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    val visiblePoints = remember(trendPoints) {
        if (trendPoints.size > 14) trendPoints.takeLast(14) else trendPoints
    }
    var chartMode by remember { mutableStateOf(LaporanTrendChartMode.CASHFLOW) }
    var selectedIdx by remember(visiblePoints) { mutableIntStateOf(visiblePoints.lastIndex) }
    val safeSelectedIdx = selectedIdx.coerceIn(0, visiblePoints.lastIndex)
    val selectedPoint = visiblePoints[safeSelectedIdx]

    val maxCashVal = remember(visiblePoints) {
        visiblePoints.maxOf { maxOf(it.kasMasuk, it.bebanKeluar) }.coerceAtLeast(1.0)
    }
    val maxGalonVal = remember(visiblePoints) {
        visiblePoints.maxOf { it.totalGalon }.coerceAtLeast(1)
    }
    val avgGalonVal = remember(visiblePoints) {
        visiblePoints.map { it.totalGalon }.average()
    }
    val peakPoint = remember(visiblePoints, chartMode) {
        if (chartMode == LaporanTrendChartMode.CASHFLOW) {
            visiblePoints.maxByOrNull { it.kasMasuk }
        } else {
            visiblePoints.maxByOrNull { it.totalGalon }
        }
    }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_laporan_trend_chart")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header + Segmented Mode Switcher (Arus Kas | Galon)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = primaryAzure.copy(alpha = 0.24f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Timeline,
                            contentDescription = null,
                            tint = primaryAzure,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isMonthly) {
                            stringResource(R.string.laporan_trend_title_monthly)
                        } else {
                            stringResource(R.string.laporan_trend_title_daily)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Switcher & Legend Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TrendModeChip(
                            label = stringResource(R.string.laporan_chart_mode_cashflow),
                            selected = chartMode == LaporanTrendChartMode.CASHFLOW,
                            onClick = { chartMode = LaporanTrendChartMode.CASHFLOW },
                            testTag = "chip_trend_mode_cashflow"
                        )
                        TrendModeChip(
                            label = stringResource(R.string.laporan_chart_mode_volume),
                            selected = chartMode == LaporanTrendChartMode.VOLUME,
                            onClick = { chartMode = LaporanTrendChartMode.VOLUME },
                            testTag = "chip_trend_mode_volume"
                        )
                    }
                }

                if (peakPoint != null) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.pastelBlueCard,
                        border = BorderStroke(1.dp, primaryAzure.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                                stringResource(R.string.laporan_chart_peak_badge, peakPoint.label)
                            } else {
                                val avgFmt = if (avgGalonVal >= 10.0) {
                                    FormatUtils.formatNumber(avgGalonVal.roundToInt())
                                } else {
                                    String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", avgGalonVal)
                                }
                                stringResource(R.string.laporan_chart_avg_galon_badge, avgFmt)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = primaryAzure,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend Dots
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                    LaporanCashflowLegendDot(
                        color = profitColor,
                        label = stringResource(R.string.laporan_trend_legend_in)
                    )
                    LaporanCashflowLegendDot(
                        color = lossColor,
                        label = stringResource(R.string.laporan_trend_legend_out)
                    )
                } else {
                    LaporanCashflowLegendDot(
                        color = primaryAzure,
                        label = stringResource(R.string.laporan_chart_legend_galon)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Kartu Detail Titik Terpilih
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, primaryAzure.copy(alpha = 0.20f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.laporan_trend_selected_header_fmt,
                                selectedPoint.fullDateLabel,
                                selectedPoint.totalGalon
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.laporan_trend_selected_breakdown,
                                FormatUtils.formatRupiah(selectedPoint.kasMasuk),
                                FormatUtils.formatRupiah(selectedPoint.bebanKeluar)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                        Text(
                            text = FormatUtils.formatRupiah(selectedPoint.labaBersih),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedPoint.labaBersih >= 0.0) profitColor else lossColor
                        )
                    } else {
                        Text(
                            text = stringResource(
                                R.string.laporan_gallon_short_fmt,
                                FormatUtils.formatNumber(selectedPoint.totalGalon)
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryAzure
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Batang grafik bergulir horizontal dengan garis bantu & gradien vertikal
            val scrollState = rememberScrollState()
            val jtSuffix = stringResource(R.string.laporan_axis_million_suffix)
            val rbSuffix = stringResource(R.string.laporan_axis_thousand_suffix)
            val yMaxLabel = if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                remember(maxCashVal, jtSuffix, rbSuffix) {
                    formatCompactAxisRupiah(maxCashVal, jtSuffix, rbSuffix)
                }
            } else {
                stringResource(R.string.laporan_chart_axis_galon_fmt, FormatUtils.formatNumber(maxGalonVal))
            }
            val yMidLabel = if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                remember(maxCashVal, jtSuffix, rbSuffix) {
                    formatCompactAxisRupiah(maxCashVal * 0.5, jtSuffix, rbSuffix)
                }
            } else {
                stringResource(
                    R.string.laporan_chart_axis_galon_fmt,
                    FormatUtils.formatNumber((maxGalonVal / 2.0).roundToInt())
                )
            }
            val yZeroLabel = if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                stringResource(R.string.laporan_chart_axis_zero)
            } else {
                stringResource(R.string.laporan_chart_axis_galon_zero)
            }

            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 8.dp, end = 8.dp)
                        .height(112.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = yMaxLabel,
                        style = ToyaNumericTypography.chartAxis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = yMidLabel,
                        style = ToyaNumericTypography.chartAxis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                    Text(
                        text = yZeroLabel,
                        style = ToyaNumericTypography.chartAxis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    // Garis bantu horizontal (100%, 50%, 0%) di belakang batang grafik
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .height(112.dp)
                    ) {
                        val strokePx = 1.dp.toPx()
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = strokePx,
                            pathEffect = dashEffect
                        )
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = strokePx,
                            pathEffect = dashEffect
                        )
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = strokePx
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        visiblePoints.forEachIndexed { index, point ->
                            val isSelected = index == safeSelectedIdx
                            val inFraction = (point.kasMasuk / maxCashVal).toFloat().coerceIn(0f, 1f)
                            val outFraction = (point.bebanKeluar / maxCashVal).toFloat().coerceIn(0f, 1f)
                            val galonFraction = (point.totalGalon.toFloat() / maxGalonVal.toFloat()).coerceIn(0f, 1f)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .widthIn(min = ToyaSize.touchTarget)
                                    .clip(RoundedCornerShape(ToyaRadius.lg))
                                    .background(
                                        if (isSelected) {
                                            toyaColors.pastelBlueCard.copy(alpha = 0.85f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .semantics { selected = isSelected }
                                    .clickable(role = Role.RadioButton) { selectedIdx = index }
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                                    .testTag("trend_bar_$index")
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(112.dp)
                                ) {
                                    val baseY = size.height
                                    if (chartMode == LaporanTrendChartMode.CASHFLOW) {
                                        val barWidth = (size.width * 0.38f).coerceAtLeast(10.dp.toPx())
                                        val gap = 4.dp.toPx()
                                        val startX = (size.width - (barWidth * 2f + gap)) / 2f
                                        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                                        val inHeight = if (point.kasMasuk > 0.0) {
                                            (inFraction * (baseY - 4.dp.toPx())).coerceAtLeast(barWidth)
                                        } else {
                                            0f
                                        }
                                        if (inHeight > 0f) {
                                            val inTop = baseY - inHeight
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = if (isSelected) {
                                                        listOf(profitColor, profitColor.copy(alpha = 0.72f))
                                                    } else {
                                                        listOf(profitColor.copy(alpha = 0.65f), profitColor.copy(alpha = 0.38f))
                                                    },
                                                    startY = inTop,
                                                    endY = baseY
                                                ),
                                                topLeft = Offset(startX, inTop),
                                                size = Size(barWidth, inHeight),
                                                cornerRadius = radius
                                            )
                                        }

                                        val outHeight = if (point.bebanKeluar > 0.0) {
                                            (outFraction * (baseY - 4.dp.toPx())).coerceAtLeast(barWidth)
                                        } else {
                                            0f
                                        }
                                        if (outHeight > 0f) {
                                            val outTop = baseY - outHeight
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = if (isSelected) {
                                                        listOf(lossColor, lossColor.copy(alpha = 0.72f))
                                                    } else {
                                                        listOf(lossColor.copy(alpha = 0.60f), lossColor.copy(alpha = 0.35f))
                                                    },
                                                    startY = outTop,
                                                    endY = baseY
                                                ),
                                                topLeft = Offset(startX + barWidth + gap, outTop),
                                                size = Size(barWidth, outHeight),
                                                cornerRadius = radius
                                            )
                                        }
                                    } else {
                                        val barWidth = (size.width * 0.56f).coerceAtLeast(16.dp.toPx())
                                        val startX = (size.width - barWidth) / 2f
                                        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                        val volHeight = if (point.totalGalon > 0) {
                                            (galonFraction * (baseY - 4.dp.toPx())).coerceAtLeast(barWidth)
                                        } else {
                                            0f
                                        }
                                        if (volHeight > 0f) {
                                            val topY = baseY - volHeight
                                            drawRoundRect(
                                                brush = Brush.verticalGradient(
                                                    colors = if (isSelected) {
                                                        listOf(primaryAzure, waterToska)
                                                    } else {
                                                        listOf(primaryAzure.copy(alpha = 0.62f), waterToska.copy(alpha = 0.42f))
                                                    },
                                                    startY = topY,
                                                    endY = baseY
                                                ),
                                                topLeft = Offset(startX, topY),
                                                size = Size(barWidth, volHeight),
                                                cornerRadius = radius
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = point.label,
                                    style = ToyaNumericTypography.chartAxis,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) primaryAzure else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(160),
        label = "trend_mode_bg_$testTag"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "trend_mode_fg_$testTag"
    )
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = bg,
        modifier = Modifier
            .clip(RoundedCornerShape(ToyaRadius.pill))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

private fun formatCompactAxisRupiah(value: Double, jtSuffix: String, rbSuffix: String): String {
    return when {
        value >= 1_000_000.0 -> String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f%s", value / 1_000_000.0, jtSuffix)
        value >= 1_000.0 -> "${(value / 1_000.0).roundToInt()}$rbSuffix"
        else -> value.roundToInt().toString()
    }
}

/**
 * Kartu Kesehatan Umur Piutang Kasbon Aktif bergaya Pure Azure dengan
 * bar distribusi 3-zona (0–7 hr Azure | 8–30 hr Amber | >30 hr Merah) di atas 3 kartu rentang.
 */
@Composable
fun LaporanAgingCard(
    agingSummary: KasbonAgingSummary,
    onOpenKasbonCustomers: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors

    if (agingSummary.totalActiveReceivable > 0.0 || agingSummary.totalActiveNotes > 0) {
        val totalBase = (agingSummary.bucket0To7Amount + agingSummary.bucket8To30Amount + agingSummary.bucketOver30Amount)
            .coerceAtLeast(1.0)
        val share0To7 = (agingSummary.bucket0To7Amount / totalBase).toFloat().coerceIn(0f, 1f)
        val share8To30 = (agingSummary.bucket8To30Amount / totalBase).toFloat().coerceIn(0f, 1f)
        val shareOver30 = (agingSummary.bucketOver30Amount / totalBase).toFloat().coerceIn(0f, 1f)

        val anim0To7 by animateFloatAsState(
            targetValue = share0To7,
            animationSpec = tween(420, easing = FastOutSlowInEasing),
            label = "aging_share_0_7"
        )
        val anim8To30 by animateFloatAsState(
            targetValue = share8To30,
            animationSpec = tween(420, easing = FastOutSlowInEasing),
            label = "aging_share_8_30"
        )
        val animOver30 by animateFloatAsState(
            targetValue = shareOver30,
            animationSpec = tween(420, easing = FastOutSlowInEasing),
            label = "aging_share_over_30"
        )

        Surface(
            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(
                ToyaCardDefaults.borderWidth,
                if (agingSummary.bucketOver30Amount > 0.0) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                } else {
                    toyaColors.warning.copy(alpha = 0.24f)
                }
            ),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_laporan_kasbon_aging")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        ToyaIconBadge(
                            containerColor = toyaColors.warningContainer,
                            borderColor = toyaColors.warning.copy(alpha = 0.28f),
                            size = 40.dp,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Schedule,
                                contentDescription = null,
                                tint = toyaColors.warning,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.laporan_aging_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.pelanggan_kasbon_unpaid_count, agingSummary.totalActiveNotes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatRupiah(agingSummary.totalActiveReceivable),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = toyaColors.warning
                    )
                }

                // Bar Distribusi 3-Zona Umur Piutang
                if (agingSummary.totalActiveReceivable > 0.0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.laporan_aging_distribution_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .background(toyaColors.waterTrack),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (anim0To7 > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(anim0To7.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(toyaColors.info)
                            )
                        }
                        if (anim8To30 > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(anim8To30.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(toyaColors.warning)
                            )
                        }
                        if (animOver30 > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(animOver30.coerceAtLeast(0.03f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(toyaColors.danger)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AgingBucketChip(
                        title = stringResource(R.string.laporan_aging_bucket_0_7),
                        count = agingSummary.bucket0To7Count,
                        amount = agingSummary.bucket0To7Amount,
                        containerColor = toyaColors.infoContainer,
                        contentColor = toyaColors.onInfoContainer,
                        borderColor = toyaColors.info.copy(alpha = 0.25f),
                        modifier = Modifier.weight(1f)
                    )
                    AgingBucketChip(
                        title = stringResource(R.string.laporan_aging_bucket_8_30),
                        count = agingSummary.bucket8To30Count,
                        amount = agingSummary.bucket8To30Amount,
                        containerColor = toyaColors.warningContainer,
                        contentColor = toyaColors.onWarningContainer,
                        borderColor = toyaColors.warning.copy(alpha = 0.28f),
                        modifier = Modifier.weight(1f)
                    )
                    AgingBucketChip(
                        title = stringResource(R.string.laporan_aging_bucket_over_30),
                        count = agingSummary.bucketOver30Count,
                        amount = agingSummary.bucketOver30Amount,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onOpenKasbonCustomers,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = toyaColors.warning),
                    border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_open_kasbon_from_laporan")
                ) {
                    Text(
                        text = stringResource(R.string.laporan_aging_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AgingBucketChip(
    title: String,
    count: Int,
    amount: Double,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ToyaAdaptiveCurrencyText(
                amount = amount,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.laporan_aging_nota_count, count),
                style = ToyaNumericTypography.chartAxis,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Kartu peringkat penjualan per desa atau per kurir (menampilkan komisi kurir bila di tab Kurir).
 */
@Composable
fun LaporanSalesRankingItemCard(
    rank: Int,
    entry: RankingEntryUi,
    activityUnit: String,
    sortMode: RankingSortMode,
    showCommission: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val rankAccent = when (rank) {
        1 -> toyaColors.rankGold
        2 -> toyaColors.rankSilver
        3 -> toyaColors.rankBronze
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeBg = when (rank) {
        1 -> if (toyaColors.isDark) toyaColors.rankGold else RankGoldContainer
        2 -> if (toyaColors.isDark) toyaColors.rankSilver else RankSilverContainer
        3 -> if (toyaColors.isDark) toyaColors.rankBronze else RankBronzeContainer
        else -> toyaColors.pastelBlueCard
    }
    val badgeTextColor = when (rank) {
        1 -> OnRankGold
        2 -> OnRankSilver
        3 -> OnRankBronze
        else -> MaterialTheme.colorScheme.primary
    }
    val shape = RoundedCornerShape(ToyaRadius.lg)
    val shareText = RankingMetricsHelper.formatOmzetSharePercent(entry.omzetSharePercent)

    Surface(
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (rank <= 3) rankAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .pressClickEffect(pressedScale = 0.985f, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .testTag("item_laporan_ranking_$rank")
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = badgeBg,
                        borderColor = rankAccent.copy(alpha = 0.42f),
                        size = 34.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeTextColor
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (sortMode == RankingSortMode.GALON) {
                            toyaColors.pastelBlueCard
                        } else {
                            toyaColors.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (sortMode == RankingSortMode.GALON) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            HydroGalonIcon(
                                tint = if (sortMode == RankingSortMode.GALON) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${FormatUtils.formatNumber(entry.totalGalon)} ${stringResource(R.string.unit_galon)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (sortMode == RankingSortMode.GALON) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (onClick != null) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showCommission && entry.totalKomisi > 0.0) {
                        stringResource(
                            R.string.laporan_ranking_commission_meta,
                            FormatUtils.formatNumber(entry.totalTransaksi),
                            activityUnit,
                            FormatUtils.formatRupiah(entry.totalKomisi)
                        )
                    } else {
                        stringResource(
                            R.string.laporan_ranking_share_meta,
                            FormatUtils.formatNumber(entry.totalTransaksi),
                            activityUnit,
                            shareText
                        )
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                ToyaAdaptiveCurrencyText(
                    amount = entry.totalPendapatan,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (sortMode == RankingSortMode.OMZET) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    minFontSize = 12.sp,
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(7.dp))
            LaporanGradientProgressBar(
                progress = entry.progressFraction.coerceIn(0f, 1f),
                startColor = rankAccent,
                endColor = if (rank <= 3) rankAccent.copy(alpha = 0.65f) else toyaColors.waterCyan,
                trackColor = toyaColors.waterTrack,
                height = 6.dp
            )
        }
    }
}

/**
 * Kartu satu baris catatan pelunasan kasbon di tab Pelunasan pada Laporan Keuangan.
 */
@Composable
fun LaporanKasbonLogItemCard(
    item: KasbonLogDetail,
    profitColor: Color
) {
    val log = item.log
    val toyaColors = MaterialTheme.toyaColors
    val isNonCash = LaporanFinanceCalculator.isNonCashPaymentMethod(log.metode_bayar)
    val badgeColor = if (isNonCash) toyaColors.info else profitColor

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ToyaIconBadge(
                    containerColor = if (isNonCash) toyaColors.pastelBlueCard else toyaColors.successContainer,
                    borderColor = badgeColor.copy(alpha = 0.24f),
                    size = 42.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ReceiptLong,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.namaPelanggan,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FormatUtils.formatDateTimeUi(log.tanggal)} • ${FormatUtils.formatMetodeBayarLabel(log.metode_bayar)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (log.catatan.isNotBlank()) {
                        Text(
                            text = log.catatan,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(max = 136.dp)
            ) {
                ToyaAdaptiveCurrencyText(
                    amount = log.jumlah_bayar,
                    customText = "+ ${FormatUtils.formatRupiah(log.jumlah_bayar)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                    minFontSize = 12.sp,
                    textAlign = TextAlign.End
                )
                Text(
                    text = if (log.sisa_kasbon_sesudah <= 0.0) {
                        stringResource(R.string.laporan_kasbon_log_lunas)
                    } else {
                        stringResource(
                            R.string.laporan_kasbon_log_sisa,
                            FormatUtils.formatRupiah(log.sisa_kasbon_sesudah)
                        )
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (log.sisa_kasbon_sesudah <= 0.0) profitColor else toyaColors.warning,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Kartu placeholder saat daftar detail periode kosong pada tab aktif.
 */
@Composable
fun LaporanEmptyPeriodListCard(
    icon: ImageVector,
    message: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        shadowElevation = ToyaCardDefaults.elevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.md),
                color = MaterialTheme.toyaColors.pastelBlueCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
