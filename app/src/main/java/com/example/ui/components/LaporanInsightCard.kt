package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.ExpenseFlow
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Inventory2
import com.example.ui.icons.Schedule
import com.example.ui.icons.TrendingDown
import com.example.ui.icons.TrendingUp
import com.example.ui.icons.WarningAmber
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.viewmodel.LaporanUiComputedState
import kotlin.math.roundToInt

private data class LaporanInsightEntry(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: Color,
    val containerColor: Color,
    val onContainerColor: Color,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Kartu Wawasan Keuangan (Executive Financial Intelligence Strip) berbasis data riil periode aktif.
 * Merangkum kesehatan margin, rasio kas tertagih / piutang menunggak, serta pos biaya terbesar
 * atau produk andalan dengan pintasan ketuk langsung ke rincian terkait.
 */
@Composable
fun LaporanFinancialInsightCard(
    activeState: LaporanUiComputedState,
    profitColor: Color,
    lossColor: Color,
    onOpenExpenses: () -> Unit,
    onOpenKasbonTransactions: () -> Unit,
    onOpenKasbonCustomers: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = activeState.summary
    if (!summary.hasPeriodActivity) return

    val toyaColors = MaterialTheme.toyaColors
    val aging = activeState.kasbonAgingSummary
    val formattedMargin = FormatUtils.formatPercent(summary.marginLabaPersen)

    val insights = buildList {
        // 1. Evaluasi Kesehatan Margin Periode Aktif
        when {
            summary.labaBersih < 0.0 -> add(
                LaporanInsightEntry(
                    id = "margin_deficit",
                    title = stringResource(R.string.laporan_insight_margin_deficit_title, formattedMargin),
                    description = stringResource(R.string.laporan_insight_margin_deficit_desc),
                    icon = IconixtoIcons.Linear.TrendingDown,
                    accentColor = lossColor,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onContainerColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_detail),
                    onAction = onOpenExpenses
                )
            )
            summary.marginLabaPersen >= 45.0 -> add(
                LaporanInsightEntry(
                    id = "margin_excellent",
                    title = stringResource(R.string.laporan_insight_margin_excellent_title, formattedMargin),
                    description = stringResource(R.string.laporan_insight_margin_excellent_desc),
                    icon = IconixtoIcons.Linear.CheckCircle,
                    accentColor = profitColor,
                    containerColor = toyaColors.successContainer,
                    onContainerColor = toyaColors.onSuccessContainer
                )
            )
            summary.marginLabaPersen >= 20.0 -> add(
                LaporanInsightEntry(
                    id = "margin_good",
                    title = stringResource(R.string.laporan_insight_margin_good_title, formattedMargin),
                    description = stringResource(R.string.laporan_insight_margin_good_desc),
                    icon = IconixtoIcons.Linear.TrendingUp,
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerColor = toyaColors.pastelBlueCard,
                    onContainerColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            else -> add(
                LaporanInsightEntry(
                    id = "margin_tight",
                    title = stringResource(R.string.laporan_insight_margin_tight_title, formattedMargin),
                    description = stringResource(R.string.laporan_insight_margin_tight_desc),
                    icon = IconixtoIcons.Linear.WarningAmber,
                    accentColor = toyaColors.warning,
                    containerColor = toyaColors.warningContainer,
                    onContainerColor = toyaColors.onWarningContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_detail),
                    onAction = onOpenExpenses
                )
            )
        }

        // 2. Prioritas Piutang Menunggak >30 Hari atau Rasio Kas Tertagih
        if (aging.bucketOver30Amount > 0.0 && aging.bucketOver30Count > 0) {
            add(
                LaporanInsightEntry(
                    id = "kasbon_overdue",
                    title = stringResource(
                        R.string.laporan_insight_overdue_title,
                        FormatUtils.formatRupiah(aging.bucketOver30Amount)
                    ),
                    description = stringResource(
                        R.string.laporan_insight_overdue_desc,
                        aging.bucketOver30Count
                    ),
                    icon = IconixtoIcons.Linear.Schedule,
                    accentColor = lossColor,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onContainerColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_collect),
                    onAction = onOpenKasbonCustomers
                )
            )
        } else if (summary.piutangKasbonPeriode > 0.0 && summary.collectionRatio < 0.90f) {
            add(
                LaporanInsightEntry(
                    id = "collection_ratio",
                    title = stringResource(
                        R.string.laporan_insight_collection_title,
                        (summary.collectionRatio * 100f).roundToInt()
                    ),
                    description = stringResource(
                        R.string.laporan_insight_collection_desc,
                        FormatUtils.formatRupiah(summary.piutangKasbonPeriode)
                    ),
                    icon = IconixtoIcons.Linear.WarningAmber,
                    accentColor = toyaColors.warning,
                    containerColor = toyaColors.warningContainer,
                    onContainerColor = toyaColors.onWarningContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_detail),
                    onAction = onOpenKasbonTransactions
                )
            )
        }

        // 3. Pos Biaya Terbesar atau Produk Andalan Periode Ini
        val topExpense = summary.expenseCategories.firstOrNull()
        val topProduct = summary.productBreakdown.firstOrNull()
        if (topExpense != null && topExpense.nominal > 0.0) {
            add(
                LaporanInsightEntry(
                    id = "top_cost",
                    title = stringResource(
                        R.string.laporan_insight_top_cost_title,
                        localizedExpenseCategoryLabel(topExpense.kategori),
                        FormatUtils.formatRupiah(topExpense.nominal)
                    ),
                    description = stringResource(
                        R.string.laporan_insight_top_cost_desc,
                        FormatUtils.formatPercent(topExpense.sharePercent, 0)
                    ),
                    icon = IconixtoIcons.Linear.ExpenseFlow,
                    accentColor = toyaColors.warning,
                    containerColor = toyaColors.warningContainer,
                    onContainerColor = toyaColors.onWarningContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_detail),
                    onAction = onOpenExpenses
                )
            )
        } else if (topProduct != null && topProduct.totalGalon > 0) {
            add(
                LaporanInsightEntry(
                    id = "top_product",
                    title = stringResource(R.string.laporan_insight_top_product_title, topProduct.namaProduk),
                    description = stringResource(
                        R.string.laporan_insight_top_product_desc,
                        FormatUtils.formatNumber(topProduct.totalGalon),
                        FormatUtils.formatPercent(topProduct.sharePercent, 0)
                    ),
                    icon = IconixtoIcons.Linear.Inventory2,
                    accentColor = toyaColors.waterCyan,
                    containerColor = toyaColors.pastelBlueCard,
                    onContainerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionLabel = stringResource(R.string.laporan_insight_action_detail),
                    onAction = onOpenAnalytics
                )
            )
        }
    }.take(3)

    if (insights.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        ),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_laporan_financial_insights")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = toyaColors.pastelBlueCard,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    size = 38.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.laporan_insight_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                insights.forEach { entry ->
                    LaporanInsightRow(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun LaporanInsightRow(entry: LaporanInsightEntry) {
    val toyaColors = MaterialTheme.toyaColors
    val rowShape = RoundedCornerShape(ToyaRadius.lg)
    val clickableModifier = if (entry.onAction != null) {
        Modifier
            .clip(rowShape)
            .pressClickEffect(pressedScale = 0.985f, onClick = entry.onAction)
    } else {
        Modifier
    }

    Surface(
        shape = rowShape,
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, entry.accentColor.copy(alpha = 0.20f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (entry.onAction != null) ToyaSize.touchTarget else 0.dp)
            .then(clickableModifier)
            .testTag("insight_laporan_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(ToyaRadius.sm))
                    .background(entry.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = entry.onContainerColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.actionLabel != null && entry.onAction != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = entry.containerColor,
                    border = BorderStroke(1.dp, entry.accentColor.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = entry.actionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = entry.onContainerColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                            contentDescription = null,
                            tint = entry.onContainerColor,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}
