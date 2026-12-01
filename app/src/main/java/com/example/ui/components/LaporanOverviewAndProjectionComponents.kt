package com.example.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.TrendingDown
import com.example.ui.icons.TrendingUp
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.LaporanPeriodSummary
import com.example.util.MonthlyComparisonSummary
import com.example.util.MonthlyProjectionSummary
import kotlin.math.roundToInt

/**
 * Bagian Bento grid pendapatan/pengeluaran serta kartu rincian biaya operasional,
 * komisi kurir, piutang kasbon baru, dan pelunasan kasbon dengan dukungan drill-down ke Rincian.
 */
@Composable
fun LaporanFinancialOverviewSection(
    summary: LaporanPeriodSummary,
    monthlyComparison: MonthlyComparisonSummary,
    showMonthlyComparison: Boolean,
    profitColor: Color,
    lossColor: Color,
    modifier: Modifier = Modifier,
    onOpenOperationalExpenses: (() -> Unit)? = null,
    onOpenKasbonReceivables: (() -> Unit)? = null,
    onOpenKasbonPayments: (() -> Unit)? = null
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Two Pure Azure Bento Cards (Pendapatan Kas Masuk & Total Beban)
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
                gradientColors = listOf(profitColor, toyaColors.waterCyan),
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
                        tint = profitColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            LaporanBentoFinancialCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                gradientColors = listOf(lossColor, toyaColors.warning),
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

        // 2-Column Bento Mini-Grid untuk Rincian Biaya & Arus Kasbon (mendukung tap-to-drilldown)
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
                    onClick = onOpenOperationalExpenses,
                    testTagValue = "tile_laporan_operational_cost",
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
                    testTagValue = "tile_laporan_courier_commission",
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
                            onClick = onOpenKasbonReceivables,
                            testTagValue = "tile_laporan_kasbon_receivables",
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
                            onClick = onOpenKasbonPayments,
                            testTagValue = "tile_laporan_kasbon_payments",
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
 * Kartu Proyeksi Akhir Bulan bergaya Pure Azure & Toska dengan aksen gelombang halus,
 * laju harian (run-rate), bar progres gradien Azure → Toska, dan estimasi volume serta laba.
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
    val isProjectedProfit = monthlyProjection.projectedProfit >= 0.0
    val projectedColor = if (isProjectedProfit) profitColor else lossColor
    val dailyPaceGalon = if (currentDay > 0) {
        monthlyProjection.monthGalon.toDouble() / currentDay.toDouble()
    } else {
        0.0
    }
    val formattedPace = if (dailyPaceGalon >= 10.0) {
        FormatUtils.formatNumber(dailyPaceGalon.roundToInt())
    } else {
        String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f", dailyPaceGalon)
    }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            toyaColors.waterCyan.copy(alpha = if (toyaColors.isDark) 0.30f else 0.22f)
        ),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(toyaColors.waterCyan)
                .padding(16.dp)
        ) {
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
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroReportChartIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.laporan_projection_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.laporan_projection_day, currentDay, daysInMonth),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                ) {
                    Text(
                        text = stringResource(R.string.laporan_projection_percent_month, (monthProgress * 100).toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LaporanGradientProgressBar(
                progress = monthProgress,
                startColor = MaterialTheme.colorScheme.primary,
                endColor = toyaColors.waterCyan,
                trackColor = toyaColors.waterTrack,
                height = 8.dp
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${FormatUtils.formatNumber(monthlyProjection.projectedGalon)} ${stringResource(R.string.unit_galon)}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.laporan_projection_actual_galon, monthlyProjection.monthGalon) +
                                " • " + stringResource(R.string.laporan_projection_pace_fmt, formattedPace),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = if (isProjectedProfit) {
                        toyaColors.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    border = BorderStroke(1.dp, projectedColor.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isProjectedProfit) {
                                    IconixtoIcons.Linear.TrendingUp
                                } else {
                                    IconixtoIcons.Linear.TrendingDown
                                },
                                contentDescription = null,
                                tint = projectedColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.laporan_projection_profit),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        ToyaAdaptiveCurrencyText(
                            amount = monthlyProjection.projectedProfit,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isProjectedProfit) MaterialTheme.colorScheme.onSurface else projectedColor,
                            minFontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ToyaAdaptiveCurrencyText(
                            amount = monthlyProjection.monthNetProfit,
                            customText = stringResource(
                                R.string.laporan_projection_actual_profit,
                                FormatUtils.formatRupiah(monthlyProjection.monthNetProfit)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minFontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
