package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.R
import com.example.data.repository.ToyaThemeMode
import com.example.ui.components.HydroCourierWaveIcon
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.HydroMaintenanceWrenchIcon
import com.example.ui.icons.*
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
    Card(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.toyaColors.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_produk_title),
                subtitle = stringResource(R.string.settings_menu_produk_subtitle, produkCount),
                iconColor = MaterialTheme.toyaColors.success,
                iconContainerColor = MaterialTheme.toyaColors.successContainer,
                iconContentColor = MaterialTheme.toyaColors.onSuccessContainer,
                onClick = onOpenProduk,
                modifier = Modifier.testTag("settings_nav_produk_button"),
                iconContent = {
                    HydroGalonIcon(
                        tint = MaterialTheme.toyaColors.onSuccessContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )

            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_kurir_title),
                subtitle = stringResource(R.string.settings_menu_kurir_subtitle, kurirCount),
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenKurir,
                modifier = Modifier.testTag("settings_nav_kurir_button"),
                iconContent = {
                    HydroCourierWaveIcon(
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )

            SettingsMenuRow(
                title = stringResource(R.string.settings_menu_perawatan_title),
                subtitle = if (perawatanDueCount > 0) {
                    stringResource(
                        R.string.settings_menu_perawatan_subtitle_alert,
                        perawatanTotalCount,
                        perawatanDueCount
                    )
                } else {
                    stringResource(
                        R.string.settings_menu_perawatan_subtitle_normal,
                        perawatanTotalCount
                    )
                },
                iconColor = MaterialTheme.toyaColors.warning,
                iconContainerColor = MaterialTheme.toyaColors.warningContainer,
                iconContentColor = MaterialTheme.toyaColors.onWarningContainer,
                badgeCount = perawatanDueCount,
                onClick = onOpenPerawatan,
                modifier = Modifier.testTag("settings_nav_perawatan_button"),
                iconContent = {
                    HydroMaintenanceWrenchIcon(
                        tint = MaterialTheme.toyaColors.onWarningContainer,
                        modifier = Modifier.size(22.dp)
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
    Card(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_settings_appearance")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_theme_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.settings_theme_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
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
                            shape = RoundedCornerShape(ToyaRadius.md),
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
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = iconAndTag.first,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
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
