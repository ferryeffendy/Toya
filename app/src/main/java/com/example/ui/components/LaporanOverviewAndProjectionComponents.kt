package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.LaporanPeriodSummary
import com.example.util.MonthlyComparisonSummary
import com.example.util.MonthlyProjectionSummary
import kotlin.math.roundToInt

/**
 * Bagian Bento grid pendapatan/pengeluaran serta kartu rincian biaya operasional,
 * komisi kurir, piutang kasbon baru, dan pelunasan kasbon.
 */
@Composable
fun LaporanFinancialOverviewSection(
    summary: LaporanPeriodSummary,
    monthlyComparison: MonthlyComparisonSummary,
    showMonthlyComparison: Boolean,
    profitColor: Color,
    lossColor: Color,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val pendapatanSubtitle = when {
        summary.totalOmzetPenjualan <= 0.0 && summary.pelunasanKasbonPeriode > 0.0 ->
            stringResource(R.string.laporan_revenue_sub_kasbon_only, summary.filteredKasbonLogs.size)
        summary.dpCount > 0 ->
            stringResource(
                R.string.laporan_revenue_sub_dp,
                summary.lunasCount,
                summary.dpCount,
                (summary.collectionRatio * 100).roundToInt()
            )
        else ->
            stringResource(
                R.string.laporan_revenue_sub_lunas,
                summary.lunasCount,
                (summary.collectionRatio * 100).roundToInt()
            )
    }

    val expenseBadgeOverride = when {
        summary.totalKasMasuk <= 0.0 && summary.totalBebanKeluar > 0.0 -> ">100%"
        summary.totalKasMasuk <= 0.0 -> "0%"
        else -> "${summary.expenseRatioActualPercent.roundToInt()}%"
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Two Frosted Minimalist Bento Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LaporanBentoFinancialCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                gradientColors = listOf(profitColor),
                cardBackgroundColor = toyaColors.surfaceContainerLowest,
                label = stringResource(R.string.laporan_total_revenue),
                amount = FormatUtils.formatRupiah(summary.totalKasMasuk),
                subtitle = pendapatanSubtitle,
                accentColor = profitColor,
                progress = summary.collectionRatio,
                embeddedInLedger = false,
                comparisonBadge = if (showMonthlyComparison) {
                    {
                        LaporanMonthlyComparisonBadge(
                            bulanIni = monthlyComparison.bulanIniKasMasuk,
                            bulanLalu = monthlyComparison.bulanLaluKasMasuk,
                            upColor = profitColor,
                            downColor = lossColor
                        )
                    }
                } else {
                    null
                },
                iconContent = {
                    HydroDropletSparkIcon(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            LaporanBentoFinancialCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                gradientColors = listOf(lossColor),
                cardBackgroundColor = toyaColors.surfaceContainerLowest,
                label = stringResource(R.string.laporan_total_expense),
                amount = FormatUtils.formatRupiah(summary.totalBebanKeluar),
                subtitle = stringResource(R.string.laporan_expense_ratio_desc),
                accentColor = lossColor,
                progress = summary.expenseRatioFraction,
                badgePercentOverride = expenseBadgeOverride,
                embeddedInLedger = false,
                iconContent = {
                    HydroExpenseFlowIcon(
                        tint = lossColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        // 2-Column Bento Mini-Grid for Cost & Kasbon Breakdown
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LaporanBreakdownBentoTile(
                    title = stringResource(R.string.laporan_operational_cost),
                    subtitle = stringResource(R.string.laporan_expense_records_count, summary.filteredExp.size),
                    nominalText = "- ${FormatUtils.formatRupiah(summary.totalPengeluaran)}",
                    accentColor = lossColor,
                    iconWellColor = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HydroExpenseFlowIcon(
                        tint = lossColor,
                        modifier = Modifier.size(17.dp)
                    )
                }

                LaporanBreakdownBentoTile(
                    title = stringResource(R.string.laporan_courier_commission),
                    subtitle = stringResource(R.string.laporan_courier_commission_desc),
                    nominalText = "- ${FormatUtils.formatRupiah(summary.totalKomisiKurir)}",
                    accentColor = toyaColors.warning,
                    iconWellColor = toyaColors.warningContainer,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HydroCourierWaveIcon(
                        tint = toyaColors.warning,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (summary.piutangKasbonPeriode > 0.0 || summary.pelunasanKasbonPeriode > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (summary.piutangKasbonPeriode > 0.0) {
                        LaporanBreakdownBentoTile(
                            title = stringResource(R.string.laporan_receivables),
                            subtitle = stringResource(R.string.laporan_receivables_desc),
                            nominalText = FormatUtils.formatRupiah(summary.piutangKasbonPeriode),
                            accentColor = toyaColors.warning,
                            iconWellColor = toyaColors.warningContainer,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            HydroReceiptNoteIcon(
                                tint = toyaColors.warning,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    if (summary.pelunasanKasbonPeriode > 0.0) {
                        LaporanBreakdownBentoTile(
                            title = stringResource(R.string.kasbon_dialog_title),
                            subtitle = stringResource(R.string.laporan_receivable_payments_desc),
                            nominalText = FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode),
                            accentColor = profitColor,
                            iconWellColor = toyaColors.successContainer,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            HydroReceiptNoteIcon(
                                tint = profitColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu Proyeksi Akhir Bulan berdasarkan run-rate bulan berjalan.
 */
@Composable
fun LaporanMonthlyProjectionCard(
    monthlyProjection: MonthlyProjectionSummary,
    currentDay: Int,
    daysInMonth: Int,
    profitColor: Color,
    lossColor: Color,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val monthProgress = (currentDay.toFloat() / daysInMonth.toFloat()).coerceIn(0f, 1f)
    val projectedColor = if (monthlyProjection.projectedProfit >= 0.0) profitColor else lossColor

    val animatedMonthProgress by animateFloatAsState(
        targetValue = monthProgress,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "laporan_month_progress"
    )

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        size = 42.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroReportChartIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.laporan_projection_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.laporan_projection_day, currentDay, daysInMonth),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = stringResource(R.string.laporan_projection_percent_month, (monthProgress * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { animatedMonthProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill)),
                color = toyaColors.waterCyan,
                trackColor = toyaColors.waterTrack
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HydroGalonIcon(
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.laporan_projection_volume),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onPastelCardMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${FormatUtils.formatNumber(monthlyProjection.projectedGalon)} ${stringResource(R.string.unit_galon)}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = toyaColors.onPastelCard
                        )
                        Text(
                            text = stringResource(R.string.laporan_projection_actual_galon, monthlyProjection.monthGalon),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = toyaColors.onPastelCardMuted
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = if (monthlyProjection.projectedProfit >= 0.0) {
                        toyaColors.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Text(
                            text = stringResource(R.string.laporan_projection_profit),
                            style = MaterialTheme.typography.labelSmall,
                            color = toyaColors.onPastelCardMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        ToyaAdaptiveCurrencyText(
                            amount = monthlyProjection.projectedProfit,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (monthlyProjection.projectedProfit >= 0.0) {
                                toyaColors.onPastelCard
                            } else {
                                projectedColor
                            },
                            minFontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ToyaAdaptiveCurrencyText(
                            amount = monthlyProjection.monthNetProfit,
                            customText = stringResource(
                                R.string.laporan_projection_actual_profit,
                                FormatUtils.formatRupiah(monthlyProjection.monthNetProfit)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = toyaColors.onPastelCardMuted,
                            minFontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
