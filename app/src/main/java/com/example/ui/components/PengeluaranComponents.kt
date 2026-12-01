package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.entity.Pengeluaran
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.ExpenseCategoryShare
import com.example.util.ExpenseDateGroup
import com.example.util.ExpensePeriodComparison
import com.example.util.ExpenseSortOrder
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper
import kotlin.math.abs

@Composable
internal fun localizedExpenseCategoryLabel(category: String): String {
    return when (category.trim()) {
        "Semua" -> stringResource(R.string.filter_all)
        "Listrik & Air" -> stringResource(R.string.pengeluaran_cat_listrik_air)
        PengeluaranHelper.CATEGORY_TUTUP_GALON -> stringResource(R.string.pengeluaran_cat_tutup_galon)
        "Filter & Membran" -> stringResource(R.string.pengeluaran_cat_filter_membran)
        "Operasional" -> stringResource(R.string.pengeluaran_cat_operasional)
        "Tisu & Segel Galon" -> stringResource(R.string.pengeluaran_cat_tisu_segel)
        "Bensin & Transport" -> stringResource(R.string.pengeluaran_cat_bensin_transport)
        "Perawatan" -> stringResource(R.string.pengeluaran_cat_perawatan)
        else -> category
    }
}

@Composable
fun PengeluaranSummaryHeroCard(
    summaryTitle: String,
    totalPengeluaran: Double,
    itemCount: Int,
    modifier: Modifier = Modifier,
    topCategoryShare: ExpenseCategoryShare? = null,
    periodComparison: ExpensePeriodComparison? = null,
    comparisonPeriodLabel: String? = null
) {
    val toyaColors = MaterialTheme.toyaColors

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pengeluaran_summary_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroExpenseFlowIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summaryTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (itemCount > 0) {
                                stringResource(
                                    R.string.pengeluaran_avg_per_item,
                                    FormatUtils.formatRupiah(totalPengeluaran / itemCount.toDouble())
                                )
                            } else {
                                stringResource(R.string.pengeluaran_hero_empty_hint)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = stringResource(R.string.pengeluaran_count_badge, itemCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AnimatedContent(
                    targetState = totalPengeluaran,
                    transitionSpec = {
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 5 })
                            .togetherWith(
                                fadeOut(tween(150)) +
                                    slideOutVertically(tween(150)) { -it / 5 }
                            )
                    },
                    label = "pengeluaran_hero_total"
                ) { animatedTotal ->
                    ToyaAdaptiveCurrencyText(
                        amount = animatedTotal,
                        style = ToyaNumericTypography.kpiLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 18.sp,
                        opticalPrefixSplit = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (periodComparison != null && !comparisonPeriodLabel.isNullOrBlank()) {
                    ExpenseTrendDeltaPill(
                        comparison = periodComparison,
                        periodLabel = comparisonPeriodLabel
                    )
                }
            }

            if (itemCount > 0) {
                val avgAmount = totalPengeluaran / itemCount.toDouble()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.md),
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pengeluaran_hero_avg_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            ToyaAdaptiveCurrencyText(
                                amount = avgAmount,
                                style = ToyaNumericTypography.metricCompact,
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.danger,
                                minFontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (topCategoryShare != null) {
                        val catColor = resolvePengeluaranCategoryColor(topCategoryShare.category)
                        val pctText = FormatUtils.formatPercent(
                            topCategoryShare.percentage.toDouble(),
                            decimals = if (topCategoryShare.percentage < 10f && topCategoryShare.percentage > 0f) 1 else 0
                        )
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                                .testTag("pengeluaran_hero_top_category")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pengeluaran_hero_top_cat_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.pengeluaran_hero_top_cat_fmt,
                                            localizedExpenseCategoryLabel(topCategoryShare.category),
                                            pctText
                                        ),
                                        style = ToyaNumericTypography.metricCompact,
                                        fontWeight = FontWeight.Bold,
                                        color = catColor,
                                        maxLines = 1,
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

@Composable
private fun ExpenseTrendDeltaPill(
    comparison: ExpensePeriodComparison,
    periodLabel: String
) {
    val toyaColors = MaterialTheme.toyaColors
    val delta = comparison.deltaPercent
    val isHigher = delta > 0.5
    val isLower = delta < -0.5

    val containerColor = when {
        isLower -> toyaColors.successContainer
        isHigher -> MaterialTheme.colorScheme.errorContainer
        else -> toyaColors.pastelBlueCard
    }
    val contentColor = when {
        isLower -> toyaColors.onSuccessContainer
        isHigher -> MaterialTheme.colorScheme.onErrorContainer
        else -> toyaColors.onPastelCard
    }
    val borderColor = when {
        isLower -> toyaColors.success.copy(alpha = 0.25f)
        isHigher -> MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    }

    val pctFormatted = FormatUtils.formatPercent(abs(delta), decimals = if (abs(delta) < 10.0) 1 else 0)
    val label = when {
        isLower -> stringResource(R.string.pengeluaran_hero_delta_down, pctFormatted, periodLabel)
        isHigher -> stringResource(R.string.pengeluaran_hero_delta_up, pctFormatted, periodLabel)
        else -> stringResource(R.string.pengeluaran_hero_delta_flat, periodLabel)
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.testTag("pengeluaran_hero_trend_delta")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = when {
                    isLower -> IconixtoIcons.Linear.TrendingDown
                    isHigher -> IconixtoIcons.Linear.TrendingUp
                    else -> IconixtoIcons.Linear.Timeline
                },
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PengeluaranProportionCard(
    shares: List<ExpenseCategoryShare>,
    selectedCategory: String,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (shares.isEmpty()) return

    val isCategoryFiltered = !selectedCategory.equals("Semua", ignoreCase = true)
    val toyaColors = MaterialTheme.toyaColors

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pengeluaran_proportion_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.md))
                    .clickable(role = Role.Button, onClick = onToggleExpanded)
                    .testTag("btn_toggle_pengeluaran_proportion")
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            imageVector = IconixtoIcons.Linear.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pengeluaran_proportion_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCategoryFiltered) {
                                stringResource(
                                    R.string.pengeluaran_proportion_filter_active,
                                    localizedExpenseCategoryLabel(selectedCategory)
                                )
                            } else {
                                stringResource(R.string.pengeluaran_proportion_tap_hint)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCategoryFiltered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(ToyaSpacing.sm))
                Surface(
                    shape = CircleShape,
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpanded) {
                                IconixtoIcons.Linear.KeyboardArrowUp
                            } else {
                                IconixtoIcons.Linear.KeyboardArrowDown
                            },
                            contentDescription = stringResource(
                                if (isExpanded) {
                                    R.string.pengeluaran_proportion_collapse_cd
                                } else {
                                    R.string.pengeluaran_proportion_expand_cd
                                }
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Stacked horizontal visual proportion bar
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.waterTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .testTag("pengeluaran_proportion_stacked_bar")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    shares.forEach { share ->
                        val baseColor = resolvePengeluaranCategoryColor(share.category)
                        val isMatch = !isCategoryFiltered ||
                            PengeluaranHelper.matchesCategoryFilter(share.category, selectedCategory)
                        val segmentColor by animateColorAsState(
                            targetValue = if (isMatch) baseColor else baseColor.copy(alpha = 0.22f),
                            animationSpec = tween(180),
                            label = "proportion_segment_${share.category}"
                        )
                        val segmentWeight = share.percentage.coerceAtLeast(1.5f)
                        Box(
                            modifier = Modifier
                                .weight(segmentWeight)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .background(segmentColor)
                        )
                    }
                }
            }

            // Compact top-3 legend visible when collapsed for immediate clarity
            if (!isExpanded) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shares.take(3).forEach { share ->
                        val dotColor = resolvePengeluaranCategoryColor(share.category)
                        val pctText = FormatUtils.formatPercent(
                            share.percentage.toDouble(),
                            decimals = if (share.percentage < 10f && share.percentage > 0f) 1 else 0
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = stringResource(
                                    R.string.pengeluaran_hero_top_cat_fmt,
                                    localizedExpenseCategoryLabel(share.category),
                                    pctText
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shares.forEach { share ->
                        val catColor = resolvePengeluaranCategoryColor(share.category)
                        val catContainer = resolvePengeluaranCategoryContainerColor(share.category)
                        val catOnContainer = resolvePengeluaranCategoryOnContainerColor(share.category)
                        val isSelected = isCategoryFiltered &&
                            PengeluaranHelper.matchesCategoryFilter(share.category, selectedCategory)
                        val rowBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                catContainer
                            } else {
                                toyaColors.surfaceContainerLow
                            },
                            animationSpec = tween(160),
                            label = "proportion_row_bg"
                        )
                        val animatedFraction by animateFloatAsState(
                            targetValue = (share.percentage / 100f).coerceIn(0.02f, 1f),
                            animationSpec = tween(260),
                            label = "proportion_fraction_${share.category}"
                        )

                        val rowTag = "proportion_category_" + share.category.lowercase()
                            .replace("&", "")
                            .trim()
                            .replace(Regex("\\s+"), "_")

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = rowBg,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) catColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.md))
                                .semantics {
                                    this.selected = isSelected
                                }
                                .clickable(role = Role.RadioButton) { onSelectCategory(share.category) }
                                .testTag(rowTag)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) toyaColors.surfaceContainerLowest else catContainer,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                PengeluaranCategoryIcon(
                                                    kategori = share.category,
                                                    tint = if (isSelected) catColor else catOnContainer,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(ToyaSpacing.sm))
                                        Text(
                                            text = localizedExpenseCategoryLabel(share.category),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) catOnContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = if (isSelected) toyaColors.surfaceContainerLowest else catContainer
                                        ) {
                                            Text(
                                                text = FormatUtils.formatPercent(
                                                    share.percentage.toDouble(),
                                                    decimals = if (share.percentage < 10f && share.percentage > 0f) 1 else 0
                                                ),
                                                style = ToyaNumericTypography.badgeCounter,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) catColor else catOnContainer,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.pengeluaran_proportion_items_count, share.itemCount),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(ToyaSpacing.sm))
                                    ToyaAdaptiveCurrencyText(
                                        amount = share.totalAmount,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = toyaColors.danger,
                                        minFontSize = 12.sp,
                                        textAlign = TextAlign.End
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .background(toyaColors.waterTrack)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        catColor.copy(alpha = 0.72f),
                                                        catColor
                                                    )
                                                )
                                            )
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

