package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.ToyaNavDestination
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.viewmodel.ToyaScreen

/**
 * Kapsul Navigasi Bawah Mengambang Premium dengan Tombol Kasir Tengah Menonjol:
 * - Kapsul melayang lega (66dp; adaptif 62dp di layar ekstra sempit) dengan ikon besar 25–26dp.
 * - Tab aktif memakai ikon solid berlapis (Iconixto Bulk) dengan animasi pegas ringan + sorotan pil
 *   biru lembut bersudut konsentris mengikuti kelengkungan kapsul dock.
 * - Destinasi Kasir (ToyaScreen.TRANSAKSI) ditonjolkan sebagai tombol bundar 70dp bergradien Ocean Azure
 *   dengan ikon 26dp tegas, kilau tepi atas halus, cincin pemisah bersih (tanpa artefak bayangan ganda),
 *   dan cahaya halo aktif saat layar Kasir terbuka.
 * - Seluruh tab menjamin target sentuh aksesibilitas >= 48dp dan ruang aman bilah navigasi sistem.
 */
@Composable
fun FloatingBottomNav(
    destinations: List<ToyaNavDestination>,
    currentScreen: ToyaScreen,
    onDestinationSelected: (ToyaNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    val activeAccent = MaterialTheme.colorScheme.primary
    val kasirBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
        Brush.verticalGradient(
            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
        )
    }

    val hasElevatedKasir = remember(destinations) {
        destinations.any { it.screen == ToyaScreen.TRANSAKSI }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isNarrowScreen = maxWidth < 330.dp
            val isCompactPhone = maxWidth < 365.dp
            val isFiveOrMoreTabs = destinations.size >= 5
            val barHeight = when {
                isNarrowScreen -> 62.dp
                isCompactPhone -> 64.dp
                else -> 66.dp
            }
            val crownOverhang = when {
                !hasElevatedKasir -> 0.dp
                isNarrowScreen -> 10.dp
                else -> 12.dp
            }
            val rowHorizontalPadding = if (isCompactPhone && isFiveOrMoreTabs) 4.dp else 5.dp
            val iconSize = when {
                isNarrowScreen && isFiveOrMoreTabs -> 23.dp
                isCompactPhone && isFiveOrMoreTabs -> 24.dp
                isFiveOrMoreTabs -> 25.dp
                else -> 26.dp
            }
            val kasirCircleSize = when {
                isNarrowScreen -> 60.dp
                isCompactPhone -> 66.dp
                else -> 70.dp
            }
            val kasirIconSize = when {
                isNarrowScreen -> 24.dp
                isCompactPhone -> 25.dp
                else -> 26.dp
            }
            val kasirWeight = if (isFiveOrMoreTabs) 1.14f else 1.08f
            val lastIndex = destinations.lastIndex

            // Lapisan 1: Permukaan kapsul putih/gelap mengambang (diberi ruang crownOverhang di atas)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = crownOverhang)
                    .height(barHeight),
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.dockSurface,
                border = BorderStroke(
                    ToyaCardDefaults.borderWidth,
                    toyaColors.dockBorder.copy(alpha = if (toyaColors.isDark) 0.85f else 0.78f)
                ),
                tonalElevation = 0.dp,
                shadowElevation = if (toyaColors.isDark) ToyaElevation.floating else ToyaElevation.subtle
            ) {}

            // Lapisan 2: Baris seluruh tab + tombol bundar Kasir yang menonjol bersih ke atas kapsul
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight + crownOverhang)
                    .padding(horizontal = rowHorizontalPadding),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                destinations.forEachIndexed { index, dest ->
                    val selected = currentScreen == dest.screen
                    val labelText = stringResource(dest.labelRes)
                    val isKasirAction = dest.screen == ToyaScreen.TRANSAKSI

                    if (isKasirAction) {
                        ElevatedKasirNavItem(
                            dest = dest,
                            labelText = labelText,
                            selected = selected,
                            circleSize = kasirCircleSize,
                            iconSize = kasirIconSize,
                            kasirBrush = kasirBrush,
                            onHeroColor = toyaColors.onHero,
                            dockSurfaceColor = toyaColors.dockSurface,
                            activeHaloColor = activeAccent,
                            isDark = toyaColors.isDark,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDestinationSelected(dest)
                            },
                            modifier = Modifier
                                .weight(kasirWeight)
                                .height(barHeight + crownOverhang)
                        )
                    } else {
                        val outerRadius = if (isNarrowScreen) 26.dp else 28.dp
                        val innerRadius = 20.dp
                        val tileShape: Shape = when (index) {
                            0 -> RoundedCornerShape(
                                topStart = outerRadius,
                                bottomStart = outerRadius,
                                topEnd = innerRadius,
                                bottomEnd = innerRadius
                            )
                            lastIndex -> RoundedCornerShape(
                                topStart = innerRadius,
                                bottomStart = innerRadius,
                                topEnd = outerRadius,
                                bottomEnd = outerRadius
                            )
                            else -> RoundedCornerShape(innerRadius)
                        }

                        StandardDockNavItem(
                            dest = dest,
                            labelText = labelText,
                            selected = selected,
                            iconSize = iconSize,
                            isFiveOrMoreTabs = isFiveOrMoreTabs,
                            tileShape = tileShape,
                            activeAccent = activeAccent,
                            activeTileBg = toyaColors.dockActiveKey,
                            mutedContent = toyaColors.dockMutedContent,
                            isDark = toyaColors.isDark,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDestinationSelected(dest)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(barHeight)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardDockNavItem(
    dest: ToyaNavDestination,
    labelText: String,
    selected: Boolean,
    iconSize: Dp,
    isFiveOrMoreTabs: Boolean,
    tileShape: Shape,
    activeAccent: Color,
    activeTileBg: Color,
    mutedContent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconTint by animateColorAsState(
        targetValue = if (selected) activeAccent else mutedContent,
        animationSpec = tween(160),
        label = "dock_nav_icon_tint"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) activeAccent else mutedContent,
        animationSpec = tween(160),
        label = "dock_nav_label_color"
    )
    val tileBg by animateColorAsState(
        targetValue = if (selected) activeTileBg else Color.Transparent,
        animationSpec = tween(180),
        label = "dock_nav_tile_bg"
    )
    val tileBorder by animateColorAsState(
        targetValue = if (selected) {
            activeAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "dock_nav_tile_border"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "dock_nav_icon_scale"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .heightIn(min = ToyaSize.touchTarget)
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .clip(tileShape)
            .background(tileBg)
            .border(width = 0.75.dp, color = tileBorder, shape = tileShape)
            .semantics {
                this.selected = selected
                this.role = Role.Tab
                this.contentDescription = labelText
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = activeAccent),
                onClick = onClick
            )
            .testTag("floating_nav_${dest.screen.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Spacer(modifier = Modifier.height(2.5.dp))
            ToyaAdaptiveSingleLineText(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    letterSpacing = if (isFiveOrMoreTabs) (-0.2).sp else (-0.1).sp
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = labelColor,
                minFontSize = 9.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ElevatedKasirNavItem(
    dest: ToyaNavDestination,
    labelText: String,
    selected: Boolean,
    circleSize: Dp,
    iconSize: Dp,
    kasirBrush: Brush,
    onHeroColor: Color,
    dockSurfaceColor: Color,
    activeHaloColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
        label = "kasir_fab_scale"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (selected) (if (isDark) 0.34f else 0.24f) else 0f,
        animationSpec = tween(180),
        label = "kasir_fab_halo"
    )
    val ambientGlowAlpha = if (selected) {
        if (isDark) 0.42f else 0.30f
    } else {
        if (isDark) 0.28f else 0.18f
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        // Cincin luar pemisah dock + cahaya ambient biru lembut (tanpa garis bayangan abu-abu ganda)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(circleSize + 8.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    val glowRadius = size.minDimension * 0.56f
                    val glowCenter = Offset(size.width / 2f, size.height * 0.54f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                activeHaloColor.copy(alpha = ambientGlowAlpha),
                                Color.Transparent
                            ),
                            center = glowCenter,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = glowCenter
                    )
                }
                .clip(CircleShape)
                .background(activeHaloColor.copy(alpha = haloAlpha))
        ) {
            // Cincin dudukan bersih sewarna kapsul dock
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(circleSize + 4.dp)
                    .clip(CircleShape)
                    .background(dockSurfaceColor)
            ) {
                // Bola utama Kasir bergradien Ocean Azure + kilau tepi atas halus
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(circleSize)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(CircleShape)
                        .background(kasirBrush)
                        .drawWithCache {
                            val sheenStroke = 1.25.dp.toPx()
                            val inset = sheenStroke / 2f
                            val topRimBrush = Brush.verticalGradient(
                                colors = listOf(
                                    onHeroColor.copy(alpha = if (isDark) 0.26f else 0.38f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.55f
                            )
                            val topGlowCenter = Offset(size.width * 0.5f, size.height * 0.16f)
                            val topGlowRadius = size.width * 0.58f
                            val topGlowBrush = Brush.radialGradient(
                                colors = listOf(
                                    onHeroColor.copy(alpha = if (isDark) 0.14f else 0.20f),
                                    Color.Transparent
                                ),
                                center = topGlowCenter,
                                radius = topGlowRadius
                            )
                            onDrawBehind {
                                drawCircle(
                                    brush = topGlowBrush,
                                    radius = topGlowRadius,
                                    center = topGlowCenter
                                )
                                drawCircle(
                                    brush = topRimBrush,
                                    radius = (size.minDimension / 2f) - inset,
                                    style = Stroke(width = sheenStroke)
                                )
                            }
                        }
                        .semantics {
                            this.selected = selected
                            this.role = Role.Tab
                            this.contentDescription = labelText
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = onHeroColor),
                            onClick = onClick
                        )
                        .testTag("floating_nav_${dest.screen.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = dest.selectedIcon,
                            contentDescription = null,
                            tint = onHeroColor,
                            modifier = Modifier.size(iconSize)
                        )
                        Spacer(modifier = Modifier.height(1.5.dp))
                        ToyaAdaptiveSingleLineText(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 13.sp,
                                letterSpacing = (-0.1).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = onHeroColor,
                            minFontSize = 9.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
