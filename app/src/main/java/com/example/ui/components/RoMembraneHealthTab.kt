package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.ui.components.ro.RoBaselineComparisonSection
import com.example.ui.components.ro.RoHealthStatusBanner
import com.example.ui.components.ro.RoOperatingInputCard
import com.example.ui.components.ro.RoThresholdGuideCard
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.viewmodel.RoMembraneUiState

/**
 * Panel Cek Kesehatan Membran RO (Orchestrator Ramping):
 * Mengoordinasikan sub-komponen stateless di `ui/components/ro/`:
 * - [RoHealthStatusBanner]: Ringkasan status rejeksi garam, normalisasi debit, peringatan CIP & cek terakhir
 * - [RoBaselineComparisonSection]: Pencarian katalog, perbandingan datasheet & ukuran membran
 * - [RoOperatingInputCard]: Input tekanan pompa, suhu, GPD, TDS & debit dengan host stopwatch terisolasi
 * serta tetap terintegrasi penuh dengan [RoMembraneResultCard], [RoMembraneCatalogSheet],
 * dan [RoMembraneCustomSpecSheet].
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
    var showThresholdGuide by remember { mutableStateOf(false) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var catalogStartInComparison by remember { mutableStateOf(false) }
    var showCustomSpecSheet by remember { mutableStateOf(false) }
    var customEditorInitialSpec by remember { mutableStateOf<RoMembraneInternetSpec?>(null) }
    var customEditorPrefillBrand by remember { mutableStateOf("") }
    var customEditorPrefillModel by remember { mutableStateOf("") }
    var customEditorPrefillGpd by remember { mutableStateOf("") }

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
                item(key = "ro_operating_input_card") {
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

                item(key = "ro_baseline_comparison_section") {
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
                }

                item(key = "ro_result_card") {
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
                }

                item(key = "ro_threshold_guide") {
                    RoThresholdGuideCard(
                        expanded = showThresholdGuide,
                        onToggle = { showThresholdGuide = !showThresholdGuide }
                    )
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
