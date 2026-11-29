package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.ToyaNavDestination
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.viewmodel.ToyaScreen

/**
 * Kapsul Navigasi Bawah Mengambang (Floating Capsule Dock) bergaya Soft Organic Air:
 * - Kapsul melayang penuh (RoundedCornerShape pill) dengan bayangan ambien lembut & garis tepi hairline 1dp
 * - Indikator pil biru air aktif yang memantul halus dengan ikon solid/duotone putih kontras
 * - Target sentuh aksesibilitas >= 48dp di setiap tab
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
    val view = LocalView.current
    val activeAccent = MaterialTheme.colorScheme.primary
    val onActiveAccent = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = toyaColors.dockSurface,
            border = BorderStroke(ToyaCardDefaults.borderWidth, toyaColors.dockBorder),
            tonalElevation = 0.dp,
            shadowElevation = if (toyaColors.isDark) ToyaElevation.floating else ToyaElevation.subtle
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrowScreen = maxWidth < 330.dp
                val isFiveOrMoreTabs = destinations.size >= 5
                val rowHorizontalPadding = if (isNarrowScreen && isFiveOrMoreTabs) 2.dp else if (isFiveOrMoreTabs) 4.dp else 8.dp
                val pillWidth = when {
                    isNarrowScreen && isFiveOrMoreTabs -> 42.dp
                    isFiveOrMoreTabs -> 46.dp
                    isNarrowScreen -> 46.dp
                    else -> 54.dp
                }
                val pillHeight = 28.dp
                val iconSize = if (isFiveOrMoreTabs) ToyaIconSize.md else ToyaIconSize.lg
                val labelFontSize = 12.sp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = rowHorizontalPadding, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    destinations.forEach { dest ->
                        val selected = currentScreen == dest.screen
                        val labelText = stringResource(dest.labelRes)

                        val iconTint by animateColorAsState(
                            targetValue = if (selected) onActiveAccent else toyaColors.dockMutedContent,
                            animationSpec = tween(160),
                            label = "dock_nav_icon_tint"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (selected) activeAccent else toyaColors.dockMutedContent,
                            animationSpec = tween(160),
                            label = "dock_nav_label_color"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) activeAccent else Color.Transparent,
                            animationSpec = tween(180),
                            label = "dock_nav_pill_bg"
                        )
                        val pillScale by animateFloatAsState(
                            targetValue = if (selected) 1f else 0.88f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                            label = "dock_nav_pill_scale"
                        )

                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget + 4.dp)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .semantics {
                                    this.selected = selected
                                    this.role = Role.Tab
                                    this.contentDescription = labelText
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true, color = activeAccent),
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            try {
                                                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                                            } catch (_: Exception) {
                                            }
                                            onDestinationSelected(dest)
                                        }
                                    }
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
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(pillWidth)
                                        .height(pillHeight)
                                        .graphicsLayer {
                                            scaleX = pillScale
                                            scaleY = pillScale
                                        }
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .background(pillBg)
                                ) {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = labelFontSize,
                                        lineHeight = 14.sp,
                                        letterSpacing = if (isFiveOrMoreTabs) (-0.25).sp else (-0.1).sp
                                    ),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
