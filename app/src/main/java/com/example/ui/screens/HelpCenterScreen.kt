package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ContactDeveloperBottomSheet
import com.example.ui.screens.help.HelpEmptySearchStateCard
import com.example.ui.screens.help.HelpFaqAccordionCard
import com.example.ui.screens.help.HelpGlossaryInlineGrid
import com.example.ui.screens.help.HelpGlossaryLauncherCard
import com.example.ui.screens.help.HelpGlossarySheet
import com.example.ui.screens.help.HelpHeroBannerCard
import com.example.ui.screens.help.HelpInteractiveTourSheet
import com.example.ui.screens.help.HelpOnboardingChecklistCard
import com.example.ui.screens.help.HelpPlaybookCard
import com.example.ui.screens.help.HelpPlaybookDetailSheet
import com.example.ui.screens.help.HelpSearchAndFilterBar
import com.example.ui.screens.help.HelpSectionHeader
import com.example.ui.screens.help.HelpSupportFooterCard
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.util.HelpCategory
import com.example.util.HelpCenterCatalog
import com.example.util.HelpLiveProgressSignals
import com.example.util.HelpPlaybook
import com.example.util.SupportCategory
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel

/**
 * Layar Pusat Bantuan & Panduan Pemula TOYA POS:
 * - Hero banner adaptif peran (Pemilik vs Kurir) dengan peluncur Tur Interaktif 1 Menit
 * - Ceklis "Langkah Sukses Hari Pertama" yang otomatis mendeteksi progres data depot
 * - Pencarian instan & filter kategori lintas Alur Kerja Cepat, Kamus Istilah RO/Keuangan, & FAQ
 * - Tautan langsung ke menu terkait serta kontak pengembang dengan info diagnostik
 */
