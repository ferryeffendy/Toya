package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.ContactLookupHelper
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.PelangganUiModel

/**
 * Peluncur pemilih nomor telepon dari Kontak perangkat menggunakan pemilih kontak sistem Android
 * dengan prinsip zero-permission tanpa memerlukan izin READ_CONTACTS.
 */
@Composable
fun rememberContactPhonePicker(
    onPhonePicked: (normalizedPhone: String, contactName: String?) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val noNumberMessage = stringResource(R.string.pelanggan_contact_no_number_error)
    val unavailableMessage = stringResource(R.string.pelanggan_contact_picker_unavailable)

    val systemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data ?: run {
            onError(noNumberMessage)
            return@rememberLauncherForActivityResult
        }
        val resolved = ContactLookupHelper.resolvePickedContactUri(
            context = context,
            uri = uri
        )
        if (resolved == null) {
            onError(noNumberMessage)
        } else {
            onPhonePicked(resolved.first, resolved.second)
        }
    }

    return remember(systemPickerLauncher, unavailableMessage) {
        {
            val mimeIntent = Intent(Intent.ACTION_PICK).apply {
                type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
            }
            try {
                systemPickerLauncher.launch(mimeIntent)
            } catch (_: ActivityNotFoundException) {
                try {
                    val uriIntent = Intent(
                        Intent.ACTION_PICK,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                    )
                    systemPickerLauncher.launch(uriIntent)
                } catch (_: ActivityNotFoundException) {
                    onError(unavailableMessage)
                }
            }
        }
    }
}

/**
 * Kolom pencarian ringkas untuk seluruh tab pada layar Pelanggan.
 */
@Composable
fun CompactPelangganSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    resultCount: Int? = null,
    modifier: Modifier = Modifier
) {
    ToyaSearchBar(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = placeholder,
        testTag = testTag,
        resultCount = resultCount,
        modifier = modifier.padding(
            start = ToyaSpacing.pageHorizontal,
            end = ToyaSpacing.pageHorizontal,
            top = 8.dp,
            bottom = 6.dp
        )
    )
}

/**
 * Item konfigurasi satu pil pengurutan untuk [PelangganSortRow].
 */
