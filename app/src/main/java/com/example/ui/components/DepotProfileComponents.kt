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
 * Menampilkan avatar inisial, kelengkapan profil usaha, status sinkronisasi, lencana jenis usaha & kapasitas toren,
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

/**
 * Modal lembar bawah (Bottom Sheet) untuk melihat dan mengedit Profil Pemilik & Depot
 * lengkap dengan indikator karakter, chip template catatan kaki struk, preset kapasitas toren,
 * pilihan jenis usaha (RO, Mineral, Keduanya), dan tab pratinjau multi-format (Struk Thermal, Nota WA, Kop PDF).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepotProfileEditSheet(
    profile: DepotProfile,
    isOwner: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ownerName by remember(profile) { mutableStateOf(profile.effectiveOwnerName()) }
    var depotName by remember(profile) { mutableStateOf(profile.depotName) }
    var phoneNumber by remember(profile) { mutableStateOf(profile.phoneNumber) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var receiptFooter by remember(profile) { mutableStateOf(profile.receiptFooter) }
    var showOwnerError by remember { mutableStateOf(false) }
    var showUnsavedConfirmDialog by remember { mutableStateOf(false) }

    val isDirty by remember(profile) {
        derivedStateOf {
            ownerName.trim() != profile.effectiveOwnerName() ||
                depotName.trim() != profile.depotName.trim() ||
                DepotProfile.normalizePhoneInput(phoneNumber) != profile.normalizedPhoneNumber() ||
                address.trim() != profile.address.trim() ||
                receiptFooter.trim() != profile.receiptFooter.trim()
        }
    }

    val previewProfile by remember {
        derivedStateOf {
            profile.copy(
                ownerName = ownerName.trim(),
                depotName = depotName.trim(),
                phoneNumber = DepotProfile.normalizePhoneInput(phoneNumber),
                address = address.trim(),
                receiptFooter = receiptFooter.trim(),
                depotType = DepotProfile.TYPE_RO
            )
        }
    }

    val handleRequestClose: () -> Unit = {
        if (isOwner && isDirty && !isSaving) {
            showUnsavedConfirmDialog = true
        } else {
            onDismiss()
        }
    }

    val toyaColors = MaterialTheme.toyaColors
    val fieldColors = ToyaFieldDefaults.softOutlinedColors()

    ModalBottomSheet(
        onDismissRequest = handleRequestClose,
        sheetState = sheetState,
        sheetMaxWidth = ToyaBreakpoint.sheetMaxWidth,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop),
        containerColor = toyaColors.surfaceContainerLowest,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("sheet_depot_profile")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ToyaSpacing.xl)
                .padding(bottom = ToyaSpacing.listBottom),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.depot_profile_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.depot_profile_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = handleRequestClose,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_close_depot_profile_sheet")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            if (!isOwner) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.depot_profile_readonly_notice),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            OutlinedTextField(
                value = ownerName,
                onValueChange = {
                    ownerName = it.take(120)
                    if (showOwnerError && it.isNotBlank()) showOwnerError = false
                },
                label = { Text(stringResource(R.string.depot_profile_owner_label)) },
                placeholder = { Text(stringResource(R.string.depot_profile_owner_hint)) },
                leadingIcon = { Icon(imageVector = IconixtoIcons.Linear.Badge, contentDescription = null) },
                trailingIcon = if (isOwner && !isSaving && ownerName.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { ownerName = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                enabled = isOwner && !isSaving,
                readOnly = !isOwner,
                singleLine = true,
                isError = showOwnerError,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showOwnerError) {
                                stringResource(R.string.depot_profile_owner_required)
                            } else {
                                ""
                            }
                        )
                        Text(
                            text = stringResource(R.string.depot_profile_char_counter, ownerName.length, 120),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_profile_owner_name")
            )

            OutlinedTextField(
                value = depotName,
                onValueChange = { depotName = it.take(100) },
                label = { Text(stringResource(R.string.depot_profile_name_label)) },
                placeholder = { Text(stringResource(R.string.depot_profile_name_hint)) },
                leadingIcon = { Icon(imageVector = IconixtoIcons.Linear.Storefront, contentDescription = null) },
                trailingIcon = if (isOwner && !isSaving && depotName.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { depotName = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_char_counter, depotName.length, 100),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                enabled = isOwner && !isSaving,
                readOnly = !isOwner,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_profile_depot_name")
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it.take(40) },
                label = { Text(stringResource(R.string.depot_profile_phone_label)) },
                placeholder = { Text(stringResource(R.string.depot_profile_phone_hint)) },
                leadingIcon = { Icon(imageVector = IconixtoIcons.Linear.Phone, contentDescription = null) },
                trailingIcon = if (isOwner && !isSaving && phoneNumber.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { phoneNumber = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                enabled = isOwner && !isSaving,
                readOnly = !isOwner,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_profile_phone")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(300) },
                label = { Text(stringResource(R.string.depot_profile_address_label)) },
                placeholder = { Text(stringResource(R.string.depot_profile_address_hint)) },
                leadingIcon = { Icon(imageVector = IconixtoIcons.Linear.LocationOn, contentDescription = null) },
                trailingIcon = if (isOwner && !isSaving && address.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { address = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_char_counter, address.length, 300),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                enabled = isOwner && !isSaving,
                readOnly = !isOwner,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_profile_address")
            )

            OutlinedTextField(
                value = receiptFooter,
                onValueChange = { receiptFooter = it.take(200) },
                label = { Text(stringResource(R.string.depot_profile_footer_label)) },
                placeholder = { Text(stringResource(R.string.depot_profile_footer_hint)) },
                leadingIcon = { Icon(imageVector = IconixtoIcons.Linear.ReceiptLong, contentDescription = null) },
                trailingIcon = if (isOwner && !isSaving && receiptFooter.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { receiptFooter = "" },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Close,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_char_counter, receiptFooter.length, 200),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                },
                enabled = isOwner && !isSaving,
                readOnly = !isOwner,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_profile_footer")
            )

            if (isOwner) {
                val footerPresets = listOf(
                    stringResource(R.string.depot_profile_footer_preset_1),
                    stringResource(R.string.depot_profile_footer_preset_2),
                    stringResource(R.string.depot_profile_footer_preset_3)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.depot_profile_footer_presets_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        footerPresets.forEachIndexed { idx, presetText ->
                            val isPresetSelected = receiptFooter.trim().equals(presetText, ignoreCase = true)
                            ToyaFilterPill(
                                label = presetText,
                                selected = isPresetSelected,
                                onClick = { if (!isSaving) receiptFooter = presetText },
                                modifier = Modifier.testTag("chip_footer_preset_$idx")
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.depot_profile_preview_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            LiveReceiptHeaderPreviewCard(profile = previewProfile)

            if (isOwner) {
                Button(
                    onClick = {
                        if (ownerName.trim().isEmpty()) {
                            showOwnerError = true
                            return@Button
                        }
                        onSave(
                            ownerName.trim(),
                            depotName.trim(),
                            DepotProfile.normalizePhoneInput(phoneNumber),
                            address.trim(),
                            receiptFooter.trim()
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_save_depot_profile")
                ) {
                    Text(
                        text = if (isSaving) {
                            stringResource(R.string.depot_profile_saving)
                        } else {
                            stringResource(R.string.depot_profile_btn_save)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showUnsavedConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedConfirmDialog = false },
            shape = RoundedCornerShape(ToyaRadius.lg),
            containerColor = toyaColors.sheetSurface,
            title = {
                Text(
                    text = stringResource(R.string.depot_profile_unsaved_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.depot_profile_unsaved_msg))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedConfirmDialog = false
                        onDismiss()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_discard_profile_changes")
                ) {
                    Text(stringResource(R.string.depot_profile_unsaved_discard))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnsavedConfirmDialog = false },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_keep_editing_profile")
                ) {
                    Text(stringResource(R.string.depot_profile_unsaved_keep))
                }
            }
        )
    }
}

/**
 * Kartu pratinjau multi-format (Struk Thermal, Nota WhatsApp, & Kop Laporan PDF)
 * langsung di bawah form profil depot agar pemilik dapat melihat tampilan aktual sebelum menyimpan.
 */
