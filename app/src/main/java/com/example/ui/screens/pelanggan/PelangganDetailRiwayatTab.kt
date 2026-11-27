package com.example.ui.screens.pelanggan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.entity.TransaksiDetail
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Schedule
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CustomerSpendStats
import com.example.util.FormatUtils

/**
 * Tab 3 — Riwayat Pelanggan:
 * Menampilkan ringkasan ritme & volume pembelian diikuti daftar lengkap transaksi pelanggan
 * dalam satu LazyColumn penuh tanpa nested scroll.
 */
@Composable
fun PelangganDetailRiwayatTab(
    sortedTxs: List<TransaksiDetail>,
    stats: CustomerSpendStats?,
    estimatedIntervalDays: Int?,
    avgGallonsPerOrder: Int?,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val defaultProductName = stringResource(R.string.receipt_default_product)

    val lastOrderText = stats?.lastOrderMillis?.let {
        stringResource(R.string.pelanggan_detail_last_order, FormatUtils.formatDateUi(it))
    } ?: stringResource(R.string.pelanggan_detail_never_ordered)

    val cycleText = estimatedIntervalDays?.let {
        stringResource(R.string.pelanggan_detail_cycle_days, it)
    } ?: stringResource(R.string.pelanggan_detail_rhythm_cycle_unknown)

    val avgGalonText = avgGallonsPerOrder?.let {
        stringResource(R.string.pelanggan_detail_rhythm_avg_value, it)
    } ?: stringResource(R.string.pelanggan_detail_rhythm_avg_unknown)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pelanggan_detail_tab_riwayat_content"),
        contentPadding = PaddingValues(
            start = ToyaSpacing.pageHorizontal,
            end = ToyaSpacing.pageHorizontal,
            top = 4.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Ringkasan Ritme & Volume Pembelian
        item(key = "riwayat_rhythm_summary") {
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
                        .padding(
                            horizontal = ToyaCardDefaults.contentPaddingHorizontal,
                            vertical = ToyaCardDefaults.contentPaddingVertical
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.pelanggan_detail_rhythm_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lastOrderText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2x2 grid agar tetap lega pada layar 360dp + fontScale 1.3x
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RhythmMetricTile(
                            label = stringResource(R.string.pelanggan_detail_rhythm_total_galon),
                            value = stringResource(
                                R.string.pelanggan_detail_rhythm_galon_value,
                                stats?.totalGalon ?: 0
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        RhythmMetricTile(
                            label = stringResource(R.string.pelanggan_detail_rhythm_total_tx),
                            value = stringResource(
                                R.string.pelanggan_detail_rhythm_tx_value,
                                stats?.totalOrder ?: sortedTxs.size
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RhythmMetricTile(
                            label = stringResource(R.string.pelanggan_detail_rhythm_avg_galon),
                            value = avgGalonText,
                            modifier = Modifier.weight(1f)
                        )
                        RhythmMetricTile(
                            label = stringResource(R.string.pelanggan_detail_rhythm_cycle),
                            value = cycleText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Judul Daftar Transaksi
        item(key = "riwayat_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pelanggan_detail_riwayat_list_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${sortedTxs.size}",
                    style = ToyaNumericTypography.badgeCounter.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Daftar Transaksi Pelanggan
        if (sortedTxs.isEmpty()) {
            item(key = "riwayat_empty") {
                Surface(
                    shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                    color = toyaColors.surfaceContainerLowest,
                    border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = ToyaCardDefaults.elevation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_detail_empty_transaksi),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = sortedTxs,
                key = { "tx_${it.transaksi.id}_${it.transaksi.syncId}" },
                contentType = { "detail_tx_row" }
            ) { detail ->
                DetailTransaksiItemCard(
                    detail = detail,
                    defaultProductName = defaultProductName
                )
            }
        }
    }
}

@Composable
private fun RhythmMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = toyaColors.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = ToyaNumericTypography.transactionAmount.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailTransaksiItemCard(
    detail: TransaksiDetail,
    defaultProductName: String
) {
    val toyaColors = MaterialTheme.toyaColors
    val tx = detail.transaksi
    val isKasbon = tx.status.equals("Kasbon", ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.pelanggan_detail_product_qty,
                        detail.produk?.nama_produk ?: defaultProductName,
                        tx.jumlah
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.pelanggan_detail_tx_meta,
                        FormatUtils.formatDateTimeUi(tx.tanggal),
                        FormatUtils.formatMetodeBayarLabel(tx.metode_bayar)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isKasbon && tx.uangMuka > 0L) {
                    Text(
                        text = stringResource(
                            R.string.pelanggan_kasbon_uang_muka_summary,
                            FormatUtils.formatRupiah(tx.uangMuka.toDouble()),
                            FormatUtils.formatRupiah(tx.remainingKasbonAmount())
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = toyaColors.warning,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (isKasbon) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        toyaColors.successContainer
                    },
                    border = BorderStroke(
                        ToyaCardDefaults.borderWidth,
                        if (isKasbon) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        } else {
                            toyaColors.success.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Text(
                        text = FormatUtils.formatRupiah(tx.total_harga),
                        style = ToyaNumericTypography.transactionAmount.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isKasbon) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            toyaColors.onSuccessContainer
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        if (isKasbon) R.string.tx_status_badge_kasbon
                        else R.string.tx_status_badge_lunas
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isKasbon) MaterialTheme.colorScheme.error else toyaColors.success,
                    maxLines = 1
                )
            }
        }
    }
}
