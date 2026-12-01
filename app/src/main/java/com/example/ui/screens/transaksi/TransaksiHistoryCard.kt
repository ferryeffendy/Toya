package com.example.ui.screens.transaksi

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.ProdukCategoryIcon
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.TxSyncStatusBadge
import com.example.ui.icons.Check
import com.example.ui.icons.Delete
import com.example.ui.icons.DeleteForever
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Print
import com.example.ui.icons.Restore
import com.example.ui.icons.Share
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.PaymentMethodHelper
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.TransaksiViewModel

@Composable
internal fun TransaksiHistoryCard(
    detail: TransaksiDetail,
    searchQuery: String,
    kurirNameById: Map<Int, String>,
    kasbonByPelangganId: Map<Int, Double>,
    effectiveKasbonByCustomer: Map<Int, Double>,
    depotProfile: DepotProfile,
    isOwner: Boolean,
    isPendingSync: Boolean = false,
    paperWidthColumns: Int = ToyaReceiptHelper.LINE_WIDTH,
    onRequireQuickFill: ((DepotProfile) -> Unit) -> Unit,
    transaksiViewModel: TransaksiViewModel,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMarkLunas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDeletedTx = KaryawanScopeHelper.isDeletedTransaksi(detail.transaksi)
    val deletedBy = KaryawanScopeHelper.extractDeletedByTransaksi(detail.transaksi)
    val isKasbon = !isDeletedTx && detail.transaksi.status.equals("Kasbon", ignoreCase = true)
    val toyaColors = MaterialTheme.toyaColors
    val cardAccent = when {
        isDeletedTx -> MaterialTheme.colorScheme.error
        isKasbon -> toyaColors.warning
        else -> toyaColors.success
    }
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = if (isDeletedTx) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            toyaColors.surfaceContainerLowest
        },
        border = BorderStroke(
            width = ToyaCardDefaults.borderWidth,
            color = if (isDeletedTx) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tx_history_card_${detail.transaksi.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(
                    horizontal = ToyaCardDefaults.contentPaddingHorizontal,
                    vertical = ToyaCardDefaults.contentPaddingVertical
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(cardAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = FormatUtils.formatDate(detail.transaksi.tanggal),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!isDeletedTx) {
                            TxSyncStatusBadge(isPendingSync = isPendingSync)
                        }
                        if (isDeletedTx) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.widthIn(max = 175.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.tx_history_deleted_by,
                                        deletedBy ?: stringResource(R.string.action_role_staff_fallback)
                                    ).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            val isPartialDp = isKasbon && detail.transaksi.uangMuka > 0L
                            val badgeBg = when {
                                isPartialDp -> toyaColors.warningContainer
                                isKasbon -> MaterialTheme.colorScheme.errorContainer
                                else -> toyaColors.successContainer
                            }
                            val badgeFg = when {
                                isPartialDp -> toyaColors.onWarningContainer
                                isKasbon -> MaterialTheme.colorScheme.onErrorContainer
                                else -> toyaColors.onSuccessContainer
                            }
                            val badgeBorder = when {
                                isPartialDp -> toyaColors.warning.copy(alpha = 0.50f)
                                isKasbon -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                else -> toyaColors.success.copy(alpha = 0.45f)
                            }
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = badgeBg,
                                border = BorderStroke(ToyaCardDefaults.borderWidth, badgeBorder)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isKasbon) R.string.tx_status_badge_kasbon
                                        else R.string.tx_status_badge_lunas
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconBgColor = when {
                            isDeletedTx -> MaterialTheme.colorScheme.errorContainer
                            isKasbon -> toyaColors.warningContainer
                            else -> toyaColors.surfaceContainerLow
                        }
                        val iconTintColor = when {
                            isDeletedTx -> MaterialTheme.colorScheme.error
                            isKasbon -> toyaColors.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        ToyaIconBadge(
                            containerColor = iconBgColor,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            size = ToyaIconSize.badgeMd,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            ProdukCategoryIcon(
                                namaProduk = detail.produk?.nama_produk.orEmpty(),
                                tint = iconTintColor,
                                modifier = Modifier.size(ToyaIconSize.lg)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            HighlightedSearchText(
                                text = detail.pelanggan?.nama ?: stringResource(R.string.tx_history_general_customer),
                                query = searchQuery,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val displayProdName = detail.produk?.nama_produk
                                ?: stringResource(R.string.tx_history_default_galon_ro)
                            HighlightedSearchText(
                                text = stringResource(R.string.tx_history_product_qty_fmt, displayProdName, detail.transaksi.jumlah),
                                query = searchQuery,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val resolvedKurirName = detail.kurir?.nama?.takeIf { it.isNotBlank() }
                                ?: detail.transaksi.id_kurir?.let { kId ->
                                    kurirNameById[kId]?.takeIf { it.isNotBlank() }
                                }
                            HighlightedSearchText(
                                text = stringResource(R.string.pelanggan_kurir_short, resolvedKurirName ?: stringResource(R.string.tx_kurir_none)),
                                query = searchQuery,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal,
                                color = if (resolvedKurirName != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.widthIn(min = 84.dp, max = 132.dp)
                    ) {
                        ToyaAdaptiveCurrencyText(
                            amount = detail.transaksi.total_harga,
                            style = ToyaNumericTypography.transactionCardTotal.copy(
                                textDecoration = if (isDeletedTx) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isDeletedTx) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            minFontSize = 12.sp,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = when {
                                isDeletedTx -> stringResource(R.string.tx_history_deleted_no_revenue)
                                isKasbon && detail.transaksi.uangMuka > 0L -> {
                                    val dpChannel = PaymentMethodHelper.extractChannel(detail.transaksi.metode_bayar)
                                    if (dpChannel != PaymentMethodHelper.METHOD_CASH) {
                                        stringResource(
                                            R.string.tx_history_dp_channel_and_remaining,
                                            FormatUtils.formatMetodeBayarLabel(dpChannel),
                                            FormatUtils.formatRupiah(detail.transaksi.uangMuka.toDouble()),
                                            FormatUtils.formatRupiah(detail.transaksi.remainingKasbonAmount())
                                        )
                                    } else {
                                        stringResource(
                                            R.string.tx_history_dp_and_remaining,
                                            FormatUtils.formatRupiah(detail.transaksi.uangMuka.toDouble()),
                                            FormatUtils.formatRupiah(detail.transaksi.remainingKasbonAmount())
                                        )
                                    }
                                }
                                isKasbon -> stringResource(R.string.tx_history_unpaid_kasbon)
                                else -> FormatUtils.formatMetodeBayarLabel(detail.transaksi.metode_bayar)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isKasbon) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isDeletedTx -> MaterialTheme.colorScheme.error
                                isKasbon -> toyaColors.warning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            if (isDeletedTx) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(toyaColors.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { transaksiViewModel.restoreTransaksi(detail.transaksi) },
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_restore_tx_${detail.transaksi.id}")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Restore,
                            contentDescription = stringResource(R.string.cd_restore),
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.tx_action_restore),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_delete_perm_tx_${detail.transaksi.id}")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.DeleteForever,
                            contentDescription = stringResource(R.string.action_delete_permanent),
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.tx_action_delete_permanent),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(toyaColors.surfaceContainerLow)
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isKasbon) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .heightIn(min = ToyaSize.touchTarget)
                                .clip(RoundedCornerShape(ToyaRadius.pill))
                                .pressClickEffect(pressedScale = 0.95f, role = Role.Button) {
                                    onMarkLunas()
                                }
                                .testTag("btn_mark_lunas_tx_${detail.transaksi.id}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.successContainer,
                                border = BorderStroke(1.dp, toyaColors.success.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Check,
                                        contentDescription = stringResource(R.string.tx_mark_paid_confirm_btn),
                                        tint = toyaColors.success,
                                        modifier = Modifier.size(ToyaIconSize.md)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.tx_action_mark_paid_short),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = toyaColors.onSuccessContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_edit_tx_${detail.transaksi.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = stringResource(R.string.cd_edit),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }

                        IconButton(
                            onClick = {
                                val custId = detail.transaksi.id_pelanggan
                                val custKasbon = effectiveKasbonByCustomer[custId] ?: kasbonByPelangganId[custId] ?: 0.0
                                val text = ToyaReceiptHelper.generateSaleReceipt(
                                    detail = detail,
                                    customerKasbon = custKasbon,
                                    depotProfile = depotProfile,
                                    lineWidth = paperWidthColumns
                                )
                                transaksiViewModel.showReceiptDialog(
                                    ActiveReceiptDialog(
                                        title = transaksiViewModel.getApplication<Application>().getString(R.string.receipt_sale_title),
                                        receiptText = text,
                                        customerPhone = detail.pelanggan?.no_hp,
                                        data = detail,
                                        receiptBuilder = { profile ->
                                            ToyaReceiptHelper.generateSaleReceipt(
                                                detail = detail,
                                                customerKasbon = custKasbon,
                                                depotProfile = profile,
                                                lineWidth = paperWidthColumns
                                            )
                                        }
                                    )
                                )
                            },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_print_tx_${detail.transaksi.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Print,
                                contentDescription = stringResource(R.string.cd_print),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }

                        IconButton(
                            onClick = {
                                val custId = detail.transaksi.id_pelanggan
                                val custKasbon = effectiveKasbonByCustomer[custId] ?: kasbonByPelangganId[custId] ?: 0.0
                                val action: (DepotProfile) -> Unit = { activeProfile ->
                                    val text = ToyaReceiptHelper.generateSaleReceipt(
                                        detail = detail,
                                        customerKasbon = custKasbon,
                                        depotProfile = activeProfile,
                                        lineWidth = paperWidthColumns
                                    )
                                    ToyaReceiptHelper.shareReceiptText(
                                        context = transaksiViewModel.getApplication(),
                                        text = text,
                                        phoneNumber = detail.pelanggan?.no_hp,
                                        depotName = activeProfile.effectiveDepotName()
                                    )
                                }
                                if (isOwner && !depotProfile.hasConfiguredDepotName()) {
                                    onRequireQuickFill(action)
                                } else {
                                    action(depotProfile)
                                }
                            },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_share_tx_${detail.transaksi.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Share,
                                contentDescription = stringResource(R.string.cd_share),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_delete_tx_${detail.transaksi.id}")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Delete,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }
                    }
                }
            }
        }
    }
}
