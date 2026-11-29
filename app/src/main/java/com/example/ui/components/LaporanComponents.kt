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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.theme.ToyaNumericTypography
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
                style = ToyaNumericTypography.kpiCard,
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
                style = ToyaNumericTypography.transactionAmount,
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
                        .clickable(role = Role.Button) { expandExpenseCategories = !expandExpenseCategories }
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


