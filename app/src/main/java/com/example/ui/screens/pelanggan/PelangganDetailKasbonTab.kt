package com.example.ui.screens.pelanggan

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.KasbonLog
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.icons.AddShoppingCart
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Payments
import com.example.ui.icons.Print
import com.example.ui.icons.ReceiptLong
import com.example.ui.icons.Share
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils

/**
 * Tab 2 — Kasbon Pelanggan:
 * Menampilkan total saldo piutang, aksi bayar/catat kasbon beserta cetak & bagikan tagihan,
 * serta riwayat log pembayaran kasbon tanpa nested scroll.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PelangganDetailKasbonTab(
    sisaKasbon: Double,
    unpaidNotesCount: Int,
    sortedLogs: List<KasbonLog>,
    onBayarKasbon: () -> Unit,
    onCatatKasbon: () -> Unit,
    onPrintTagihan: () -> Unit,
    onShareTagihan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasDebt = sisaKasbon > 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pelanggan_detail_tab_kasbon_content"),
        contentPadding = PaddingValues(
            start = ToyaSpacing.pageHorizontal,
            end = ToyaSpacing.pageHorizontal,
            top = 4.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Kartu Saldo Piutang & Aksi Kasbon
        item(key = "kasbon_summary_card") {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.bentoCard),
                color = toyaColors.surfaceContainerLowest,
                border = BorderStroke(
                    1.dp,
                    if (hasDebt) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_detail_kasbon_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = if (hasDebt) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                toyaColors.pastelGreenCard
                            }
                        ) {
                            Text(
                                text = if (hasDebt) {
                                    stringResource(R.string.pelanggan_kasbon_unpaid_count, unpaidNotesCount)
                                } else {
                                    stringResource(R.string.pelanggan_kasbon_lunas_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasDebt) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    toyaColors.onSuccessContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    ToyaAdaptiveCurrencyText(
                        amount = sisaKasbon.coerceAtLeast(0.0),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasDebt) MaterialTheme.colorScheme.error else toyaColors.success,
                        minFontSize = 15.sp,
                        opticalPrefixSplit = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!hasDebt) {
                        Text(
                            text = stringResource(R.string.pelanggan_detail_kasbon_zero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasDebt) {
                        Button(
                            onClick = onBayarKasbon,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_detail_kasbon_pay")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pelanggan_kasbon_pay_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPrintTagihan,
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = toyaColors.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_detail_print_tagihan")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Print,
                                    contentDescription = stringResource(R.string.pelanggan_kasbon_print_cd),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.pelanggan_detail_kasbon_print_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalButton(
                                onClick = onShareTagihan,
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = toyaColors.pastelGreenCard,
                                    contentColor = toyaColors.onPastelCard
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_detail_share_tagihan")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Share,
                                    contentDescription = stringResource(R.string.pelanggan_kasbon_share_cd),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.pelanggan_detail_kasbon_share_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onCatatKasbon,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_detail_kasbon_record")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pelanggan_detail_kasbon_record_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Judul Riwayat Log Kasbon
        item(key = "kasbon_logs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pelanggan_detail_kasbon_logs_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${sortedLogs.size}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Daftar Log Pembayaran Kasbon
        if (sortedLogs.isEmpty()) {
            item(key = "kasbon_logs_empty") {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.bentoCard),
                    color = toyaColors.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_detail_empty_pelunasan),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = sortedLogs,
                key = { "log_${it.id}_${it.syncId}" },
                contentType = { "detail_log_row" }
            ) { log ->
                DetailKasbonLogItemCard(log = log)
            }
        }
    }
}

@Composable
private fun DetailKasbonLogItemCard(log: KasbonLog) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = toyaColors.pastelGreenCard,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ReceiptLong,
                            contentDescription = null,
                            tint = toyaColors.onSuccessContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.pelanggan_detail_tx_meta,
                            FormatUtils.formatDateTimeUi(log.tanggal),
                            FormatUtils.formatMetodeBayarLabel(log.metode_bayar)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.pelanggan_detail_log_balance,
                            FormatUtils.formatRupiah(log.sisa_kasbon_sebelum),
                            FormatUtils.formatRupiah(log.sisa_kasbon_sesudah)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (log.catatan.isNotBlank()) {
                        Text(
                            text = log.catatan,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = toyaColors.pastelGreenCard
            ) {
                Text(
                    text = stringResource(
                        R.string.pelanggan_detail_log_paid,
                        FormatUtils.formatRupiah(log.jumlah_bayar)
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = toyaColors.onPastelCard,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
