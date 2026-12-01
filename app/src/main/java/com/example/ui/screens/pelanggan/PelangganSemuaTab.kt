package com.example.ui.screens.pelanggan

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.example.ui.icons.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.CompactPelangganSearchBar
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganItemCard
import com.example.ui.components.PelangganSemuaFilterSheet
import com.example.ui.components.PelangganSortOptionUi
import com.example.ui.components.PelangganSortRow
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.util.CrmFollowUpHelper
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.PelangganAuditHelper
import com.example.util.SemuaPelangganQuickFilter
import com.example.util.SemuaPelangganSort
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel

/**
 * Tab Semua Pelanggan: pencarian persisten, 1 baris kontrol ramping (tombol Filter ber-badge + sortir cepat),
 * panel Filter & Urut lengkap, chip filter aktif 1-ketuk hapus, dan kartu seimbang dengan aksi utama.
 */
@Composable
internal fun PelangganSemuaTab(
    pelangganViewModel: PelangganViewModel,
    onShowReceiptDialog: (ActiveReceiptDialog) -> Unit,
    pelangganUiModels: List<PelangganUiModel>,
    unpaidKasbonMap: Map<Int, List<TransaksiDetail>>,
    kurirList: List<Kurir>,
    kurirById: Map<Int, String>,
    contactedTimestamps: Map<Int, Long>,
    pendingJadwalCount: Int = 0,
    isKaryawan: Boolean,
    isInitialDataLoaded: Boolean,
    depotProfile: DepotProfile,
    isOwner: Boolean,
    onRequireQuickFill: ((DepotProfile) -> Unit) -> Unit,
    onJumpToKasbon: () -> Unit = {},
    onJumpToJadwal: () -> Unit = {},
    onLaunchWhatsApp: (PelangganUiModel) -> Unit,
    onOpenDetail: (Pelanggan) -> Unit,
    onQuickOrder: (Pelanggan) -> Unit,
    onEdit: (Pelanggan) -> Unit,
    onBayarKasbon: (Pelanggan) -> Unit,
    onDelete: (Pelanggan) -> Unit,
    onRestore: (Pelanggan) -> Unit,
    onMarkContacted: (Int) -> Unit,
    onAddContactPhone: (Pelanggan) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedSearchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            kotlinx.coroutines.delay(250L)
            debouncedSearchQuery = searchQuery
        }
    }

    var filterMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Semua, 1 = Aktif, 2 = Dihapus
    var quickFilterName by rememberSaveable { mutableStateOf(SemuaPelangganQuickFilter.SEMUA.name) }
    var selectedKurirId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedSortName by rememberSaveable { mutableStateOf(SemuaPelangganSort.NAMA_AZ.name) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val quickFilter = remember(quickFilterName) {
        runCatching { SemuaPelangganQuickFilter.valueOf(quickFilterName) }
            .getOrDefault(SemuaPelangganQuickFilter.SEMUA)
    }
    val selectedSort = remember(selectedSortName) {
        runCatching { SemuaPelangganSort.valueOf(selectedSortName) }
            .getOrDefault(SemuaPelangganSort.NAMA_AZ)
    }

    val activeModels = remember(pelangganUiModels) {
        pelangganUiModels.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it.pelanggan) }
    }
    val deletedModels = remember(pelangganUiModels) {
        pelangganUiModels.filter { KaryawanScopeHelper.isSoftDeletedPelanggan(it.pelanggan) }
    }
    val overviewMetrics = remember(activeModels) {
        var kasbonCount = 0
        var totalPiutang = 0.0
        var specialPriceCount = 0
        var noPhoneCount = 0
        activeModels.forEach { model ->
            val p = model.pelanggan
            if (p.sisa_kasbon > KasbonReconcileHelper.KASBON_EPSILON) {
                kasbonCount++
                totalPiutang += p.sisa_kasbon
            }
            if (p.harga_khusus != null && p.harga_khusus > 0.0) specialPriceCount++
            if (p.no_hp.isBlank()) noPhoneCount++
        }
        Triple(kasbonCount to totalPiutang, specialPriceCount, noPhoneCount)
    }

    LaunchedEffect(isKaryawan, deletedModels.size) {
        if (filterMode == 2 && (isKaryawan || deletedModels.isEmpty())) {
            filterMode = 0
        }
        if (isKaryawan && selectedKurirId != null) {
            selectedKurirId = null
        }
    }

    LaunchedEffect(kurirList) {
        val currentKurir = selectedKurirId
        if (currentKurir != null && kurirList.none { it.id == currentKurir }) {
            selectedKurirId = null
        }
    }

    val effectiveKurirFilter = if (isKaryawan) null else selectedKurirId

    val baseModels = remember(pelangganUiModels, activeModels, deletedModels, filterMode, isKaryawan) {
        if (isKaryawan) {
            activeModels
        } else {
            when (filterMode) {
                1 -> activeModels
                2 -> deletedModels
                else -> pelangganUiModels
            }
        }
    }

    val categoryFiltered = remember(baseModels, quickFilter, effectiveKurirFilter) {
        PelangganAuditHelper.filterPelangganUiModels(
            models = baseModels,
            quickFilter = quickFilter,
            kurirIdFilter = effectiveKurirFilter
        )
    }

    val sortedBase = remember(categoryFiltered, selectedSort) {
        PelangganAuditHelper.sortPelangganUiModels(categoryFiltered, selectedSort)
    }

    val filtered = remember(debouncedSearchQuery, sortedBase, kurirList) {
        pelangganViewModel.getFilteredPelangganUiModels(debouncedSearchQuery, sortedBase, kurirList)
    }

    val activeFilterCount = remember(quickFilter, effectiveKurirFilter, filterMode, isKaryawan) {
        var count = 0
        if (quickFilter != SemuaPelangganQuickFilter.SEMUA) count++
        if (effectiveKurirFilter != null) count++
        if (!isKaryawan && filterMode != 0) count++
        count
    }

    val resetAllFilters: () -> Unit = {
        searchQuery = ""
        quickFilterName = SemuaPelangganQuickFilter.SEMUA.name
        selectedKurirId = null
        filterMode = 0
        focusManager.clearFocus()
    }

    val isImeVisible = rememberIsImeVisible()

    Column(modifier = Modifier.fillMaxSize()) {
        CompactPelangganSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.pelanggan_search_semua_hint),
            testTag = "input_search_pelanggan",
            resultCount = if (searchQuery.isNotBlank() || activeFilterCount > 0) filtered.size else null
        )

        AnimatedVisibility(
            visible = !isImeVisible,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            PelangganFilterSortBarContainer {
                PelangganSortRow(
                    leadingContent = {
                        PelangganFilterTriggerChip(
                            activeCount = activeFilterCount,
                            onClick = { showFilterSheet = true },
                            testTag = "btn_open_filter_semua"
                        )
                    },
                    options = listOf(
                        PelangganSortOptionUi(
                            label = stringResource(R.string.pelanggan_semua_sort_nama),
                            selected = selectedSort == SemuaPelangganSort.NAMA_AZ,
                            testTag = "sort_semua_nama",
                            onClick = { selectedSortName = SemuaPelangganSort.NAMA_AZ.name }
                        ),
                        PelangganSortOptionUi(
                            label = stringResource(R.string.pelanggan_semua_sort_kasbon),
                            selected = selectedSort == SemuaPelangganSort.KASBON_TERTINGGI,
                            testTag = "sort_semua_kasbon",
                            onClick = { selectedSortName = SemuaPelangganSort.KASBON_TERTINGGI.name }
                        ),
                        PelangganSortOptionUi(
                            label = stringResource(R.string.pelanggan_semua_sort_terbaru),
                            selected = selectedSort == SemuaPelangganSort.TERBARU,
                            testTag = "sort_semua_terbaru",
                            onClick = { selectedSortName = SemuaPelangganSort.TERBARU.name }
                        )
                    )
                )
            }
        }

        val chipCatKasbon = stringResource(R.string.pelanggan_filter_cat_kasbon)
        val chipCatHarga = stringResource(R.string.pelanggan_filter_cat_special_price)
        val chipCatNoPhone = stringResource(R.string.pelanggan_filter_cat_no_phone)
        val chipKurirName = effectiveKurirFilter?.let { kurirById[it].orEmpty() }.orEmpty()
        val chipKurirText = if (chipKurirName.isNotBlank()) {
            stringResource(R.string.pelanggan_kurir_short, chipKurirName)
        } else ""
        val chipStatusActive = stringResource(R.string.pelanggan_filter_chip_status_active)
        val chipStatusDeleted = stringResource(R.string.pelanggan_filter_chip_status_deleted)

        val activeChips = remember(
            quickFilter,
            effectiveKurirFilter,
            chipKurirText,
            filterMode,
            isKaryawan,
            chipCatKasbon,
            chipCatHarga,
            chipCatNoPhone,
            chipStatusActive,
            chipStatusDeleted
        ) {
            buildList {
                if (quickFilter != SemuaPelangganQuickFilter.SEMUA) {
                    val label = when (quickFilter) {
                        SemuaPelangganQuickFilter.KASBON -> chipCatKasbon
                        SemuaPelangganQuickFilter.HARGA_KHUSUS -> chipCatHarga
                        SemuaPelangganQuickFilter.TANPA_HP -> chipCatNoPhone
                        SemuaPelangganQuickFilter.SEMUA -> ""
                    }
                    add(
                        PelangganActiveFilterChip(
                            label = label,
                            testTag = "active_chip_category",
                            onRemove = { quickFilterName = SemuaPelangganQuickFilter.SEMUA.name }
                        )
                    )
                }
                if (effectiveKurirFilter != null && chipKurirText.isNotBlank()) {
                    add(
                        PelangganActiveFilterChip(
                            label = chipKurirText,
                            testTag = "active_chip_kurir",
                            onRemove = { selectedKurirId = null }
                        )
                    )
                }
                if (!isKaryawan && filterMode != 0) {
                    val statusLabel = if (filterMode == 1) chipStatusActive else chipStatusDeleted
                    add(
                        PelangganActiveFilterChip(
                            label = statusLabel,
                            testTag = "active_chip_status",
                            onRemove = { filterMode = 0 }
                        )
                    )
                }
            }
        }

        PelangganActiveFilterChipsRow(
            chips = activeChips,
            onResetAll = resetAllFilters
        )

        SkeletonCrossfadeContainer(
            isLoading = !isInitialDataLoaded && pelangganUiModels.isEmpty(),
            skeletonContent = {
                ListCardSkeletonColumn(
                    itemCount = 5,
                    message = stringResource(R.string.skeleton_loading_pelanggan)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            if (filtered.isEmpty()) {
                val hasActiveCriteria = searchQuery.isNotBlank() || activeFilterCount > 0
                PelangganEmptyListState(
                    icon = IconixtoIcons.Linear.People,
                    title = when {
                        searchQuery.isNotBlank() -> stringResource(R.string.pelanggan_empty_not_found_title)
                        activeFilterCount > 0 -> stringResource(R.string.pelanggan_empty_filter_title)
                        else -> stringResource(R.string.pelanggan_empty_semua_title)
                    },
                    subtitle = if (searchQuery.isNotBlank()) {
                        stringResource(R.string.pelanggan_empty_search_subtitle, searchQuery.trim())
                    } else null,
                    secondaryActionTestTag = "btn_empty_reset_semua",
                    onResetSearch = if (hasActiveCriteria) resetAllFilters else null
                )
            } else {
                val receiptTitlePattern = stringResource(R.string.pelanggan_kasbon_receipt_title, "%s")
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ToyaSpacing.pageHorizontal,
                            end = ToyaSpacing.pageHorizontal,
                            top = ToyaSpacing.xs,
                            bottom = ToyaSpacing.listBottomWithFab
                        ),
                        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                        verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                    ) {
                        if (searchQuery.isBlank() && activeFilterCount == 0 && activeModels.isNotEmpty()) {
                            item(key = "pelanggan_overview_hero", span = { GridItemSpan(maxLineSpan) }) {
                                PelangganOverviewHeroCard(
                                    activeCount = activeModels.size,
                                    kasbonCustomerCount = overviewMetrics.first.first,
                                    totalPiutang = overviewMetrics.first.second,
                                    pendingJadwalCount = pendingJadwalCount,
                                    specialPriceCount = overviewMetrics.second,
                                    noPhoneCount = overviewMetrics.third,
                                    onJumpToKasbon = onJumpToKasbon,
                                    onJumpToJadwal = onJumpToJadwal,
                                    onFilterNoPhone = {
                                        quickFilterName = SemuaPelangganQuickFilter.TANPA_HP.name
                                    }
                                )
                            }
                        }
                        items(filtered, key = { it.pelanggan.syncId }, contentType = { "pelanggan_card" }) { item ->
                            val isSoftDeleted = KaryawanScopeHelper.isSoftDeletedPelanggan(item.pelanggan)
                            val deletedBy = KaryawanScopeHelper.extractDeletedByPelanggan(item.pelanggan)
                            val isContacted = CrmFollowUpHelper.isContactedInCurrentCycle(
                                lastContactedMillis = contactedTimestamps[item.pelanggan.id],
                                lastOrderMillis = item.crmPrediction.lastOrderMillis
                            )
                            PelangganItemCard(
                                pelangganUiModel = item,
                                kurirList = kurirList,
                                kurirById = kurirById,
                                searchQuery = searchQuery,
                                isSoftDeleted = isSoftDeleted,
                                deletedBy = deletedBy,
                                onClick = {
                                    if (!isSoftDeleted) {
                                        onOpenDetail(item.pelanggan)
                                    }
                                },
                                onQuickOrder = if (!isSoftDeleted) {
                                    { onQuickOrder(item.pelanggan) }
                                } else null,
                                onEdit = { onEdit(item.pelanggan) },
                                onDelete = { onDelete(item.pelanggan) },
                                onRestore = { onRestore(item.pelanggan) },
                                onBayarKasbon = { onBayarKasbon(item.pelanggan) },
                                onCall = {
                                    if (item.pelanggan.no_hp.isNotBlank()) {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.pelanggan.no_hp}"))
                                        context.startActivity(intent)
                                    }
                                },
                                onWhatsAppFollowUp = if (!isSoftDeleted && item.pelanggan.no_hp.isNotBlank()) {
                                    { onLaunchWhatsApp(item) }
                                } else null,
                                onPrintKasbon = if (!isSoftDeleted && item.pelanggan.sisa_kasbon > 0) {
                                    {
                                        val unpaid = unpaidKasbonMap[item.pelanggan.id].orEmpty().map { it.transaksi }
                                        val receipt = ToyaReceiptHelper.generateTagihanKasbon(
                                            item.pelanggan,
                                            unpaid,
                                            depotProfile
                                        )
                                        onShowReceiptDialog(
                                            ActiveReceiptDialog(
                                                title = receiptTitlePattern.format(item.pelanggan.nama),
                                                receiptText = receipt,
                                                customerPhone = item.pelanggan.no_hp,
                                                data = Pair(item.pelanggan, unpaid),
                                                receiptBuilder = { profile ->
                                                    ToyaReceiptHelper.generateTagihanKasbon(item.pelanggan, unpaid, profile)
                                                }
                                            )
                                        )
                                    }
                                } else null,
                                onShareKasbon = if (!isSoftDeleted && item.pelanggan.sisa_kasbon > 0) {
                                    {
                                        val unpaid = unpaidKasbonMap[item.pelanggan.id].orEmpty().map { it.transaksi }
                                        val action: (DepotProfile) -> Unit = { activeProfile ->
                                            val receipt = ToyaReceiptHelper.generateTagihanKasbon(
                                                item.pelanggan,
                                                unpaid,
                                                activeProfile
                                            )
                                            ToyaReceiptHelper.shareReceiptText(
                                                context = context,
                                                text = receipt,
                                                phoneNumber = item.pelanggan.no_hp,
                                                depotName = activeProfile.effectiveDepotName()
                                            )
                                        }
                                        if (isOwner && !depotProfile.hasConfiguredDepotName()) {
                                            onRequireQuickFill(action)
                                        } else {
                                            action(depotProfile)
                                        }
                                    }
                                } else null,
                                isContacted = isContacted,
                                onMarkContacted = onMarkContacted,
                                onAddContactPhone = { onAddContactPhone(item.pelanggan) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        PelangganSemuaFilterSheet(
            initialQuickFilter = quickFilter,
            initialKurirId = effectiveKurirFilter,
            initialStatusMode = filterMode,
            initialSort = selectedSort,
            kurirList = kurirList,
            isKaryawan = isKaryawan,
            allCount = pelangganUiModels.size,
            activeCount = activeModels.size,
            deletedCount = deletedModels.size,
            onDismiss = { showFilterSheet = false },
            onApply = { newQuick, newKurir, newStatus, newSort ->
                quickFilterName = newQuick.name
                selectedKurirId = newKurir
                filterMode = newStatus
                selectedSortName = newSort.name
                showFilterSheet = false
            }
        )
    }
}
