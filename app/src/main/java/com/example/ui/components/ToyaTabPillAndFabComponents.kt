package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors

/**
 * Tombol filter bentuk pil Bento Box dengan target sentuh vertikal 48dp.
 */
@Composable
fun ToyaFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingIconContent: (@Composable () -> Unit)? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    selectedBorderColor: Color = Color.Transparent,
    unselectedContainerColor: Color = MaterialTheme.toyaColors.sheetSurface,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedBorderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 7.dp),
    centerContent: Boolean = false
) {
    val shape = RoundedCornerShape(ToyaRadius.pill)
    val containerColor = if (selected) selectedContainerColor else unselectedContainerColor
    val contentColor = if (selected) selectedContentColor else unselectedContentColor
    val borderColor = if (selected) selectedBorderColor else unselectedBorderColor
    val interactionSource = remember { MutableInteractionSource() }
    val pillStateDesc = stringResource(
        if (selected) R.string.a11y_state_selected else R.string.a11y_state_not_selected
    )

    Box(
        modifier = modifier
            .heightIn(min = ToyaSize.touchTarget)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
                this.stateDescription = pillStateDesc
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = containerColor,
            border = if (borderColor == Color.Transparent) {
                null
            } else {
                BorderStroke(1.dp, borderColor)
            },
            modifier = Modifier
                .then(if (centerContent) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = 38.dp)
                .clip(shape)
                .indication(interactionSource, LocalIndication.current)
        ) {
            Row(
                modifier = Modifier
                    .then(if (centerContent) Modifier.fillMaxWidth() else Modifier)
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (centerContent) Arrangement.Center else Arrangement.Start
            ) {
                if (leadingIconContent != null) {
                    leadingIconContent()
                    Spacer(modifier = Modifier.width(6.dp))
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Data item for [ToyaAdaptiveTabPillRow].
 */
@Immutable
data class ToyaTabPillItem(
    val label: String,
    val badgeCount: Int? = null,
    val isUrgentBadge: Boolean = false,
    val testTag: String? = null,
    val icon: ImageVector? = null,
    val selectedIcon: ImageVector? = null
)

/**
 * Sakelar Tab Tersegmentasi bergaya sakelar panel Hydro-Instrument RO.
 */
@Composable
fun ToyaAdaptiveTabPillRow(
    items: List<ToyaTabPillItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = ToyaSpacing.pageHorizontal,
    verticalPadding: Dp = 6.dp,
    tonalSecondary: Boolean = false
) {
    if (items.isEmpty()) return

    val toyaColors = MaterialTheme.toyaColors
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelMedium
    val trackBgColor = if (tonalSecondary) toyaColors.surfaceContainerLow else toyaColors.surfaceContainer

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = trackBgColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (items.size >= 5) 3.dp else 4.dp,
                        vertical = if (items.size >= 5) 3.dp else 4.dp
                    )
            ) {
                val availableWidth = maxWidth
                val availableWidthPx = with(density) { availableWidth.toPx() }
                val isDenseBar = items.size >= 5
                val itemGap = when {
                    items.size <= 2 -> 4.dp
                    isDenseBar -> 2.dp
                    availableWidth < 340.dp -> 2.dp
                    else -> 4.dp
                }
                val itemGapPx = with(density) { itemGap.toPx() }
                val innerHorizontalPadding = when {
                    items.size <= 2 -> 12.dp
                    isDenseBar && availableWidth < 340.dp -> 4.dp
                    isDenseBar -> 5.5.dp
                    items.size >= 4 && availableWidth < 370.dp -> 4.dp
                    availableWidth < 340.dp -> 6.dp
                    availableWidth < 400.dp -> 8.dp
                    else -> 10.dp
                }
                val innerHorizPx = with(density) { innerHorizontalPadding.toPx() * 2f }
                val badgeGap = when {
                    isDenseBar -> 3.dp
                    items.size >= 4 && availableWidth < 400.dp -> 3.dp
                    else -> 5.dp
                }
                val badgeHorizontalPadding = when {
                    isDenseBar -> 5.dp
                    items.size >= 4 && availableWidth < 365.dp -> 5.dp
                    else -> 6.dp
                }
                val badgeVerticalPadding = if (isDenseBar) 1.5.dp else 2.dp

                val totalGapsPx = itemGapPx * (items.size - 1).coerceAtLeast(0)
                val usableTrackPx = (availableWidthPx - totalGapsPx).coerceAtLeast(1f)

                val maxFontSp = when {
                    items.size <= 2 && availableWidth >= 360.dp -> 13f
                    items.size <= 2 -> 12.5f
                    else -> 12f
                }
                val minFontSp = if (isDenseBar) 11f else 12f
                val safetyBufferPx = with(density) { (if (isDenseBar) 2.dp else 3.dp).toPx() }

                val showTabIcons = !isDenseBar || availableWidth >= 420.dp

                val (fittedLabelFontSize, fittedBadgeFontSize, itemWeights) = remember(
                    items,
                    usableTrackPx,
                    innerHorizPx,
                    badgeGap,
                    badgeHorizontalPadding,
                    maxFontSp,
                    minFontSp,
                    showTabIcons,
                    baseLabelStyle,
                    density
                ) {
                    val badgeGapPx = with(density) { badgeGap.toPx() }
                    val badgeHorizPadPx = with(density) { badgeHorizontalPadding.toPx() * 2f }

                    fun measureItemWidthsAt(labelSp: Float): Pair<Float, List<Float>> {
                        val badgeSp = (labelSp - if (isDenseBar) 0.75f else 0.5f).coerceAtLeast(minFontSp)
                        val widths = items.map { item ->
                            val labelMeasured = textMeasurer.measure(
                                text = item.label,
                                style = baseLabelStyle.copy(
                                    fontSize = labelSp.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false,
                                constraints = Constraints(maxWidth = Int.MAX_VALUE)
                            ).size.width.toFloat()

                            val iconPx = if (showTabIcons && item.icon != null) {
                                with(density) {
                                    (if (items.size <= 2 && availableWidth >= 360.dp) 16.dp else 14.dp).toPx() +
                                        (if (items.size <= 2) 6.dp else 4.dp).toPx()
                                }
                            } else 0f

                            val badgePx = item.badgeCount?.let { count ->
                                val badgeTextWidth = textMeasurer.measure(
                                    text = count.toString(),
                                    style = baseLabelStyle.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontSize = badgeSp.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    constraints = Constraints(maxWidth = Int.MAX_VALUE)
                                ).size.width.toFloat()
                                badgeGapPx + badgeTextWidth + badgeHorizPadPx
                            } ?: 0f

                            labelMeasured + iconPx + badgePx + innerHorizPx + safetyBufferPx
                        }
                        return badgeSp to widths
                    }

                    var candidateSp = maxFontSp
                    var chosenBadgeSp = (candidateSp - 0.5f).coerceAtLeast(minFontSp)
                    var chosenWidths = emptyList<Float>()

                    while (candidateSp >= minFontSp - 0.01f) {
                        val (bSp, widths) = measureItemWidthsAt(candidateSp)
                        chosenBadgeSp = bSp
                        chosenWidths = widths
                        if (widths.sum() <= usableTrackPx || candidateSp <= minFontSp + 0.01f) {
                            break
                        }
                        candidateSp = (candidateSp - 0.5f).coerceAtLeast(minFontSp)
                    }

                    val weights = if (items.size <= 2) {
                        List(items.size) { 1f }
                    } else {
                        val minWeightFloor = (chosenWidths.minOrNull() ?: 1f).coerceAtLeast(1f)
                        chosenWidths.map { w -> (w / minWeightFloor).coerceAtLeast(0.75f) }
                    }

                    Triple(candidateSp.sp, chosenBadgeSp.sp, weights)
                }

                val selectedStateLabel = stringResource(R.string.a11y_state_selected)
                val unselectedStateLabel = stringResource(R.string.a11y_state_not_selected)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(itemGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = selectedIndex == idx
                        val itemWeight = itemWeights[idx]
                        val baseStateLabel = if (isSelected) selectedStateLabel else unselectedStateLabel
                        val tabStateDesc = if (item.badgeCount != null) {
                            stringResource(R.string.a11y_tab_badge_fmt, baseStateLabel, item.badgeCount)
                        } else {
                            baseStateLabel
                        }

                        val activeBg = if (tonalSecondary) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val activeFg = if (tonalSecondary) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) activeBg else Color.Transparent,
                            animationSpec = tween(160),
                            label = "tab_pill_bg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(160),
                            label = "tab_pill_fg"
                        )

                        val shape = RoundedCornerShape(ToyaRadius.pill)
                        val interactionSource = remember { MutableInteractionSource() }
                        val tagModifier = if (item.testTag != null) {
                            Modifier.testTag(item.testTag)
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .weight(itemWeight)
                                .heightIn(min = ToyaSize.touchTarget)
                                .then(tagModifier)
                                .semantics {
                                    this.selected = isSelected
                                    this.role = Role.Tab
                                    this.stateDescription = tabStateDesc
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelect(idx) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = shape,
                                color = containerColor,
                                border = if (tonalSecondary && isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (tonalSecondary) 34.dp else 38.dp)
                                    .clip(shape)
                                    .indication(interactionSource, LocalIndication.current)
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = innerHorizontalPadding,
                                        vertical = if (tonalSecondary) 5.dp else 7.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    val displayIcon = if (isSelected) item.selectedIcon ?: item.icon else item.icon
                                    if (showTabIcons && displayIcon != null) {
                                        Icon(
                                            imageVector = displayIcon,
                                            contentDescription = null,
                                            tint = contentColor,
                                            modifier = Modifier.size(
                                                if (items.size <= 2 && availableWidth >= 360.dp) 16.dp else 14.dp
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(if (items.size <= 2) 6.dp else 4.dp))
                                    }
                                    Text(
                                        text = item.label,
                                        style = baseLabelStyle.copy(
                                            fontSize = fittedLabelFontSize,
                                            lineHeight = (fittedLabelFontSize.value + 2f).sp
                                        ),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.badgeCount != null) {
                                        Spacer(modifier = Modifier.width(badgeGap))
                                        val badgeBg = when {
                                            item.isUrgentBadge -> MaterialTheme.colorScheme.errorContainer
                                            isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        }
                                        val badgeFg = when {
                                            item.isUrgentBadge -> MaterialTheme.colorScheme.onErrorContainer
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = badgeBg
                                        ) {
                                            Text(
                                                text = item.badgeCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontSize = fittedBadgeFontSize,
                                                    lineHeight = fittedBadgeFontSize,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = badgeFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(
                                                    horizontal = badgeHorizontalPadding,
                                                    vertical = badgeVerticalPadding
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
    }
}

/**
 * Tombol tambah melayang (FAB) bergaya Soft Organic Air:
 * sudut membulat organik [ToyaRadius.lg] (20dp) dengan bayangan ambien halus dan target sentuh 56dp.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ToyaKeycapFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    bevelColor: Color = MaterialTheme.toyaColors.keycapPrimaryBevel
) {
    val fabShape = RoundedCornerShape(ToyaRadius.lg)
    FloatingActionButton(
        onClick = onClick,
        shape = fabShape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 2.dp,
            focusedElevation = 6.dp,
            hoveredElevation = 8.dp
        ),
        modifier = modifier
            .size(56.dp)
            .clip(fabShape)
            .border(1.dp, contentColor.copy(alpha = 0.22f), fabShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp)
        )
    }
}
