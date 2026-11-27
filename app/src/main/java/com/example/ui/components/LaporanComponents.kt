package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.ui.icons.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OnRankBronze
import com.example.ui.theme.OnRankGold
import com.example.ui.theme.OnRankSilver
import com.example.ui.theme.ToyaMonoFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FinancialTrendPoint
import com.example.util.FormatUtils
import com.example.util.KasbonAgingSummary
import com.example.util.KasbonLogDetail
import com.example.util.LaporanFinanceCalculator
import com.example.util.LaporanPeriodSummary
import com.example.util.RankingEntryUi
import com.example.util.RankingMetricsHelper
import com.example.util.RankingSortMode
import kotlin.math.roundToInt

/**
 * Titik legenda berwarna di dalam sub-panel Komposisi Arus Kas Hero Card.
 */
@Composable
fun LaporanCashflowLegendDot(
    color: Color,
    label: String,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = com.example.ui.theme.ToyaNumericFontFamily),
            color = labelColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Lencana persentase pertumbuhan kas masuk bulan ini dibanding bulan sebelumnya.
 */
@Composable
fun LaporanMonthlyComparisonBadge(
    bulanIni: Double,
    bulanLalu: Double,
    upColor: Color,
    downColor: Color
) {
    val isPreviousZero = bulanLalu <= 0.0
    val growthPercent = if (!isPreviousZero) {
        ((bulanIni - bulanLalu) / bulanLalu) * 100.0
    } else {
        0.0
    }
    val isUp = isPreviousZero || growthPercent >= 0.0
    val badgeColor = when {
        isPreviousZero -> MaterialTheme.colorScheme.primary
        isUp -> upColor
        else -> downColor
    }
    val badgeIcon = if (isUp) {
        IconixtoIcons.Linear.TrendingUp
    } else {
        IconixtoIcons.Linear.TrendingDown
    }
    val newMonthLabel = stringResource(R.string.laporan_hero_new_this_month)
    val vsLastMonthLabel = stringResource(R.string.laporan_vs_last_month)
    val badgeText = when {
        isPreviousZero -> newMonthLabel
        growthPercent > 0.0 -> "+${growthPercent.roundToInt()}% $vsLastMonthLabel"
        growthPercent < 0.0 -> "${growthPercent.roundToInt()}% $vsLastMonthLabel"
        else -> "0% $vsLastMonthLabel"
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.chip),
        color = MaterialTheme.toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Kolom ledger finansial Swiss untuk Total Pendapatan Kas Masuk dan Total Pengeluaran + Komisi.
 */
@Composable
fun LaporanBentoFinancialCard(
    modifier: Modifier = Modifier,
    gradientColors: List<Color>,
    label: String,
    amount: String,
    subtitle: String,
    accentColor: Color,
    progress: Float,
    badgePercentOverride: String? = null,
    embeddedInLedger: Boolean = false,
    cardBackgroundColor: Color? = null,
    comparisonBadge: (@Composable () -> Unit)? = null,
    iconContent: @Composable () -> Unit
) {
    val badgeText = badgePercentOverride ?: "${(progress.coerceIn(0f, 1f) * 100).toInt()}%"
    val toyaColors = MaterialTheme.toyaColors
    val badgeWellBg = accentColor.copy(alpha = if (toyaColors.isDark) 0.18f else 0.11f)
    val trackBg = toyaColors.waterTrack
    val innerColumn: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = badgeWellBg,
                    borderColor = accentColor.copy(alpha = 0.24f),
                    size = 38.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    iconContent()
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = badgeWellBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            ToyaAdaptiveCurrencyText(
                amount = 0.0,
                customText = amount,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )

            if (comparisonBadge != null) {
                Spacer(modifier = Modifier.height(6.dp))
                comparisonBadge()
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill)),
                color = accentColor,
                trackColor = trackBg
            )
        }
    }

    if (embeddedInLedger) {
        Box(modifier = modifier) {
            innerColumn()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.bentoCard),
            color = cardBackgroundColor ?: toyaColors.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp,
            modifier = modifier
        ) {
            innerColumn()
        }
    }
}

/**
 * Kotak Bento mini 2-kolom untuk rincian biaya operasional, komisi kurir, dan arus kasbon.
 */
