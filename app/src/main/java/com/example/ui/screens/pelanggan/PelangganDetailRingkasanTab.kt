package com.example.ui.screens.pelanggan

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.ui.components.CrmContactedBadge
import com.example.ui.components.CrmOrderPredictionPill
import com.example.ui.icons.AddShoppingCart
import com.example.ui.icons.Call
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.ContactPhone
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.LocationOn
import com.example.ui.icons.Payments
import com.example.ui.icons.Share
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmLoyaltyTier
import com.example.util.CrmOrderStatus
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.PelangganUiModel

/**
 * Tab 1 — Ringkasan Pelanggan:
 * Menampilkan lencana CRM & loyalitas, info kontak, alamat, harga default/khusus,
 * kurir langganan, dan kartu aksi cepat (WhatsApp, Telepon, Edit, Buat Transaksi).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelangganDetailRingkasanTab(
    pelangganUiModel: PelangganUiModel,
    cleanAlamat: String,
    kurirName: String?,
    loyaltyTier: CrmLoyaltyTier,
    lastContactedMillis: Long?,
    isPassiveContext: Boolean,
    onWhatsAppClick: () -> Unit,
    onEdit: () -> Unit,
    onPesanGalon: () -> Unit,
    onAddContactPhone: (() -> Unit)?,
    onMarkContacted: (Int) -> Unit,
    onClearContacted: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    val pelanggan = pelangganUiModel.pelanggan
    val hasPhone = pelanggan.no_hp.isNotBlank()
    val isSoftDeleted = KaryawanScopeHelper.isSoftDeletedPelanggan(pelanggan)
    val isContacted = CrmFollowUpHelper.isContactedInCurrentCycle(
        lastContactedMillis = lastContactedMillis,
        lastOrderMillis = pelangganUiModel.crmPrediction.lastOrderMillis
    )
    val isChurnRisk = CrmFollowUpHelper.isChurnRiskPrediction(pelangganUiModel.crmPrediction)

    val triggerDial: () -> Unit = {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${pelanggan.no_hp}")).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(dialIntent) }.isFailure) {
            Toast.makeText(
                context,
                context.getString(R.string.msg_no_dialer_app),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pelanggan_detail_tab_ringkasan_content"),
        contentPadding = PaddingValues(
            start = ToyaSpacing.pageHorizontal,
            end = ToyaSpacing.pageHorizontal,
            top = 4.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Lencana Status CRM & Tindak Lanjut
        item(key = "ringkasan_crm_badges") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrmOrderPredictionPill(
                        prediction = pelangganUiModel.crmPrediction,
                        pelanggan = pelanggan,
                        isContacted = isContacted,
                        onFollowUpClick = onWhatsAppClick
                    )
                    if (isChurnRisk) {
                        DetailInfoChip(
                            label = stringResource(R.string.crm_pasif_segment_churn_risk),
                            containerColor = toyaColors.warningContainer,
                            contentColor = toyaColors.onWarningContainer,
                            bold = true
                        )
                    }
                    when (loyaltyTier) {
                        CrmLoyaltyTier.VIP -> DetailInfoChip(
                            label = stringResource(R.string.crm_loyalty_tier_vip),
                            containerColor = toyaColors.warningContainer,
                            contentColor = toyaColors.onWarningContainer,
                            bold = true
                        )
                        CrmLoyaltyTier.RUTIN -> DetailInfoChip(
                            label = stringResource(R.string.crm_loyalty_tier_rutin),
                            containerColor = toyaColors.pastelGreenCard,
                            contentColor = toyaColors.onPastelCard
                        )
                        else -> Unit
                    }
                    if (pelangganUiModel.crmPrediction.isReliableCycle) {
                        DetailInfoChip(
                            label = stringResource(R.string.crm_cycle_reliable_badge),
                            containerColor = toyaColors.pastelBlueCard,
                            contentColor = toyaColors.onPastelCard
                        )
                    }
                }

                if (isContacted && lastContactedMillis != null) {
                    CrmContactedBadge(
                        lastContactedMillis = lastContactedMillis,
                        onClearContacted = { onClearContacted(pelanggan.id) },
                        testTag = "btn_detail_clear_contacted"
                    )
                } else if (isPassiveContext ||
                    pelangganUiModel.crmPrediction.status == CrmOrderStatus.DUE_SOON ||
                    pelangganUiModel.crmPrediction.status == CrmOrderStatus.OVERDUE
                ) {
                    val markShape = RoundedCornerShape(ToyaRadius.pill)
                    Surface(
                        shape = markShape,
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(markShape)
                            .clickable(role = Role.Button) { onMarkContacted(pelanggan.id) }
                            .testTag("btn_detail_mark_contacted")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.crm_mark_contacted_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Kartu Informasi Pelanggan (Kontak, Alamat, Harga Default, Kurir Langganan)
        item(key = "ringkasan_info_card") {
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = toyaColors.surfaceContainerLowest,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pelanggan_detail_section_info),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    DetailKeyValueRow(
                        icon = IconixtoIcons.Linear.Call,
                        label = stringResource(R.string.pelanggan_detail_label_phone),
                        value = if (hasPhone) {
                            pelanggan.no_hp
                        } else {
                            stringResource(R.string.pelanggan_no_phone)
                        },
                        valueMaxLines = 1
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    DetailKeyValueRow(
                        icon = IconixtoIcons.Linear.LocationOn,
                        label = stringResource(R.string.pelanggan_detail_label_address),
                        value = cleanAlamat.ifBlank {
                            stringResource(R.string.pelanggan_detail_no_address)
                        },
                        valueMaxLines = 3
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    val priceText = if (pelanggan.harga_khusus != null && pelanggan.harga_khusus > 0) {
                        stringResource(
                            R.string.pelanggan_special_price_short,
                            FormatUtils.formatRupiah(pelanggan.harga_khusus)
                        )
                    } else {
                        stringResource(R.string.pelanggan_detail_price_normal)
                    }
                    DetailKeyValueRow(
                        icon = IconixtoIcons.Linear.Payments,
                        label = stringResource(R.string.pelanggan_detail_label_price),
                        value = priceText,
                        highlight = pelanggan.harga_khusus != null && pelanggan.harga_khusus > 0,
                        valueMaxLines = 1
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    DetailKeyValueRow(
                        icon = IconixtoIcons.Linear.LocalShipping,
                        label = stringResource(R.string.pelanggan_detail_label_kurir),
                        value = kurirName ?: stringResource(R.string.pelanggan_detail_no_kurir),
                        highlight = kurirName != null,
                        valueMaxLines = 1
                    )
                }
            }
        }

        // 3. Kartu Aksi Cepat (WhatsApp, Telepon / Tambah Kontak, Edit, Buat Transaksi)
        item(key = "ringkasan_quick_actions") {
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = toyaColors.surfaceContainerLowest,
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pelanggan_detail_section_quick_actions),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (hasPhone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionPillButton(
                                label = stringResource(R.string.pelanggan_detail_btn_whatsapp),
                                icon = IconixtoIcons.Linear.Share,
                                containerColor = toyaColors.pastelGreenCard,
                                contentColor = toyaColors.onPastelCard,
                                onClick = onWhatsAppClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_detail_whatsapp")
                            )
                            QuickActionPillButton(
                                label = stringResource(R.string.pelanggan_detail_btn_call),
                                icon = IconixtoIcons.Linear.Call,
                                containerColor = toyaColors.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.primary,
                                onClick = triggerDial,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_detail_call")
                            )
                        }
                    } else if (!isSoftDeleted && onAddContactPhone != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionPillButton(
                                label = stringResource(R.string.pelanggan_detail_btn_add_contact),
                                icon = IconixtoIcons.Linear.ContactPhone,
                                containerColor = toyaColors.pastelBlueCard,
                                contentColor = toyaColors.onPastelCard,
                                onClick = onAddContactPhone,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("btn_detail_add_contact")
                            )
                            QuickActionPillButton(
                                label = stringResource(R.string.pelanggan_detail_btn_manual_phone),
                                icon = IconixtoIcons.Linear.Edit,
                                containerColor = toyaColors.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.primary,
                                onClick = onEdit,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_detail_manual_phone")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionPillButton(
                            label = stringResource(R.string.pelanggan_detail_btn_edit),
                            icon = IconixtoIcons.Linear.Edit,
                            containerColor = toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = onEdit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_detail_quick_edit")
                        )
                        QuickActionPillButton(
                            label = stringResource(R.string.pelanggan_detail_btn_create_tx),
                            icon = IconixtoIcons.Linear.AddShoppingCart,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onPesanGalon,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_detail_quick_order")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    bold: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = containerColor
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 26.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailKeyValueRow(
    icon: ImageVector,
    label: String,
    value: String,
    highlight: Boolean = false,
    valueMaxLines: Int = 1
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = toyaColors.surfaceContainerLow,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
                color = if (highlight) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = valueMaxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPillButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.pill),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = ToyaSize.touchTarget)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
