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
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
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
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = ToyaCardDefaults.elevation,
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
            .pressClickEffect(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                toyaColors.surfaceContainerLow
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
                    color = toyaColors.pastelBlueCard,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    )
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
            .pressClickEffect(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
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

