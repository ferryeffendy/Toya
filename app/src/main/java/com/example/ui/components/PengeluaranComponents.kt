package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.example.ui.icons.*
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Pengeluaran
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.ExpenseCategoryShare
import com.example.util.ExpenseDateGroup
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper

@Composable
internal fun localizedExpenseCategoryLabel(category: String): String {
    return when (category.trim()) {
        "Semua" -> stringResource(R.string.filter_all)
        "Listrik & Air" -> stringResource(R.string.pengeluaran_cat_listrik_air)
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
    topCategoryShare: ExpenseCategoryShare? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val azureTint = MaterialTheme.colorScheme.primary
    val waveBack = azureTint.copy(alpha = 0.04f)
    val waveFront = azureTint.copy(alpha = 0.075f)

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pengeluaran_summary_hero_card")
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
                            modifier = Modifier.size(19.dp)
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.24f))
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

            ToyaAdaptiveCurrencyText(
                amount = totalPengeluaran,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 26.sp,
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 16.sp,
                opticalPrefixSplit = true,
                modifier = Modifier.fillMaxWidth()
            )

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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.sp,
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.danger,
                                minFontSize = 11.sp,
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
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pengeluaran_hero_top_cat_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.pengeluaran_hero_top_cat_fmt,
                                        localizedExpenseCategoryLabel(topCategoryShare.category),
                                        pctText
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.sp,
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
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
                    .clickable(onClick = onToggleExpanded)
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
                            targetValue = if (isMatch) baseColor else baseColor.copy(alpha = 0.25f),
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

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.xs)
                ) {
                    shares.forEach { share ->
                        val catColor = resolvePengeluaranCategoryColor(share.category)
                        val isSelected = isCategoryFiltered &&
                            PengeluaranHelper.matchesCategoryFilter(share.category, selectedCategory)
                        val rowBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                catColor.copy(alpha = 0.12f)
                            } else {
                                Color.Transparent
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
                            color = if (isSelected) rowBg else toyaColors.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) catColor.copy(alpha = 0.36f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.md))
                                .semantics {
                                    this.selected = isSelected
                                    this.role = Role.RadioButton
                                }
                                .clickable { onSelectCategory(share.category) }
                                .testTag(rowTag)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                            color = catColor.copy(alpha = 0.14f),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                PengeluaranCategoryIcon(
                                                    kategori = share.category,
                                                    tint = catColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(ToyaSpacing.sm))
                                        Text(
                                            text = localizedExpenseCategoryLabel(share.category),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = catColor.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = FormatUtils.formatPercent(
                                                    share.percentage.toDouble(),
                                                    decimals = if (share.percentage < 10f && share.percentage > 0f) 1 else 0
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = catColor,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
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
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .background(toyaColors.waterTrack)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                            .background(catColor)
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
fun PengeluaranDateGroupHeader(
    group: ExpenseDateGroup,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ToyaSpacing.xs, bottom = 2.dp)
            .testTag("pengeluaran_date_group_${group.dayKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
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
            }
            Spacer(modifier = Modifier.width(ToyaSpacing.sm))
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PengeluaranItemCard(
    item: Pengeluaran,
    searchQuery: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val kategoriColor = resolvePengeluaranCategoryColor(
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
            .pressClickEffect(pressedScale = 0.98f, onClick = onEdit)
            .semantics { role = Role.Button }
            .testTag("pengeluaran_item_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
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
                        containerColor = kategoriColor.copy(alpha = 0.14f),
                        borderColor = kategoriColor.copy(alpha = 0.24f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        PengeluaranCategoryIcon(
                            kategori = item.kategori,
                            namaItem = item.nama_item,
                            tint = kategoriColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(ToyaSpacing.sm))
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.xs)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = kategoriColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, kategoriColor.copy(alpha = 0.24f)),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        HighlightedSearchText(
                            text = localizedExpenseCategoryLabel(item.kategori),
                            query = searchQuery,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = kategoriColor,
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
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
