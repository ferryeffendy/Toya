package com.example.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.DepotProfileField
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Storefront
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors

/**
 * Airy Depot Identity Card:
 * Pure elevated surface (adaptive Light & Dark) featuring the circular Santoya emblem on the left,
 * crisp Depot Name & role/owner subtitle in the center, and a signature outlined azure "Edit Profil"
 * pill CTA on the right — followed by a restrained 3-column KPI ledger & optional completeness bar.
 */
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
    onSignOutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasConfiguredDepot = profile.hasConfiguredDepotName()
    val defaultOwnerLabel = stringResource(R.string.settings_profile_default_owner)
    val displayOwner = profile.effectiveOwnerName()
        .ifBlank { accountName?.trim().orEmpty() }
        .ifBlank { defaultOwnerLabel }
    val displaySubtitle = when {
        isOfflineMode -> stringResource(R.string.offline_mode_badge)
        displayOwner.equals(defaultOwnerLabel, ignoreCase = true) -> defaultOwnerLabel
        else -> displayOwner
    }
    val secondaryCaption = accountEmail?.takeIf { it.isNotBlank() }
        ?: if (isOfflineMode) stringResource(R.string.offline_profile_subtitle) else ""

    val completenessCount = remember(profile) { profile.completenessCount() }
    val completenessPercent = remember(profile) { profile.completenessPercent() }
    val completenessRatio by animateFloatAsState(
        targetValue = profile.completenessRatio(),
        label = "identity_completeness_progress"
    )
    val missingFields = remember(profile) { profile.missingProfileFields() }
    val metaParts = remember(profile.address, profile.phoneNumber) {
        buildList {
            if (profile.address.isNotBlank()) add(profile.address.trim())
            val cleanPhone = profile.normalizedPhoneNumber()
            if (cleanPhone.isNotBlank()) add(cleanPhone)
        }
    }

    val cardContainerColor = if (!hasConfiguredDepot) {
        toyaColors.warningContainer.copy(alpha = if (toyaColors.isDark) 0.55f else 0.72f)
    } else {
        toyaColors.surfaceContainerLowest
    }
    val cardBorderColor = if (!hasConfiguredDepot) {
        toyaColors.warning.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (toyaColors.isDark) 0.72f else 0.62f)
    }

    Card(
        onClick = onEditDepotProfile,
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        border = BorderStroke(ToyaCardDefaults.borderWidth, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_depot_profile")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Signature Identity Row: Circular Santoya Emblem + Depot Name/Role + Outlined "Edit Profil" Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.size(54.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasConfiguredDepot) {
                            if (toyaColors.isDark) toyaColors.surfaceContainer else toyaColors.surfaceContainerLow
                        } else {
                            toyaColors.warning.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (hasConfiguredDepot) {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f)
                            } else {
                                toyaColors.warning.copy(alpha = 0.38f)
                            }
                        ),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (hasConfiguredDepot) 9.dp else 12.dp)
                        ) {
                            if (hasConfiguredDepot) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_santoya),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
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

                    // Subtle online/offline status dot anchored bottom-right
                    val dotColor = if (isOfflineMode || hasPendingProfileSync) {
                        toyaColors.warning
                    } else {
                        toyaColors.heroEmeraldDot
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(cardContainerColor)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (hasConfiguredDepot) {
                            profile.depotName.trim()
                        } else {
                            stringResource(R.string.depot_profile_unset_name)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = displaySubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (secondaryCaption.isNotBlank() && !secondaryCaption.equals(displaySubtitle, ignoreCase = true)) {
                        Text(
                            text = secondaryCaption,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                OutlinedButton(
                    onClick = onEditDepotProfile,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_edit_depot_profile")
                ) {
                    Text(
                        text = if (!hasConfiguredDepot) {
                            stringResource(R.string.settings_profile_complete_cta)
                        } else {
                            stringResource(R.string.settings_profile_edit_pill)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            // 2. Clean 3-Column Tabular Depot Metrics Strip + Quiet Copy Button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IdentityKpiCell(
                        value = pelangganCount.toString(),
                        label = stringResource(R.string.settings_kpi_pelanggan),
                        modifier = Modifier.weight(1f)
                    )
                    IdentityKpiDivider()
                    IdentityKpiCell(
                        value = produkCount.toString(),
                        label = stringResource(R.string.settings_kpi_produk),
                        modifier = Modifier.weight(1f)
                    )
                    IdentityKpiDivider()
                    IdentityKpiCell(
                        value = transaksiCount.toString(),
                        label = stringResource(R.string.settings_kpi_transaksi),
                        modifier = Modifier.weight(1f)
                    )
                    if (hasConfiguredDepot) {
                        IdentityKpiDivider()
                        IconButton(
                            onClick = { onCopyProfile(profile.toShareableSummaryText()) },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_copy_depot_profile")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.ContentCopy,
                                contentDescription = stringResource(R.string.depot_profile_copy_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 3. Restrained Completeness Progress (only when fields are missing) or Quiet Address/Phone Line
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
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_profile_completeness")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_completeness_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.depot_profile_completeness_score,
                                completenessCount,
                                DepotProfile.TOTAL_COMPLETENESS_FIELDS,
                                completenessPercent
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { completenessRatio },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = toyaColors.surfaceContainer,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                    )

                    Text(
                        text = stringResource(
                            R.string.depot_profile_missing_hint,
                            missingLabels.joinToString(", ")
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_profile_completeness")
                )
            }
        }
    }
}

/**
 * Full-width red-outlined pill CTA anchored cleanly at the bottom of Settings,
 * providing clear separation for session sign-out / exiting offline mode.
 */
@Composable
fun SettingsSignOutButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.pill),
        border = BorderStroke(
            width = 1.3.dp,
            color = MaterialTheme.colorScheme.error.copy(alpha = if (toyaColors.isDark) 0.85f else 0.78f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = toyaColors.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.error
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("btn_sign_out")
    ) {
        Text(
            text = stringResource(R.string.settings_sign_out_cd),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.5.sp,
                lineHeight = 20.sp
            ),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IdentityKpiDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

@Composable
private fun IdentityKpiCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
