package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors

/**
 * Shared delicate card border harmonized across all Settings grouped cards in Light & Dark mode.
 */
@Composable
fun settingsCardBorder(
    overrideColor: Color? = null
): BorderStroke {
    val isDark = MaterialTheme.toyaColors.isDark
    val borderColor = overrideColor
        ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.72f else 0.62f)
    return BorderStroke(ToyaCardDefaults.borderWidth, borderColor)
}

/**
 * Crisp TitleCase section header matching TOYA's airy modern hierarchy,
 * with TalkBack `heading()` semantics preserved.
 */
@Composable
fun SettingsSectionTitle(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.15).sp
        ),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics { heading() }
    )
}

/**
 * Standardized circular pastel icon medallion used across every Settings card & row.
 */
@Composable
fun SettingsIconSquircle(
    containerColor: Color,
    borderColor: Color = Color.Transparent,
    size: Dp = 38.dp,
    cornerRadius: Dp = ToyaRadius.pill,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val resolvedShape: Shape = if (cornerRadius >= ToyaRadius.pill) {
        CircleShape
    } else {
        RoundedCornerShape(cornerRadius)
    }
    Surface(
        shape = resolvedShape,
        color = containerColor,
        border = if (borderColor == Color.Transparent) {
            null
        } else {
            BorderStroke(0.85.dp, borderColor)
        },
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Hairline inset divider aligned with the text start of grouped Settings rows.
 */
@Composable
fun SettingsInsetDivider(
    startIndent: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = 16.dp),
        thickness = 0.85.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
    )
}

/**
 * Full-width soft hairline divider inside grouped Settings cards.
 */
@Composable
fun SettingsCardDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.85.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
    )
}

@Composable
fun SystemInfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    showStatusDot: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showStatusDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(color = valueColor, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact recessed telemetry tile for the 2-column About / System Info grid.
 */
@Composable
fun SettingsTelemetryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    showStatusDot: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showStatusDot) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(color = valueColor, shape = CircleShape)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Airy grouped preference navigation row with circular tinted icon medallion,
 * crisp title, optional trailing count/alert pill, and refined chevron.
 */
@Composable
fun SettingsMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    trailingCount: Int? = null,
    trailingLabel: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconContainerColor: Color = MaterialTheme.toyaColors.pastelBlueCard,
    iconBorderColor: Color = Color.Transparent,
    iconContentColor: Color = iconColor,
    iconContent: (@Composable () -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(ToyaRadius.DEFAULT))
            .pressClickEffect(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconSquircle(
            containerColor = iconContainerColor,
            borderColor = iconBorderColor,
            size = 38.dp,
            cornerRadius = ToyaRadius.pill
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconContentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (badgeCount > 0) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = iconContainerColor,
                border = BorderStroke(0.85.dp, iconColor.copy(alpha = 0.30f))
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = iconContentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else if (trailingCount != null) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f))
            ) {
                Text(
                    text = trailingCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Icon(
            imageVector = IconixtoIcons.Linear.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(13.dp)
        )
    }
}
