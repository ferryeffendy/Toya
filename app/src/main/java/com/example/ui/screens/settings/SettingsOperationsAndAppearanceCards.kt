package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.ToyaThemeMode
import com.example.ui.components.HydroCourierWaveIcon
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.HydroMaintenanceWrenchIcon
import com.example.ui.icons.DarkMode
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.LightMode
import com.example.ui.icons.PhoneAndroid
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors

@Composable
fun SettingsOperationsCard(
    produkCount: Int,
    kurirCount: Int,
    perawatanTotalCount: Int,
    perawatanDueCount: Int,
    onOpenProduk: () -> Unit,
    onOpenKurir: () -> Unit,
    onOpenPerawatan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_produk_title),
                subtitle = "",
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = toyaColors.pastelBlueCard,
                iconContentColor = MaterialTheme.colorScheme.primary,
                trailingCount = produkCount,
                onClick = onOpenProduk,
                modifier = Modifier.testTag("settings_nav_produk_button"),
                iconContent = {
                    HydroGalonIcon(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            )

            SettingsInsetDivider()

            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_kurir_title),
                subtitle = "",
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = toyaColors.pastelBlueCard,
                iconContentColor = MaterialTheme.colorScheme.primary,
                trailingCount = kurirCount,
                onClick = onOpenKurir,
                modifier = Modifier.testTag("settings_nav_kurir_button"),
                iconContent = {
                    HydroCourierWaveIcon(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            )

            SettingsInsetDivider()

            val hasDueMaintenance = perawatanDueCount > 0
            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_perawatan_title),
                subtitle = if (hasDueMaintenance) {
                    stringResource(
                        R.string.settings_menu_perawatan_subtitle_alert,
                        perawatanTotalCount,
                        perawatanDueCount
                    )
                } else {
                    ""
                },
                iconColor = if (hasDueMaintenance) toyaColors.warning else toyaColors.success,
                iconContainerColor = if (hasDueMaintenance) toyaColors.warningContainer else toyaColors.pastelGreenCard,
                iconContentColor = if (hasDueMaintenance) toyaColors.onWarningContainer else toyaColors.success,
                badgeCount = perawatanDueCount,
                trailingCount = if (!hasDueMaintenance) perawatanTotalCount else null,
                onClick = onOpenPerawatan,
                modifier = Modifier.testTag("settings_nav_perawatan_button"),
                iconContent = {
                    HydroMaintenanceWrenchIcon(
                        tint = if (hasDueMaintenance) toyaColors.onWarningContainer else toyaColors.success,
                        modifier = Modifier.size(19.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun SettingsAppearanceCard(
    selectedMode: ToyaThemeMode,
    onSelectMode: (ToyaThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val activeModeLabel = when (selectedMode) {
        ToyaThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
        ToyaThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
        ToyaThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
    }
    val headerIcon = when (selectedMode) {
        ToyaThemeMode.LIGHT -> IconixtoIcons.Linear.LightMode
        ToyaThemeMode.DARK -> IconixtoIcons.Linear.DarkMode
        ToyaThemeMode.SYSTEM -> IconixtoIcons.Linear.DarkMode
    }

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_settings_appearance")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsIconSquircle(
                    containerColor = toyaColors.pastelBlueCard,
                    size = 38.dp,
                    cornerRadius = ToyaRadius.pill
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.pastelBlueCard
                ) {
                    Text(
                        text = activeModeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val options = listOf(
                        Triple(
                            ToyaThemeMode.SYSTEM,
                            stringResource(R.string.settings_theme_system),
                            Pair(IconixtoIcons.Linear.PhoneAndroid, "btn_theme_mode_system")
                        ),
                        Triple(
                            ToyaThemeMode.LIGHT,
                            stringResource(R.string.settings_theme_light),
                            Pair(IconixtoIcons.Linear.LightMode, "btn_theme_mode_light")
                        ),
                        Triple(
                            ToyaThemeMode.DARK,
                            stringResource(R.string.settings_theme_dark),
                            Pair(IconixtoIcons.Linear.DarkMode, "btn_theme_mode_dark")
                        )
                    )
                    options.forEach { (mode, label, iconAndTag) ->
                        val isSelected = selectedMode == mode
                        val pillContainerColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = tween(durationMillis = 180),
                            label = "theme_pill_bg_${mode.name}"
                        )
                        val pillContentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "theme_pill_fg_${mode.name}"
                        )
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = pillContainerColor,
                            shadowElevation = if (isSelected) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                                .testTag(iconAndTag.second)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = iconAndTag.first,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = pillContentColor,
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