@Composable
fun LiveReceiptHeaderPreviewCard(
    profile: DepotProfile,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    var selectedTab by remember { mutableIntStateOf(0) }
    val displayTitle = remember(profile.depotName) { profile.effectiveDepotName().uppercase() }
    val cleanAddress = remember(profile.address) { profile.address.trim() }
    val cleanPhone = remember(profile.phoneNumber) { profile.normalizedPhoneNumber() }
    val cleanFooter = remember(profile.receiptFooter) { profile.receiptFooter.trim() }
    val displayOwner = remember(profile.ownerName, profile.googleDisplayName) {
        profile.effectiveOwnerName().ifBlank { "-" }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                Triple(0, stringResource(R.string.depot_profile_preview_tab_thermal), IconixtoIcons.Linear.Print),
                Triple(1, stringResource(R.string.depot_profile_preview_tab_wa), IconixtoIcons.Linear.Share),
                Triple(2, stringResource(R.string.depot_profile_preview_tab_pdf), IconixtoIcons.Linear.Description)
            )
            tabs.forEach { (idx, label, icon) ->
                val isSelected = selectedTab == idx
                ToyaFilterPill(
                    label = label,
                    selected = isSelected,
                    onClick = { selectedTab = idx },
                    leadingIcon = icon,
                    modifier = Modifier.testTag("tab_profile_preview_$idx")
                )
            }
        }

        Card(
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = CardDefaults.cardColors(containerColor = toyaColors.receiptSurface),
            border = BorderStroke(1.dp, toyaColors.receiptDivider),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_live_receipt_preview")
        ) {
            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HydroDropletSparkIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.receiptOnSurface,
                            textAlign = TextAlign.Center
                        )
                        if (cleanAddress.isNotEmpty()) {
                            Text(
                                text = cleanAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = toyaColors.receiptMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (cleanPhone.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.depot_profile_preview_phone_prefix, cleanPhone),
                                style = MaterialTheme.typography.bodySmall,
                                color = toyaColors.receiptMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = stringResource(R.string.receipt_subtitle_sale),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.receiptMuted,
                            textAlign = TextAlign.Center
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = toyaColors.receiptDivider
                        )
                        Text(
                            text = cleanFooter.ifBlank { stringResource(R.string.receipt_footer_thanks) },
                            style = MaterialTheme.typography.bodySmall,
                            color = toyaColors.receiptMuted,
                            textAlign = TextAlign.Center
                        )
                        if (!profile.isProUser()) {
                            Text(
                                text = DepotProfile.WATERMARK_TEXT,
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.receiptMuted.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                1 -> {
                    val phoneLine = stringResource(R.string.depot_profile_preview_phone_prefix, cleanPhone)
                    val sampleItem = stringResource(R.string.depot_profile_preview_sample_item)
                    val samplePrice = stringResource(R.string.depot_profile_preview_sample_price)
                    val defaultFooter = stringResource(R.string.receipt_footer_thanks)
                    val thermalHeaderLines = remember(
                        displayTitle,
                        cleanAddress,
                        cleanPhone,
                        phoneLine,
                        sampleItem,
                        samplePrice,
                        cleanFooter,
                        defaultFooter,
                        profile.subscriptionTier
                    ) {
                        buildList {
                            addAll(ToyaReceiptHelper.centerWrappedText(displayTitle))
                            if (cleanAddress.isNotEmpty()) {
                                addAll(ToyaReceiptHelper.centerWrappedText(cleanAddress))
                            }
                            if (cleanPhone.isNotEmpty()) {
                                addAll(ToyaReceiptHelper.centerWrappedText(phoneLine))
                            }
                            add("-".repeat(32))
                            add(ToyaReceiptHelper.leftRightText(sampleItem, samplePrice))
                            add("-".repeat(32))
                            val footerStr = cleanFooter.ifBlank { defaultFooter }
                            addAll(ToyaReceiptHelper.centerWrappedText(footerStr))
                            if (!profile.isProUser()) {
                                add(ToyaReceiptHelper.centerText(DepotProfile.WATERMARK_TEXT))
                            }
                        }.joinToString("\n")
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = thermalHeaderLines,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = toyaColors.receiptOnSurface
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val pdfAddressLine = buildList {
                            if (cleanAddress.isNotEmpty()) add(cleanAddress)
                            if (cleanPhone.isNotEmpty()) add(stringResource(R.string.depot_profile_preview_phone_prefix, cleanPhone))
                        }.joinToString(" • ")
                        if (pdfAddressLine.isNotEmpty()) {
                            Text(
                                text = pdfAddressLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = toyaColors.receiptMuted
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            thickness = 1.5.dp
                        )
                        Text(
                            text = stringResource(R.string.depot_profile_preview_pdf_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.receiptOnSurface
                        )
                        Text(
                            text = stringResource(R.string.depot_profile_preview_pdf_period, displayOwner),
                            style = MaterialTheme.typography.bodySmall,
                            color = toyaColors.receiptMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog pengisian cepat Nama, Nomor WA/Telp, & Alamat Depot yang muncul ketika pemilik mencetak struk Bluetooth,
 * membagikan nota WhatsApp, atau mengekspor laporan PDF saat nama depot masih kosong.
 */
@Composable
fun DepotQuickFillDialog(
    initialProfile: DepotProfile,
    onDismiss: () -> Unit,
    onSaveAndContinue: (depotName: String, address: String, phoneNumber: String) -> Unit,
    onSkip: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    var depotName by remember(initialProfile) { mutableStateOf(initialProfile.depotName) }
    var phoneNumber by remember(initialProfile) { mutableStateOf(initialProfile.phoneNumber) }
    var address by remember(initialProfile) { mutableStateOf(initialProfile.address) }
    val fieldColors = ToyaFieldDefaults.softOutlinedColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.lg),
        containerColor = toyaColors.sheetSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = toyaColors.pastelBlueCard,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.depot_quick_fill_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.depot_quick_fill_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = depotName,
                    onValueChange = { depotName = it.take(100) },
                    label = { Text(stringResource(R.string.depot_profile_name_label)) },
                    placeholder = { Text(stringResource(R.string.depot_profile_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quick_depot_name")
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it.take(40) },
                    label = { Text(stringResource(R.string.depot_quick_fill_phone_label)) },
                    placeholder = { Text(stringResource(R.string.depot_profile_phone_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quick_depot_phone")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(300) },
                    label = { Text(stringResource(R.string.depot_quick_fill_address_label)) },
                    placeholder = { Text(stringResource(R.string.depot_profile_address_hint)) },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_quick_depot_address")
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSaveAndContinue(
                            depotName.trim(),
                            address.trim(),
                            DepotProfile.normalizePhoneInput(phoneNumber)
                        )
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_quick_save_depot")
                ) {
                    Text(
                        text = stringResource(R.string.depot_quick_fill_btn_save),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FilledTonalButton(
                    onClick = onSkip,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_quick_skip_depot")
                ) {
                    Text(
                        text = stringResource(R.string.depot_quick_fill_btn_skip),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        dismissButton = null
    )
}

/**
 * Kartu pengingat di bagian atas layar Beranda untuk mengajak Pemilik melengkapi nama dan alamat depot
 * ketika `depotName` masih kosong. Otomatis hilang setelah nama depot tersimpan.
 */
@Composable
fun DashboardDepotReminderCard(
    onSetupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onSetupClick,
        shape = shape,
        color = toyaColors.sheetSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .testTag("card_dashboard_depot_reminder")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(toyaColors.warningContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Storefront,
                    contentDescription = null,
                    tint = toyaColors.warning,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.dashboard_depot_reminder_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.dashboard_depot_reminder_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = stringResource(R.string.dashboard_depot_reminder_cta),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
