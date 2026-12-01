package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.AccountBalance
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Payments
import com.example.ui.icons.TrendingDown
import com.example.ui.icons.TrendingUp
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.LaporanPeriodSummary
import kotlin.math.roundToInt

/**
 * Bar progres gradien membulat khas Pure Azure & Toska dengan animasi mulus.
 */
@Composable
internal fun LaporanGradientProgressBar(
    progress: Float,
    startColor: Color,
    endColor: Color,
    trackColor: Color,
    height: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "laporan_gradient_progress"
    )
    val barShape = RoundedCornerShape(ToyaRadius.pill)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                    .fillMaxHeight()
                    .clip(barShape)
                    .background(Brush.horizontalGradient(listOf(startColor, endColor)))
            )
        }
    }
}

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
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ToyaNumericFontFamily),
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
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = badgeColor.copy(alpha = if (MaterialTheme.toyaColors.isDark) 0.18f else 0.10f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Kartu Bento Finansial Pure Azure untuk Total Pendapatan Kas Masuk & Total Pengeluaran + Komisi.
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
    val barStart = gradientColors.firstOrNull() ?: accentColor
    val barEnd = gradientColors.lastOrNull() ?: accentColor.copy(alpha = 0.72f)
    val trackBg = toyaColors.waterTrack

    val innerColumn: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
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
                    color = badgeWellBg,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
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

            Spacer(modifier = Modifier.height(3.dp))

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

            Spacer(modifier = Modifier.height(7.dp))

            LaporanGradientProgressBar(
                progress = progress,
                startColor = barStart,
                endColor = barEnd,
                trackColor = trackBg,
                height = 7.dp
            )
        }
    }

    if (embeddedInLedger) {
        Box(modifier = modifier) {
            innerColumn()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
            color = cardBackgroundColor ?: toyaColors.surfaceContainerLowest,
            border = BorderStroke(
                ToyaCardDefaults.borderWidth,
                accentColor.copy(alpha = if (toyaColors.isDark) 0.22f else 0.14f)
            ),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = modifier
        ) {
            innerColumn()
        }
    }
}

/**
 * Kotak Bento mini 2-kolom untuk rincian biaya operasional, komisi kurir, dan arus kasbon.
 * Mendukung aksi ketuk opsional (drill-down langsung ke Tab Rincian) dengan umpan balik taktil.
 */
@Composable
fun LaporanBreakdownBentoTile(
    title: String,
    subtitle: String,
    nominalText: String,
    accentColor: Color,
    iconWellColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    testTagValue: String? = null,
    iconContent: @Composable () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val tileShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val interactiveModifier = if (onClick != null) {
        Modifier
            .clip(tileShape)
            .pressClickEffect(pressedScale = 0.98f, onClick = onClick)
    } else {
        Modifier
    }
    val tagModifier = if (testTagValue != null) Modifier.testTag(testTagValue) else Modifier

    Surface(
        shape = tileShape,
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .then(interactiveModifier)
            .then(tagModifier)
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
                        .clip(RoundedCornerShape(ToyaRadius.sm))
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
                if (onClick != null) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                        contentDescription = stringResource(R.string.laporan_drilldown_hint),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(12.dp)
                    )
                }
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
 * Kartu Arus Kas & Rekonsiliasi Pembayaran bergaya Pure Azure & Toska:
 * - Jembatan Omzet Nota vs Kas Masuk
 * - Bar proporsi Tunai vs Transfer/QRIS teranimasi dengan persentase
 * - Mini bar proporsi kategori biaya langsung terlihat + daftar lengkap yang dapat diperluas.
 */
