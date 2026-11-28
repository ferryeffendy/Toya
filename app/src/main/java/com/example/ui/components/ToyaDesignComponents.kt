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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Settings
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils

/**
 * Header Bagian Master (Produk, Kurir, dsb.) bergaya Hydro-Instrument RO:
 * modul panel presisi berbingkai 1dp dengan strip kanal aksen kiri & tag monospasi.
 */
@Composable
fun ToyaSectionBanner(
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    badgeText: String,
    accentColor: Color,
    onAccentColor: Color,
    modifier: Modifier = Modifier,
    iconContent: (@Composable () -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    Surface(
        shape = shape,
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ToyaCardDefaults.contentPaddingHorizontal, vertical = ToyaCardDefaults.contentPaddingVertical),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToyaIconBadge(
                containerColor = accentColor.copy(alpha = if (toyaColors.isDark) 0.18f else 0.11f),
                borderColor = accentColor.copy(alpha = 0.24f),
                size = 44.dp
            ) {
                if (iconContent != null) {
                    iconContent()
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = accentColor.copy(alpha = if (toyaColors.isDark) 0.18f else 0.10f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Empty State Card bergaya Light Frosted Minimalist dengan kartu kaca putih 14dp & tombol aksi jelas.
 */
@Composable
fun ToyaEmptyState(
    emptyType: ToyaEmptyType,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    compact: Boolean = false,
    primaryActionLabel: String? = null,
    primaryActionIcon: ImageVector? = null,
    onPrimaryAction: (() -> Unit)? = null,
    primaryActionTestTag: String? = null,
    secondaryActionLabel: String? = null,
    secondaryActionIcon: ImageVector? = null,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionTestTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = MaterialTheme.toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (compact) 20.dp else 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyaEmptyIllustration(
                type = emptyType,
                accentColor = accentColor,
                compact = compact,
                description = title
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if ((primaryActionLabel != null && onPrimaryAction != null) ||
                (secondaryActionLabel != null && onSecondaryAction != null)
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .let { if (secondaryActionTestTag != null) it.testTag(secondaryActionTestTag) else it }
                        ) {
                            if (secondaryActionIcon != null) {
                                Icon(
                                    imageVector = secondaryActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (primaryActionLabel != null && onPrimaryAction != null) {
                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .let { if (primaryActionTestTag != null) it.testTag(primaryActionTestTag) else it }
                        ) {
                            if (primaryActionIcon != null) {
                                Icon(
                                    imageVector = primaryActionIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = primaryActionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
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

/**
 * Komponen teks mata uang adaptif bergaya Soft Organic Air dengan angka tabular (`tnum`).
 * Mendukung [opticalPrefixSplit] agar awalan "Rp" tampil sedikit lebih kecil & ringan pada Hero Card.
 */
@Composable
fun ToyaAdaptiveCurrencyText(
    amount: Double,
    modifier: Modifier = Modifier,
    customText: String? = null,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    minFontSize: TextUnit = 12.sp,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    opticalPrefixSplit: Boolean = false
) {
    val text = remember(amount, customText) { customText ?: FormatUtils.formatRupiah(amount) }
    val baseFontSize = if (style.fontSize.isSp && style.fontSize.value > 0f) style.fontSize else 18.sp
    val resolvedWeight = fontWeight ?: style.fontWeight ?: FontWeight.Bold
    val baseStyle = remember(style, resolvedWeight, color, textAlign, baseFontSize) {
        val opticalTracking = if (baseFontSize.value >= 22f) (-0.6).sp else (-0.35).sp
        style.copy(
            fontFamily = ToyaNumericFontFamily,
            fontWeight = resolvedWeight,
            color = color,
            textAlign = textAlign,
            letterSpacing = opticalTracking,
            fontFeatureSettings = "tnum"
        )
    }
    val textMeasurer = rememberTextMeasurer()

    var lastBoxWidthPx by remember { mutableIntStateOf(0) }
    var constrainedWidthPx by remember(text, baseFontSize, minFontSize, baseStyle, maxLines) {
        mutableIntStateOf(Int.MAX_VALUE)
    }

    val fittedFontSize = remember(text, constrainedWidthPx, baseFontSize, minFontSize, baseStyle, maxLines) {
        if (constrainedWidthPx == Int.MAX_VALUE || constrainedWidthPx <= 0 || maxLines > 1) {
            baseFontSize
        } else {
            var candidate = baseFontSize.value
            val minVal = minFontSize.value
            var step = 0
            while (candidate > minVal + 0.1f && step < 12) {
                val measured = textMeasurer.measure(
                    text = text,
                    style = baseStyle.copy(fontSize = candidate.sp),
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(maxWidth = Int.MAX_VALUE)
                )
                if (!measured.didOverflowWidth && measured.size.width <= constrainedWidthPx) {
                    break
                }
                candidate = (candidate * 0.92f).coerceAtLeast(minVal)
                step++
            }
            candidate.sp
        }
    }
    val scaledLineHeight = if (style.lineHeight.isSp && baseFontSize.value > 0f) {
        (style.lineHeight.value * (fittedFontSize.value / baseFontSize.value)).sp
    } else {
        style.lineHeight
    }

    val boxAlignment = when (textAlign) {
        TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
        TextAlign.Center -> Alignment.Center
        else -> Alignment.CenterStart
    }

    val resolvedColor = if (color != Color.Unspecified) color else style.color
    val prefixColor = if (resolvedColor != Color.Unspecified) resolvedColor.copy(alpha = 0.80f) else Color.Unspecified
    val displayAnnotated = remember(text, opticalPrefixSplit, fittedFontSize, prefixColor) {
        val rpIndex = if (opticalPrefixSplit) text.indexOf("Rp") else -1
        if (rpIndex >= 0) {
            val prefixEnd = (rpIndex + 2).let { end ->
                if (end < text.length && text[end] == ' ') end + 1 else end
            }
            buildAnnotatedString {
                if (rpIndex > 0) {
                    append(text.substring(0, rpIndex))
                }
                withStyle(
                    SpanStyle(
                        fontSize = (fittedFontSize.value * 0.62f).coerceAtLeast(12f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = prefixColor,
                        letterSpacing = 0.sp
                    )
                ) {
                    append(text.substring(rpIndex, prefixEnd))
                }
                append(text.substring(prefixEnd))
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier.onSizeChanged { newSize ->
            val newWidth = newSize.width
            if (lastBoxWidthPx > 0 && newWidth > lastBoxWidthPx && constrainedWidthPx != Int.MAX_VALUE) {
                constrainedWidthPx = Int.MAX_VALUE
            }
            lastBoxWidthPx = newWidth
        },
        contentAlignment = boxAlignment
    ) {
        if (displayAnnotated != null) {
            Text(
                text = displayAnnotated,
                style = baseStyle.copy(
                    fontSize = fittedFontSize,
                    lineHeight = scaledLineHeight
                ),
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (maxLines == 1 && (result.didOverflowWidth || result.hasVisualOverflow)) {
                        val targetWidth = result.size.width
                        if (targetWidth in 1 until constrainedWidthPx) {
                            constrainedWidthPx = targetWidth
                        }
                    }
                }
            )
        } else {
            Text(
                text = text,
                style = baseStyle.copy(
                    fontSize = fittedFontSize,
                    lineHeight = scaledLineHeight
                ),
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (maxLines == 1 && (result.didOverflowWidth || result.hasVisualOverflow)) {
                        val targetWidth = result.size.width
                        if (targetWidth in 1 until constrainedWidthPx) {
                            constrainedWidthPx = targetWidth
                        }
                    }
                }
            )
        }
    }
}

/**
 * Unified skeleton placeholder delegating to [ListCardSkeletonColumn].
 */
@Composable
fun ToyaLoadingSkeleton(
    itemCount: Int = 4,
    message: String = stringResource(R.string.loading_skeleton_default),
    modifier: Modifier = Modifier
) {
    ListCardSkeletonColumn(
        itemCount = itemCount,
        message = message,
        modifier = modifier
    )
}

/**
 * Tombol aksi TopAppBar TOYA bergaya Hydro-Instrument RO:
 * area sentuh 48dp dengan tombol keycap kotak-bevel 40dp dan bingkai 1dp.
 */
@Composable
fun ToyaTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.toyaColors.sheetSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    enabled: Boolean = true
) {
    ToyaTopBarIconButton(
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        containerColor = containerColor,
        borderColor = borderColor,
        enabled = enabled
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(ToyaIconSize.xl)
        )
    }
}

/**
 * Varian tombol aksi TopAppBar TOYA untuk ikon Compose kustom.
 */
@Composable
fun ToyaTopBarIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.toyaColors.sheetSurface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    enabled: Boolean = true,
    iconContent: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(ToyaSize.touchTarget)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = if (borderColor == Color.Transparent) {
                null
            } else {
                BorderStroke(ToyaCardDefaults.borderWidth, borderColor)
            },
            modifier = Modifier.size(ToyaSize.topBarCircle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                iconContent()
            }
        }
    }
}

/**
 * Tombol Pengaturan bergaya Kapsul Pure Azure dengan garis tepi halus dan ikon roda gigi modern duotone.
 * Menjamin area sentuh aksesibel minimal 48dp dan umpan balik pegas saat ditekan.
 *
 * @param onHeroSurface true saat ditempatkan di atas kartu gradien WaveHeader (menggunakan dockSurface),
 * false saat berada di TopAppBar sub-layar (menggunakan pastelBlueCard lembut).
 */
@Composable
fun ToyaSettingsCapsuleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHeroSurface: Boolean = false,
    enabled: Boolean = true
) {
    val toyaColors = MaterialTheme.toyaColors
    val capsuleShape = RoundedCornerShape(ToyaRadius.pill)
    val containerColor = if (onHeroSurface) {
        toyaColors.dockSurface
    } else {
        toyaColors.pastelBlueCard
    }
    val borderColor = if (onHeroSurface) {
        toyaColors.dockBorder
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    }
    val iconTint = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
            .clip(capsuleShape)
            .pressClickEffect(
                enabled = enabled,
                pressedScale = 0.92f,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
    ) {
        Surface(
            shape = capsuleShape,
            color = containerColor,
            border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
            shadowElevation = 0.dp,
            modifier = Modifier
                .width(46.dp)
                .height(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Settings,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Tombol ikon standar TOYA bergaya Utilitarian Komersial (sudut 8dp, border 1dp) dengan target sentuh 48dp.
 */
@Composable
fun ToyaIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    containerColor: Color = MaterialTheme.toyaColors.sheetSurface,
    enabled: Boolean = true,
    visualSize: Dp = ToyaSize.iconButtonVisual,
    glyphSize: Dp = ToyaSize.iconGlyph
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(ToyaSize.touchTarget)
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(visualSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(glyphSize)
                )
            }
        }
    }
}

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

    Box(
        modifier = modifier
            .heightIn(min = ToyaSize.touchTarget)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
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
    verticalPadding: Dp = 6.dp
) {
    if (items.isEmpty()) return

    val toyaColors = MaterialTheme.toyaColors
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelMedium

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = toyaColors.surfaceContainer,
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
                    isDenseBar && availableWidth < 360.dp -> 4.dp
                    isDenseBar -> 5.dp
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
                    isDenseBar -> 4.5.dp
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(itemGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = selectedIndex == idx
                        val itemWeight = itemWeights[idx]

                        val containerColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(160),
                            label = "tab_pill_bg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 38.dp)
                                    .clip(shape)
                                    .indication(interactionSource, LocalIndication.current)
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = innerHorizontalPadding,
                                        vertical = 7.dp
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

