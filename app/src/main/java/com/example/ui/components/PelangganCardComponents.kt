package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.PelangganUiModel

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

    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    Surface(
        shape = cardShape,
        color = cardColor,
        border = androidx.compose.foundation.BorderStroke(
            width = ToyaCardDefaults.borderWidth,
            color = if (hasKasbon && !isSoftDeleted) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
            } else {
                borderColor
            }
        ),
        shadowElevation = if (isSoftDeleted) 0.dp else ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .testTag("pelanggan_card_${pelanggan.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Baris 1: Avatar Inisial Semantik + Nama + Alamat/Patokan + Menu Opsi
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

                    val avatarContainer = when {
                        isSoftDeleted -> MaterialTheme.colorScheme.errorContainer
                        hasKasbon -> MaterialTheme.colorScheme.errorContainer
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.OVERDUE -> toyaColors.warningContainer
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.ACTIVE -> toyaColors.pastelGreenCard
                        else -> toyaColors.pastelBlueCard
                    }
                    val avatarContent = when {
                        isSoftDeleted -> MaterialTheme.colorScheme.onErrorContainer
                        hasKasbon -> MaterialTheme.colorScheme.onErrorContainer
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.OVERDUE -> toyaColors.onWarningContainer
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.ACTIVE -> toyaColors.onSuccessContainer
                        else -> toyaColors.onPastelCard
                    }
                    val avatarBorder = when {
                        isSoftDeleted || hasKasbon -> MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.OVERDUE -> toyaColors.warning.copy(alpha = 0.35f)
                        pelangganUiModel.crmPrediction.status == CrmOrderStatus.ACTIVE -> toyaColors.success.copy(alpha = 0.28f)
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    }

                    Surface(
                        shape = CircleShape,
                        color = avatarContainer,
                        border = androidx.compose.foundation.BorderStroke(1.25.dp, avatarBorder),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = avatarContent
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
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.infoContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 26.dp)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.WorkspacePremium,
                                    contentDescription = null,
                                    tint = toyaColors.onInfoContainer,
                                    modifier = Modifier.size(12.dp)
                                )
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
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (hasKasbon) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.26f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 26.dp)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Payments,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(12.dp)
                                )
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
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 26.dp)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = kurirName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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

            // Baris 3: Aksi Cepat Satu Baris (Pil Pesan / Bayar Kasbon + Pintas Bulat WhatsApp & Telepon)
            if (isSoftDeleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRestore != null) {
                        FilledTonalButton(
                            onClick = onRestore,
                            shape = RoundedCornerShape(ToyaRadius.pill),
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
                        shape = RoundedCornerShape(ToyaRadius.pill),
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
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onQuickOrder != null) {
                        FilledTonalButton(
                            onClick = onQuickOrder,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (hasKasbon) toyaColors.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer,
                                contentColor = if (hasKasbon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (hasKasbon) borderColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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
                            Spacer(modifier = Modifier.width(5.dp))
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(ToyaRadius.pill),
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

                    // Tombol Pintas Bulat WhatsApp & Telepon Sejajar Satu Baris
                    if (pelanggan.no_hp.isNotBlank()) {
                        if (onWhatsAppFollowUp != null) {
                            Surface(
                                shape = CircleShape,
                                color = toyaColors.successContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    toyaColors.success.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .size(ToyaSize.touchTarget)
                                    .clip(CircleShape)
                                    .pressClickEffect(onClick = onWhatsAppFollowUp)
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
                            shape = CircleShape,
                            color = toyaColors.pastelBlueCard,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .clip(CircleShape)
                                .pressClickEffect(onClick = onCall)
                                .testTag("btn_call_card_${pelanggan.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Call,
                                    contentDescription = stringResource(R.string.pelanggan_card_call_cd),
                                    tint = toyaColors.onPastelCard,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (onAddContactPhone != null) {
                        FilledTonalButton(
                            onClick = onAddContactPhone,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.pastelBlueCard,
                                contentColor = toyaColors.onPastelCard
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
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

    val pillBody: @Composable (Modifier) -> Unit = { surfaceMod ->
        Surface(
            shape = badgeShape,
            color = containerColor,
            modifier = surfaceMod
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

    if (isActionable) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = ToyaSize.touchTarget)
                .clip(badgeShape)
                .then(clickModifier)
                .testTag("crm_badge_${pelanggan.id}")
        ) {
            pillBody(Modifier)
        }
    } else {
        pillBody(Modifier.testTag("crm_badge_${pelanggan.id}"))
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
    subtitle: String? = null,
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
