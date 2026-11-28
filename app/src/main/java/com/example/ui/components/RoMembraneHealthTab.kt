package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.ui.components.ro.RoBaselineComparisonSection
import com.example.ui.components.ro.RoHealthStatusBanner
import com.example.ui.components.ro.RoOperatingInputCard
import com.example.ui.components.ro.RoThresholdGuideCard
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.viewmodel.RoMembraneUiState

/**
 * Panel Cek Kesehatan Membran RO (Orchestrator Ramping dengan Wizard 3 Langkah pada layar kompak):
 * - Langkah 1 (Membran): Pencarian katalog, datasheet, dan ukuran membran
 * - Langkah 2 (Ukur): Input TDS air baku/jadi, tekanan pompa, suhu, GPD & debit aktual
 * - Langkah 3 (Hasil): Kartu diagnosis, simpan riwayat, tautan CIP & panduan ambang batas
 * Pada layar lebar/tablet (>= 600dp), tetap menampilkan tata letak 2 kolom berdampingan.
 */
@Composable
fun RoMembraneHealthTab(
    state: RoMembraneUiState,
    latestMembraneCheckLog: PerawatanLog?,
    onTdsBakuChange: (String) -> Unit,
    onTdsJadiChange: (String) -> Unit,
    onSelectCategory: (RoMembraneCategory) -> Unit,
    @Suppress("UNUSED_PARAMETER") onParallelCountChange: (Int) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onTogglePreset: (RoMembranePreset) -> Unit = {},
    onBrandQueryChange: (String) -> Unit = {},
    onSelectBrand: (String) -> Unit = {},
    onTypeQueryChange: (String) -> Unit = {},
    onSelectModelSpec: (RoMembraneInternetSpec) -> Unit = {},
    onGpdChange: (String) -> Unit,
    onActualFlowChange: (String) -> Unit,
    onOperatingPsiChange: (String) -> Unit = {},
    onFeedTempChange: (String) -> Unit = {},
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onSaveToHistory: (namaPerawatan: String, statusLabel: String, diagnosisText: String, linkToSchedule: Boolean) -> Unit,
    onOpenCipFromDiagnosis: (RoMembraneResult) -> Unit,
    onCopiedResult: () -> Unit,
    onResetGpdToSpec: () -> Unit = {},
    onSaveCustomSpec: (RoMembraneInternetSpec) -> Unit = {},
    onDeleteCustomSpec: (String) -> Unit = {},
    onToggleCompareSpec: (String) -> Unit = {},
    onClearCompareSpecs: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    linkedCekTdsSchedule: PerawatanItem? = null,
    modifier: Modifier = Modifier
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var previousResult by remember { mutableStateOf(state.result) }
    var showThresholdGuide by remember { mutableStateOf(false) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var catalogStartInComparison by remember { mutableStateOf(false) }
    var showCustomSpecSheet by remember { mutableStateOf(false) }
    var customEditorInitialSpec by remember { mutableStateOf<RoMembraneInternetSpec?>(null) }
    var customEditorPrefillBrand by remember { mutableStateOf("") }
    var customEditorPrefillModel by remember { mutableStateOf("") }
    var customEditorPrefillGpd by remember { mutableStateOf("") }

    val hasMeasureError = state.tdsBakuError != null ||
        state.tdsJadiError != null ||
        state.gpdError != null ||
        state.flowAktualError != null ||
        state.operatingPsiError != null ||
        state.feedTempError != null

    // Pindah otomatis ke langkah Hasil saat diagnosis baru selesai dihitung
    LaunchedEffect(state.result) {
        if (state.result != null && state.result != previousResult) {
            currentStep = 2
        }
        previousResult = state.result
    }

    // Kembali otomatis ke langkah Ukur bila ada kesalahan validasi input
    LaunchedEffect(hasMeasureError) {
        if (hasMeasureError) {
            currentStep = 1
        }
    }

    val openCustomEditor: (RoMembraneInternetSpec?, String, String, String) -> Unit =
        { initial, brandPrefill, modelPrefill, gpdPrefill ->
            customEditorInitialSpec = initial
            customEditorPrefillBrand = brandPrefill
            customEditorPrefillModel = modelPrefill
            customEditorPrefillGpd = gpdPrefill
            showCustomSpecSheet = true
        }

    val openCatalog: (Boolean) -> Unit = { startCompare ->
        catalogStartInComparison = startCompare
        showCatalogSheet = true
    }

    val specCopiedMsg = stringResource(R.string.ro_calc_spec_copied_snackbar)
    val compareCopiedMsg = stringResource(R.string.ro_calc_spec_comparison_copied_snackbar)

    val wizardSteps = listOf(
        PerawatanWizardStepSpec(
            label = stringResource(R.string.ro_wizard_step_1),
            isCompleted = currentStep > 0 || state.activeSpec != null,
            testTag = "step_ro_wizard_0"
        ),
        PerawatanWizardStepSpec(
            label = stringResource(R.string.ro_wizard_step_2),
            isCompleted = state.result != null,
            hasError = hasMeasureError,
            testTag = "step_ro_wizard_1"
        ),
        PerawatanWizardStepSpec(
            label = stringResource(R.string.ro_wizard_step_3),
            isCompleted = state.result != null && currentStep == 2,
            testTag = "step_ro_wizard_2"
        )
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= ToyaBreakpoint.compactMax

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ToyaSpacing.pageHorizontal,
                end = ToyaSpacing.pageHorizontal,
                top = ToyaSpacing.sm,
                bottom = ToyaSpacing.listBottom
            ),
            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.md)
        ) {
            item(key = "ro_health_status_banner") {
                RoHealthStatusBanner(
                    result = state.result,
                    latestMembraneCheckLog = latestMembraneCheckLog
                )
            }

            if (isWide) {
                item(key = "ro_wide_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RoBaselineComparisonSection(
                                brandQuery = state.brandQuery,
                                typeQuery = state.typeQuery,
                                tdsBakuInput = state.tdsBakuInput,
                                gpdPerUnitInput = state.gpdPerUnitInput,
                                selectedCategory = state.selectedCategory,
                                activeSpec = state.activeSpec,
                                cachedSpecs = state.cachedSpecs,
                                compareSpecIds = state.compareSpecIds,
                                onBrandQueryChange = onBrandQueryChange,
                                onSelectBrand = onSelectBrand,
                                onTypeQueryChange = onTypeQueryChange,
                                onSelectModelSpec = onSelectModelSpec,
                                onSelectCategory = onSelectCategory,
                                onOpenCatalog = openCatalog,
                                onOpenCustomEditor = openCustomEditor,
                                onToggleCompareSpec = onToggleCompareSpec,
                                onCopiedSpec = { onShowMessage(specCopiedMsg) }
                            )

                            RoOperatingInputCard(
                                tdsBakuInput = state.tdsBakuInput,
                                tdsJadiInput = state.tdsJadiInput,
                                gpdPerUnitInput = state.gpdPerUnitInput,
                                actualFlowLpmInput = state.actualFlowLpmInput,
                                operatingPsiInput = state.operatingPsiInput,
                                feedTempCelsiusInput = state.feedTempCelsiusInput,
                                activeSpec = state.activeSpec,
                                isGpdOverriddenFromSpec = state.isGpdOverriddenFromSpec,
                                tdsBakuError = state.tdsBakuError,
                                tdsJadiError = state.tdsJadiError,
                                gpdError = state.gpdError,
                                flowAktualError = state.flowAktualError,
                                operatingPsiError = state.operatingPsiError,
                                feedTempError = state.feedTempError,
                                onTdsBakuChange = onTdsBakuChange,
                                onTdsJadiChange = onTdsJadiChange,
                                onGpdChange = onGpdChange,
                                onResetGpdToSpec = onResetGpdToSpec,
                                onActualFlowChange = onActualFlowChange,
                                onOperatingPsiChange = onOperatingPsiChange,
                                onFeedTempChange = onFeedTempChange,
                                onOpenCustomEditorFromDrift = { activeSpec, parsedGpdInt ->
                                    openCustomEditor(
                                        activeSpec.copy(gpdPerUnit = parsedGpdInt),
                                        activeSpec.brand,
                                        activeSpec.modelCode,
                                        parsedGpdInt.toString()
                                    )
                                },
                                onCalculate = onCalculate,
                                onReset = onReset
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedVisibility(
                                visible = state.result != null,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                state.result?.let { res ->
                                    RoMembraneResultCard(
                                        result = res,
                                        isSavedToHistory = state.isSavedToHistory,
                                        linkedCekTdsSchedule = linkedCekTdsSchedule,
                                        onSaveToHistory = onSaveToHistory,
                                        onOpenCip = onOpenCipFromDiagnosis,
                                        onCopiedResult = onCopiedResult
                                    )
                                }
                            }
                            RoThresholdGuideCard(
                                expanded = showThresholdGuide,
                                onToggle = { showThresholdGuide = !showThresholdGuide }
                            )
                        }
                    }
                }
            } else {
                item(key = "ro_wizard_stepper") {
                    PerawatanWizardStepperBar(
                        steps = wizardSteps,
                        currentStep = currentStep,
                        onSelectStep = { currentStep = it }
                    )
                }

                item(key = "ro_wizard_body") {
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "ro_wizard_step_content"
                    ) { step ->
                        when (step) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    RoBaselineComparisonSection(
                                        brandQuery = state.brandQuery,
                                        typeQuery = state.typeQuery,
                                        tdsBakuInput = state.tdsBakuInput,
                                        gpdPerUnitInput = state.gpdPerUnitInput,
                                        selectedCategory = state.selectedCategory,
                                        activeSpec = state.activeSpec,
                                        cachedSpecs = state.cachedSpecs,
                                        compareSpecIds = state.compareSpecIds,
                                        onBrandQueryChange = onBrandQueryChange,
                                        onSelectBrand = onSelectBrand,
                                        onTypeQueryChange = onTypeQueryChange,
                                        onSelectModelSpec = onSelectModelSpec,
                                        onSelectCategory = onSelectCategory,
                                        onOpenCatalog = openCatalog,
                                        onOpenCustomEditor = openCustomEditor,
                                        onToggleCompareSpec = onToggleCompareSpec,
                                        onCopiedSpec = { onShowMessage(specCopiedMsg) }
                                    )
                                    PerawatanWizardNavFooter(
                                        showBack = false,
                                        onBack = {},
                                        nextLabel = stringResource(R.string.ro_wizard_next_to_measure),
                                        onNext = { currentStep = 1 },
                                        nextTestTag = "btn_ro_wizard_next_measure"
                                    )
                                }
                            }

                            1 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val activeName = state.activeSpec?.let { "${it.brand} ${it.modelCode}" }
                                        ?: state.brandQuery.ifBlank { state.typeQuery }
                                            .ifBlank { stringResource(R.string.ro_wizard_step_1) }
                                    val gpdDisplay = state.gpdPerUnitInput.ifBlank {
                                        state.activeSpec?.gpdPerUnit?.toString() ?: "-"
                                    }
                                    RoActiveSpecCompactChip(
                                        summaryText = stringResource(
                                            R.string.ro_wizard_active_spec_chip,
                                            activeName,
                                            gpdDisplay
                                        ),
                                        onChangeClick = { currentStep = 0 }
                                    )
                                    RoOperatingInputCard(
                                        tdsBakuInput = state.tdsBakuInput,
                                        tdsJadiInput = state.tdsJadiInput,
                                        gpdPerUnitInput = state.gpdPerUnitInput,
                                        actualFlowLpmInput = state.actualFlowLpmInput,
                                        operatingPsiInput = state.operatingPsiInput,
                                        feedTempCelsiusInput = state.feedTempCelsiusInput,
                                        activeSpec = state.activeSpec,
                                        isGpdOverriddenFromSpec = state.isGpdOverriddenFromSpec,
                                        tdsBakuError = state.tdsBakuError,
                                        tdsJadiError = state.tdsJadiError,
                                        gpdError = state.gpdError,
                                        flowAktualError = state.flowAktualError,
                                        operatingPsiError = state.operatingPsiError,
                                        feedTempError = state.feedTempError,
                                        onTdsBakuChange = onTdsBakuChange,
                                        onTdsJadiChange = onTdsJadiChange,
                                        onGpdChange = onGpdChange,
                                        onResetGpdToSpec = onResetGpdToSpec,
                                        onActualFlowChange = onActualFlowChange,
                                        onOperatingPsiChange = onOperatingPsiChange,
                                        onFeedTempChange = onFeedTempChange,
                                        onOpenCustomEditorFromDrift = { activeSpec, parsedGpdInt ->
                                            openCustomEditor(
                                                activeSpec.copy(gpdPerUnit = parsedGpdInt),
                                                activeSpec.brand,
                                                activeSpec.modelCode,
                                                parsedGpdInt.toString()
                                            )
                                        },
                                        onCalculate = onCalculate,
                                        onReset = onReset
                                    )
                                    PerawatanWizardNavFooter(
                                        showBack = true,
                                        onBack = { currentStep = 0 },
                                        backTestTag = "btn_ro_wizard_back_membrane"
                                    )
                                }
                            }

                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val result = state.result
                                    if (result != null) {
                                        RoMembraneResultCard(
                                            result = result,
                                            isSavedToHistory = state.isSavedToHistory,
                                            linkedCekTdsSchedule = linkedCekTdsSchedule,
                                            onSaveToHistory = onSaveToHistory,
                                            onOpenCip = onOpenCipFromDiagnosis,
                                            onCopiedResult = onCopiedResult
                                        )
                                        RoThresholdGuideCard(
                                            expanded = showThresholdGuide,
                                            onToggle = { showThresholdGuide = !showThresholdGuide }
                                        )
                                        PerawatanWizardNavFooter(
                                            showBack = true,
                                            onBack = { currentStep = 1 },
                                            backTestTag = "btn_ro_wizard_back_measure"
                                        )
                                    } else {
                                        PerawatanWizardEmptyResultCard(
                                            title = stringResource(R.string.ro_wizard_empty_result_title),
                                            subtitle = stringResource(R.string.ro_wizard_empty_result_subtitle),
                                            ctaLabel = stringResource(R.string.ro_wizard_empty_result_cta),
                                            onCtaClick = { currentStep = 1 },
                                            testTag = "card_ro_wizard_empty_result"
                                        )
                                        RoThresholdGuideCard(
                                            expanded = showThresholdGuide,
                                            onToggle = { showThresholdGuide = !showThresholdGuide }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCatalogSheet) {
        RoMembraneCatalogSheet(
            activeSpecId = state.activeSpec?.id,
            cachedSpecs = state.cachedSpecs,
            compareSpecIds = state.compareSpecIds,
            initialCategoryFilter = null,
            initialStartInComparison = catalogStartInComparison,
            onSelectSpec = onSelectModelSpec,
            onToggleCompare = onToggleCompareSpec,
            onClearCompare = onClearCompareSpecs,
            onOpenCustomEditor = { prefillSpec, queryText ->
                val brandGuess = prefillSpec?.brand ?: state.brandQuery
                val modelGuess = prefillSpec?.modelCode ?: queryText
                openCustomEditor(prefillSpec, brandGuess, modelGuess, "")
            },
            onDeleteCustomSpec = onDeleteCustomSpec,
            onCopiedComparison = { onShowMessage(compareCopiedMsg) },
            onDismiss = { showCatalogSheet = false }
        )
    }

    if (showCustomSpecSheet) {
        RoMembraneCustomSpecSheet(
            initialSpec = customEditorInitialSpec,
            prefillBrand = customEditorPrefillBrand,
            prefillModel = customEditorPrefillModel,
            prefillCategory = customEditorInitialSpec?.category ?: state.selectedCategory,
            prefillGpd = customEditorPrefillGpd,
            onSaveSpec = onSaveCustomSpec,
            onDismiss = { showCustomSpecSheet = false }
        )
    }
}

@Composable
private fun RoActiveSpecCompactChip(
    summaryText: String,
    onChangeClick: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.pastelBlueCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chip_ro_active_spec_summary")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.onPastelCard,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onChangeClick,
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_ro_change_spec")
            ) {
                Text(
                    text = stringResource(R.string.perawatan_wizard_step_change),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
