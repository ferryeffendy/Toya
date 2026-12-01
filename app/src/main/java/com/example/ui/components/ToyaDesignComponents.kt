package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.example.ui.icons.HelpOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Settings
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.tooling.preview.Preview
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils

/**
 * Latar belakang ambien Soft Organic Air dengan kilau radial Pure Azure & Water Cyan
 * yang di-cache lewat [drawWithCache] untuk seluruh layar utama TOYA.
 */
@Composable
fun Modifier.toyaAmbientWaterGlow(
    topYFraction: Float = 0.04f,
    primaryLightAlpha: Float = 0.07f,
    primaryDarkAlpha: Float = 0.125f,
    cyanLightAlpha: Float = 0.045f,
    cyanDarkAlpha: Float = 0.085f
): Modifier {
    val toyaColors = MaterialTheme.toyaColors
    val primaryGlowColor = MaterialTheme.colorScheme.primary
    val cyanGlowColor = toyaColors.waterCyan
    val bgColor = MaterialTheme.colorScheme.background

    return this
        .background(bgColor)
        .drawWithCache {
            val topCenter = Offset(size.width * 0.5f, size.height * topYFraction)
            val topRadius = (size.width * 0.92f).coerceAtLeast(1f)
            val topBrush = Brush.radialGradient(
                colors = listOf(
                    primaryGlowColor.copy(alpha = if (toyaColors.isDark) primaryDarkAlpha else primaryLightAlpha),
                    Color.Transparent
                ),
                center = topCenter,
                radius = topRadius
            )

            val sideCenter = Offset(size.width * 0.93f, size.height * 0.25f)
            val sideRadius = (size.width * 0.58f).coerceAtLeast(1f)
            val sideBrush = Brush.radialGradient(
                colors = listOf(
                    cyanGlowColor.copy(alpha = if (toyaColors.isDark) cyanDarkAlpha else cyanLightAlpha),
                    Color.Transparent
                ),
                center = sideCenter,
                radius = sideRadius
            )

            onDrawBehind {
                drawCircle(brush = topBrush, radius = topRadius, center = topCenter)
                drawCircle(brush = sideBrush, radius = sideRadius, center = sideCenter)
            }
        }
}

/**
 * Header Bagian Master (Produk, Kurir, dsb.) bergaya Hydro-Instrument RO:
 * modul panel presisi berbingkai 1dp dengan strip kanal aksen kiri & tag monospasi.
 */
@Composable
fun ToyaSectionBanner(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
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
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
    subtitle: String? = null,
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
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
 * Komponen teks 1 baris adaptif yang otomatis mengecilkan ukuran font hingga [minFontSize]
 * ketika ruang horizontal terbatas agar teks penting (seperti "Rawat RO" atau "~536 gln")
 * tidak terpotong dengan elipsis ("...").
 */
@Composable
fun ToyaAdaptiveSingleLineText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    minFontSize: TextUnit = 10.sp,
    textAlign: TextAlign = TextAlign.Start
) {
    val baseFontSize = if (style.fontSize.isSp && style.fontSize.value > 0f) style.fontSize else 12.sp
    val resolvedWeight = fontWeight ?: style.fontWeight ?: FontWeight.Medium
    val baseStyle = remember(style, resolvedWeight, color, textAlign) {
        style.copy(
            fontWeight = resolvedWeight,
            color = color,
            textAlign = textAlign
        )
    }
    val textMeasurer = rememberTextMeasurer()

    var lastBoxWidthPx by remember { mutableIntStateOf(0) }
    var constrainedWidthPx by remember(text, baseFontSize, minFontSize, baseStyle) {
        mutableIntStateOf(Int.MAX_VALUE)
    }

    val fittedFontSize = remember(text, constrainedWidthPx, baseFontSize, minFontSize, baseStyle) {
        if (constrainedWidthPx == Int.MAX_VALUE || constrainedWidthPx <= 0) {
            baseFontSize
        } else {
            var candidate = baseFontSize.value
            val minVal = minFontSize.value
            var step = 0
            while (candidate > minVal + 0.1f && step < 10) {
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
                candidate = (candidate * 0.93f).coerceAtLeast(minVal)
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
        Text(
            text = text,
            style = baseStyle.copy(
                fontSize = fittedFontSize,
                lineHeight = scaledLineHeight
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (result.didOverflowWidth || result.hasVisualOverflow) {
                    val targetWidth = result.size.width
                    if (targetWidth in 1 until constrainedWidthPx) {
                        constrainedWidthPx = targetWidth
                    }
                }
            }
        )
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
    val minTouchWidth = ToyaSize.touchTarget
    val visualWidth = if (onHeroSurface) 36.dp else 40.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = minTouchWidth, minHeight = ToyaSize.touchTarget)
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
                .width(visualWidth)
                .height(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Settings,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Tombol Pusat Bantuan bergaya Kapsul Pure Azure dengan lencana titik indikator opsional
 * untuk menarik perhatian pengguna baru secara lembut tanpa mengganggu tata letak utama.
 */
@Composable
fun ToyaHelpCapsuleButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHeroSurface: Boolean = false,
    showBadgeDot: Boolean = false,
    badgeDescription: String? = null,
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
    val effectiveCd = if (showBadgeDot && !badgeDescription.isNullOrBlank()) {
        "$contentDescription. $badgeDescription"
    } else {
        contentDescription
    }
    val minTouchWidth = ToyaSize.touchTarget
    val visualWidth = if (onHeroSurface) 36.dp else 40.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = minTouchWidth, minHeight = ToyaSize.touchTarget)
            .clip(capsuleShape)
            .pressClickEffect(
                enabled = enabled,
                pressedScale = 0.92f,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = effectiveCd
                this.role = Role.Button
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = capsuleShape,
                color = containerColor,
                border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .width(visualWidth)
                    .height(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.HelpOutline,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (showBadgeDot) {
                Surface(
                    shape = CircleShape,
                    color = toyaColors.waterCyan,
                    border = BorderStroke(1.5.dp, toyaColors.surfaceContainerLowest),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(10.dp)
                ) {}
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

@Preview(name = "Design Controls - Light", showBackground = true)
@Preview(
    name = "Design Controls - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ToyaDesignControlsPreview() {
    ToyaTheme(darkTheme = isSystemInDarkTheme()) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToyaTopBarIconButton(
                    icon = IconixtoIcons.Linear.Settings,
                    contentDescription = stringResource(R.string.dashboard_settings_cd),
                    onClick = {}
                )
                ToyaSettingsCapsuleButton(
                    contentDescription = stringResource(R.string.dashboard_settings_cd),
                    onClick = {}
                )
                ToyaIconButton(
                    icon = IconixtoIcons.Linear.Settings,
                    contentDescription = stringResource(R.string.dashboard_settings_cd),
                    onClick = {}
                )
            }
        }
    }
}
