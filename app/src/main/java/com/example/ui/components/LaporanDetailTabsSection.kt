package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FilteredExpenseResult
import com.example.util.FilteredPelunasanResult
import com.example.util.FilteredTxResult
import com.example.util.FormatUtils
import com.example.util.LaporanDetailFilterHelper
import com.example.util.LaporanPeriodSummary
import com.example.util.LaporanTxStatusFilter
import com.example.util.PengeluaranHelper

/**
 * Bagian 3 Tab Rincian Laporan (Transaksi, Pelunasan Kasbon, Pengeluaran) pada LazyVerticalGrid
 * lengkap dengan bilah pencarian di semua tab, filter status nota & kategori biaya, serta banner subtotal.
 */
fun LazyGridScope.laporanDetailTabsSection(
    summary: LaporanPeriodSummary,
    detailTabIndex: Int,
    onSelectDetailTab: (Int) -> Unit,
    txSearchQuery: String,
    onTxSearchChange: (String) -> Unit,
    txStatusFilter: LaporanTxStatusFilter,
    onTxStatusFilterChange: (LaporanTxStatusFilter) -> Unit,
    pelunasanSearchQuery: String,
    onPelunasanSearchChange: (String) -> Unit,
    expSearchQuery: String,
    onExpSearchChange: (String) -> Unit,
    expCategoryFilter: String,
    onExpCategoryFilterChange: (String) -> Unit,
    showAllDetails: Boolean,
    onToggleShowAllDetails: () -> Unit,
    profitColor: Color,
    lossColor: Color,
    precomputedFilteredTx: FilteredTxResult? = null,
    precomputedFilteredLogs: FilteredPelunasanResult? = null,
    precomputedFilteredExp: FilteredExpenseResult? = null,
    onOpenTxReceipt: (TransaksiDetail) -> Unit,
    onShareTxWhatsApp: ((TransaksiDetail) -> Unit)? = null
) {
    item(key = "laporan_detail_tabs_header", span = { GridItemSpan(maxLineSpan) }) {
        val txTabLabel = stringResource(R.string.laporan_tab_transaksi, summary.filteredTx.size)
        val pelunasanTabLabel = stringResource(R.string.laporan_tab_pelunasan, summary.filteredKasbonLogs.size)
        val expenseTabLabel = stringResource(R.string.laporan_tab_pengeluaran, summary.filteredExp.size)
        val detailTabItems = remember(txTabLabel, pelunasanTabLabel, expenseTabLabel) {
            listOf(
                ToyaTabPillItem(
                    label = txTabLabel,
                    testTag = "tab_laporan_transaksi",
                    icon = IconixtoIcons.Linear.ReceiptLong,
                    selectedIcon = IconixtoIcons.Bulk.ReceiptLong
                ),
                ToyaTabPillItem(
                    label = pelunasanTabLabel,
                    testTag = "tab_laporan_pelunasan",
                    icon = IconixtoIcons.Linear.Payments,
                    selectedIcon = IconixtoIcons.Bulk.Payments
                ),
                ToyaTabPillItem(
                    label = expenseTabLabel,
                    testTag = "tab_laporan_pengeluaran",
                    icon = IconixtoIcons.Linear.AccountBalanceWallet,
                    selectedIcon = IconixtoIcons.Bulk.AccountBalanceWallet
                )
            )
        }
        ToyaAdaptiveTabPillRow(
            items = detailTabItems,
            selectedIndex = detailTabIndex,
            onSelect = onSelectDetailTab,
            horizontalPadding = 0.dp
        )
    }

    when (detailTabIndex) {
        0 -> {
            val filteredTxResult = precomputedFilteredTx ?: LaporanDetailFilterHelper.filterTransaksiDetails(
                items = summary.filteredTx,
                statusFilter = txStatusFilter,
                query = txSearchQuery
            )
            val hasActiveTxFilter = txSearchQuery.isNotBlank() || txStatusFilter != LaporanTxStatusFilter.SEMUA

            item(key = "laporan_tx_controls", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToyaSearchBar(
                        query = txSearchQuery,
                        onQueryChange = onTxSearchChange,
                        placeholder = stringResource(R.string.laporan_search_tx_placeholder),
                        testTag = "input_search_laporan_tx",
                        resultCount = if (txSearchQuery.isNotEmpty()) filteredTxResult.items.size else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToyaFilterPill(
                            label = stringResource(R.string.filter_all),
                            selected = txStatusFilter == LaporanTxStatusFilter.SEMUA,
                            onClick = { onTxStatusFilterChange(LaporanTxStatusFilter.SEMUA) },
                            modifier = Modifier.testTag("chip_tx_status_semua")
                        )
                        ToyaFilterPill(
                            label = stringResource(R.string.laporan_status_lunas),
                            selected = txStatusFilter == LaporanTxStatusFilter.LUNAS,
                            onClick = { onTxStatusFilterChange(LaporanTxStatusFilter.LUNAS) },
                            modifier = Modifier.testTag("chip_tx_status_lunas")
                        )
                        ToyaFilterPill(
                            label = stringResource(R.string.laporan_status_dp),
                            selected = txStatusFilter == LaporanTxStatusFilter.DP,
                            onClick = { onTxStatusFilterChange(LaporanTxStatusFilter.DP) },
                            modifier = Modifier.testTag("chip_tx_status_dp")
                        )
                        ToyaFilterPill(
                            label = stringResource(R.string.laporan_status_kasbon),
                            selected = txStatusFilter == LaporanTxStatusFilter.KASBON,
                            onClick = { onTxStatusFilterChange(LaporanTxStatusFilter.KASBON) },
                            modifier = Modifier.testTag("chip_tx_status_kasbon")
                        )
                    }

                    if (summary.filteredTx.isNotEmpty()) {
                        LaporanDetailSubtotalBanner(
                            summaryText = stringResource(
                                R.string.laporan_filter_subtotal_tx,
                                filteredTxResult.items.size,
                                FormatUtils.formatNumber(filteredTxResult.totalGalon),
                                FormatUtils.formatRupiah(filteredTxResult.totalOmzet)
                            ),
                            showReset = hasActiveTxFilter,
                            onReset = {
                                onTxSearchChange("")
                                onTxStatusFilterChange(LaporanTxStatusFilter.SEMUA)
                            },
                            testTag = "banner_subtotal_laporan_tx"
                        )
                    }
                }
            }

            if (filteredTxResult.items.isEmpty()) {
                item(key = "laporan_tx_empty", span = { GridItemSpan(maxLineSpan) }) {
                    LaporanEmptyPeriodListCard(
                        icon = IconixtoIcons.Linear.AccountBalanceWallet,
                        message = stringResource(
                            if (summary.filteredTx.isEmpty()) R.string.laporan_empty_title
                            else R.string.laporan_filter_empty_match
                        )
                    )
                }
            } else {
                val displayedTx = if (showAllDetails) filteredTxResult.items else filteredTxResult.items.take(15)
                items(
                    displayedTx,
                    key = { "tx_${it.transaksi.id}_${it.transaksi.syncId}" },
                    contentType = { "laporan_tx_card" }
                ) { item ->
                    LaporanTransaksiDetailCard(
                        item = item,
                        searchQuery = txSearchQuery,
                        profitColor = profitColor,
                        onClick = { onOpenTxReceipt(item) },
                        onShareWhatsApp = onShareTxWhatsApp?.let { cb -> { cb(item) } }
                    )
                }

                if (filteredTxResult.items.size > 15) {
                    item(key = "laporan_tx_toggle_all", span = { GridItemSpan(maxLineSpan) }) {
                        FilledTonalButton(
                            onClick = onToggleShowAllDetails,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.toyaColors.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_toggle_all_tx_details")
                        ) {
                            Text(
                                text = if (showAllDetails) {
                                    stringResource(R.string.laporan_show_latest_15)
                                } else {
                                    stringResource(R.string.laporan_show_all_count, filteredTxResult.items.size)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        1 -> {
            val filteredLogsResult = precomputedFilteredLogs ?: LaporanDetailFilterHelper.filterKasbonLogs(
                items = summary.filteredKasbonLogs,
                query = pelunasanSearchQuery
            )
            val hasActiveLogFilter = pelunasanSearchQuery.isNotBlank()

            item(key = "laporan_pelunasan_controls", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToyaSearchBar(
                        query = pelunasanSearchQuery,
                        onQueryChange = onPelunasanSearchChange,
                        placeholder = stringResource(R.string.laporan_search_pelunasan_placeholder),
                        testTag = "input_search_laporan_pelunasan",
                        resultCount = if (pelunasanSearchQuery.isNotEmpty()) filteredLogsResult.items.size else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (summary.filteredKasbonLogs.isNotEmpty()) {
                        LaporanDetailSubtotalBanner(
                            summaryText = stringResource(
                                R.string.laporan_filter_subtotal_pelunasan,
                                filteredLogsResult.items.size,
                                FormatUtils.formatRupiah(filteredLogsResult.totalAmount)
                            ),
                            showReset = hasActiveLogFilter,
                            onReset = { onPelunasanSearchChange("") },
                            testTag = "banner_subtotal_laporan_pelunasan"
                        )
                    }
                }
            }

            if (filteredLogsResult.items.isEmpty()) {
                item(key = "laporan_pelunasan_empty", span = { GridItemSpan(maxLineSpan) }) {
                    LaporanEmptyPeriodListCard(
                        icon = IconixtoIcons.Linear.ReceiptLong,
                        message = stringResource(
                            if (summary.filteredKasbonLogs.isEmpty()) R.string.laporan_empty_pelunasan_period
                            else R.string.laporan_filter_empty_match
                        )
                    )
                }
            } else {
                val displayedLogs = if (showAllDetails) filteredLogsResult.items else filteredLogsResult.items.take(15)
                items(displayedLogs, key = { "log_${it.log.id}_${it.log.syncId}" }, contentType = { "laporan_kasbon_log_card" }) { logDetail ->
                    LaporanKasbonLogItemCard(
                        item = logDetail,
                        profitColor = profitColor
                    )
                }

                if (filteredLogsResult.items.size > 15) {
                    item(key = "laporan_pelunasan_toggle_all", span = { GridItemSpan(maxLineSpan) }) {
                        FilledTonalButton(
                            onClick = onToggleShowAllDetails,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.toyaColors.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_toggle_all_pelunasan_details")
                        ) {
                            Text(
                                text = if (showAllDetails) {
                                    stringResource(R.string.laporan_show_latest_15)
                                } else {
                                    stringResource(R.string.laporan_show_all_count, filteredLogsResult.items.size)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        else -> {
            val filteredExpResult = precomputedFilteredExp ?: LaporanDetailFilterHelper.filterPengeluaran(
                items = summary.filteredExp,
                selectedCategory = expCategoryFilter,
                query = expSearchQuery
            )
            val hasActiveExpFilter = expSearchQuery.isNotBlank() || expCategoryFilter != "Semua"

            item(key = "laporan_exp_controls", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToyaSearchBar(
                        query = expSearchQuery,
                        onQueryChange = onExpSearchChange,
                        placeholder = stringResource(R.string.laporan_search_pengeluaran_placeholder),
                        testTag = "input_search_laporan_pengeluaran",
                        resultCount = if (expSearchQuery.isNotEmpty()) filteredExpResult.items.size else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (filteredExpResult.availableCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToyaFilterPill(
                                label = stringResource(R.string.filter_all),
                                selected = expCategoryFilter.equals("Semua", ignoreCase = true),
                                onClick = { onExpCategoryFilterChange("Semua") },
                                modifier = Modifier.testTag("chip_exp_category_all")
                            )
                            filteredExpResult.availableCategories.forEach { category ->
                                ToyaFilterPill(
                                    label = localizedExpenseCategoryLabel(category),
                                    selected = PengeluaranHelper.normalizeCategory(expCategoryFilter)
                                        .equals(category, ignoreCase = true),
                                    onClick = { onExpCategoryFilterChange(category) },
                                    modifier = Modifier.testTag(
                                        "chip_exp_category_${category.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
                                    )
                                )
                            }
                        }
                    }

                    if (summary.filteredExp.isNotEmpty()) {
                        LaporanDetailSubtotalBanner(
                            summaryText = stringResource(
                                R.string.laporan_filter_subtotal_pengeluaran,
                                filteredExpResult.items.size,
                                FormatUtils.formatRupiah(filteredExpResult.totalAmount)
                            ),
                            showReset = hasActiveExpFilter,
                            onReset = {
                                onExpSearchChange("")
                                onExpCategoryFilterChange("Semua")
                            },
                            testTag = "banner_subtotal_laporan_pengeluaran"
                        )
                    }
                }
            }

            if (filteredExpResult.items.isEmpty()) {
                item(key = "laporan_exp_empty", span = { GridItemSpan(maxLineSpan) }) {
                    LaporanEmptyPeriodListCard(
                        icon = IconixtoIcons.Linear.ShoppingCart,
                        message = stringResource(
                            if (summary.filteredExp.isEmpty()) R.string.laporan_empty_expense_period
                            else R.string.laporan_filter_empty_match
                        )
                    )
                }
            } else {
                val displayedExp = if (showAllDetails) filteredExpResult.items else filteredExpResult.items.take(15)
                items(
                    displayedExp,
                    key = { "exp_${it.id}_${it.syncId}" },
                    contentType = { "laporan_expense_card" }
                ) { pengeluaran ->
                    LaporanPengeluaranDetailCard(
                        pengeluaran = pengeluaran,
                        searchQuery = expSearchQuery,
                        lossColor = lossColor
                    )
                }

                if (filteredExpResult.items.size > 15) {
                    item(key = "laporan_exp_toggle_all", span = { GridItemSpan(maxLineSpan) }) {
                        FilledTonalButton(
                            onClick = onToggleShowAllDetails,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.toyaColors.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_toggle_all_exp_details")
                        ) {
                            Text(
                                text = if (showAllDetails) {
                                    stringResource(R.string.laporan_show_latest_15)
                                } else {
                                    stringResource(R.string.laporan_show_all_count, filteredExpResult.items.size)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaporanDetailSubtotalBanner(
    summaryText: String,
    showReset: Boolean,
    onReset: () -> Unit,
    testTag: String
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.pastelBlueCard,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ToyaSpacing.md,
                    end = if (showReset) ToyaSpacing.xs else ToyaSpacing.md,
                    top = ToyaSpacing.xs,
                    bottom = ToyaSpacing.xs
                )
                .heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showReset) {
                TextButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("${testTag}_reset")
                ) {
                    Text(
                        text = stringResource(R.string.laporan_filter_reset),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LaporanTransaksiDetailCard(
    item: TransaksiDetail,
    searchQuery: String,
    profitColor: Color,
    onClick: () -> Unit,
    onShareWhatsApp: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val trx = item.transaksi
    val isLunas = trx.status.equals("Lunas", ignoreCase = true)
    val isBayarSebagian = !isLunas && trx.uangMuka > 0L
    val metodeInfo = when {
        isLunas -> FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)
        isBayarSebagian -> stringResource(R.string.receipt_metode_bayar_sebagian)
        else -> stringResource(R.string.tx_history_unpaid_kasbon)
    }
    val badgeContainer = when {
        isLunas -> toyaColors.successContainer
        isBayarSebagian -> toyaColors.warningContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeContent = when {
        isLunas -> toyaColors.onSuccessContainer
        isBayarSebagian -> toyaColors.onWarningContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val badgeBorder = when {
        isLunas -> toyaColors.success.copy(alpha = 0.42f)
        isBayarSebagian -> toyaColors.warning.copy(alpha = 0.48f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    }
    val defaultCustomer = stringResource(R.string.receipt_default_customer_umum)
    val customerName = item.pelanggan?.nama?.trim()?.ifBlank { defaultCustomer } ?: defaultCustomer

    val cardShape = RoundedCornerShape(ToyaRadius.bentoCard)
    Surface(
        shape = cardShape,
        color = toyaColors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pressClickEffect(pressedScale = 0.985f, onClick = onClick)
            .testTag("item_laporan_tx_${trx.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    ToyaIconBadge(
                        containerColor = badgeContainer,
                        borderColor = badgeContent.copy(alpha = 0.24f),
                        size = ToyaIconSize.badgeMd,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroGalonIcon(
                            tint = badgeContent,
                            modifier = Modifier.size(ToyaIconSize.lg)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        HighlightedSearchText(
                            text = "$customerName • ${trx.jumlah} ${stringResource(R.string.unit_galon)}",
                            query = searchQuery,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.laporan_tx_meta_row,
                                FormatUtils.formatDateUi(trx.tanggal),
                                metodeInfo,
                                FormatUtils.formatRupiah(trx.total_komisi)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isBayarSebagian) {
                            Text(
                                text = stringResource(
                                    R.string.laporan_tx_dp_meta,
                                    FormatUtils.formatRupiah(trx.uangMuka.toDouble()),
                                    FormatUtils.formatRupiah(trx.remainingKasbonAmount())
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.widthIn(max = 140.dp)
                ) {
                    ToyaAdaptiveCurrencyText(
                        amount = trx.total_harga,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 12.sp,
                        textAlign = TextAlign.End
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = badgeContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, badgeBorder)
                    ) {
                        Text(
                            text = stringResource(
                                when {
                                    isLunas -> R.string.tx_status_badge_lunas
                                    isBayarSebagian -> R.string.tx_status_badge_kasbon_partial
                                    else -> R.string.tx_status_badge_kasbon
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeContent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Baris Pintas Sejajar: Kirim Nota WhatsApp & Cetak Struk Bluetooth
            androidx.compose.material3.HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onShareWhatsApp != null) {
                    FilledTonalButton(
                        onClick = onShareWhatsApp,
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.successContainer,
                            contentColor = toyaColors.onSuccessContainer
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            toyaColors.success.copy(alpha = 0.25f)
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_laporan_wa_tx_${trx.id}")
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = IconixtoIcons.Linear.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.laporan_btn_send_wa),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_laporan_print_tx_${trx.id}")
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = IconixtoIcons.Linear.Print,
                        contentDescription = stringResource(R.string.cd_print),
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.laporan_btn_print_receipt),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LaporanPengeluaranDetailCard(
    pengeluaran: Pengeluaran,
    searchQuery: String,
    lossColor: Color
) {
    val toyaColors = MaterialTheme.toyaColors
    val catColor = resolvePengeluaranCategoryColor(
        kategori = pengeluaran.kategori,
        namaItem = pengeluaran.nama_item
    )
    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("item_laporan_exp_${pengeluaran.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ToyaIconBadge(
                    containerColor = catColor.copy(alpha = 0.14f),
                    borderColor = catColor.copy(alpha = 0.24f),
                    size = ToyaIconSize.badgeMd,
                    cornerRadius = ToyaRadius.sm
                ) {
                    PengeluaranCategoryIcon(
                        kategori = pengeluaran.kategori,
                        namaItem = pengeluaran.nama_item,
                        tint = catColor,
                        modifier = Modifier.size(ToyaIconSize.lg)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    HighlightedSearchText(
                        text = pengeluaran.nama_item,
                        query = searchQuery,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HighlightedSearchText(
                        text = "${localizedExpenseCategoryLabel(pengeluaran.kategori)} • ${FormatUtils.formatDateUi(pengeluaran.tanggal)}",
                        query = searchQuery,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            ToyaAdaptiveCurrencyText(
                amount = pengeluaran.nominal,
                customText = "- ${FormatUtils.formatRupiah(pengeluaran.nominal)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = lossColor,
                minFontSize = 12.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 140.dp)
            )
        }
    }
}
