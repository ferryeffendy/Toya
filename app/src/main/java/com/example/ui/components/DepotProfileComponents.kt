package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.DepotProfileField
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.ToyaReceiptHelper

/**
 * Mode pratinjau kop identitas depot pada lembar edit profil.
 */
enum class ProfilePreviewFormat {
    STRUK_THERMAL,
    NOTA_WA,
    KOP_PDF
}

/**
 * Kartu ringkas "Profil Pemilik & Depot" yang tampil di bagian paling atas layar Pengaturan.
 * Menampilkan avatar inisial, kelengkapan profil usaha, status sinkronisasi, lencana depot RO,
 * serta aksi cepat salin identitas depot.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepotProfileSummaryCard(
    profile: DepotProfile,
    isOwner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasPendingSync: Boolean = false,
    isOfflineMode: Boolean = false,
    onCopyProfile: ((String) -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasConfiguredDepot = profile.hasConfiguredDepotName()
    val displayOwner = profile.effectiveOwnerName().ifBlank { "-" }
    val tierLabel = if (profile.isProUser()) {
        stringResource(R.string.depot_profile_tier_pro)
    } else {
        stringResource(R.string.depot_profile_tier_free)
    }

    val completenessCount = remember(profile) { profile.completenessCount() }
    val completenessPercent = remember(profile) { profile.completenessPercent() }
    val completenessRatio by animateFloatAsState(
        targetValue = profile.completenessRatio(),
        label = "profile_completeness_progress"
    )
    val missingFields = remember(profile) { profile.missingProfileFields() }
    val initials = remember(profile.depotName, profile.ownerName, profile.googleDisplayName) {
        profile.avatarInitials()
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        colors = CardDefaults.cardColors(
            containerColor = if (!hasConfiguredDepot && isOwner) {
                toyaColors.warningContainer
            } else {
                toyaColors.surfaceContainerLowest
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_depot_profile")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hasConfiguredDepot) {
                        toyaColors.pastelBlueCard
                    } else {
                        toyaColors.warningContainer
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (hasConfiguredDepot) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Storefront,
                                contentDescription = null,
                                tint = toyaColors.onWarningContainer,
                                modifier = Modifier.size(22.dp)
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
                        color = if (hasConfiguredDepot) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            toyaColors.onWarningContainer
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.depot_profile_owner_prefix, displayOwner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onCopyProfile != null && hasConfiguredDepot) {
                    IconButton(
                        onClick = { onCopyProfile(profile.toShareableSummaryText()) },
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_copy_depot_profile")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ContentCopy,
                            contentDescription = stringResource(R.string.depot_profile_copy_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    shape = CircleShape,
                    color = toyaColors.pastelBlueCard
                ) {
                    Icon(
                        imageVector = if (isOwner) IconixtoIcons.Linear.Edit else IconixtoIcons.Linear.Lock,
                        contentDescription = stringResource(R.string.depot_profile_edit_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val metaParts = remember(profile.address, profile.phoneNumber) {
                buildList {
                    if (profile.address.isNotBlank()) add(profile.address.trim())
                    val cleanPhone = profile.normalizedPhoneNumber()
                    if (cleanPhone.isNotBlank()) add(cleanPhone)
                }
            }

            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = stringResource(R.string.depot_profile_unset_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isOwner) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_profile_completeness")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = if (missingFields.isEmpty()) {
                                    toyaColors.success
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        LinearProgressIndicator(
                            progress = { completenessRatio },
                            color = if (missingFields.isEmpty()) {
                                toyaColors.success
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            trackColor = toyaColors.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.pastelBlueCard
                ) {
                    Text(
                        text = stringResource(R.string.depot_type_ro),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = toyaColors.onPastelCard,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (profile.isProUser()) {
                        toyaColors.pastelGreenCard
                    } else {
                        toyaColors.surfaceContainerLow
                    }
                ) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (profile.isProUser()) {
                            toyaColors.onPastelCard
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (!isOwner) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_readonly_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (hasPendingSync || isOfflineMode) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.warningContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudQueue,
                                contentDescription = null,
                                tint = toyaColors.onWarningContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.depot_profile_sync_pending_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.onWarningContainer
                            )
                        }
                    }
                } else if (hasConfiguredDepot) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.successContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CloudDone,
                                contentDescription = null,
                                tint = toyaColors.onSuccessContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.depot_profile_sync_synced_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.onSuccessContainer
                            )
                        }
                    }
                }
            }
        }
    }
}



