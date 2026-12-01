package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.HydroExpenseFlowIcon
import com.example.ui.components.PengeluaranCategoryIcon
import com.example.ui.components.localizedExpenseCategoryLabel
import com.example.ui.components.resolvePengeluaranCategoryColor
import com.example.ui.components.resolvePengeluaranCategoryContainerColor
import com.example.ui.components.resolvePengeluaranCategoryOnContainerColor
import com.example.ui.icons.*
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper

@Composable
internal fun PengeluaranDateFilterRow(
    selectedFilter: PengeluaranDateFilter,
    customStartMillis: Long,
    customEndMillis: Long,
    onSelectFilter: (PengeluaranDateFilter) -> Unit,
    onOpenCustomRangePicker: () -> Unit,
    onResetCustomRange: () -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelMedium
    val toyaColors = MaterialTheme.toyaColors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 2.dp)
            ) {
                val availableWidth = maxWidth
                val availableWidthPx = with(density) { availableWidth.toPx() }
                val gap = when {
                    availableWidth < 340.dp -> 2.dp
                    availableWidth < 400.dp -> 3.dp
                    else -> 4.dp
                }
                val innerHorizontal = when {
                    availableWidth < 340.dp -> 4.dp
                    availableWidth < 400.dp -> 6.dp
                    else -> 8.dp
                }
                val baseFontSize = 12.sp
                val weights = remember {
                    PengeluaranDateFilter.entries.map { option ->
                        when (option) {
                            PengeluaranDateFilter.SEMUA -> 0.88f
                            PengeluaranDateFilter.HARI_INI -> 0.96f
                            PengeluaranDateFilter.MINGGU_INI -> 1.14f
                            PengeluaranDateFilter.BULAN_INI -> 1.04f
                            PengeluaranDateFilter.RENTANG -> 1.15f
                        }
                    }
                }
                val totalWeight = remember { weights.sum() }
                val totalGapsPx = with(density) { gap.toPx() * (PengeluaranDateFilter.entries.size - 1) }
                val usableTrackPx = (availableWidthPx - totalGapsPx).coerceAtLeast(0f)
                val innerPadPx = with(density) { (innerHorizontal * 2).toPx() }
                val iconExtraPx = with(density) {
                    (if (availableWidth < 360.dp) 12.dp else 13.dp).toPx() + 3.dp.toPx()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PengeluaranDateFilter.entries.forEachIndexed { idx, option ->
                        val isSelected = selectedFilter == option
                        val itemWeight = weights[idx]
                        val labelText = stringResource(option.labelRes)

                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(160),
                            label = "exp_date_bg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(160),
                            label = "exp_date_fg"
                        )

                        val slotWidthPx = usableTrackPx * (itemWeight / totalWeight)
                        val decorPx = innerPadPx + if (option == PengeluaranDateFilter.RENTANG) iconExtraPx else 0f
                        val labelBudgetPx = (slotWidthPx - decorPx).toInt().coerceAtLeast(0)
                        val initialFont = baseFontSize.value.coerceAtLeast(12f).sp
                        val labelFontSize = remember(labelText, labelBudgetPx, initialFont, baseLabelStyle) {
                            if (labelBudgetPx <= 0) {
                                initialFont
                            } else {
                                var candidate = initialFont.value
                                var step = 0
                                while (candidate > 12f && step < 4) {
                                    val measured = textMeasurer.measure(
                                        text = labelText,
                                        style = baseLabelStyle.copy(
                                            fontSize = candidate.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        constraints = Constraints(maxWidth = Int.MAX_VALUE)
                                    )
                                    if (measured.size.width <= labelBudgetPx) break
                                    candidate = (candidate - 0.5f).coerceAtLeast(12f)
                                    step++
                                }
                                candidate.sp
                            }
                        }

                        val shape = RoundedCornerShape(ToyaRadius.pill)
                        Box(
                            modifier = Modifier
                                .weight(itemWeight)
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(shape)
                                .semantics {
                                    this.selected = isSelected
                                }
                                .clickable(role = Role.RadioButton) { onSelectFilter(option) }
                                .testTag("filter_date_${option.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = shape,
                                color = containerColor,
                                shadowElevation = if (isSelected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = innerHorizontal, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (option == PengeluaranDateFilter.RENTANG) {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.DateRange,
                                            contentDescription = null,
                                            tint = contentColor,
                                            modifier = Modifier.size(if (availableWidth < 360.dp) 12.dp else 13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = labelText,
                                        style = baseLabelStyle.copy(
                                            fontSize = labelFontSize,
                                            lineHeight = (labelFontSize.value + 2f).sp
                                        ),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedFilter == PengeluaranDateFilter.RENTANG) {
            val startStr = FormatUtils.formatDateUi(customStartMillis)
            val endStr = FormatUtils.formatDateUi(customEndMillis)
            val rangeLabel = if (startStr == endStr) startStr else stringResource(R.string.pengeluaran_date_range_fmt, startStr, endStr)

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.pastelBlueCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.lg))
                    .clickable(role = Role.Button) { onOpenCustomRangePicker() }
                    .testTag("banner_pengeluaran_custom_range")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pengeluaran_range_banner, rangeLabel),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onPastelCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .clickable(role = Role.Button) { onResetCustomRange() }
                            .testTag("btn_pengeluaran_reset_custom_range"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Clear,
                                    contentDescription = stringResource(R.string.pengeluaran_reset_date_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.action_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
internal fun PengeluaranCategoryFilterRow(
    selectedCategory: String,
    categoryCounts: Map<String, Int>,
    onSelectCategory: (String) -> Unit
) {
    val filterCategories = remember { listOf("Semua") + PengeluaranHelper.CANONICAL_CATEGORIES }

    @Composable
    fun resolveCategoryAccent(category: String): Color {
        return if (category.equals("Semua", ignoreCase = true)) {
            MaterialTheme.colorScheme.primary
        } else {
            resolvePengeluaranCategoryColor(category)
        }
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pengeluaran_category_filter_row"),
        contentPadding = PaddingValues(horizontal = ToyaSpacing.pageHorizontal),
        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(filterCategories, key = { it }) { cat ->
            val isSelected = selectedCategory == cat
            val count = categoryCounts[cat] ?: 0
            val accentColor = resolveCategoryAccent(cat)
            val isAll = cat == "Semua"
            val catContainer = if (isAll) MaterialTheme.colorScheme.primary else resolvePengeluaranCategoryContainerColor(cat)
            val catOnContainer = if (isAll) MaterialTheme.colorScheme.onPrimary else resolvePengeluaranCategoryOnContainerColor(cat)

            val toyaColors = MaterialTheme.toyaColors
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) catContainer else toyaColors.surfaceContainerLowest,
                animationSpec = tween(160),
                label = "cat_pill_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) catOnContainer else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(160),
                label = "cat_pill_fg"
            )

            val shape = RoundedCornerShape(ToyaRadius.pill)
            val pillTag = remember(cat) {
                "filter_category_" + cat.lowercase()
                    .replace("&", "")
                    .trim()
                    .replace(Regex("\\s+"), "_")
            }

            Box(
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(shape)
                    .semantics {
                        this.selected = isSelected
                    }
                    .clickable(role = Role.RadioButton) { onSelectCategory(cat) }
                    .testTag(pillTag),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = shape,
                    color = containerColor,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected && isAll -> MaterialTheme.colorScheme.primary
                            isSelected -> accentColor.copy(alpha = 0.42f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAll) {
                            HydroExpenseFlowIcon(
                                tint = if (isSelected) contentColor else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            PengeluaranCategoryIcon(
                                kategori = cat,
                                tint = if (isSelected) contentColor else accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = localizedExpenseCategoryLabel(cat),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (count > 0) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = when {
                                    isSelected && isAll -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                    isSelected -> accentColor.copy(alpha = 0.2f)
                                    else -> toyaColors.surfaceContainerLow
                                }
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
