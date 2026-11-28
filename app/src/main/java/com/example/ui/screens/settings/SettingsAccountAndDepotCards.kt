package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.data.entity.DepotProfile
import com.example.data.entity.DepotProfileField
import com.example.data.repository.ToyaThemeMode
import com.example.ui.components.HydroCourierWaveIcon
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.HydroMaintenanceWrenchIcon
import com.example.ui.theme.HeroGlowEmeraldSoft
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors

/**
 * Kartu terpadu Identitas Depot & Akun Pemilik untuk meringkas tampilan atas Pengaturan
 * tanpa menumpuk dua kartu profil yang terpisah.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsIdentityHeroCard(
    profile: DepotProfile,
    accountName: String?,
    accountEmail: String?,
    isOfflineMode: Boolean,
    hasPendingProfileSync: Boolean,
    pelangganCount: Int,
    produkCount: Int,
    transaksiCount: Int,
    onEditDepotProfile: () -> Unit,
    onCopyProfile: (String) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasConfiguredDepot = profile.hasConfiguredDepotName()
    val displayOwner = profile.effectiveOwnerName()
        .ifBlank { accountName?.trim().orEmpty() }
        .ifBlank { stringResource(R.string.settings_profile_default_owner) }
    val displayEmail = accountEmail?.takeIf { it.isNotBlank() }
        ?: if (isOfflineMode) {
            stringResource(R.string.offline_profile_subtitle)
        } else {
            stringResource(R.string.settings_profile_account_owner)
        }

    val completenessCount = remember(profile) { profile.completenessCount() }
    val completenessPercent = remember(profile) { profile.completenessPercent() }
    val completenessRatio by animateFloatAsState(
        targetValue = profile.completenessRatio(),
        label = "identity_completeness_progress"
    )
    val missingFields = remember(profile) { profile.missingProfileFields() }
    val initials = remember(profile.depotName, profile.ownerName, profile.googleDisplayName) {
        profile.avatarInitials()
    }

    Card(
        onClick = onEditDepotProfile,
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = if (!hasConfiguredDepot) {
                toyaColors.warningContainer
            } else {
                toyaColors.oceanHeroStart
            }
        ),
        border = if (!hasConfiguredDepot) {
            BorderStroke(ToyaCardDefaults.borderWidth, toyaColors.warning.copy(alpha = 0.35f))
        } else {
            BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        },
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_depot_profile")
    ) {
        val heroOnSurface = toyaColors.onHero
        val primaryTextColor = if (hasConfiguredDepot) heroOnSurface else toyaColors.onWarningContainer
        val secondaryTextColor = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurface
        val mutedTextColor = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

        Box(modifier = Modifier.fillMaxWidth()) {
            if (hasConfiguredDepot) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val backWave = Path().apply {
                        moveTo(0f, h * 0.72f)
                        cubicTo(
                            w * 0.28f, h * 0.62f,
                            w * 0.64f, h * 0.84f,
                            w, h * 0.68f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = backWave, color = toyaColors.oceanWaveBack)

                    val frontWave = Path().apply {
                        moveTo(0f, h * 0.84f)
                        cubicTo(
                            w * 0.32f, h * 0.92f,
                            w * 0.68f, h * 0.74f,
                            w, h * 0.82f
                        )
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = frontWave, color = toyaColors.oceanWaveFront)
                }
            }

            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasConfiguredDepot) {
                            heroOnSurface.copy(alpha = 0.20f)
                        } else {
                            toyaColors.warning.copy(alpha = 0.16f)
                        },
                        border = if (hasConfiguredDepot) {
                            BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.28f))
                        } else {
                            null
                        },
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (hasConfiguredDepot) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = heroOnSurface
                                )
                            } else {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Storefront,
                                    contentDescription = null,
                                    tint = toyaColors.onWarningContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasConfiguredDepot) {
                                profile.depotName.trim()
                            } else {
                                stringResource(R.string.depot_profile_unset_name)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.depot_profile_owner_prefix, displayOwner),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasConfiguredDepot) {
                        IconButton(
                            onClick = { onCopyProfile(profile.toShareableSummaryText()) },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_copy_depot_profile")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.ContentCopy,
                                contentDescription = stringResource(R.string.depot_profile_copy_cd),
                                tint = heroOnSurface.copy(alpha = 0.90f),
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOutClick,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_sign_out")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Logout,
                            contentDescription = stringResource(R.string.settings_sign_out_cd),
                            tint = if (hasConfiguredDepot) heroOnSurface else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                }

                val metaParts = remember(profile.address, profile.phoneNumber) {
                    buildList {
                        if (profile.address.isNotBlank()) add(profile.address.trim())
                        val cleanPhone = profile.normalizedPhoneNumber()
                        if (cleanPhone.isNotBlank()) add(cleanPhone)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (metaParts.isNotEmpty()) {
                        metaParts.joinToString(" • ")
                    } else {
                        stringResource(R.string.depot_profile_unset_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val badgeText = if (isOfflineMode) {
                        stringResource(R.string.offline_mode_badge)
                    } else {
                        stringResource(R.string.settings_profile_badge_owner)
                    }
                    val badgeColor = if (isOfflineMode) toyaColors.warning else toyaColors.success
                    val badgeSolidContainer = if (isOfflineMode) toyaColors.warningContainer else toyaColors.successContainer
                    val badgeSolidOnContainer = if (isOfflineMode) toyaColors.onWarningContainer else toyaColors.onSuccessContainer
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.22f) else badgeSolidContainer,
                        border = if (hasConfiguredDepot) BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.30f)) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        color = if (hasConfiguredDepot && !isOfflineMode) HeroGlowEmeraldSoft else badgeColor,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasConfiguredDepot) heroOnSurface else badgeSolidOnContainer
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.16f) else toyaColors.pastelBlueCard,
                        border = if (hasConfiguredDepot) BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.20f)) else null
                    ) {
                        Text(
                            text = stringResource(R.string.depot_type_ro),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasConfiguredDepot) heroOnSurface else toyaColors.onPastelCard,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    val tierLabel = if (profile.isProUser()) {
                        stringResource(R.string.depot_profile_tier_pro)
                    } else {
                        stringResource(R.string.depot_profile_tier_free)
                    }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (hasConfiguredDepot) {
                            heroOnSurface.copy(alpha = 0.16f)
                        } else if (profile.isProUser()) {
                            toyaColors.pastelGreenCard
                        } else {
                            toyaColors.surfaceContainerLow
                        },
                        border = if (hasConfiguredDepot) BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.20f)) else null
                    ) {
                        Text(
                            text = tierLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasConfiguredDepot) {
                                heroOnSurface
                            } else if (profile.isProUser()) {
                                toyaColors.onPastelCard
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (hasPendingProfileSync || isOfflineMode) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.18f) else toyaColors.warningContainer,
                            border = if (hasConfiguredDepot) BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.22f)) else null
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.CloudQueue,
                                    contentDescription = null,
                                    tint = if (hasConfiguredDepot) heroOnSurface else toyaColors.onWarningContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.depot_profile_sync_pending_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasConfiguredDepot) heroOnSurface else toyaColors.onWarningContainer
                                )
                            }
                        }
                    } else if (hasConfiguredDepot) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = heroOnSurface.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.22f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.CloudDone,
                                    contentDescription = null,
                                    tint = heroOnSurface,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.depot_profile_sync_synced_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroOnSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = if (hasConfiguredDepot) heroOnSurface.copy(alpha = 0.14f) else toyaColors.surfaceContainerLow,
                    border = if (hasConfiguredDepot) BorderStroke(1.dp, heroOnSurface.copy(alpha = 0.22f)) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_profile_completeness")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.depot_profile_completeness_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = mutedTextColor
                            )
                            Text(
                                text = if (missingFields.isEmpty()) {
                                    stringResource(R.string.depot_profile_completeness_full_badge)
                                } else {
                                    stringResource(
                                        R.string.depot_profile_completeness_score,
                                        completenessCount,
                                        DepotProfile.TOTAL_COMPLETENESS_FIELDS,
                                        completenessPercent
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (hasConfiguredDepot) {
                                    heroOnSurface
                                } else if (missingFields.isEmpty()) {
                                    toyaColors.success
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        LinearProgressIndicator(
                            progress = { completenessRatio },
                            color = if (hasConfiguredDepot) {
                                heroOnSurface
                            } else if (missingFields.isEmpty()) {
                                toyaColors.success
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            trackColor = if (hasConfiguredDepot) {
                                heroOnSurface.copy(alpha = 0.24f)
                            } else {
                                toyaColors.surfaceContainerLowest
                            },
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                        )

                        if (missingFields.isNotEmpty()) {
                            val missingLabels = missingFields.map { field ->
                                when (field) {
                                    DepotProfileField.OWNER_NAME -> stringResource(R.string.depot_profile_field_owner)
                                    DepotProfileField.DEPOT_NAME -> stringResource(R.string.depot_profile_name_label)
                                    DepotProfileField.PHONE_NUMBER -> stringResource(R.string.depot_profile_field_phone)
                                    DepotProfileField.ADDRESS -> stringResource(R.string.depot_profile_field_address)
                                    DepotProfileField.RECEIPT_FOOTER -> stringResource(R.string.depot_profile_field_footer)
                                }
                            }
                            Text(
                                text = stringResource(
                                    R.string.depot_profile_missing_hint,
                                    missingLabels.joinToString(", ")
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = stringResource(
                                    R.string.settings_profile_stats,
                                    pelangganCount,
                                    produkCount,
                                    transaksiCount
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = mutedTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (missingFields.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.settings_profile_stats,
                                pelangganCount,
                                produkCount,
                                transaksiCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = mutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (hasConfiguredDepot) {
                        FilledTonalButton(
                            onClick = onEditDepotProfile,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = heroOnSurface.copy(alpha = 0.22f),
                                contentColor = heroOnSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_edit_depot_profile")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = null,
                                tint = heroOnSurface,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.depot_profile_edit_cd),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onEditDepotProfile,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.warningContainer,
                                contentColor = toyaColors.onWarningContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_edit_depot_profile")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.depot_profile_edit_cd),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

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
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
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
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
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