@Composable
fun PengeluaranListToolbar(
    itemCount: Int,
    sortOrder: ExpenseSortOrder,
    onCycleSortOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val sortLabel = when (sortOrder) {
        ExpenseSortOrder.TERBARU -> stringResource(R.string.pengeluaran_sort_newest)
        ExpenseSortOrder.NOMINAL_TERTINGGI -> stringResource(R.string.pengeluaran_sort_highest)
        ExpenseSortOrder.NOMINAL_TERENDAH -> stringResource(R.string.pengeluaran_sort_lowest)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.pengeluaran_list_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.pastelBlueCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Text(
                    text = itemCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .heightIn(min = ToyaSize.touchTarget)
                .clip(RoundedCornerShape(ToyaRadius.pill))
                .clickable(role = Role.Button, onClick = onCycleSortOrder)
                .testTag("btn_sort_pengeluaran"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = if (sortOrder == ExpenseSortOrder.TERBARU) {
                    toyaColors.surfaceContainerLowest
                } else {
                    toyaColors.pastelBlueCard
                },
                border = BorderStroke(
                    1.dp,
                    if (sortOrder == ExpenseSortOrder.TERBARU) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Sort,
                        contentDescription = stringResource(R.string.pengeluaran_sort_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = sortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sortOrder == ExpenseSortOrder.TERBARU) {
                            MaterialTheme.colorScheme.onSurface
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
}

@Composable
fun PengeluaranDateGroupHeader(
    group: ExpenseDateGroup,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("pengeluaran_date_group_${group.dayKey}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ToyaIconBadge(
            containerColor = toyaColors.pastelBlueCard,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            size = 26.dp,
            cornerRadius = ToyaRadius.xs
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = group.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        )
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
        ) {
            Text(
                text = stringResource(
                    R.string.pengeluaran_group_count_subtotal,
                    group.items.size,
                    FormatUtils.formatRupiah(group.subtotal)
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PengeluaranItemCard(
    item: Pengeluaran,
    searchQuery: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onRepeat: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val kategoriColor = resolvePengeluaranCategoryColor(
        kategori = item.kategori,
        namaItem = item.nama_item
    )
    val kategoriContainer = resolvePengeluaranCategoryContainerColor(
        kategori = item.kategori,
        namaItem = item.nama_item
    )
    val kategoriOnContainer = resolvePengeluaranCategoryOnContainerColor(
        kategori = item.kategori,
        namaItem = item.nama_item
    )

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(ToyaCardDefaults.cornerRadius))
            .pressClickEffect(pressedScale = 0.985f, onClick = onEdit)
            .testTag("pengeluaran_item_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = kategoriContainer,
                        borderColor = kategoriColor.copy(alpha = 0.28f),
                        size = 42.dp,
                        cornerRadius = ToyaRadius.md
                    ) {
                        PengeluaranCategoryIcon(
                            kategori = item.kategori,
                            namaItem = item.nama_item,
                            tint = kategoriOnContainer,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    HighlightedSearchText(
                        text = item.nama_item,
                        query = searchQuery,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                ToyaAdaptiveCurrencyText(
                    amount = item.nominal,
                    customText = "- ${FormatUtils.formatRupiah(item.nominal)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = toyaColors.danger,
                    minFontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.wrapContentWidth()
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(end = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = kategoriContainer,
                        border = BorderStroke(1.dp, kategoriColor.copy(alpha = 0.26f)),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        HighlightedSearchText(
                            text = localizedExpenseCategoryLabel(item.kategori),
                            query = searchQuery,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = kategoriOnContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = FormatUtils.formatDateTime(item.tanggal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (onRepeat != null) {
                        IconButton(
                            onClick = onRepeat,
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_repeat_pengeluaran_${item.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(toyaColors.successContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ContentCopy,
                                    contentDescription = stringResource(R.string.pengeluaran_action_repeat_cd),
                                    tint = toyaColors.onSuccessContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_edit_pengeluaran_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(toyaColors.pastelBlueCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = stringResource(R.string.pengeluaran_action_edit_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_delete_pengeluaran_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Delete,
                                contentDescription = stringResource(R.string.pengeluaran_action_delete_cd),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
