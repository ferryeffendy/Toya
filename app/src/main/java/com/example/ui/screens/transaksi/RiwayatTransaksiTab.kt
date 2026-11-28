package com.example.ui.screens.transaksi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.DepotQuickFillDialog
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.ToyaSearchBar
import com.example.ui.components.TransaksiSkeletonItem
import com.example.ui.icons.Add
import com.example.ui.icons.Check
import com.example.ui.icons.Clear
import com.example.ui.icons.Delete
import com.example.ui.icons.IconixtoIcons
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.SearchField
import com.example.util.SearchMatcher
import com.example.viewmodel.TransaksiViewModel
import java.util.Calendar
import kotlinx.coroutines.delay

private fun isSameDayHistory(timestamp1: Long, timestamp2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = timestamp1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

private enum class RiwayatFilterOption(@androidx.annotation.StringRes val labelRes: Int) {
    SEMUA(R.string.filter_all),
    HARI_INI(R.string.tx_filter_today),
    LUNAS(R.string.tx_filter_paid),
    KASBON(R.string.tx_filter_kasbon),
    DIHAPUS(R.string.tx_filter_deleted)
}

@Composable
fun RiwayatTransaksiTab(
    transaksiViewModel: TransaksiViewModel,
    onQuickSaveDepotProfile: (String, String, String, (DepotProfile) -> Unit) -> Unit,
    transaksiList: List<TransaksiDetail>,
    pelangganList: List<Pelanggan>,
    kurirList: List<Kurir> = emptyList(),
    produkList: List<Produk> = emptyList(),
    effectiveKasbonByCustomer: Map<Int, Double> = emptyMap(),
    pendingSyncIds: Set<String> = emptySet(),
    dateTick: Long = 0L,
    isKaryawan: Boolean = false,
    activeKaryawan: Kurir? = null,
    modifier: Modifier = Modifier
) {
    val items: LazyPagingItems<Transaksi> = transaksiViewModel.transaksiPagingFlow.collectAsLazyPagingItems()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val depotProfile by transaksiViewModel.depotProfile.collectAsStateWithLifecycle()
    val appPreferences by transaksiViewModel.appPreferences.collectAsStateWithLifecycle()
    val isOwnerProfile = !isKaryawan && depotProfile.isOwnerRole()
    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(250L)
            debouncedQuery = searchQuery
        }
    }

    var selectedFilter by remember { mutableStateOf(RiwayatFilterOption.SEMUA) }
    val pendingRiwayatFilterToday by transaksiViewModel.pendingRiwayatFilterToday.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRiwayatFilterToday) {
        if (pendingRiwayatFilterToday) {
            selectedFilter = RiwayatFilterOption.HARI_INI
            transaksiViewModel.consumePendingRiwayatFilterToday()
        }
    }
    var showAllHistory by remember { mutableStateOf(false) }
    var editingTransaksi by remember { mutableStateOf<TransaksiDetail?>(null) }
    var deletingTransaksi by remember { mutableStateOf<TransaksiDetail?>(null) }
    var markingLunasTransaksi by remember { mutableStateOf<TransaksiDetail?>(null) }
    var quickFillPendingAction by remember { mutableStateOf<((DepotProfile) -> Unit)?>(null) }

    val detailById = remember(transaksiList) { transaksiList.associateBy { it.transaksi.id } }
    val pelangganById = remember(pelangganList) { pelangganList.associateBy { it.id } }
    val kasbonByPelangganId = remember(pelangganList) { pelangganList.associate { it.id to it.sisa_kasbon } }
    val kurirById = remember(kurirList) { kurirList.associateBy { it.id } }
    val kurirNameById = remember(kurirList) { kurirList.associate { it.id to it.nama } }
    val produkById = remember(produkList) { produkList.associateBy { it.id } }

    val nowMillis = remember(transaksiList, dateTick) { System.currentTimeMillis() }

    val activeTransactions = remember(transaksiList) {
        transaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }
    val deletedTransactions = remember(transaksiList) {
        transaksiList.filter { KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }

    LaunchedEffect(isKaryawan, deletedTransactions.size) {
        if (selectedFilter == RiwayatFilterOption.DIHAPUS && (isKaryawan || deletedTransactions.isEmpty())) {
            selectedFilter = RiwayatFilterOption.SEMUA
        }
    }

    val countHariIni = remember(activeTransactions, nowMillis) {
        activeTransactions.count { isSameDayHistory(it.transaksi.tanggal, nowMillis) }
    }
    val countLunas = remember(activeTransactions) {
        activeTransactions.count { it.transaksi.status.equals("Lunas", ignoreCase = true) }
    }
    val countKasbon = remember(activeTransactions) {
        activeTransactions.count { it.transaksi.status.equals("Kasbon", ignoreCase = true) }
    }
    val countDihapus = deletedTransactions.size

    val filtered = remember(debouncedQuery, selectedFilter, activeTransactions, deletedTransactions, isKaryawan, nowMillis, context) {
        val byStatusOrDate = when (selectedFilter) {
            RiwayatFilterOption.SEMUA -> activeTransactions
            RiwayatFilterOption.HARI_INI -> activeTransactions.filter { isSameDayHistory(it.transaksi.tanggal, nowMillis) }
            RiwayatFilterOption.LUNAS -> activeTransactions.filter { it.transaksi.status.equals("Lunas", ignoreCase = true) }
            RiwayatFilterOption.KASBON -> activeTransactions.filter { it.transaksi.status.equals("Kasbon", ignoreCase = true) }
            RiwayatFilterOption.DIHAPUS -> if (isKaryawan) emptyList() else deletedTransactions
        }
        if (debouncedQuery.isBlank()) {
            byStatusOrDate
        } else {
            SearchMatcher.rankAndFilter(byStatusOrDate, debouncedQuery) { detail ->
                val isDeletedTx = KaryawanScopeHelper.isDeletedTransaksi(detail.transaksi)
                val deletedBy = KaryawanScopeHelper.extractDeletedByTransaksi(detail.transaksi).orEmpty()
                val isKasbonTx = !isDeletedTx && detail.transaksi.status.equals("Kasbon", ignoreCase = true)
                val formattedTotal = FormatUtils.formatRupiah(detail.transaksi.total_harga)
                val rawTotalStr = detail.transaksi.total_harga.toLong().toString()
                val formattedDateFull = FormatUtils.formatDate(detail.transaksi.tanggal)
                val formattedDateShort = FormatUtils.formatDateShort(detail.transaksi.tanggal)
                val galonLabel = context.getString(R.string.tx_search_galon_suffix, detail.transaksi.jumlah)
                val kurirLabel = detail.kurir?.nama?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.tx_history_kurir_pickup)
                val metodeLabel = when {
                    isDeletedTx -> context.getString(R.string.tx_history_deleted_by_tag, deletedBy)
                    isKasbonTx -> context.getString(R.string.tx_search_unpaid_kasbon)
                    else -> "${detail.transaksi.metode_bayar} ${FormatUtils.formatMetodeBayarLabel(detail.transaksi.metode_bayar)}"
                }
                val cleanAlamat = detail.pelanggan?.alamat?.let { KaryawanScopeHelper.cleanPelangganAlamat(it) }.orEmpty()
                listOf(
                    SearchField(detail.pelanggan?.nama ?: context.getString(R.string.tx_history_general_customer), weight = 24, isPrimaryName = true),
                    SearchField(cleanAlamat, weight = 10),
                    SearchField(detail.pelanggan?.no_hp.orEmpty(), weight = 14, isPhone = true),
                    SearchField(kurirLabel, weight = 12),
                    SearchField(detail.produk?.nama_produk.orEmpty(), weight = 10),
                    SearchField(metodeLabel, weight = 8),
                    SearchField(detail.transaksi.status, weight = 8),
                    SearchField(formattedTotal, weight = 8),
                    SearchField(rawTotalStr, weight = 8),
                    SearchField(galonLabel, weight = 7),
                    SearchField(formattedDateFull, weight = 6),
                    SearchField(formattedDateShort, weight = 6)
                )
            }
        }
    }

    val activeFiltered = remember(filtered) {
        filtered.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }
    val totalGalonFiltered = remember(activeFiltered) {
        activeFiltered.sumOf { it.transaksi.jumlah }
    }
    val totalLunasFiltered = remember(activeFiltered) {
        activeFiltered.sumOf {
            if (it.transaksi.status.equals("Lunas", ignoreCase = true)) {
                it.transaksi.total_harga
            } else {
                it.transaksi.uangMuka.toDouble()
            }
        }
    }
    val totalKasbonFiltered = remember(activeFiltered) {
        activeFiltered.filter { it.transaksi.status.equals("Kasbon", ignoreCase = true) }
            .sumOf { it.transaksi.remainingKasbonAmount() }
    }
    val totalNominalFiltered = totalLunasFiltered + totalKasbonFiltered

    val displayedHistory = remember(filtered, showAllHistory) {
        if (showAllHistory) filtered else filtered.take(30)
    }
    val toyaColors = MaterialTheme.toyaColors

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Search Bar & Filter Chips di bagian atas Riwayat Transaksi
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ToyaSpacing.pageHorizontal, end = ToyaSpacing.pageHorizontal, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaSearchBar(
                query = searchQuery,
                onQueryChange = {
                    searchQuery = it
                    showAllHistory = false
                },
                placeholder = stringResource(R.string.tx_history_search_placeholder),
                testTag = "input_search_transaksi",
                resultCount = if (searchQuery.isNotBlank()) filtered.size else null
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val visibleFilters = remember(isKaryawan, countDihapus) {
                    RiwayatFilterOption.entries.filter { option ->
                        if (isKaryawan) {
                            option != RiwayatFilterOption.DIHAPUS
                        } else {
                            option != RiwayatFilterOption.DIHAPUS || countDihapus > 0
                        }
                    }
                }
                visibleFilters.forEach { option ->
                    val isSelected = selectedFilter == option
                    val count = when (option) {
                        RiwayatFilterOption.SEMUA -> activeTransactions.size
                        RiwayatFilterOption.HARI_INI -> countHariIni
                        RiwayatFilterOption.LUNAS -> countLunas
                        RiwayatFilterOption.KASBON -> countKasbon
                        RiwayatFilterOption.DIHAPUS -> countDihapus
                    }
                    ToyaFilterPill(
                        label = stringResource(
                            R.string.tx_filter_count_fmt,
                            stringResource(option.labelRes),
                            count
                        ),
                        selected = isSelected,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            selectedFilter = option
                            showAllHistory = false
                        },
                        selectedContainerColor = when (option) {
                            RiwayatFilterOption.KASBON -> toyaColors.warningContainer
                            RiwayatFilterOption.LUNAS -> toyaColors.successContainer
                            RiwayatFilterOption.DIHAPUS -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        selectedContentColor = when (option) {
                            RiwayatFilterOption.KASBON -> toyaColors.onWarningContainer
                            RiwayatFilterOption.LUNAS -> toyaColors.onSuccessContainer
                            RiwayatFilterOption.DIHAPUS -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.testTag("filter_riwayat_${option.name.lowercase()}")
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val gridColumns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
            SkeletonCrossfadeContainer(
                isLoading = items.loadState.refresh is LoadState.Loading,
                skeletonContent = {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ToyaSpacing.pageHorizontal,
                            end = ToyaSpacing.pageHorizontal,
                            top = 4.dp,
                            bottom = ToyaSpacing.listBottom
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            count = 6,
                            key = { "tx_skel_$it" },
                            contentType = { "tx_skeleton" }
                        ) {
                            TransaksiSkeletonItem()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = 4.dp,
                        bottom = ToyaSpacing.listBottom
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "history_summary_banner") {
                            if (selectedFilter == RiwayatFilterOption.DIHAPUS) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.xl),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tx_history_deleted_banner_title, filtered.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = stringResource(R.string.tx_history_deleted_banner_sub),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.lg),
                                    color = toyaColors.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                ToyaIconBadge(
                                                    containerColor = toyaColors.surfaceContainerLow,
                                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                                    size = ToyaIconSize.badgeSm,
                                                    cornerRadius = ToyaRadius.sm
                                                ) {
                                                    HydroGalonIcon(
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(ToyaIconSize.md)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = stringResource(R.string.tx_history_summary_line, activeFiltered.size, totalGalonFiltered),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            ToyaAdaptiveCurrencyText(
                                                amount = totalNominalFiltered,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                minFontSize = 13.sp
                                            )
                                        }
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(toyaColors.surfaceContainerLow),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.tx_filter_paid),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                ToyaAdaptiveCurrencyText(
                                                    amount = totalLunasFiltered,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = ToyaNumericFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = toyaColors.success,
                                                    minFontSize = 12.sp,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(34.dp)
                                                    .background(MaterialTheme.colorScheme.outlineVariant)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.tx_filter_kasbon),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                ToyaAdaptiveCurrencyText(
                                                    amount = totalKasbonFiltered,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = ToyaNumericFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = toyaColors.warning,
                                                    minFontSize = 12.sp,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val hasActiveFilter = searchQuery.isNotBlank() || selectedFilter != RiwayatFilterOption.SEMUA
                    val paperWidthCols = appPreferences.paperWidth.columns
                    if (!hasActiveFilter && items.itemCount == 0 && items.loadState.refresh is LoadState.NotLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "history_empty_paging") {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.TRANSAKSI,
                                title = stringResource(R.string.tx_history_empty_title),
                                subtitle = stringResource(R.string.transaksi_empty_list),
                                primaryActionLabel = stringResource(R.string.tx_history_cta_record),
                                primaryActionIcon = IconixtoIcons.Linear.Add,
                                onPrimaryAction = { transaksiViewModel.setTransaksiTab(0) },
                                primaryActionTestTag = "btn_empty_catat_transaksi",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else if (!hasActiveFilter && activeTransactions.isNotEmpty()) {
                        items(
                            count = items.itemCount,
                            key = items.itemKey { it.syncId },
                            contentType = { "transaksi_history_card" }
                        ) { index ->
                            val tx = items[index] ?: return@items
                            val detail = detailById[tx.id] ?: TransaksiDetail(
                                transaksi = tx,
                                pelanggan = tx.id_pelanggan?.let { pelangganById[it] },
                                kurir = tx.id_kurir?.let { kurirById[it] },
                                produk = tx.id_produk?.let { produkById[it] }
                            )
                            TransaksiHistoryCard(
                                detail = detail,
                                searchQuery = searchQuery,
                                kurirNameById = kurirNameById,
                                kasbonByPelangganId = kasbonByPelangganId,
                                effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                                depotProfile = depotProfile,
                                isOwner = isOwnerProfile,
                                isPendingSync = detail.transaksi.syncId in pendingSyncIds,
                                paperWidthColumns = paperWidthCols,
                                onRequireQuickFill = { quickFillPendingAction = it },
                                transaksiViewModel = transaksiViewModel,
                                onEdit = { editingTransaksi = detail },
                                onDelete = { deletingTransaksi = detail },
                                onMarkLunas = { markingLunasTransaksi = detail }
                            )
                        }
                        if (items.loadState.append is LoadState.Loading) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "paging_append_skeleton") {
                                TransaksiSkeletonItem()
                            }
                        }
                    } else if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "history_empty_filtered") {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.TRANSAKSI,
                                title = stringResource(
                                    if (searchQuery.isNotBlank()) R.string.tx_history_empty_search_title
                                    else R.string.tx_history_empty_title
                                ),
                                subtitle = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.tx_history_empty_search_sub, searchQuery)
                                } else {
                                    stringResource(R.string.tx_history_empty_filter_sub, stringResource(selectedFilter.labelRes).lowercase())
                                },
                                primaryActionLabel = if (!hasActiveFilter) stringResource(R.string.tx_history_cta_record) else null,
                                primaryActionIcon = if (!hasActiveFilter) IconixtoIcons.Linear.Add else null,
                                onPrimaryAction = if (!hasActiveFilter) {
                                    { transaksiViewModel.setTransaksiTab(0) }
                                } else null,
                                primaryActionTestTag = if (!hasActiveFilter) "btn_empty_catat_transaksi" else null,
                                secondaryActionLabel = if (hasActiveFilter) stringResource(R.string.laporan_filter_reset) else null,
                                secondaryActionIcon = if (hasActiveFilter) IconixtoIcons.Linear.Clear else null,
                                onSecondaryAction = if (hasActiveFilter) {
                                    {
                                        searchQuery = ""
                                        selectedFilter = RiwayatFilterOption.SEMUA
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                } else null,
                                secondaryActionTestTag = if (hasActiveFilter) "btn_empty_reset_riwayat" else null,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        items(displayedHistory, key = { it.transaksi.syncId }, contentType = { "transaksi_history_card" }) { detail ->
                            TransaksiHistoryCard(
                                detail = detail,
                                searchQuery = searchQuery,
                                kurirNameById = kurirNameById,
                                kasbonByPelangganId = kasbonByPelangganId,
                                effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                                depotProfile = depotProfile,
                                isOwner = isOwnerProfile,
                                isPendingSync = detail.transaksi.syncId in pendingSyncIds,
                                paperWidthColumns = paperWidthCols,
                                onRequireQuickFill = { quickFillPendingAction = it },
                                transaksiViewModel = transaksiViewModel,
                                onEdit = { editingTransaksi = detail },
                                onDelete = { deletingTransaksi = detail },
                                onMarkLunas = { markingLunasTransaksi = detail }
                            )
                        }
                        if (filtered.size > 30) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "show_all_history_btn") {
                                FilledTonalButton(
                                    onClick = { showAllHistory = !showAllHistory },
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = toyaColors.surfaceContainerLow,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .testTag("btn_riwayat_show_all")
                                ) {
                                    Text(
                                        text = if (showAllHistory) {
                                            stringResource(R.string.tx_history_show_recent_only)
                                        } else {
                                            stringResource(R.string.tx_history_show_all_fmt, filtered.size)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    markingLunasTransaksi?.let { target ->
        var selectedMetodePelunasan by remember(target) { mutableStateOf("Cash") }
        ToyaConfirmDialog(
            title = stringResource(R.string.tx_mark_paid_title),
            message = stringResource(
                R.string.tx_mark_paid_confirm_msg,
                target.pelanggan?.nama ?: stringResource(R.string.tx_history_general_customer),
                FormatUtils.formatRupiah(target.transaksi.remainingKasbonAmount()),
                target.transaksi.jumlah
            ),
            confirmLabel = stringResource(R.string.tx_mark_paid_confirm_btn),
            icon = IconixtoIcons.Linear.Check,
            confirmTestTag = "btn_confirm_mark_lunas",
            dismissTestTag = "btn_cancel_mark_lunas",
            onDismiss = { markingLunasTransaksi = null },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                transaksiViewModel.markTransaksiLunas(target.transaksi.id, selectedMetodePelunasan)
                markingLunasTransaksi = null
            }
        ) {
            Text(
                text = stringResource(R.string.tx_mark_paid_method_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.payment_method_tunai),
                    selected = selectedMetodePelunasan == "Cash",
                    onClick = { selectedMetodePelunasan = "Cash" },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_lunas_cash")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.tx_method_qris),
                    selected = selectedMetodePelunasan == "QRIS",
                    onClick = { selectedMetodePelunasan = "QRIS" },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_lunas_qris")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.payment_method_transfer),
                    selected = selectedMetodePelunasan == "Transfer",
                    onClick = { selectedMetodePelunasan = "Transfer" },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_lunas_transfer")
                )
            }
        }
    }

    deletingTransaksi?.let { target ->
        val isAuditDeleted = KaryawanScopeHelper.isDeletedTransaksi(target.transaksi)
        val staffFallback = stringResource(R.string.action_role_staff_fallback)
        val deletedBy = KaryawanScopeHelper.extractDeletedByTransaksi(target.transaksi) ?: staffFallback
        val namaPelanggan = target.pelanggan?.nama ?: stringResource(R.string.tx_history_general_customer)
        val nominalFormatted = FormatUtils.formatRupiah(target.transaksi.total_harga)
        val messageText = when {
            isAuditDeleted -> stringResource(
                R.string.transaksi_delete_msg_perm,
                namaPelanggan,
                nominalFormatted,
                deletedBy
            )
            isKaryawan -> stringResource(
                R.string.transaksi_delete_msg_staff,
                namaPelanggan,
                nominalFormatted,
                activeKaryawan?.nama ?: staffFallback
            )
            else -> stringResource(
                R.string.transaksi_delete_msg_owner,
                namaPelanggan,
                nominalFormatted
            )
        }
        ToyaConfirmDialog(
            title = stringResource(
                if (isAuditDeleted) R.string.transaksi_delete_title_perm
                else R.string.transaksi_delete_title
            ),
            message = messageText,
            confirmLabel = stringResource(
                if (isAuditDeleted) R.string.action_delete_permanent
                else R.string.action_delete
            ),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Delete,
            confirmTestTag = "btn_confirm_delete_tx",
            dismissTestTag = "btn_cancel_delete_tx",
            onDismiss = { deletingTransaksi = null },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (isAuditDeleted) {
                    transaksiViewModel.permanentDeleteTransaksi(target.transaksi)
                } else {
                    transaksiViewModel.deleteTransaksi(target.transaksi)
                }
                deletingTransaksi = null
            }
        )
    }

    editingTransaksi?.let { detail ->
        TransaksiEditBottomSheet(
            detail = detail,
            produkList = produkList,
            kurirList = kurirList,
            isKaryawan = isKaryawan,
            activeKaryawan = activeKaryawan,
            transaksiViewModel = transaksiViewModel,
            onDismiss = { editingTransaksi = null }
        )
    }

    if (quickFillPendingAction != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = { quickFillPendingAction = null },
            onSaveAndContinue = { name, addr, phone ->
                val action = quickFillPendingAction
                quickFillPendingAction = null
                onQuickSaveDepotProfile(name, addr, phone) { updated ->
                    action?.invoke(updated)
                }
            },
            onSkip = {
                val action = quickFillPendingAction
                quickFillPendingAction = null
                action?.invoke(depotProfile)
            }
        )
    }
}