@Composable
fun LaporanBreakdownBentoTile(
    title: String,
    subtitle: String,
    nominalText: String,
    accentColor: Color,
    iconWellColor: Color,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(ToyaRadius.md))
                        .background(iconWellColor)
                ) {
                    iconContent()
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ToyaAdaptiveCurrencyText(
                amount = 0.0,
                customText = nominalText,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Baris rincian finansial Soft UI dengan ikon melingkar dan nominal adaptif.
 */
@Composable
fun LaporanFinancialBreakdownRow(
    gradientColors: List<Color>,
    title: String,
    subtitle: String,
    nominalText: String,
    accentColor: Color,
    iconContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ToyaIconBadge(
                containerColor = accentColor,
                borderColor = accentColor,
                size = 42.dp,
                cornerRadius = 21.dp
            ) {
                iconContent()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        ToyaAdaptiveCurrencyText(
            amount = 0.0,
            customText = nominalText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            minFontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 148.dp)
        )
    }
}

/**
 * Kartu Arus Kas & Rekonsiliasi Pembayaran (Omzet Nota vs Kas Masuk Tunai/Transfer + Proporsi Kategori Biaya).
 */
@Composable
fun LaporanPaymentReconciliationCard(
    summary: LaporanPeriodSummary,
    profitColor: Color,
    lossColor: Color
) {
    val toyaColors = MaterialTheme.toyaColors
    var expandExpenseCategories by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = toyaColors.pastelBlueCard,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    size = 40.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.laporan_cash_bridge_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.laporan_omzet_nota_desc,
                            summary.filteredTx.size,
                            summary.lunasCount,
                            summary.dpCount,
                            summary.fullKasbonCount
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Omzet Nota (Akrual barang keluar) vs Kas Masuk Tunai & Transfer
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.laporan_omzet_nota),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = FormatUtils.formatRupiah(summary.totalOmzetPenjualan),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = toyaColors.sheetSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Payments,
                                        contentDescription = null,
                                        tint = profitColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.laporan_kas_tunai),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = toyaColors.onPastelCardMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                ToyaAdaptiveCurrencyText(
                                    amount = summary.totalKasTunai,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = toyaColors.onPastelCard,
                                    minFontSize = 12.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = stringResource(
                                        R.string.laporan_kas_source_breakdown,
                                        FormatUtils.formatRupiah(summary.kasTunaiDariJual),
                                        FormatUtils.formatRupiah(summary.kasTunaiDariKasbon)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = toyaColors.onPastelCardMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = toyaColors.sheetSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.AccountBalance,
                                        contentDescription = null,
                                        tint = toyaColors.info,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.laporan_kas_transfer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = toyaColors.onPastelCardMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                ToyaAdaptiveCurrencyText(
                                    amount = summary.totalKasNonTunai,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = toyaColors.onPastelCard,
                                    minFontSize = 12.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = stringResource(
                                        R.string.laporan_kas_source_breakdown,
                                        FormatUtils.formatRupiah(summary.kasTransferDariJual),
                                        FormatUtils.formatRupiah(summary.kasTransferDariKasbon)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = toyaColors.onPastelCardMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Proporsi Kategori Pengeluaran (dapat diperluas jika ada pengeluaran)
            if (summary.expenseCategories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                val toggleShape = RoundedCornerShape(ToyaRadius.lg)
                Surface(
                    shape = toggleShape,
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(toggleShape)
                        .clickable { expandExpenseCategories = !expandExpenseCategories }
                        .testTag("btn_toggle_expense_categories")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 32.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.tx_filter_count_fmt,
                                    stringResource(R.string.laporan_expense_category_title),
                                    summary.expenseCategories.size
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (expandExpenseCategories) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = expandExpenseCategories) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.expenseCategories.forEach { cat ->
                                    val catColor = resolvePengeluaranCategoryColor(kategori = cat.kategori)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                PengeluaranCategoryIcon(
                                                    kategori = cat.kategori,
                                                    tint = catColor,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.laporan_expense_category_row_fmt,
                                                        localizedExpenseCategoryLabel(cat.kategori),
                                                        cat.count
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${FormatUtils.formatRupiah(cat.nominal)} • ${FormatUtils.formatPercent(cat.sharePercent, 0)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = lossColor
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (cat.sharePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(ToyaRadius.xs)),
                                            color = catColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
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
}

/**
 * Grafik batang interaktif Tren Arus Kas (Harian atau Bulanan) menggunakan Compose Canvas + selector sentuh.
 */
@Composable
fun LaporanTrendChartCard(
    trendPoints: List<FinancialTrendPoint>,
    isMonthly: Boolean,
    profitColor: Color,
    lossColor: Color
) {
    if (trendPoints.size < 2) return

    val toyaColors = MaterialTheme.toyaColors
    val visiblePoints = remember(trendPoints) {
        if (trendPoints.size > 14) trendPoints.takeLast(14) else trendPoints
    }
    var selectedIdx by remember(visiblePoints) { mutableIntStateOf(visiblePoints.lastIndex) }
    val safeSelectedIdx = selectedIdx.coerceIn(0, visiblePoints.lastIndex)
    val selectedPoint = visiblePoints[safeSelectedIdx]
    val maxVal = remember(visiblePoints) {
        visiblePoints.maxOf { maxOf(it.kasMasuk, it.bebanKeluar) }.coerceAtLeast(1.0)
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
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
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Timeline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isMonthly) {
                                stringResource(R.string.laporan_trend_title_monthly)
                            } else {
                                stringResource(R.string.laporan_trend_title_daily)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.laporan_trend_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(profitColor))
                    Text(
                        text = stringResource(R.string.laporan_trend_legend_in),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(lossColor))
                    Text(
                        text = stringResource(R.string.laporan_trend_legend_out),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Kartu detail titik terpilih
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            color = toyaColors.onPastelCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.laporan_trend_selected_breakdown,
                                FormatUtils.formatRupiah(selectedPoint.kasMasuk),
                                FormatUtils.formatRupiah(selectedPoint.bebanKeluar)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = toyaColors.onPastelCardMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatRupiah(selectedPoint.labaBersih),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selectedPoint.labaBersih >= 0.0) profitColor else lossColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Batang grafik bergulir horizontal dengan bentuk kapsul membulat (Soft UI)
            val scrollState = rememberScrollState()
            val jtSuffix = stringResource(R.string.laporan_axis_million_suffix)
            val rbSuffix = stringResource(R.string.laporan_axis_thousand_suffix)
            val yMaxLabel = remember(maxVal, jtSuffix, rbSuffix) { formatCompactAxisRupiah(maxVal, jtSuffix, rbSuffix) }
            val yMidLabel = remember(maxVal, jtSuffix, rbSuffix) { formatCompactAxisRupiah(maxVal * 0.5, jtSuffix, rbSuffix) }
            val yZeroLabel = stringResource(R.string.laporan_chart_axis_zero)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 6.dp, end = 8.dp)
                        .height(100.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = yMaxLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = yMidLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                    Text(
                        text = yZeroLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    visiblePoints.forEachIndexed { index, point ->
                        val isSelected = index == safeSelectedIdx
                        val inFraction = (point.kasMasuk / maxVal).toFloat().coerceIn(0f, 1f)
                        val outFraction = (point.bebanKeluar / maxVal).toFloat().coerceIn(0f, 1f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.lg))
                                .background(
                                    if (isSelected) {
                                        toyaColors.pastelBlueCard
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { selectedIdx = index }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .testTag("trend_bar_$index")
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(100.dp)
                            ) {
                                val baseY = size.height
                                val barWidth = (size.width * 0.38f).coerceAtLeast(10.dp.toPx())
                                val gap = 4.dp.toPx()
                                val startX = (size.width - (barWidth * 2f + gap)) / 2f
                                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                                val inHeight = if (point.kasMasuk > 0.0) (inFraction * (baseY - 4.dp.toPx())).coerceAtLeast(barWidth) else 0f
                                if (inHeight > 0f) {
                                    drawRoundRect(
                                        color = if (isSelected) profitColor else profitColor.copy(alpha = 0.55f),
                                        topLeft = Offset(startX, baseY - inHeight),
                                        size = Size(barWidth, inHeight),
                                        cornerRadius = radius
                                    )
                                }

                                val outHeight = if (point.bebanKeluar > 0.0) (outFraction * (baseY - 4.dp.toPx())).coerceAtLeast(barWidth) else 0f
                                if (outHeight > 0f) {
                                    drawRoundRect(
                                        color = if (isSelected) lossColor else lossColor.copy(alpha = 0.55f),
                                        topLeft = Offset(startX + barWidth + gap, baseY - outHeight),
                                        size = Size(barWidth, outHeight),
                                        cornerRadius = radius
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = point.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.example.ui.theme.ToyaNumericFontFamily,
                                    fontSize = 12.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

private fun formatCompactAxisRupiah(value: Double, jtSuffix: String, rbSuffix: String): String {
    return when {
        value >= 1_000_000.0 -> String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f%s", value / 1_000_000.0, jtSuffix)
        value >= 1_000.0 -> "${(value / 1_000.0).roundToInt()}$rbSuffix"
        else -> value.roundToInt().toString()
    }
}

/**
 * Kartu Kesehatan Umur Piutang Kasbon Aktif.
 */
@Composable
fun LaporanAgingCard(
    agingSummary: KasbonAgingSummary,
    onOpenKasbonCustomers: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors

    if (agingSummary.totalActiveReceivable > 0.0 || agingSummary.totalActiveNotes > 0) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.bentoCard),
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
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
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.warning
                    )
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
                        accentColor = toyaColors.info,
                        modifier = Modifier.weight(1f)
                    )
                    AgingBucketChip(
                        title = stringResource(R.string.laporan_aging_bucket_8_30),
                        count = agingSummary.bucket8To30Count,
                        amount = agingSummary.bucket8To30Amount,
                        accentColor = toyaColors.warning,
                        modifier = Modifier.weight(1f)
                    )
                    AgingBucketChip(
                        title = stringResource(R.string.laporan_aging_bucket_over_30),
                        count = agingSummary.bucketOver30Count,
                        amount = agingSummary.bucketOver30Amount,
                        accentColor = toyaColors.danger,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenKasbonCustomers,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = toyaColors.warning),
                    border = BorderStroke(1.dp, toyaColors.warning.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_open_kasbon_from_laporan")
                ) {
                    Text(
                        text = stringResource(R.string.laporan_aging_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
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
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = accentColor.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ToyaAdaptiveCurrencyText(
                amount = amount,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.laporan_aging_nota_count, count),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    val rankColor = when (rank) {
        1 -> toyaColors.rankGold
        2 -> toyaColors.rankSilver
        3 -> toyaColors.rankBronze
        else -> MaterialTheme.colorScheme.primary
    }
    val shape = RoundedCornerShape(14.dp)
    val shareText = RankingMetricsHelper.formatOmzetSharePercent(entry.omzetSharePercent)
    val animatedProgress by animateFloatAsState(
        targetValue = entry.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "rankingProgress"
    )

    Surface(
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onClick)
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
                    val rankBadgeTextColor = when {
                        rank <= 3 && toyaColors.isDark -> when (rank) {
                            1 -> OnRankGold
                            2 -> OnRankSilver
                            else -> OnRankBronze
                        }
                        rank <= 3 -> MaterialTheme.colorScheme.onPrimary
                        else -> rankColor
                    }
                    ToyaIconBadge(
                        containerColor = if (rank <= 3) rankColor else rankColor.copy(alpha = 0.14f),
                        borderColor = if (rank <= 3) rankColor else rankColor.copy(alpha = 0.14f),
                        size = 34.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = rankBadgeTextColor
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
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.chip),
                    color = if (sortMode == RankingSortMode.GALON) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        toyaColors.surfaceContainerLow
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        HydroGalonIcon(
                            tint = if (sortMode == RankingSortMode.GALON) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${FormatUtils.formatNumber(entry.totalGalon)} ${stringResource(R.string.unit_galon)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = if (sortMode == RankingSortMode.GALON) {
                                toyaColors.onPastelCard
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false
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
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                ToyaAdaptiveCurrencyText(
                    amount = entry.totalPendapatan,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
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
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = rankColor,
                trackColor = toyaColors.waterTrack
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
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.md),
                color = MaterialTheme.toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
