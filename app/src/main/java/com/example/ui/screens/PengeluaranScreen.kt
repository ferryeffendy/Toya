package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Pengeluaran
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.PengeluaranDateGroupHeader
import com.example.ui.components.PengeluaranFormBottomSheet
import com.example.ui.components.PengeluaranItemCard
import com.example.ui.components.PengeluaranListToolbar
import com.example.ui.components.PengeluaranProportionCard
import com.example.ui.components.PengeluaranSummaryHeroCard
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaDateRangePickerDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaSearchBar
import com.example.ui.components.localizedExpenseCategoryLabel
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.components.toyaAmbientWaterGlow
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.ExpenseSortOrder
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper
import com.example.util.RupiahThousandsVisualTransformation
import com.example.util.SearchField
import com.example.util.SearchMatcher
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import java.util.Calendar

private const val ONE_DAY_MILLIS = 86_400_000L

@Composable
fun PengeluaranScreen(
    viewModel: ToyaViewModel,
    laporanViewModel: LaporanViewModel,
    pengeluaranList: List<Pengeluaran> = emptyList(),
    onBack: () -> Unit = { viewModel.navigateTo(ToyaScreen.DASHBOARD) },
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val vmList by laporanViewModel.scopedPengeluaran.collectAsStateWithLifecycle()
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    val displayList = if (pengeluaranList.isNotEmpty()) pengeluaranList else vmList

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("Semua") }
    var selectedDateFilter by remember { mutableStateOf(PengeluaranDateFilter.SEMUA) }
    var sortOrder by rememberSaveable { mutableStateOf(ExpenseSortOrder.TERBARU) }
    var customStartMillis by remember { mutableLongStateOf(FormatUtils.getStartOfMonth()) }
    var customEndMillis by remember { mutableLongStateOf(FormatUtils.getEndOfDay()) }
    var isProportionExpanded by rememberSaveable { mutableStateOf(false) }
    var isQuickAddExpanded by rememberSaveable { mutableStateOf(false) }
    var showFormSheet by remember { mutableStateOf(false) }
    var editingPengeluaran by remember { mutableStateOf<Pengeluaran?>(null) }
    var repeatingPengeluaran by remember { mutableStateOf<Pengeluaran?>(null) }
    var itemToDelete by remember { mutableStateOf<Pengeluaran?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    val openCustomDateRangePicker = {
        showDateRangePicker = true
    }

    val (startTime, endTime) = remember(selectedDateFilter, customStartMillis, customEndMillis) {
        val todayEnd = FormatUtils.getEndOfDay()
        when (selectedDateFilter) {
            PengeluaranDateFilter.SEMUA -> Pair(0L, todayEnd + ONE_DAY_MILLIS)
            PengeluaranDateFilter.HARI_INI -> Pair(FormatUtils.getStartOfDay(), todayEnd)
            PengeluaranDateFilter.MINGGU_INI -> Pair(FormatUtils.getStartOfWeek(), todayEnd)
            PengeluaranDateFilter.BULAN_INI -> Pair(FormatUtils.getStartOfMonth(), todayEnd)
            PengeluaranDateFilter.RENTANG -> Pair(customStartMillis, customEndMillis)
        }
    }

    val previousPeriodBounds = remember(selectedDateFilter, startTime, endTime) {
        when (selectedDateFilter) {
            PengeluaranDateFilter.SEMUA -> null
            PengeluaranDateFilter.HARI_INI -> Pair(startTime - ONE_DAY_MILLIS, startTime - 1L)
            PengeluaranDateFilter.MINGGU_INI -> Pair(startTime - 7L * ONE_DAY_MILLIS, startTime - 1L)
            PengeluaranDateFilter.BULAN_INI -> {
                val calStart = Calendar.getInstance().apply {
                    timeInMillis = startTime
                    add(Calendar.MONTH, -1)
                }
                Pair(calStart.timeInMillis, startTime - 1L)
            }
            PengeluaranDateFilter.RENTANG -> {
                val span = (endTime - startTime).coerceAtLeast(ONE_DAY_MILLIS)
                Pair(startTime - span - 1L, startTime - 1L)
            }
        }
    }

    val periodAndSearchFilteredList = remember(selectedDateFilter, startTime, endTime, searchQuery, displayList) {
        val dateFiltered = displayList.filter { item ->
            selectedDateFilter == PengeluaranDateFilter.SEMUA || item.tanggal in startTime..endTime
        }
        if (searchQuery.isBlank()) {
            dateFiltered
        } else {
            SearchMatcher.rankAndFilter(dateFiltered, searchQuery) { item ->
                val nominalFormatted = FormatUtils.formatRupiah(item.nominal)
                val nominalDigits = item.nominal.toLong().toString()
                val dateFull = FormatUtils.formatDateTime(item.tanggal)
                val dateShort = FormatUtils.formatDateShort(item.tanggal)
                listOf(
                    SearchField(item.nama_item, weight = 24, isPrimaryName = true),
                    SearchField(item.kategori, weight = 14),
                    SearchField(nominalFormatted, weight = 10),
                    SearchField(nominalDigits, weight = 10),
                    SearchField(dateFull, weight = 6),
                    SearchField(dateShort, weight = 6)
                )
            }
        }
    }

    val categoryCounts = remember(periodAndSearchFilteredList) {
        PengeluaranHelper.calculateCategoryCounts(periodAndSearchFilteredList)
    }

    val categoryShares = remember(periodAndSearchFilteredList) {
        PengeluaranHelper.calculateCategoryShares(periodAndSearchFilteredList)
    }

    val filteredList = remember(selectedCategoryFilter, periodAndSearchFilteredList) {
        if (selectedCategoryFilter == "Semua") {
            periodAndSearchFilteredList
        } else {
            periodAndSearchFilteredList.filter { item ->
                PengeluaranHelper.matchesCategoryFilter(item.kategori, selectedCategoryFilter)
            }
        }
    }

    val totalPengeluaran = remember(filteredList) { filteredList.sumOf { it.nominal } }

    val periodComparison = remember(
        previousPeriodBounds,
        selectedCategoryFilter,
        searchQuery,
        displayList,
        totalPengeluaran
    ) {
        val bounds = previousPeriodBounds
        if (bounds == null || searchQuery.isNotBlank()) {
            null
        } else {
            val prevTotal = displayList
                .asSequence()
                .filter { it.tanggal in bounds.first..bounds.second }
                .filter {
                    selectedCategoryFilter == "Semua" ||
                        PengeluaranHelper.matchesCategoryFilter(it.kategori, selectedCategoryFilter)
                }
                .sumOf { it.nominal }
            PengeluaranHelper.calculatePeriodComparison(
                currentTotal = totalPengeluaran,
                previousTotal = prevTotal
            )
        }
    }

    val comparisonPeriodLabel = when (selectedDateFilter) {
        PengeluaranDateFilter.SEMUA -> null
        PengeluaranDateFilter.HARI_INI -> stringResource(R.string.pengeluaran_hero_prev_yesterday)
        PengeluaranDateFilter.MINGGU_INI -> stringResource(R.string.pengeluaran_hero_prev_week)
        PengeluaranDateFilter.BULAN_INI -> stringResource(R.string.pengeluaran_hero_prev_month)
        PengeluaranDateFilter.RENTANG -> stringResource(R.string.pengeluaran_hero_prev_range)
    }

    val todayGroupLabel = stringResource(R.string.tx_filter_today)
    val yesterdayGroupLabel = stringResource(R.string.pengeluaran_group_yesterday)

    val groupedByDate = remember(filteredList, todayGroupLabel, yesterdayGroupLabel) {
        PengeluaranHelper.groupByDate(
            items = filteredList,
            todayLabel = todayGroupLabel,
            yesterdayLabel = yesterdayGroupLabel
        )
    }

    val sortedFlatItems = remember(filteredList, sortOrder) {
        PengeluaranHelper.sortItems(filteredList, sortOrder)
    }

    val isImeVisible = rememberIsImeVisible()

    var quickNamaItem by rememberSaveable { mutableStateOf("") }
    var quickKategori by rememberSaveable { mutableStateOf("Operasional") }
    var quickNominalStr by rememberSaveable { mutableStateOf("") }
    var quickErrorMessage by remember { mutableStateOf<String?>(null) }
    val thousandsTransformation = remember { RupiahThousandsVisualTransformation() }

    val submitQuickExpense = {
        val trimmed = quickNamaItem.trim().ifBlank { quickKategori }
        val nominal = quickNominalStr.toDoubleOrNull()
        if (nominal == null || nominal <= 0.0) {
            quickErrorMessage = context.getString(R.string.pengeluaran_error_invalid_nominal)
        } else {
            laporanViewModel.addPengeluaran(
                namaItem = trimmed,
                kategori = quickKategori,
                nominal = nominal,
                tanggal = System.currentTimeMillis()
            )
            quickNamaItem = ""
            quickNominalStr = ""
            quickErrorMessage = null
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val toyaColors = MaterialTheme.toyaColors
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .toyaAmbientWaterGlow()
            .testTag("pengeluaran_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isShortHeight = maxHeight < ToyaBreakpoint.shortHeightMax
        val isCompactHeader = isImeVisible || isShortHeight

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isCompactHeader) 6.dp else ToyaSpacing.pageTop, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeader) 2.dp else 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                        color = toyaColors.surfaceContainerLowest,
                        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = ToyaCardDefaults.elevation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ToyaSpacing.pageHorizontal)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 10.dp,
                                    vertical = if (isCompactHeader) 6.dp else 8.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeader) 4.dp else 6.dp)
                        ) {
                            ToyaSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = stringResource(R.string.pengeluaran_search_placeholder),
                                testTag = "input_search_pengeluaran",
                                resultCount = if (searchQuery.isNotBlank()) periodAndSearchFilteredList.size else null
                            )

                            AnimatedVisibility(
                                visible = !isImeVisible,
                                enter = fadeIn(tween(150)) + expandVertically(),
                                exit = fadeOut(tween(120)) + shrinkVertically()
                            ) {
                                PengeluaranDateFilterRow(
                                    selectedFilter = selectedDateFilter,
                                    customStartMillis = customStartMillis,
                                    customEndMillis = customEndMillis,
                                    onSelectFilter = { filter ->
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        if (filter == PengeluaranDateFilter.RENTANG) {
                                            openCustomDateRangePicker()
                                        } else {
                                            selectedDateFilter = filter
                                        }
                                    },
                                    onOpenCustomRangePicker = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        openCustomDateRangePicker()
                                    },
                                    onResetCustomRange = {
                                        selectedDateFilter = PengeluaranDateFilter.SEMUA
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isImeVisible,
                        enter = fadeIn(tween(150)) + expandVertically(),
                        exit = fadeOut(tween(120)) + shrinkVertically()
                    ) {
                        PengeluaranCategoryFilterRow(
                            selectedCategory = selectedCategoryFilter,
                            categoryCounts = categoryCounts,
                            onSelectCategory = { cat ->
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                selectedCategoryFilter = cat
                            }
                        )
                    }
                }

                SkeletonCrossfadeContainer(
                    isLoading = !isInitialDataLoaded && displayList.isEmpty(),
                    skeletonContent = {
                        ListCardSkeletonColumn(
                            itemCount = 5,
                            message = stringResource(R.string.skeleton_loading_pengeluaran)
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                        val periodSummaryLabel = when (selectedDateFilter) {
                            PengeluaranDateFilter.SEMUA -> stringResource(R.string.filter_all)
                            PengeluaranDateFilter.HARI_INI -> stringResource(R.string.tx_filter_today)
                            PengeluaranDateFilter.MINGGU_INI -> stringResource(R.string.laporan_period_weekly)
                            PengeluaranDateFilter.BULAN_INI -> stringResource(R.string.laporan_period_monthly)
                            PengeluaranDateFilter.RENTANG -> {
                                val s = FormatUtils.formatDateUi(customStartMillis)
                                val e = FormatUtils.formatDateUi(customEndMillis)
                                if (s == e) s else stringResource(R.string.pengeluaran_date_range_fmt, s, e)
                            }
                        }
                        val localizedSelectedCat = localizedExpenseCategoryLabel(selectedCategoryFilter)
                        val summaryTitle = if (searchQuery.isBlank()) {
                            stringResource(R.string.pengeluaran_summary_total, localizedSelectedCat, periodSummaryLabel)
                        } else {
                            stringResource(R.string.pengeluaran_summary_search, localizedSelectedCat, periodSummaryLabel)
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pengeluaran_grid"),
                            contentPadding = PaddingValues(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = ToyaSpacing.xs,
                                bottom = ToyaSpacing.listBottomWithFab
                            ),
                            horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                        ) {
                            // 1. Kartu Hero Ringkasan Pengeluaran (Pure Azure Wave + Trend Delta + KPI)
                            item(span = { GridItemSpan(maxLineSpan) }, key = "hero_summary") {
                                PengeluaranSummaryHeroCard(
                                    summaryTitle = summaryTitle,
                                    totalPengeluaran = totalPengeluaran,
                                    itemCount = filteredList.size,
                                    topCategoryShare = categoryShares.firstOrNull(),
                                    periodComparison = periodComparison,
                                    comparisonPeriodLabel = comparisonPeriodLabel
                                )
                            }

                            // 2. Form Catat Biaya Cepat (Ringkas + Pintasan Tutup Galon)
                            item(span = { GridItemSpan(maxLineSpan) }, key = "quick_expense_form") {
                                PengeluaranQuickAddCard(
                                    isQuickAddExpanded = isQuickAddExpanded,
                                    onToggleExpanded = { isQuickAddExpanded = !isQuickAddExpanded },
                                    onOpenFullForm = {
                                        editingPengeluaran = null
                                        repeatingPengeluaran = null
                                        showFormSheet = true
                                    },
                                    quickKategori = quickKategori,
                                    onSelectQuickKategori = { kat ->
                                        quickKategori = kat
                                        quickErrorMessage = null
                                    },
                                    quickNominalStr = quickNominalStr,
                                    onQuickNominalChange = { sanitized ->
                                        quickNominalStr = sanitized
                                        quickErrorMessage = null
                                    },
                                    quickNamaItem = quickNamaItem,
                                    onQuickNamaItemChange = {
                                        quickNamaItem = it
                                        quickErrorMessage = null
                                    },
                                    quickErrorMessage = quickErrorMessage,
                                    thousandsTransformation = thousandsTransformation,
                                    onSubmitQuickExpense = { submitQuickExpense() }
                                )
                            }

                            if (filteredList.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_state") {
                                    val isUnfilteredEmpty = searchQuery.isBlank() &&
                                        selectedCategoryFilter == "Semua" &&
                                        selectedDateFilter == PengeluaranDateFilter.SEMUA
                                    ToyaEmptyState(
                                        emptyType = ToyaEmptyType.LAPORAN,
                                        title = if (isUnfilteredEmpty) {
                                            stringResource(R.string.pengeluaran_empty_title)
                                        } else {
                                            stringResource(R.string.pengeluaran_empty_filtered_title)
                                        },
                                        primaryActionLabel = if (isUnfilteredEmpty) stringResource(R.string.pengeluaran_sheet_title) else null,
                                        primaryActionIcon = if (isUnfilteredEmpty) IconixtoIcons.Linear.Add else null,
                                        onPrimaryAction = if (isUnfilteredEmpty) {
                                            {
                                                editingPengeluaran = null
                                                repeatingPengeluaran = null
                                                showFormSheet = true
                                            }
                                        } else null,
                                        primaryActionTestTag = if (isUnfilteredEmpty) "btn_empty_add_pengeluaran" else null,
                                        secondaryActionLabel = if (!isUnfilteredEmpty) stringResource(R.string.laporan_filter_reset) else null,
                                        secondaryActionIcon = if (!isUnfilteredEmpty) IconixtoIcons.Linear.Clear else null,
                                        onSecondaryAction = if (!isUnfilteredEmpty) {
                                            {
                                                searchQuery = ""
                                                selectedCategoryFilter = "Semua"
                                                selectedDateFilter = PengeluaranDateFilter.SEMUA
                                                sortOrder = ExpenseSortOrder.TERBARU
                                                focusManager.clearFocus()
                                            }
                                        } else null,
                                        secondaryActionTestTag = if (!isUnfilteredEmpty) "btn_empty_reset_pengeluaran" else null,
                                        modifier = Modifier.padding(top = ToyaSpacing.sm)
                                    )
                                }
                            } else {
                                // 3. Toolbar Riwayat & Daftar Pengeluaran (tampil langsung di atas lipatan)
                                item(span = { GridItemSpan(maxLineSpan) }, key = "list_toolbar") {
                                    PengeluaranListToolbar(
                                        itemCount = filteredList.size,
                                        sortOrder = sortOrder,
                                        onCycleSortOrder = {
                                            sortOrder = when (sortOrder) {
                                                ExpenseSortOrder.TERBARU -> ExpenseSortOrder.NOMINAL_TERTINGGI
                                                ExpenseSortOrder.NOMINAL_TERTINGGI -> ExpenseSortOrder.NOMINAL_TERENDAH
                                                ExpenseSortOrder.NOMINAL_TERENDAH -> ExpenseSortOrder.TERBARU
                                            }
                                        }
                                    )
                                }

                                if (sortOrder == ExpenseSortOrder.TERBARU) {
                                    groupedByDate.forEach { group ->
                                        item(
                                            span = { GridItemSpan(maxLineSpan) },
                                            key = "header_${group.dayKey}",
                                            contentType = { "pengeluaran_date_header" }
                                        ) {
                                            PengeluaranDateGroupHeader(group = group)
                                        }

                                        items(
                                            items = group.items,
                                            key = { it.syncId },
                                            contentType = { "pengeluaran_item" }
                                        ) { item ->
                                            PengeluaranItemCard(
                                                item = item,
                                                searchQuery = searchQuery,
                                                onRepeat = {
                                                    editingPengeluaran = null
                                                    repeatingPengeluaran = item
                                                    showFormSheet = true
                                                },
                                                onEdit = {
                                                    repeatingPengeluaran = null
                                                    editingPengeluaran = item
                                                    showFormSheet = true
                                                },
                                                onDelete = { itemToDelete = item }
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = sortedFlatItems,
                                        key = { it.syncId },
                                        contentType = { "pengeluaran_item" }
                                    ) { item ->
                                        PengeluaranItemCard(
                                            item = item,
                                            searchQuery = searchQuery,
                                            onRepeat = {
                                                editingPengeluaran = null
                                                repeatingPengeluaran = item
                                                showFormSheet = true
                                            },
                                            onEdit = {
                                                repeatingPengeluaran = null
                                                editingPengeluaran = item
                                                showFormSheet = true
                                            },
                                            onDelete = { itemToDelete = item }
                                        )
                                    }
                                }
                            }

                            // 4. Kartu Proporsi Kategori (Stacked Bar + Top-3 Legend + Gradient Bars)
                            if (categoryShares.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "proportion_card") {
                                    PengeluaranProportionCard(
                                        shares = categoryShares,
                                        selectedCategory = selectedCategoryFilter,
                                        isExpanded = isProportionExpanded,
                                        onToggleExpanded = { isProportionExpanded = !isProportionExpanded },
                                        onSelectCategory = { tappedCat ->
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            selectedCategoryFilter = if (selectedCategoryFilter.equals(tappedCat, ignoreCase = true)) {
                                                "Semua"
                                            } else {
                                                tappedCat
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isImeVisible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(ToyaSpacing.pageHorizontal)
            ) {
                ToyaKeycapFab(
                    onClick = {
                        editingPengeluaran = null
                        repeatingPengeluaran = null
                        showFormSheet = true
                    },
                    icon = IconixtoIcons.Linear.Add,
                    contentDescription = stringResource(R.string.pengeluaran_sheet_title),
                    modifier = Modifier.testTag("tambah_pengeluaran_fab")
                )
            }
        }
    }

    if (showFormSheet) {
        PengeluaranFormBottomSheet(
            editingItem = editingPengeluaran,
            prefillItem = repeatingPengeluaran,
            onDismiss = {
                showFormSheet = false
                editingPengeluaran = null
                repeatingPengeluaran = null
            },
            onSaveNew = { nama, kategori, nominal, tanggal ->
                laporanViewModel.addPengeluaran(
                    namaItem = nama,
                    kategori = kategori,
                    nominal = nominal,
                    tanggal = tanggal
                )
            },
            onSaveEdit = { updatedItem ->
                laporanViewModel.updatePengeluaran(updatedItem)
            }
        )
    }

    if (showDateRangePicker) {
        ToyaDateRangePickerDialog(
            initialStartMillis = customStartMillis,
            initialEndMillis = customEndMillis,
            onRangeSelected = { pickedStart, pickedEnd ->
                customStartMillis = minOf(pickedStart, pickedEnd)
                customEndMillis = maxOf(pickedStart, pickedEnd)
                selectedDateFilter = PengeluaranDateFilter.RENTANG
                showDateRangePicker = false
            },
            onDismiss = { showDateRangePicker = false }
        )
    }

    itemToDelete?.let { item ->
        ToyaConfirmDialog(
            title = stringResource(R.string.pengeluaran_delete_title),
            message = stringResource(
                R.string.pengeluaran_delete_message,
                item.nama_item,
                FormatUtils.formatRupiah(item.nominal)
            ),
            confirmLabel = stringResource(R.string.pengeluaran_btn_delete),
            dismissLabel = stringResource(R.string.pengeluaran_btn_cancel),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Delete,
            confirmTestTag = "btn_confirm_delete_pengeluaran",
            dismissTestTag = "btn_cancel_delete_pengeluaran",
            onDismiss = { itemToDelete = null },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                laporanViewModel.deletePengeluaran(item)
                itemToDelete = null
            }
        )
    }
}