@Composable
fun LaporanPaymentReconciliationCard(
    summary: LaporanPeriodSummary,
    profitColor: Color,
    lossColor: Color
) {
    val toyaColors = MaterialTheme.toyaColors
    var expandExpenseCategories by remember { mutableStateOf(false) }

    val totalSplitBase = (summary.totalKasTunai + summary.totalKasNonTunai).coerceAtLeast(0.0)
    val rawCashShare = if (totalSplitBase > 0.0) {
        (summary.totalKasTunai / totalSplitBase).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val rawTransferShare = if (totalSplitBase > 0.0) {
        (summary.totalKasNonTunai / totalSplitBase).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val animCashShare by animateFloatAsState(
        targetValue = rawCashShare,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "payment_cash_share"
    )
    val animTransferShare by animateFloatAsState(
        targetValue = rawTransferShare,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "payment_transfer_share"
    )
    val cashPct = (rawCashShare * 100f).roundToInt()
    val transferPct = if (totalSplitBase > 0.0) (100 - cashPct).coerceAtLeast(0) else 0

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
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

            // Omzet Nota (Akrual barang keluar) vs Kas Masuk Tunai & Transfer + Bar Proporsi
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
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = FormatUtils.formatRupiah(summary.totalOmzetPenjualan),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (totalSplitBase > 0.0) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.laporan_payment_split_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.laporan_payment_split_cash_pct, cashPct),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = profitColor
                                    )
                                    Text(
                                        text = stringResource(R.string.laporan_payment_split_transfer_pct, transferPct),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = toyaColors.info
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(toyaColors.waterTrack),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (animCashShare > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(animCashShare.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                            .background(profitColor)
                                    )
                                }
                                if (animTransferShare > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(animTransferShare.coerceAtLeast(0.03f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                            .background(toyaColors.info)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaymentChannelTile(
                            label = stringResource(R.string.laporan_kas_tunai),
                            amount = summary.totalKasTunai,
                            breakdown = stringResource(
                                R.string.laporan_kas_source_breakdown,
                                FormatUtils.formatRupiah(summary.kasTunaiDariJual),
                                FormatUtils.formatRupiah(summary.kasTunaiDariKasbon)
                            ),
                            icon = IconixtoIcons.Linear.Payments,
                            accentColor = profitColor,
                            modifier = Modifier.weight(1f)
                        )
                        PaymentChannelTile(
                            label = stringResource(R.string.laporan_kas_transfer),
                            amount = summary.totalKasNonTunai,
                            breakdown = stringResource(
                                R.string.laporan_kas_source_breakdown,
                                FormatUtils.formatRupiah(summary.kasTransferDariJual),
                                FormatUtils.formatRupiah(summary.kasTransferDariKasbon)
                            ),
                            icon = IconixtoIcons.Linear.AccountBalance,
                            accentColor = toyaColors.info,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Proporsi Kategori Pengeluaran (dengan mini stacked bar langsung terlihat)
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
                                .heightIn(min = 28.dp),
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
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (expandExpenseCategories) {
                                    IconixtoIcons.Linear.ExpandLess
                                } else {
                                    IconixtoIcons.Linear.ExpandMore
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Mini bar komposisi kategori biaya langsung terlihat saat ringkas
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .background(toyaColors.waterTrack),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            summary.expenseCategories.forEach { cat ->
                                val weight = (cat.sharePercent / 100.0).toFloat().coerceAtLeast(0.03f)
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .background(resolvePengeluaranCategoryColor(kategori = cat.kategori))
                                )
                            }
                        }

                        AnimatedVisibility(visible = expandExpenseCategories) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${FormatUtils.formatRupiah(cat.nominal)} • ${FormatUtils.formatPercent(cat.sharePercent, 0)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = lossColor
                                            )
                                        }
                                        LaporanGradientProgressBar(
                                            progress = (cat.sharePercent / 100.0).toFloat().coerceIn(0f, 1f),
                                            startColor = catColor,
                                            endColor = catColor.copy(alpha = 0.65f),
                                            trackColor = toyaColors.waterTrack,
                                            height = 5.dp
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

@Composable
private fun PaymentChannelTile(
    label: String,
    amount: Double,
    breakdown: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            ToyaAdaptiveCurrencyText(
                amount = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 12.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = breakdown,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
