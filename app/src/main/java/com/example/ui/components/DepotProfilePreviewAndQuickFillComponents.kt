package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.ui.icons.*
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.ToyaReceiptHelper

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
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.depot_quick_fill_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
    val shape = RoundedCornerShape(ToyaRadius.card)
    Surface(
        shape = shape,
        color = toyaColors.sheetSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ToyaSize.touchTarget)
            .clip(shape)
            .pressClickEffect(onClick = onSetupClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
            }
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