@Composable
fun HelpCenterScreen(
    viewModel: ToyaViewModel,
    perawatanViewModel: PerawatanViewModel,
    isKaryawan: Boolean,
    isOfflineMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val summaryState by viewModel.dashboardSummaryUiState.collectAsStateWithLifecycle()
    val perawatanEvaluations by perawatanViewModel.allPerawatanEvaluations.collectAsStateWithLifecycle()
    val perawatanLogs by perawatanViewModel.allPerawatanLogs.collectAsStateWithLifecycle()
    val latestTdsPoint by perawatanViewModel.latestTdsPoint.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(HelpCategory.ALL) }
    var expandedFaqId by rememberSaveable { mutableStateOf<String?>(null) }

    var showInteractiveTourSheet by rememberSaveable { mutableStateOf(false) }
    var showGlossarySheet by rememberSaveable { mutableStateOf(false) }
    var selectedPlaybook by remember { mutableStateOf<HelpPlaybook?>(null) }
    var showContactDeveloperSheet by rememberSaveable { mutableStateOf(false) }
    var scrollToTopTrigger by remember { mutableIntStateOf(0) }

    val availableCategories = remember(isKaryawan) {
        HelpCenterCatalog.categoriesForRole(isKaryawan)
    }
    if (selectedCategory !in availableCategories) {
        selectedCategory = HelpCategory.ALL
    }

    val liveSignals = remember(
        depotProfile,
        summaryState,
        perawatanEvaluations,
        perawatanLogs,
        latestTdsPoint,
        appPreferences
    ) {
        val hasRoActivity = perawatanEvaluations.isNotEmpty() ||
            perawatanLogs.isNotEmpty() ||
            latestTdsPoint != null
        HelpLiveProgressSignals(
            hasConfiguredDepotName = depotProfile.hasConfiguredDepotName(),
            produkCount = summaryState.produkCount,
            pelangganCount = summaryState.activePelangganCount,
            transaksiCount = summaryState.activeTransaksiCount,
            kurirCount = summaryState.activeKurirCount,
            hasPerawatanOrTdsActivity = hasRoActivity,
            hasCustomPrinter = appPreferences.hasCustomPrinter(),
            hasCompletedTour = appPreferences.hasCompletedFirstRunTour
        )
    }

    val checklistSummary = remember(isKaryawan, liveSignals, appPreferences.completedHelpSteps) {
        HelpCenterCatalog.evaluateChecklist(
            isKaryawan = isKaryawan,
            signals = liveSignals,
            manualCompletedSteps = appPreferences.completedHelpSteps
        )
    }

    val textResolver: (Int) -> String = remember(context) {
        { resId -> context.getString(resId) }
    }

    val filteredPlaybooks = remember(isKaryawan, selectedCategory, searchQuery) {
        HelpCenterCatalog.filterPlaybooks(
            isKaryawan = isKaryawan,
            category = selectedCategory,
            query = searchQuery,
            textResolver = textResolver
        )
    }

    val filteredFaqs = remember(isKaryawan, selectedCategory, searchQuery) {
        HelpCenterCatalog.filterFaqs(
            isKaryawan = isKaryawan,
            category = selectedCategory,
            query = searchQuery,
            textResolver = textResolver
        )
    }

    val filteredGlossary = remember(searchQuery) {
        HelpCenterCatalog.filterGlossary(
            query = searchQuery,
            textResolver = textResolver
        )
    }

    val hasAnyFilterActive = searchQuery.isNotBlank() || selectedCategory != HelpCategory.ALL
    val isSearchEmptyResult = filteredPlaybooks.isEmpty() && filteredFaqs.isEmpty() &&
        (selectedCategory != HelpCategory.ALL || filteredGlossary.isEmpty())

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.scrollToItem(0)
            withFrameNanos { }
            listState.scrollToItem(0)
        }
    }

    val resetFiltersAndScrollTop: () -> Unit = {
        searchQuery = ""
        selectedCategory = HelpCategory.ALL
        scrollToTopTrigger++
    }

    val tourSlides = remember(isKaryawan) {
        HelpCenterCatalog.tourSlidesForRole(isKaryawan)
    }

    val heroBlock: @Composable () -> Unit = {
        HelpHeroBannerCard(
            isKaryawan = isKaryawan,
            hasCompletedTour = appPreferences.hasCompletedFirstRunTour,
            onStartTour = { showInteractiveTourSheet = true },
            onOpenGlossary = { showGlossarySheet = true }
        )
    }

    val checklistBlock: @Composable () -> Unit = {
        HelpOnboardingChecklistCard(
            isKaryawan = isKaryawan,
            summary = checklistSummary,
            onToggleStep = { stepId -> viewModel.toggleHelpChecklistStep(stepId) },
            onOpenTargetScreen = { target -> viewModel.navigateTo(target) }
        )
    }

    val searchBlock: @Composable () -> Unit = {
        HelpSearchAndFilterBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            categories = availableCategories,
            selectedCategory = selectedCategory,
            onSelectCategory = { selectedCategory = it }
        )
    }

    val glossarySectionBlock: @Composable () -> Unit = {
        if (searchQuery.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HelpSectionHeader(
                    title = stringResource(R.string.help_section_glossary)
                )
                HelpGlossaryInlineGrid(items = filteredGlossary)
            }
        } else {
            HelpGlossaryLauncherCard(
                termCount = HelpCenterCatalog.allGlossaryItems.size,
                onClick = { showGlossarySheet = true }
            )
        }
    }

    val footerBlock: @Composable () -> Unit = {
        HelpSupportFooterCard(
            onContactDeveloperClick = { showContactDeveloperSheet = true }
        )
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .testTag("help_center_screen")
    ) {
        val isTwoColumn = maxWidth >= ToyaBreakpoint.mediumMax
        if (isTwoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .padding(horizontal = ToyaSpacing.pageHorizontal)
                    .verticalScroll(rememberScrollState())
                    .padding(top = ToyaSpacing.pageTop, bottom = ToyaSpacing.listBottom)
                    .testTag("help_center_two_column"),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.lg),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.lg)
                ) {
                    heroBlock()
                    checklistBlock()
                    if (selectedCategory == HelpCategory.ALL && filteredGlossary.isNotEmpty()) {
                        glossarySectionBlock()
                    }
                }
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.lg)
                ) {
                    searchBlock()
                    if (isSearchEmptyResult) {
                        HelpEmptySearchStateCard(onResetFilter = resetFiltersAndScrollTop)
                    } else {
                        if (filteredPlaybooks.isNotEmpty()) {
                            HelpSectionHeader(
                                title = stringResource(R.string.help_section_playbooks)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                filteredPlaybooks.forEach { playbook ->
                                    HelpPlaybookCard(
                                        playbook = playbook,
                                        onClick = { selectedPlaybook = playbook }
                                    )
                                }
                            }
                        }
                        if (filteredFaqs.isNotEmpty()) {
                            HelpSectionHeader(
                                title = stringResource(R.string.help_section_faq)
                            )
                            HelpFaqAccordionCard(
                                faqs = filteredFaqs,
                                expandedFaqId = expandedFaqId,
                                onToggleFaq = { id ->
                                    expandedFaqId = if (expandedFaqId == id) null else id
                                }
                            )
                        }
                    }
                    footerBlock()
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.mediumMax)
                    .padding(horizontal = ToyaSpacing.pageHorizontal)
                    .testTag("help_center_list"),
                contentPadding = PaddingValues(top = ToyaSpacing.pageTop, bottom = ToyaSpacing.listBottom),
                verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
            ) {
                if (!hasAnyFilterActive) {
                    item(key = "help_hero", contentType = "hero") {
                        heroBlock()
                    }
                    item(key = "help_checklist", contentType = "checklist") {
                        checklistBlock()
                    }
                }

                item(key = "help_search_bar", contentType = "search") {
                    searchBlock()
                }

                if (isSearchEmptyResult) {
                    item(key = "help_empty_search", contentType = "empty") {
                        HelpEmptySearchStateCard(onResetFilter = resetFiltersAndScrollTop)
                    }
                } else {
                    if (filteredPlaybooks.isNotEmpty()) {
                        item(key = "help_playbooks_header", contentType = "header") {
                            HelpSectionHeader(
                                title = stringResource(R.string.help_section_playbooks)
                            )
                        }
                        items(
                            items = filteredPlaybooks,
                            key = { "pb_${it.id}" },
                            contentType = { "playbook" }
                        ) { playbook ->
                            HelpPlaybookCard(
                                playbook = playbook,
                                onClick = { selectedPlaybook = playbook }
                            )
                        }
                    }

                    if (filteredFaqs.isNotEmpty()) {
                        item(key = "help_faq_header", contentType = "header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            HelpSectionHeader(
                                title = stringResource(R.string.help_section_faq)
                            )
                        }
                        item(key = "help_faq_accordion", contentType = "faq") {
                            HelpFaqAccordionCard(
                                faqs = filteredFaqs,
                                expandedFaqId = expandedFaqId,
                                onToggleFaq = { id ->
                                    expandedFaqId = if (expandedFaqId == id) null else id
                                }
                            )
                        }
                    }

                    if (selectedCategory == HelpCategory.ALL && filteredGlossary.isNotEmpty()) {
                        item(key = "help_glossary_inline", contentType = "glossary") {
                            Spacer(modifier = Modifier.height(4.dp))
                            glossarySectionBlock()
                        }
                    }
                }

                item(key = "help_footer", contentType = "footer") {
                    Spacer(modifier = Modifier.height(4.dp))
                    footerBlock()
                }
            }
        }
    }

    if (showInteractiveTourSheet) {
        HelpInteractiveTourSheet(
            slides = tourSlides,
            onFinishTour = {
                viewModel.markFirstRunTourCompleted(true)
                if (isKaryawan) {
                    viewModel.markHelpChecklistStepDone(HelpCenterCatalog.STEP_STAFF_TOUR)
                }
                showInteractiveTourSheet = false
            },
            onDismiss = { showInteractiveTourSheet = false }
        )
    }

    selectedPlaybook?.let { activePlaybook ->
        val canOpenTarget = activePlaybook.targetScreen?.let { screen ->
            !isKaryawan || !screen.ownerOnly
        } ?: false
        HelpPlaybookDetailSheet(
            playbook = activePlaybook,
            canOpenTargetScreen = canOpenTarget,
            onOpenTargetScreen = { target: ToyaScreen ->
                viewModel.navigateTo(target)
            },
            onDismiss = { selectedPlaybook = null }
        )
    }

    if (showGlossarySheet) {
        HelpGlossarySheet(
            items = HelpCenterCatalog.allGlossaryItems,
            onDismiss = { showGlossarySheet = false }
        )
    }

    if (showContactDeveloperSheet) {
        ContactDeveloperBottomSheet(
            initialCategory = SupportCategory.HELP,
            depotProfile = depotProfile,
            isOfflineMode = isOfflineMode,
            syncState = syncState,
            onShowSnackbar = { msg -> viewModel.showSnackbar(msg) },
            onDismiss = { showContactDeveloperSheet = false }
        )
    }
}
