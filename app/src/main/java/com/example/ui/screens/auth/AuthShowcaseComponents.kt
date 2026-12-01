package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.ToyaAdaptiveSingleLineText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.icons.DarkMode
import com.example.ui.icons.HelpOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.LightMode
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.PointOfSale
import com.example.ui.icons.WaterDrop
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors

/**
 * Bilah utilitas atas AuthScreen (Versi aplikasi, sakelar tema Terang/Gelap, dan Panduan Masuk).
 * Mendukung gaya kaca ocean (`onHeroSurface = true`) maupun permukaan terang/gelap datar.
 */
@Composable
internal fun AuthTopUtilityBar(
    isDarkTheme: Boolean,
    onHeroSurface: Boolean,
    onToggleThemeMode: (() -> Unit)?,
    onOpenAccessGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val versionPillBg = if (onHeroSurface) {
        toyaColors.onHero.copy(alpha = if (isDarkTheme) 0.12f else 0.16f)
    } else {
        toyaColors.surfaceContainerLowest
    }
    val versionPillBorder = if (onHeroSurface) {
        toyaColors.onHero.copy(alpha = if (isDarkTheme) 0.22f else 0.28f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val versionTextColor = if (onHeroSurface) toyaColors.onHero else MaterialTheme.colorScheme.onSurface
    val liveDotColor = if (onHeroSurface) toyaColors.heroEmeraldDot else toyaColors.success

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = versionPillBg,
            border = BorderStroke(ToyaCardDefaults.borderWidth, versionPillBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(liveDotColor)
                )
                Text(
                    text = stringResource(R.string.auth_title),
                    style = ToyaOperationalTypography.statusLabel,
                    fontWeight = FontWeight.ExtraBold,
                    color = versionTextColor,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = stringResource(R.string.auth_version_badge_fmt, BuildConfig.VERSION_NAME),
                    style = ToyaOperationalTypography.metaLabel.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = versionTextColor.copy(alpha = 0.82f)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onToggleThemeMode != null) {
                val toggleCd = stringResource(
                    if (isDarkTheme) R.string.auth_theme_toggle_to_light_cd
                    else R.string.auth_theme_toggle_to_dark_cd
                )
                AuthUtilityIconButton(
                    contentDescription = toggleCd,
                    onHeroSurface = onHeroSurface,
                    onClick = onToggleThemeMode,
                    modifier = Modifier.testTag("auth_theme_toggle_button")
                ) { tint ->
                    AnimatedContent(
                        targetState = isDarkTheme,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "auth_theme_icon"
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) IconixtoIcons.Linear.LightMode else IconixtoIcons.Linear.DarkMode,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                }
            }

            AuthUtilityIconButton(
                contentDescription = stringResource(R.string.auth_help_guide_cd),
                onHeroSurface = onHeroSurface,
                onClick = onOpenAccessGuide,
                modifier = Modifier.testTag("auth_help_guide_button")
            ) { tint ->
                Icon(
                    imageVector = IconixtoIcons.Linear.HelpOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
            }
        }
    }
}

@Composable
private fun AuthUtilityIconButton(
    contentDescription: String,
    onHeroSurface: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val pillBg = if (onHeroSurface) {
        toyaColors.onHero.copy(alpha = if (toyaColors.isDark) 0.14f else 0.18f)
    } else {
        toyaColors.surfaceContainerLowest
    }
    val pillBorder = if (onHeroSurface) {
        toyaColors.onHero.copy(alpha = if (toyaColors.isDark) 0.24f else 0.30f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val iconTint = if (onHeroSurface) toyaColors.onHero else MaterialTheme.colorScheme.primary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
            .clip(CircleShape)
            .pressClickEffect(pressedScale = 0.92f, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
    ) {
        Surface(
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(ToyaCardDefaults.borderWidth, pillBorder),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                iconContent(iconTint)
            }
        }
    }
}

/**
 * Strip 3-Pilar ringkas "Antar • Catat • Rawat" di atas kartu login untuk mempertegas
 * identitas operasional depot air minum TOYA secara visual.
 */
@Composable
internal fun AuthFeaturePillarsStrip(
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("auth_feature_pillars_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AuthPillarMiniTile(
            icon = IconixtoIcons.Bulk.LocalShipping,
            title = stringResource(R.string.auth_pillar_antar_title),
            accentColor = MaterialTheme.colorScheme.primary,
            badgeBg = toyaColors.pastelBlueCard,
            modifier = Modifier.weight(1f)
        )
        AuthPillarMiniTile(
            icon = IconixtoIcons.Bulk.PointOfSale,
            title = stringResource(R.string.auth_pillar_catat_title),
            accentColor = toyaColors.success,
            badgeBg = toyaColors.pastelGreenCard,
            modifier = Modifier.weight(1f)
        )
        AuthPillarMiniTile(
            icon = IconixtoIcons.Bulk.WaterDrop,
            title = stringResource(R.string.auth_pillar_rawat_title),
            accentColor = toyaColors.waterCyan,
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AuthPillarMiniTile(
    icon: ImageVector,
    title: String,
    accentColor: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ToyaIconBadge(
                containerColor = badgeBg,
                borderColor = accentColor.copy(alpha = 0.28f),
                size = 32.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                style = ToyaOperationalTypography.sectionHeading,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Panel Hero Editorial sisi kiri khusus layar Tablet / Foldable / Lanskap (`Expanded`).
 */
@Composable
internal fun AuthExpandedHeroShowcase(
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val onHero = toyaColors.onHero
    val cardShape = RoundedCornerShape(ToyaRadius.xxl)

    Surface(
        shape = cardShape,
        color = toyaColors.oceanHeroStart,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = if (toyaColors.isDark) 0.40f else 0.24f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize().clip(cardShape)) {
            AuthOceanHeroBackgroundLayer(modifier = Modifier.matchParentSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                AuthBrandEmblemAndIdentity(
                    emblemSize = 84.dp,
                    isCompactVertical = false
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_feature_pillars_row"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuthGlassHighlightRow(
                        icon = IconixtoIcons.Bulk.LocalShipping,
                        title = stringResource(R.string.auth_pillar_antar_title),
                        onHero = onHero
                    )
                    AuthGlassHighlightRow(
                        icon = IconixtoIcons.Bulk.PointOfSale,
                        title = stringResource(R.string.auth_pillar_catat_title),
                        onHero = onHero
                    )
                    AuthGlassHighlightRow(
                        icon = IconixtoIcons.Bulk.WaterDrop,
                        title = stringResource(R.string.auth_pillar_rawat_title),
                        onHero = onHero
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthGlassHighlightRow(
    icon: ImageVector,
    title: String,
    onHero: Color
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = onHero.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, onHero.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.sm),
                color = onHero.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onHero,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
