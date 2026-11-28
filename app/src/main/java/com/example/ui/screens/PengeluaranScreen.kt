package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Pengeluaran
import com.example.ui.components.HydroExpenseFlowIcon
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.PengeluaranCategoryIcon
import com.example.ui.components.PengeluaranDateGroupHeader
import com.example.ui.components.PengeluaranFormBottomSheet
import com.example.ui.components.PengeluaranItemCard
import com.example.ui.components.PengeluaranProportionCard
import com.example.ui.components.PengeluaranSummaryHeroCard
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaSearchBar
import com.example.ui.components.localizedExpenseCategoryLabel
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.components.resolvePengeluaranCategoryColor
import com.example.ui.components.resolvePengeluaranCategoryContainerColor
import com.example.ui.components.resolvePengeluaranCategoryOnContainerColor
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper
import com.example.util.PengeluaranThousandsFormatter
import com.example.util.RupiahThousandsVisualTransformation
import com.example.util.SearchField
import com.example.util.SearchMatcher
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import java.util.Calendar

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
    var customStartMillis by remember { mutableLongStateOf(FormatUtils.getStartOfMonth()) }
    var customEndMillis by remember { mutableLongStateOf(FormatUtils.getEndOfDay()) }
    var isProportionExpanded by rememberSaveable { mutableStateOf(false) }
    var isQuickAddExpanded by rememberSaveable { mutableStateOf(false) }
    var showFormSheet by remember { mutableStateOf(false) }
    var editingPengeluaran by remember { mutableStateOf<Pengeluaran?>(null) }
    var itemToDelete by remember { mutableStateOf<Pengeluaran?>(null) }

    var showDateRangePicker by remember { mutableStateOf(false) }

    val openCustomDateRangePicker = {
        showDateRangePicker = true
    }

    val (startTime, endTime) = remember(selectedDateFilter, customStartMillis, customEndMillis) {
        val todayEnd = FormatUtils.getEndOfDay()
        when (selectedDateFilter) {
            PengeluaranDateFilter.SEMUA -> Pair(0L, todayEnd + 86_400_000L)
            PengeluaranDateFilter.HARI_INI -> Pair(FormatUtils.getStartOfDay(), todayEnd)
            PengeluaranDateFilter.MINGGU_INI -> Pair(FormatUtils.getStartOfWeek(), todayEnd)
            PengeluaranDateFilter.BULAN_INI -> Pair(FormatUtils.getStartOfMonth(), todayEnd)
            PengeluaranDateFilter.RENTANG -> Pair(customStartMillis, customEndMillis)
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

    val todayGroupLabel = stringResource(R.string.tx_filter_today)
    val yesterdayGroupLabel = stringResource(R.string.pengeluaran_group_yesterday)

    val groupedByDate = remember(filteredList, todayGroupLabel, yesterdayGroupLabel) {
        PengeluaranHelper.groupByDate(
            items = filteredList,
            todayLabel = todayGroupLabel,
            yesterdayLabel = yesterdayGroupLabel
        )
    }

    val totalPengeluaran = remember(filteredList) { filteredList.sumOf { it.nominal } }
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pengeluaran_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToyaSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(R.string.pengeluaran_search_placeholder),
                            testTag = "input_search_pengeluaran",
                            resultCount = if (searchQuery.isNotBlank()) periodAndSearchFilteredList.size else null
                        )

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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(ToyaSpacing.sm)
                    ) {
                        // 1. Kartu Hero Ringkasan Pengeluaran (Putih Pure Azure + Gelombang Lembut)
                        item(span = { GridItemSpan(maxLineSpan) }, key = "hero_summary") {
                            PengeluaranSummaryHeroCard(
                                summaryTitle = summaryTitle,
                                totalPengeluaran = totalPengeluaran,
                                itemCount = filteredList.size,
                                topCategoryShare = categoryShares.firstOrNull()
                            )
                        }

                        // 2. Form Catat Biaya Cepat (Ringkas, Satu Tangan, Dapat Diciutkan)
                        item(span = { GridItemSpan(maxLineSpan) }, key = "quick_expense_form") {
                            Surface(
                                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                                color = toyaColors.surfaceContainerLowest,
                                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = ToyaCardDefaults.elevation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_quick_add_pengeluaran")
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
                                                containerColor = toyaColors.pastelBlueCard,
                                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                                size = 34.dp,
                                                cornerRadius = ToyaRadius.sm
                                            ) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.Edit,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.pengeluaran_quick_add_title),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!isQuickAddExpanded) {
                                                    Text(
                                                        text = stringResource(R.string.pengeluaran_quick_add_collapsed_hint),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = ToyaSize.touchTarget)
                                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                                    .clickable(role = Role.Button) {
                                                        editingPengeluaran = null
                                                        showFormSheet = true
                                                    }
                                                    .testTag("btn_pengeluaran_open_full_form"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                                    color = toyaColors.pastelBlueCard,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = IconixtoIcons.Linear.Add,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.pengeluaran_quick_add_full_form_label),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { isQuickAddExpanded = !isQuickAddExpanded },
                                                modifier = Modifier
                                                    .size(ToyaSize.touchTarget)
                                                    .testTag("btn_toggle_quick_add_pengeluaran")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(toyaColors.surfaceContainerLow),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isQuickAddExpanded) {
                                                            IconixtoIcons.Linear.KeyboardArrowUp
                                                        } else {
                                                            IconixtoIcons.Linear.KeyboardArrowDown
                                                        },
                                                        contentDescription = stringResource(
                                                            if (isQuickAddExpanded) {
                                                                R.string.pengeluaran_quick_add_collapse_cd
                                                            } else {
                                                                R.string.pengeluaran_quick_add_expand_cd
                                                            }
                                                        ),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = isQuickAddExpanded,
                                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Pilihan Kategori Cepat (1 Ketuk)
                                            LazyRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                items(PengeluaranHelper.CANONICAL_CATEGORIES, key = { it }) { kat ->
                                                    val isSelected = quickKategori.equals(kat, ignoreCase = true)
                                                    val katColor = resolvePengeluaranCategoryColor(kat)
                                                    val katContainer = resolvePengeluaranCategoryContainerColor(kat)
                                                    val katOnContainer = resolvePengeluaranCategoryOnContainerColor(kat)
                                                    Box(
                                                        modifier = Modifier
                                                            .heightIn(min = ToyaSize.touchTarget)
                                                            .clip(RoundedCornerShape(ToyaRadius.pill))
                                                            .semantics {
                                                                selected = isSelected
                                                            }
                                                            .clickable(role = Role.RadioButton) {
                                                                quickKategori = kat
                                                                quickErrorMessage = null
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                                            color = if (isSelected) {
                                                                katContainer
                                                            } else {
                                                                toyaColors.surfaceContainerLow
                                                            },
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (isSelected) {
                                                                    katColor.copy(alpha = 0.45f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.outlineVariant
                                                                }
                                                            ),
                                                            modifier = Modifier.heightIn(min = 34.dp)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                            ) {
                                                                PengeluaranCategoryIcon(
                                                                    kategori = kat,
                                                                    tint = if (isSelected) katOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(5.dp))
                                                                Text(
                                                                    text = localizedExpenseCategoryLabel(kat),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                    color = if (isSelected) katOnContainer else MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Baris Input Nominal + Catatan Singkat + Tombol Simpan (Adaptif layar sempit / font besar)
                                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                                val stackQuickInputs = maxWidth < 360.dp || LocalDensity.current.fontScale >= 1.15f
                                                val nominalField: @Composable (Modifier) -> Unit = { fieldMod ->
                                                    OutlinedTextField(
                                                        value = quickNominalStr,
                                                        onValueChange = { raw ->
                                                            quickNominalStr = PengeluaranThousandsFormatter.sanitizeDigitInput(raw)
                                                            quickErrorMessage = null
                                                        },
                                                        placeholder = {
                                                            Text(
                                                                text = stringResource(R.string.pengeluaran_quick_add_nominal_hint),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        visualTransformation = thousandsTransformation,
                                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                            fontFamily = ToyaNumericFontFamily,
                                                            fontFeatureSettings = "tnum",
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        ),
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Number,
                                                            imeAction = ImeAction.Next
                                                        ),
                                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                                        colors = ToyaFieldDefaults.softOutlinedColors(
                                                            focusedContainerColor = toyaColors.surfaceContainerLowest,
                                                            unfocusedContainerColor = toyaColors.surfaceContainerLow,
                                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = fieldMod.testTag("input_quick_nominal_pengeluaran")
                                                    )
                                                }
                                                val noteField: @Composable (Modifier) -> Unit = { fieldMod ->
                                                    OutlinedTextField(
                                                        value = quickNamaItem,
                                                        onValueChange = {
                                                            quickNamaItem = it
                                                            quickErrorMessage = null
                                                        },
                                                        placeholder = {
                                                            Text(
                                                                text = stringResource(R.string.pengeluaran_quick_add_note_hint),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        ),
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(
                                                            imeAction = ImeAction.Done
                                                        ),
                                                        keyboardActions = KeyboardActions(
                                                            onDone = { submitQuickExpense() }
                                                        ),
                                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                                        colors = ToyaFieldDefaults.softOutlinedColors(
                                                            focusedContainerColor = toyaColors.surfaceContainerLowest,
                                                            unfocusedContainerColor = toyaColors.surfaceContainerLow,
                                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = fieldMod.testTag("input_quick_note_pengeluaran")
                                                    )
                                                }
                                                val saveButton: @Composable () -> Unit = {
                                                    Button(
                                                        onClick = { submitQuickExpense() },
                                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = ToyaSize.touchTarget)
                                                            .testTag("btn_quick_save_pengeluaran")
                                                    ) {
                                                        Icon(
                                                            imageVector = IconixtoIcons.Linear.Check,
                                                            contentDescription = stringResource(R.string.action_save),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }

                                                if (stackQuickInputs) {
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            nominalField(Modifier.weight(1f))
                                                            saveButton()
                                                        }
                                                        noteField(Modifier.fillMaxWidth())
                                                    }
                                                } else {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        nominalField(Modifier.weight(0.95f))
                                                        noteField(Modifier.weight(1.1f))
                                                        saveButton()
                                                    }
                                                }
                                            }

                                            if (quickErrorMessage != null) {
                                                Text(
                                                    text = quickErrorMessage.orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = toyaColors.danger
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Kartu Proporsi Kategori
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

                        if (groupedByDate.isEmpty()) {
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
                                    subtitle = if (isUnfilteredEmpty) {
                                        stringResource(R.string.pengeluaran_empty_subtitle)
                                    } else {
                                        stringResource(R.string.pengeluaran_empty_filtered_subtitle)
                                    },
                                    primaryActionLabel = if (isUnfilteredEmpty) stringResource(R.string.pengeluaran_sheet_title) else null,
                                    primaryActionIcon = if (isUnfilteredEmpty) IconixtoIcons.Linear.Add else null,
                                    onPrimaryAction = if (isUnfilteredEmpty) {
                                        {
                                            editingPengeluaran = null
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
                                            focusManager.clearFocus()
                                        }
                                    } else null,
                                    secondaryActionTestTag = if (!isUnfilteredEmpty) "btn_empty_reset_pengeluaran" else null,
                                    modifier = Modifier.padding(top = ToyaSpacing.sm)
                                )
                            }
                        } else {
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
                                        onEdit = {
                                            editingPengeluaran = item
                                            showFormSheet = true
                                        },
                                        onDelete = { itemToDelete = item }
                                    )
                                }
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
                    showFormSheet = true
                },
                icon = IconixtoIcons.Linear.Add,
                contentDescription = stringResource(R.string.pengeluaran_sheet_title),
                modifier = Modifier.testTag("tambah_pengeluaran_fab")
            )
        }
    }

    if (showFormSheet) {
        PengeluaranFormBottomSheet(
            editingItem = editingPengeluaran,
            onDismiss = {
                showFormSheet = false
                editingPengeluaran = null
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
        com.example.ui.components.ToyaDateRangePickerDialog(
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

private enum class PengeluaranDateFilter(@androidx.annotation.StringRes val labelRes: Int) {
    SEMUA(R.string.filter_all),
    HARI_INI(R.string.tx_filter_today),
    MINGGU_INI(R.string.laporan_period_weekly),
    BULAN_INI(R.string.crm_ranking_period_bulan_ini),
    RENTANG(R.string.pengeluaran_filter_custom)
}

@Composable
private fun PengeluaranDateFilterRow(
    selectedFilter: PengeluaranDateFilter,
    customStartMillis: Long,
    customEndMillis: Long,
    onSelectFilter: (PengeluaranDateFilter) -> Unit,
    onOpenCustomRangePicker: () -> Unit,
    onResetCustomRange: () -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelMedium
    val toyaColors = MaterialTheme.toyaColors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = maxWidth
            val availableWidthPx = with(density) { availableWidth.toPx() }
            val gap = when {
                availableWidth < 340.dp -> 3.dp
                availableWidth < 400.dp -> 5.dp
                else -> 6.dp
            }
            val innerHorizontal = when {
                availableWidth < 340.dp -> 4.dp
                availableWidth < 400.dp -> 6.dp
                else -> 8.dp
            }
            val baseFontSize = 12.sp
            val weights = remember {
                PengeluaranDateFilter.entries.map { option ->
                    when (option) {
                        PengeluaranDateFilter.SEMUA -> 0.88f
                        PengeluaranDateFilter.HARI_INI -> 0.96f
                        PengeluaranDateFilter.MINGGU_INI -> 1.14f
                        PengeluaranDateFilter.BULAN_INI -> 1.04f
                        PengeluaranDateFilter.RENTANG -> 1.15f
                    }
                }
            }
            val totalWeight = remember { weights.sum() }
            val totalGapsPx = with(density) { gap.toPx() * (PengeluaranDateFilter.entries.size - 1) }
            val usableTrackPx = (availableWidthPx - totalGapsPx).coerceAtLeast(0f)
            val innerPadPx = with(density) { (innerHorizontal * 2).toPx() }
            val iconExtraPx = with(density) {
                (if (availableWidth < 360.dp) 12.dp else 13.dp).toPx() + 3.dp.toPx()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PengeluaranDateFilter.entries.forEachIndexed { idx, option ->
                    val isSelected = selectedFilter == option
                    val itemWeight = weights[idx]
                    val labelText = stringResource(option.labelRes)

                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            toyaColors.surfaceContainerLow
                        },
                        animationSpec = tween(160),
                        label = "exp_date_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(160),
                        label = "exp_date_fg"
                    )

                    val slotWidthPx = usableTrackPx * (itemWeight / totalWeight)
                    val decorPx = innerPadPx + if (option == PengeluaranDateFilter.RENTANG) iconExtraPx else 0f
                    val labelBudgetPx = (slotWidthPx - decorPx).toInt().coerceAtLeast(0)
                    val initialFont = baseFontSize.value.coerceAtLeast(12f).sp
                    val labelFontSize = remember(labelText, labelBudgetPx, initialFont, baseLabelStyle) {
                        if (labelBudgetPx <= 0) {
                            initialFont
                        } else {
                            var candidate = initialFont.value
                            var step = 0
                            while (candidate > 12f && step < 4) {
                                val measured = textMeasurer.measure(
                                    text = labelText,
                                    style = baseLabelStyle.copy(
                                        fontSize = candidate.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    constraints = Constraints(maxWidth = Int.MAX_VALUE)
                                )
                                if (measured.size.width <= labelBudgetPx) break
                                candidate = (candidate - 0.5f).coerceAtLeast(12f)
                                step++
                            }
                            candidate.sp
                        }
                    }

                    val shape = RoundedCornerShape(ToyaRadius.pill)
                    Box(
                        modifier = Modifier
                            .weight(itemWeight)
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(shape)
                            .semantics {
                                this.selected = isSelected
                            }
                            .clickable(role = Role.RadioButton) { onSelectFilter(option) }
                            .testTag("filter_date_${option.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = shape,
                            color = containerColor,
                            border = if (isSelected) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = innerHorizontal, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (option == PengeluaranDateFilter.RENTANG) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.DateRange,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(if (availableWidth < 360.dp) 12.dp else 13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = labelText,
                                    style = baseLabelStyle.copy(
                                        fontSize = labelFontSize,
                                        lineHeight = (labelFontSize.value + 2f).sp
                                    ),
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedFilter == PengeluaranDateFilter.RENTANG) {
            val startStr = FormatUtils.formatDateUi(customStartMillis)
            val endStr = FormatUtils.formatDateUi(customEndMillis)
            val rangeLabel = if (startStr == endStr) startStr else stringResource(R.string.pengeluaran_date_range_fmt, startStr, endStr)

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.pastelBlueCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.lg))
                    .clickable(role = Role.Button) { onOpenCustomRangePicker() }
                    .testTag("banner_pengeluaran_custom_range")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pengeluaran_range_banner, rangeLabel),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onPastelCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .clickable(role = Role.Button) { onResetCustomRange() }
                            .testTag("btn_pengeluaran_reset_custom_range"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Clear,
                                    contentDescription = stringResource(R.string.pengeluaran_reset_date_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.action_reset),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PengeluaranCategoryFilterRow(
    selectedCategory: String,
    categoryCounts: Map<String, Int>,
    onSelectCategory: (String) -> Unit
) {
    val filterCategories = remember { listOf("Semua") + PengeluaranHelper.CANONICAL_CATEGORIES }

    @Composable
    fun resolveCategoryAccent(category: String): Color {
        return if (category.equals("Semua", ignoreCase = true)) {
            MaterialTheme.colorScheme.primary
        } else {
            resolvePengeluaranCategoryColor(category)
        }
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pengeluaran_category_filter_row"),
        contentPadding = PaddingValues(horizontal = ToyaSpacing.pageHorizontal),
        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(filterCategories, key = { it }) { cat ->
            val isSelected = selectedCategory == cat
            val count = categoryCounts[cat] ?: 0
            val accentColor = resolveCategoryAccent(cat)
            val isAll = cat == "Semua"
            val catContainer = if (isAll) MaterialTheme.colorScheme.primary else resolvePengeluaranCategoryContainerColor(cat)
            val catOnContainer = if (isAll) MaterialTheme.colorScheme.onPrimary else resolvePengeluaranCategoryOnContainerColor(cat)

            val toyaColors = MaterialTheme.toyaColors
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) catContainer else toyaColors.surfaceContainerLow,
                animationSpec = tween(160),
                label = "cat_pill_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) catOnContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(160),
                label = "cat_pill_fg"
            )

            val shape = RoundedCornerShape(ToyaRadius.pill)
            val pillTag = remember(cat) {
                "filter_category_" + cat.lowercase()
                    .replace("&", "")
                    .trim()
                    .replace(Regex("\\s+"), "_")
            }

            Box(
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(shape)
                    .semantics {
                        this.selected = isSelected
                    }
                    .clickable(role = Role.RadioButton) { onSelectCategory(cat) }
                    .testTag(pillTag),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = shape,
                    color = if (isSelected) containerColor else toyaColors.surfaceContainerLowest,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected && isAll -> MaterialTheme.colorScheme.primary
                            isSelected -> accentColor.copy(alpha = 0.36f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAll) {
                            HydroExpenseFlowIcon(
                                tint = contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            PengeluaranCategoryIcon(
                                kategori = cat,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = localizedExpenseCategoryLabel(cat),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (count > 0) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = when {
                                    isSelected && isAll -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                    isSelected -> accentColor.copy(alpha = 0.2f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                                }
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
