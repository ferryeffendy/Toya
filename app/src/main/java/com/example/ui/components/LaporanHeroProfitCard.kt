package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.LaporanAnalyticsHelper
import com.example.util.LaporanPeriodCompareKind
import com.example.util.LaporanPeriodSummary
import com.example.util.PreviousPeriodComparison
import kotlin.math.roundToInt

/**
 * Kartu Hero Laba/Rugi Bersih bergaya Pure Azure & Leaf (kartu putih bersih + aksen biru air),
 * dilengkapi tombol bagikan ringkas, lencana perbandingan periode sebelumnya,
 * chip rata-rata harian, serta visualisasi komposisi arus kas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaporanHeroProfitCard(
    summary: LaporanPeriodSummary,
    prevComparison: PreviousPeriodComparison?,
    profitColor: Color,
    lossColor: Color,
    modifier: Modifier = Modifier,
    onQuickShare: (() -> Unit)? = null
) {
    val isProfit = summary.labaBersih >= 0.0
    val toyaColors = MaterialTheme.toyaColors
    val azureTint = MaterialTheme.colorScheme.primary
    val waveBack = azureTint.copy(alpha = 0.04f)
    val waveFront = azureTint.copy(alpha = 0.075f)

    val heroIconBg = if (isProfit) toyaColors.successContainer else MaterialTheme.colorScheme.errorContainer
    val heroIconBorder = if (isProfit) profitColor.copy(alpha = 0.24f) else lossColor.copy(alpha = 0.24f)
    val heroIconTint = if (isProfit) profitColor else lossColor
    val heroAmountColor = if (isProfit) MaterialTheme.colorScheme.onSurface else lossColor
    val subPanelBg = toyaColors.surfaceContainerLow
    val subPanelBorder = MaterialTheme.colorScheme.outlineVariant
    val statusContainerColor = if (isProfit) toyaColors.successContainer else MaterialTheme.colorScheme.errorContainer
    val statusContentColor = if (isProfit) toyaColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
    val formattedMargin = FormatUtils.formatPercent(summary.marginLabaPersen)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_laporan_hero_profit"),
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.heroElevation,
        color = toyaColors.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val backWave = Path().apply {
                        moveTo(0f, h * 0.66f)
                        cubicTo(
                            w * 0.28f, h * 0.54f,
                            w * 0.68f, h * 0.80f,
                            w, h * 0.60f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = backWave, color = waveBack)
                    val frontWave = Path().apply {
                        moveTo(0f, h * 0.80f)
                        cubicTo(
                            w * 0.34f, h * 0.90f,
                            w * 0.66f, h * 0.70f,
                            w, h * 0.78f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = frontWave, color = waveFront)
                }
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = heroIconBg,
                    borderColor = heroIconBorder,
                    size = 40.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    HydroReportChartIcon(
                        tint = heroIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isProfit) {
                            stringResource(R.string.laporan_profit_label)
                        } else {
                            stringResource(R.string.laporan_loss_label)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.laporan_profit_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onQuickShare != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    ToyaIconButton(
                        icon = IconixtoIcons.Linear.Share,
                        contentDescription = stringResource(R.string.laporan_hero_quick_share_cd),
                        onClick = onQuickShare,
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = toyaColors.pastelBlueCard,
                        modifier = Modifier.testTag("btn_laporan_hero_quick_share")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = summary.labaBersih,
                transitionSpec = {
                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                        (fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(120, easing = FastOutSlowInEasing)) { -it / 4 })
                },
                label = "laporan_hero_profit_ticker"
            ) { animatedProfit ->
                ToyaAdaptiveCurrencyText(
                    amount = animatedProfit,
                    style = ToyaNumericTypography.kpiHeroCompact,
                    fontWeight = FontWeight.ExtraBold,
                    color = heroAmountColor,
                    minFontSize = 18.sp,
                    opticalPrefixSplit = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ringkasan Cepat 3 Kolom: Omzet Kotor, Total Pengeluaran, Total Galon Terjual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = subPanelBg,
                    border = BorderStroke(1.dp, subPanelBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.laporan_gross_revenue_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ToyaAdaptiveCurrencyText(
                            amount = summary.totalOmzetPenjualan,
                            style = ToyaNumericTypography.metricCompact,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSize = 12.sp
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = subPanelBg,
                    border = BorderStroke(1.dp, subPanelBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.laporan_total_expense_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ToyaAdaptiveCurrencyText(
                            amount = summary.totalBebanKeluar,
                            style = ToyaNumericTypography.metricCompact,
                            fontWeight = FontWeight.Bold,
                            color = lossColor,
                            minFontSize = 12.sp
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = subPanelBg,
                    border = BorderStroke(1.dp, subPanelBorder),
                    modifier = Modifier.weight(0.85f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.laporan_sold_gallon_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.laporan_gallon_short_fmt, FormatUtils.formatNumber(summary.totalGalon)),
                            style = ToyaNumericTypography.metricCompact,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = statusContainerColor,
                    border = BorderStroke(1.dp, heroIconBorder)
                ) {
                    Text(
                        text = stringResource(R.string.laporan_margin_label, formattedMargin),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = statusContainerColor,
                    border = BorderStroke(1.dp, heroIconBorder)
                ) {
                    Text(
                        text = if (isProfit) {
                            stringResource(R.string.laporan_surplus)
                        } else {
                            stringResource(R.string.laporan_deficit)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }

                if (prevComparison != null && prevComparison.kind != LaporanPeriodCompareKind.NONE) {
                    val compareLabel = when (prevComparison.kind) {
                        LaporanPeriodCompareKind.YESTERDAY -> stringResource(R.string.laporan_vs_yesterday)
                        LaporanPeriodCompareKind.LAST_WEEK -> stringResource(R.string.laporan_vs_last_week)
                        LaporanPeriodCompareKind.LAST_MONTH -> stringResource(R.string.laporan_vs_last_month)
                        LaporanPeriodCompareKind.LAST_YEAR -> stringResource(R.string.laporan_vs_last_year)
                        LaporanPeriodCompareKind.PREVIOUS_RANGE -> stringResource(R.string.laporan_vs_prev_range)
                        LaporanPeriodCompareKind.NONE -> ""
                    }
                    val isDeltaPositive = prevComparison.deltaNetProfit >= 0.0
                    val deltaContainerBg = when {
                        !prevComparison.hasPreviousActivity -> subPanelBg
                        isDeltaPositive -> toyaColors.successContainer
                        else -> MaterialTheme.colorScheme.errorContainer
                    }
                    val deltaContentColor = when {
                        !prevComparison.hasPreviousActivity -> MaterialTheme.colorScheme.onSurfaceVariant
                        isDeltaPositive -> toyaColors.onSuccessContainer
                        else -> MaterialTheme.colorScheme.onErrorContainer
                    }
                    val deltaBorderColor = when {
                        !prevComparison.hasPreviousActivity -> subPanelBorder
                        isDeltaPositive -> profitColor.copy(alpha = 0.24f)
                        else -> lossColor.copy(alpha = 0.24f)
                    }
                    val deltaText = if (!prevComparison.hasPreviousActivity) {
                        stringResource(R.string.laporan_prev_no_data)
                    } else {
                        val nominalDelta = LaporanAnalyticsHelper.formatSignedDeltaRupiah(prevComparison.deltaNetProfit)
                        val pctPart = prevComparison.deltaPercent?.let { pct ->
                            val rounded = pct.roundToInt()
                            val sign = if (rounded > 0) "+" else ""
                            " ($sign$rounded%)"
                        }.orEmpty()
                        "$nominalDelta$pctPart $compareLabel"
                    }

                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = deltaContainerBg,
                        border = BorderStroke(1.dp, deltaBorderColor),
                        modifier = Modifier.testTag("badge_laporan_profit_comparison")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            if (prevComparison.hasPreviousActivity) {
                                Icon(
                                    imageVector = if (isDeltaPositive) {
                                        IconixtoIcons.Linear.TrendingUp
                                    } else {
                                        IconixtoIcons.Linear.TrendingDown
                                    },
                                    contentDescription = null,
                                    tint = deltaContentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = deltaContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (prevComparison != null && prevComparison.periodDayCount > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("row_laporan_daily_averages")
                ) {
                    val avgGalonFormatted = if (prevComparison.dailyAvgGalon >= 10.0) {
                        FormatUtils.formatNumber(prevComparison.dailyAvgGalon.roundToInt())
                    } else {
                        String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", prevComparison.dailyAvgGalon)
                    }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = stringResource(R.string.laporan_daily_avg_galon, avgGalonFormatted),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = stringResource(
                                R.string.laporan_daily_avg_cash,
                                FormatUtils.formatRupiah(prevComparison.dailyAvgKasMasuk)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val positiveProfit = summary.labaBersih.coerceAtLeast(0.0)
            val totalFlowBase = (positiveProfit + summary.totalPengeluaran + summary.totalKomisiKurir).coerceAtLeast(1.0)
            val profitShare = (positiveProfit / totalFlowBase).toFloat().coerceIn(0f, 1f)
            val opShare = (summary.totalPengeluaran / totalFlowBase).toFloat().coerceIn(0f, 1f)
            val komisiShare = (summary.totalKomisiKurir / totalFlowBase).toFloat().coerceIn(0f, 1f)

            val profitPct = (profitShare * 100).roundToInt()
            val opPct = (opShare * 100).roundToInt()
            val komisiPct = (komisiShare * 100).roundToInt()

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = subPanelBg,
                border = BorderStroke(1.dp, subPanelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.laporan_cashflow_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.laporan_summary_counts,
                                summary.filteredTx.size,
                                summary.filteredKasbonLogs.size,
                                summary.filteredExp.size
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .background(toyaColors.waterTrack)
                    ) {
                        if (profitShare > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(profitShare.coerceAtLeast(0.03f))
                                    .height(8.dp)
                                    .background(profitColor)
                            )
                        }
                        if (opShare > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(opShare.coerceAtLeast(0.03f))
                                    .height(8.dp)
                                    .background(lossColor)
                            )
                        }
                        if (komisiShare > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .weight(komisiShare.coerceAtLeast(0.03f))
                                    .height(8.dp)
                                    .background(toyaColors.warning)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LaporanCashflowLegendDot(
                            color = profitColor,
                            label = stringResource(R.string.laporan_cashflow_legend_profit, profitPct),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LaporanCashflowLegendDot(
                            color = lossColor,
                            label = stringResource(R.string.laporan_cashflow_legend_op, opPct),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LaporanCashflowLegendDot(
                            color = toyaColors.warning,
                            label = stringResource(R.string.laporan_cashflow_legend_komisi, komisiPct),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