data class PelangganSortOptionUi(
    val label: String,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Item chip filter aktif yang dapat dihapus dengan 1 ketukan.
 */
data class PelangganActiveFilterChip(
    val label: String,
    val testTag: String,
    val onRemove: () -> Unit
)

/**
 * Wadah seragam untuk bar filter dan pengurutan di seluruh tab Pelanggan.
 */
@Composable
fun PelangganFilterSortBarContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ToyaSpacing.pageHorizontal, end = ToyaSpacing.pageHorizontal, bottom = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Tombol ringkas pemicu panel Filter ber-badge jumlah filter aktif untuk progressive disclosure.
 */
@Composable
fun PelangganFilterTriggerChip(
    activeCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isActive = activeCount > 0
    val toyaColors = MaterialTheme.toyaColors
    val shape = RoundedCornerShape(ToyaRadius.pill)
    Box(
        modifier = modifier
            .heightIn(min = ToyaSize.touchTarget)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                toyaColors.surfaceContainerLowest
            },
            border = if (isActive) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.heightIn(min = 36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Tune,
                    contentDescription = null,
                    tint = if (isActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isActive) {
                        stringResource(R.string.pelanggan_filter_btn_count, activeCount)
                    } else {
                        stringResource(R.string.pelanggan_filter_btn)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Baris chip filter aktif yang tampil hanya saat pengguna menyaring daftar,
 * dilengkapi tombol tutup per filter dan pintasan Reset 1-ketuk.
 */
@Composable
fun PelangganActiveFilterChipsRow(
    chips: List<PelangganActiveFilterChip>,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (chips.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = ToyaSpacing.pageHorizontal, end = ToyaSpacing.pageHorizontal, bottom = 4.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        chips.forEach { chip ->
            val chipShape = RoundedCornerShape(ToyaRadius.pill)
            val toyaColors = MaterialTheme.toyaColors
            Box(
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(chipShape)
                    .clickable(role = Role.Button, onClick = chip.onRemove)
                    .testTag(chip.testTag),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = chipShape,
                    color = toyaColors.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onPastelCard,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = IconixtoIcons.Linear.Close,
                            contentDescription = stringResource(R.string.pelanggan_filter_chip_remove_cd, chip.label),
                            tint = toyaColors.onPastelCard,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        if (chips.size > 1) {
            TextButton(
                onClick = onResetAll,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(
                    text = stringResource(R.string.action_reset),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Baris pil pengurutan seragam dengan ikon sortir, label "Urut", dan pil berlebar proporsional.
 */
@Composable
fun PelangganSortRow(
    options: List<PelangganSortOptionUi>,
    leadingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) {
            leadingContent()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Sort,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.pelanggan_sort_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        options.forEach { option ->
            ToyaFilterPill(
                label = option.label,
                selected = option.selected,
                onClick = option.onClick,
                centerContent = true,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(option.testTag)
            )
        }
    }
}

/**
 * Badge status "Dihubungi" yang seragam di seluruh tab CRM, mendukung 1-ketuk reset.
 */
@Composable
fun CrmContactedBadge(
    lastContactedMillis: Long?,
    onClearContacted: (() -> Unit)? = null,
    shortLabelOnly: Boolean = false,
    testTag: String? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val label = if (shortLabelOnly || lastContactedMillis == null) {
        stringResource(R.string.crm_contacted_pill_short)
    } else {
        stringResource(R.string.crm_contacted_badge, FormatUtils.formatTimeOnly(lastContactedMillis))
    }
    val tagModifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    val badgeShape = RoundedCornerShape(ToyaRadius.pill)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .heightIn(min = 26.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.CheckCircle,
                contentDescription = null,
                tint = toyaColors.onSuccessContainer,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = toyaColors.onSuccessContainer,
                maxLines = 1
            )
            if (onClearContacted != null) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Close,
                    contentDescription = stringResource(R.string.crm_reset_contacted_cd),
                    tint = toyaColors.onSuccessContainer,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }

    if (onClearContacted != null) {
        Surface(
            shape = badgeShape,
            color = toyaColors.successContainer,
            modifier = Modifier
                .clip(badgeShape)
                .clickable(role = Role.Button, onClick = onClearContacted)
                .then(tagModifier),
            content = content
        )
    } else {
        Surface(
            shape = badgeShape,
            color = toyaColors.successContainer,
            modifier = tagModifier,
            content = content
        )
    }
}

/**
 * Kapsul aksi CRM ringkas di kanan atas kartu (WA / WA Lagi / + Kontak):
 * tampil visual ramping agar seimbang dengan nama pelanggan namun tetap memiliki
 * area sentuh minimum 48dp yang terpisah dari klik kartu.
 */
@Composable
fun CrmCompactActionPill(
    hasPhone: Boolean,
    isContacted: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    filledContentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val toyaColors = MaterialTheme.toyaColors
    val label = when {
        !hasPhone -> stringResource(R.string.crm_action_add_contact_compact)
        isContacted -> stringResource(R.string.crm_jadwal_btn_wa_again)
        else -> stringResource(R.string.crm_action_wa_compact)
    }
    val icon = if (hasPhone) IconixtoIcons.Linear.Share else IconixtoIcons.Linear.ContactPhone
    val isFilled = hasPhone && !isContacted
    val containerColor = when {
        isFilled -> accentColor
        !hasPhone -> toyaColors.pastelBlueCard
        else -> toyaColors.surfaceContainerLow
    }
    val contentColor = when {
        isFilled -> filledContentColor
        !hasPhone -> toyaColors.onPastelCard
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(ToyaRadius.pill))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.sm),
            color = containerColor,
            border = if (isFilled) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isFilled) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Kartu pelanggan bergaya seimbang & mudah dipindai:
 * - Header bersih dengan menu opsi (⋮) untuk Edit & Hapus.
 * - Metadata penting (status siklus, harga khusus, kurir).
 * - Maksimal 2 aksi utama 1-ketuk di bagian bawah (Pesan Galon / Bayar Kasbon / WA / + Kontak).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelangganItemCard(
    pelangganUiModel: PelangganUiModel,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    searchQuery: String = "",
    isSoftDeleted: Boolean = false,
    deletedBy: String? = null,
    onClick: () -> Unit = {},
    onQuickOrder: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestore: (() -> Unit)? = null,
    onBayarKasbon: () -> Unit,
    onCall: () -> Unit,
    onWhatsAppFollowUp: (() -> Unit)? = null,
    onAddContactPhone: (() -> Unit)? = null,
    onPrintKasbon: (() -> Unit)? = null,
    onShareKasbon: (() -> Unit)? = null,
    isContacted: Boolean = false,
    onMarkContacted: ((Int) -> Unit)? = null
) {
    val pelanggan = pelangganUiModel.pelanggan
    val hasKasbon = pelanggan.sisa_kasbon > 0
    val cleanAlamat = remember(pelanggan.alamat) {
        KaryawanScopeHelper.cleanPelangganAlamat(pelanggan.alamat)
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors
    val cardColor = if (isSoftDeleted) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        toyaColors.surfaceContainerLowest
    }
    val borderColor = if (isSoftDeleted) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = cardColor,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = borderColor
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(ToyaRadius.bentoCard))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("pelanggan_card_${pelanggan.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Baris 1: Avatar Inisial + Nama + Alamat/Patokan + Menu Opsi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val initials = remember(pelanggan.nama) {
                        val parts = pelanggan.nama.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
                        when {
                            parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
                            parts.size == 1 -> parts[0].take(2).uppercase()
                            else -> "P"
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isSoftDeleted) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSoftDeleted) borderColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSoftDeleted) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedSearchText(
                            text = pelanggan.nama,
                            query = searchQuery,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = when {
                            cleanAlamat.isNotBlank() -> cleanAlamat
                            pelanggan.no_hp.isNotBlank() -> pelanggan.no_hp
                            else -> stringResource(R.string.pelanggan_no_phone)
                        }
                        HighlightedSearchText(
                            text = subtitleText,
                            query = searchQuery,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isSoftDeleted) {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_more_pelanggan_${pelanggan.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.MoreVert,
                                contentDescription = stringResource(R.string.pelanggan_card_more_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (pelanggan.no_hp.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.pelanggan_detail_btn_call)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.Call,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onCall()
                                    }
                                )
                            }
                            if (hasKasbon && onPrintKasbon != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.pelanggan_kasbon_print_cd)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.Print,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onPrintKasbon()
                                    }
                                )
                            }
                            if (hasKasbon && onShareKasbon != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.pelanggan_kasbon_share_cd)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onShareKasbon()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.pelanggan_detail_btn_edit)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Edit,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Baris 2: Lencana Padat Informasi (Harga Khusus, Sisa Kasbon, Kurir, Siklus Pesan)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isSoftDeleted) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = stringResource(
                                R.string.tx_history_deleted_by,
                                deletedBy ?: stringResource(R.string.action_role_staff_fallback)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    if (pelanggan.harga_khusus != null && pelanggan.harga_khusus > 0) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xs),
                            color = toyaColors.infoContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            )
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.pelanggan_special_price_short,
                                    FormatUtils.formatRupiah(pelanggan.harga_khusus)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onInfoContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (hasKasbon) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xs),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.kasbon_remaining_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                ToyaAdaptiveCurrencyText(
                                    amount = pelanggan.sisa_kasbon,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    minFontSize = 12.sp
                                )
                            }
                        }
                    }

                    val kurirName = remember(pelanggan.id_kurir_langganan, kurirById, kurirList) {
                        pelanggan.id_kurir_langganan?.let { kid ->
                            kurirById[kid] ?: kurirList.find { it.id == kid }?.nama?.takeIf { it.isNotBlank() }
                        }
                    }
                    if (kurirName != null) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xs),
                            color = toyaColors.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                text = stringResource(R.string.pelanggan_kurir_short, kurirName),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    CrmOrderPredictionPill(
                        prediction = pelangganUiModel.crmPrediction,
                        pelanggan = pelanggan,
                        isContacted = isContacted,
                        onFollowUpClick = onWhatsAppFollowUp
                    )
                    if (isContacted) {
                        CrmContactedBadge(
                            lastContactedMillis = null,
                            shortLabelOnly = true
                        )
                    }
                }
            }

            androidx.compose.material3.HorizontalDivider(
                thickness = 1.dp,
                color = borderColor
            )

            // Baris 3: Aksi Cepat Satu Baris (Pesan / Bayar Kasbon + Pintas WhatsApp & Telepon Sejajar)
            if (isSoftDeleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRestore != null) {
                        FilledTonalButton(
                            onClick = onRestore,
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.pastelBlueCard,
                                contentColor = toyaColors.onPastelCard
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Restore,
                                contentDescription = stringResource(R.string.cd_restore),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.tx_action_restore),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.DeleteForever,
                            contentDescription = stringResource(R.string.action_delete_permanent),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_delete_permanent),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onQuickOrder != null) {
                        FilledTonalButton(
                            onClick = onQuickOrder,
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (hasKasbon) toyaColors.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (hasKasbon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (hasKasbon) borderColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_card_pesan_${pelanggan.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (hasKasbon) R.string.pelanggan_card_btn_order_short
                                    else R.string.pelanggan_card_btn_order
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasKasbon) {
                        Button(
                            onClick = onBayarKasbon,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_card_bayar_${pelanggan.id}")
                        ) {
                            Text(
                                text = stringResource(R.string.pelanggan_kasbon_pay_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Tombol Pintas WhatsApp & Telepon Sejajar Satu Baris
                    if (pelanggan.no_hp.isNotBlank()) {
                        if (onWhatsAppFollowUp != null) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.sm),
                                color = toyaColors.successContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    toyaColors.success.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .size(ToyaSize.touchTarget)
                                    .clip(RoundedCornerShape(ToyaRadius.sm))
                                    .clickable(role = Role.Button, onClick = onWhatsAppFollowUp)
                                    .testTag("btn_card_wa_${pelanggan.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Share,
                                        contentDescription = stringResource(R.string.pelanggan_card_wa_cd),
                                        tint = toyaColors.onSuccessContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            color = toyaColors.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.sm))
                                .clickable(role = Role.Button, onClick = onCall)
                                .testTag("btn_call_card_${pelanggan.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Call,
                                    contentDescription = stringResource(R.string.pelanggan_card_call_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (onAddContactPhone != null) {
                        FilledTonalButton(
                            onClick = onAddContactPhone,
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_add_contact_card_${pelanggan.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.ContactPhone,
                                contentDescription = stringResource(R.string.pelanggan_add_contact_cd),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.pelanggan_add_contact_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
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

/**
 * Badge status prediksi jadwal isi ulang galon dengan pintasan tindak lanjut WhatsApp.
 */
@Composable
fun CrmOrderPredictionPill(
    prediction: CrmOrderPrediction,
    pelanggan: Pelanggan,
    isContacted: Boolean = false,
    interactive: Boolean = true,
    onFollowUpClick: (() -> Unit)? = null,
    depotName: String? = null
) {
    val context = LocalContext.current
    val hasValidPhone = pelanggan.no_hp.isNotBlank()
    val isActionable = interactive && hasValidPhone &&
        (prediction.status == CrmOrderStatus.DUE_SOON || prediction.status == CrmOrderStatus.OVERDUE)

    val toyaColors = MaterialTheme.toyaColors
    val containerColor = when (prediction.status) {
        CrmOrderStatus.ACTIVE -> toyaColors.successContainer
        CrmOrderStatus.DUE_SOON -> toyaColors.warningContainer
        CrmOrderStatus.OVERDUE -> toyaColors.dangerContainer
        CrmOrderStatus.INSUFFICIENT_DATA -> toyaColors.surfaceContainerLow
    }

    val contentColor = when (prediction.status) {
        CrmOrderStatus.ACTIVE -> toyaColors.onSuccessContainer
        CrmOrderStatus.DUE_SOON -> toyaColors.onWarningContainer
        CrmOrderStatus.OVERDUE -> toyaColors.onDangerContainer
        CrmOrderStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val icon = when (prediction.status) {
        CrmOrderStatus.DUE_SOON, CrmOrderStatus.OVERDUE -> IconixtoIcons.Linear.NotificationsActive
        CrmOrderStatus.ACTIVE, CrmOrderStatus.INSUFFICIENT_DATA -> IconixtoIcons.Linear.Schedule
    }

    val badgeShape = RoundedCornerShape(ToyaRadius.pill)
    val clickModifier = if (isActionable) {
        Modifier.clickable(role = Role.Button) {
            if (onFollowUpClick != null) {
                onFollowUpClick()
            } else {
                val followUpCtx = CrmFollowUpHelper.resolveFollowUpContext(prediction)
                val followUpMessage = CrmFollowUpHelper.buildContextualWhatsAppMessage(
                    customerName = pelanggan.nama,
                    prediction = prediction,
                    followUpContext = followUpCtx,
                    depotName = depotName,
                    sisaKasbon = pelanggan.sisa_kasbon
                )
                CrmFollowUpHelper.launchWhatsAppFollowUp(
                    context = context,
                    pelanggan = pelanggan,
                    message = followUpMessage
                )
            }
        }
    } else {
        Modifier
    }

    Surface(
        shape = badgeShape,
        color = containerColor,
        modifier = Modifier
            .clip(badgeShape)
            .then(clickModifier)
            .testTag("crm_badge_${pelanggan.id}")
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 26.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = prediction.badgeText,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (isActionable && !isContacted) {
                    stringResource(R.string.crm_pill_contact_suffix, prediction.badgeText)
                } else {
                    prediction.badgeText
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * State kosong seragam untuk tab dan hasil pencarian/filter pada layar Pelanggan.
 */
@Composable
fun PelangganEmptyListState(
    emptyType: ToyaEmptyType = ToyaEmptyType.PELANGGAN,
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    resetActionLabel: String? = null,
    secondaryActionTestTag: String? = "btn_empty_reset_pelanggan",
    onResetSearch: (() -> Unit)? = null
) {
    val effectiveResetLabel = resetActionLabel ?: stringResource(R.string.laporan_filter_reset)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        ToyaEmptyState(
            emptyType = emptyType,
            title = title,
            subtitle = subtitle,
            accentColor = if (emptyType == ToyaEmptyType.KASBON) {
                MaterialTheme.toyaColors.success
            } else {
                MaterialTheme.colorScheme.primary
            },
            secondaryActionLabel = if (onResetSearch != null) effectiveResetLabel else null,
            secondaryActionIcon = if (onResetSearch != null) IconixtoIcons.Linear.Clear else null,
            secondaryActionTestTag = secondaryActionTestTag,
            onSecondaryAction = onResetSearch
        )
    }
}
