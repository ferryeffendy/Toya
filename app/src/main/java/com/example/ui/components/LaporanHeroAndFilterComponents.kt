package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.LaporanAnalyticsHelper
import com.example.util.LaporanPeriodCompareKind
import com.example.util.LaporanPeriodSummary
import com.example.util.MonthlyComparisonSummary
import com.example.util.MonthlyProjectionSummary
import com.example.util.PreviousPeriodComparison
import com.example.viewmodel.LaporanPeriode
import kotlin.math.roundToInt

/**
 * Kartu pemilih periode laporan (Harian/Mingguan/Bulanan/Tahunan/Semua + Kalender kustom)
 * dengan ringkasan berikon mini (Galon, Nota, dan Rata-rata Galon/Hari) di bawah tanggal
 * serta Segmented Bar 1 baris penuh untuk 5 pilihan periode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LaporanPeriodFilterCard(
    selectedPeriode: LaporanPeriode,
    isCustomDateRange: Boolean,
    periodRangeLabel: String,
    summary: LaporanPeriodSummary,
    onSelectPeriode: (LaporanPeriode) -> Unit,
    onOpenCustomCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    prevComparison: PreviousPeriodComparison? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val txCount = summary.filteredTx.size
    val dailyAvgGalon: Double? = remember(
        summary.totalGalon,
        summary.startTime,
        summary.endTime,
        selectedPeriode,
        isCustomDateRange,
        prevComparison
    ) {
        if (summary.totalGalon <= 0) {
            null
        } else if (prevComparison != null && prevComparison.periodDayCount > 1) {
            prevComparison.dailyAvgGalon
        } else if (!isCustomDateRange && selectedPeriode == LaporanPeriode.HARI_INI) {
            null
        } else {
            val daySpan = ((summary.endTime - summary.startTime) / 86_400_000L + 1L)
                .coerceAtLeast(1L)
                .toInt()
            if (daySpan > 1) summary.totalGalon.toDouble() / daySpan.toDouble() else null
        }
    }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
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
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 36.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.laporan_period_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = periodRangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (summary.totalGalon > 0 || txCount > 0) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .testTag("row_laporan_period_summary_metrics")
                            ) {
                                if (summary.totalGalon > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        HydroGalonIcon(
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.laporan_period_galon_count_fmt,
                                                FormatUtils.formatNumber(summary.totalGalon)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (txCount > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.ReceiptLong,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.laporan_period_tx_count_fmt,
                                                FormatUtils.formatNumber(txCount)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (dailyAvgGalon != null && dailyAvgGalon > 0.0) {
                                    val avgFormatted = if (dailyAvgGalon >= 10.0) {
                                        FormatUtils.formatNumber(dailyAvgGalon.roundToInt())
                                    } else {
                                        String.format(
                                            java.util.Locale.forLanguageTag("id-ID"),
                                            "%.1f",
                                            dailyAvgGalon
                                        )
                                    }
                                    Text(
                                        text = "• " + stringResource(
                                            R.string.laporan_period_daily_avg_short_fmt,
                                            avgFormatted
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.sp,
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .clickable(role = Role.Button, onClick = onOpenCustomCalendar)
                        .testTag("btn_laporan_calendar"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isCustomDateRange) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            toyaColors.pastelBlueCard
                        },
                        border = if (isCustomDateRange) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                        },
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.DateRange,
                                contentDescription = stringResource(R.string.laporan_calendar_cd),
                                tint = if (isCustomDateRange) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.laporan_calendar_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCustomDateRange) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val lblDaily = stringResource(R.string.laporan_period_daily)
            val lblWeekly = stringResource(R.string.laporan_period_weekly)
            val lblMonthly = stringResource(R.string.laporan_period_monthly)
            val lblYearly = stringResource(R.string.laporan_period_yearly)
            val lblAll = stringResource(R.string.filter_all)
            val chipLabels = remember(lblDaily, lblWeekly, lblMonthly, lblYearly, lblAll) {
                mapOf(
                    LaporanPeriode.HARI_INI to lblDaily,
                    LaporanPeriode.MINGGU_INI to lblWeekly,
                    LaporanPeriode.BULAN_INI to lblMonthly,
                    LaporanPeriode.TAHUN_INI to lblYearly,
                    LaporanPeriode.SEMUA to lblAll
                )
            }

            // Segmented Bar 1 Baris Penuh (5 Pilihan Periode Tanpa Ikon Berulang)
            Surface(
                shape = RoundedCornerShape(ToyaRadius.md),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp)
                ) {
                    LaporanPeriode.entries.forEach { filter ->
                        val isSelected = !isCustomDateRange && selectedPeriode == filter
                        val label = chipLabels[filter] ?: filter.label

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(10.dp))
                                .semantics { selected = isSelected }
                                .clickable(role = Role.RadioButton) { onSelectPeriode(filter) }
                                .testTag("chip_periode_${filter.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                shadowElevation = if (isSelected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 34.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.sp,
                                            letterSpacing = (-0.25).sp
                                        ),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

