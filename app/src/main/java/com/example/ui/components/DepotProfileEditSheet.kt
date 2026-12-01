package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors

/**
 * Modal lembar bawah (Bottom Sheet) untuk melihat dan mengedit Profil Pemilik & Depot
 * lengkap dengan indikator karakter, chip template catatan kaki struk,
 * dan tab pratinjau multi-format (Struk Thermal, Nota WA, Kop PDF).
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
                receiptFooter = receiptFooter.trim()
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier.size(42.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.depot_profile_sheet_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val livePercent = previewProfile.completenessPercent()
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = if (livePercent == 100) toyaColors.successContainer else toyaColors.surfaceContainerLow
                        ) {
                            Text(
                                text = "$livePercent%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (livePercent == 100) toyaColors.onSuccessContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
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
        ToyaConfirmDialog(
            title = stringResource(R.string.depot_profile_unsaved_title),
            message = stringResource(R.string.depot_profile_unsaved_msg),
            confirmLabel = stringResource(R.string.depot_profile_unsaved_discard),
            dismissLabel = stringResource(R.string.depot_profile_unsaved_keep),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Warning,
            confirmTestTag = "btn_discard_profile_changes",
            dismissTestTag = "btn_keep_editing_profile",
            onDismiss = { showUnsavedConfirmDialog = false },
            onConfirm = {
                showUnsavedConfirmDialog = false
                onDismiss()
            }
        )
    }
}
