package com.example.viewmodel

import android.content.SharedPreferences
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipHousingSize
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanScheduler
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCatalogData
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneEvaluationOutcome
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoValidationFieldError
import kotlin.math.abs

/**
 * Pure state-transition & overview computation delegate for [PerawatanViewModel].
 * Keeps [PerawatanViewModel] lean while preserving 100% of its public API and behavior.
 */
internal object PerawatanViewModelReducer {

    fun buildOverviewUiState(
        profile: com.example.data.entity.DepotProfile,
        evaluations: List<PerawatanEvaluation>,
        logs: List<PerawatanLog>,
        pendingCount: Int
    ): PerawatanOverviewUiState {
        val rawItems = evaluations.map { it.item }
        val stats = PerawatanScheduler.summarizeScheduleStats(evaluations)
        val missingCount = PerawatanScheduler.findMissingDefaultTemplates(rawItems).size
        val metricsMap = PerawatanScheduler.buildComponentMetricsMap(logs)
        val tdsPoints = PerawatanAnalyticsEngine.buildTdsTrend(logs)
        val tdsDirection = PerawatanAnalyticsEngine.evaluateTdsTrendDirection(tdsPoints)
        val monthlyCosts = PerawatanAnalyticsEngine.buildMonthlyCostTrend(logs)
        val componentBreakdown = PerawatanAnalyticsEngine.buildComponentCostBreakdown(logs)
        val availableComponents = PerawatanAnalyticsEngine.extractAvailableComponents(logs)
        val latestMembraneLog = logs.firstOrNull {
            it.namaPerawatan.contains("membran", ignoreCase = true) &&
                !it.namaPerawatan.contains("cip", ignoreCase = true)
        }
        val healthSummary = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            stats = stats,
            latestTdsPoint = tdsPoints.lastOrNull(),
            depotProfile = profile
        )
        return PerawatanOverviewUiState(
            evaluations = evaluations,
            scheduleStats = stats,
            missingTemplateCount = missingCount,
            componentMetricsMap = metricsMap,
            healthSummary = healthSummary,
            tdsTrendPoints = tdsPoints,
            tdsTrendDirection = tdsDirection,
            monthlyCostPoints = monthlyCosts,
            componentCostBreakdown = componentBreakdown,
            availableLogComponents = availableComponents,
            latestMembraneCheckLog = latestMembraneLog,
            linkedCekTdsSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.CEK_TDS),
            linkedMembranSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.MEMBRAN_RO),
            linkedCuciTangkiSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.CUCI_TANGKI),
            pendingSyncCount = pendingCount
        )
    }

    fun reduceSelectRoBrand(
        state: RoMembraneUiState,
        cleanBrand: String,
        roCalcPrefs: SharedPreferences
    ): RoMembraneUiState {
        val brandModels = RoMembraneSpecLookupService.filterModels(
            brandQuery = cleanBrand,
            modelQuery = "",
            cachedSpecs = state.cachedSpecs
        )
        val currentMatchesBrand = state.activeSpec?.brand?.equals(cleanBrand, ignoreCase = true) == true
        val nextSpec = if (currentMatchesBrand) {
            state.activeSpec
        } else {
            brandModels.firstOrNull { it.category == state.selectedCategory }
                ?: brandModels.firstOrNull()
        }
        val updated = if (nextSpec != null) {
            state.copy(
                brandQuery = nextSpec.brand,
                typeQuery = nextSpec.modelCode,
                activeSpec = nextSpec,
                selectedCategory = nextSpec.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                gpdPerUnitInput = nextSpec.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                result = null,
                isSavedToHistory = false
            )
        } else {
            state.copy(
                brandQuery = cleanBrand,
                typeQuery = "",
                activeSpec = null,
                specLookupError = null,
                result = null,
                isSavedToHistory = false
            )
        }
        RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
        return updated
    }

    fun reduceUpdateRoTypeQuery(
        state: RoMembraneUiState,
        type: String,
        roCalcPrefs: SharedPreferences
    ): Pair<RoMembraneUiState, RoMembraneInternetSpec?> {
        val matchedLocal = RoMembraneSpecLookupService.findMatchingLocalSpec(
            brandQuery = state.brandQuery,
            modelQuery = type,
            cachedSpecs = state.cachedSpecs
        )
        val updated = if (matchedLocal != null) {
            state.copy(
                brandQuery = matchedLocal.brand,
                typeQuery = type,
                activeSpec = matchedLocal,
                selectedCategory = matchedLocal.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                gpdPerUnitInput = matchedLocal.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                operatingPsiError = null,
                feedTempError = null,
                result = null,
                isSavedToHistory = false
            )
        } else {
            state.copy(
                typeQuery = type,
                activeSpec = null,
                specLookupError = null,
                result = null,
                isSavedToHistory = false
            )
        }
        RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
        return updated to matchedLocal
    }

    fun reduceSelectRoCategory(
        state: RoMembraneUiState,
        category: RoMembraneCategory,
        roCalcPrefs: SharedPreferences
    ): RoMembraneUiState {
        if (state.selectedCategory == category) return state
        val prevAppType = state.activeSpec?.applicationType
        val brandSpecs = RoMembraneSpecLookupService.filterModels(
            brandQuery = state.brandQuery,
            modelQuery = "",
            cachedSpecs = state.cachedSpecs
        )
        val matchingSpecForCat = brandSpecs.firstOrNull {
            it.category == category && (prevAppType == null || it.applicationType == prevAppType)
        } ?: brandSpecs.firstOrNull { it.category == category }
            ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                it.category == category && (prevAppType == null || it.applicationType == prevAppType)
            }
            ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull { it.category == category }
        val categoryPresets = RoMembraneCalculator.presetsForCategory(category)
        val defaultPreset = categoryPresets.firstOrNull { preset ->
            matchingSpecForCat != null && preset.gpdPerUnit == matchingSpecForCat.gpdPerUnit
        } ?: categoryPresets.firstOrNull()
        val updated = state.copy(
            selectedCategory = category,
            parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
            selectedPresetId = defaultPreset?.id,
            brandQuery = matchingSpecForCat?.brand ?: state.brandQuery,
            typeQuery = matchingSpecForCat?.modelCode ?: state.typeQuery,
            activeSpec = matchingSpecForCat,
            gpdPerUnitInput = matchingSpecForCat?.gpdPerUnit?.toString()
                ?: defaultPreset?.gpdPerUnit?.toString()
                ?: "",
            gpdError = null,
            flowAktualError = null,
            operatingPsiError = null,
            feedTempError = null,
            result = null,
            isSavedToHistory = false
        )
        RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
        return updated
    }

    fun reduceDeleteCustomRoSpec(
        state: RoMembraneUiState,
        specId: String,
        roCalcPrefs: SharedPreferences
    ): RoMembraneUiState {
        val nextCached = state.cachedSpecs.filterNot { it.id == specId }
        val nextCompare = state.compareSpecIds.filterNot { it == specId }
        val deletedWasActive = state.activeSpec?.id == specId
        val fallbackSpec = if (deletedWasActive) {
            RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = state.brandQuery,
                modelQuery = state.typeQuery,
                cachedSpecs = nextCached
            ) ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                it.category == state.selectedCategory
            }
        } else {
            state.activeSpec
        }
        val updated = if (deletedWasActive && fallbackSpec != null) {
            state.copy(
                cachedSpecs = nextCached,
                compareSpecIds = nextCompare,
                activeSpec = fallbackSpec,
                brandQuery = fallbackSpec.brand,
                typeQuery = fallbackSpec.modelCode,
                selectedCategory = fallbackSpec.category,
                gpdPerUnitInput = fallbackSpec.gpdPerUnit.toString(),
                result = null,
                isSavedToHistory = false
            )
        } else {
            state.copy(
                cachedSpecs = nextCached,
                compareSpecIds = nextCompare,
                activeSpec = if (deletedWasActive) null else state.activeSpec
            )
        }
        RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
        return updated
    }

    fun evaluateRoMembraneHealth(
        state: RoMembraneUiState,
        roCalcPrefs: SharedPreferences
    ): RoMembraneUiState {
        val activeSpec = state.activeSpec
        val activePreset = RoMembraneCalculator.findPresetById(state.selectedPresetId)
        val resolvedTypeName = activeSpec?.displayTitle
            ?: RoAndCipStateHelper.formatBrandTypeLabel(state.brandQuery, state.typeQuery)
            ?: activePreset?.typeName
        val resolvedPsiHint = activeSpec?.psiHint ?: activePreset?.psiHint
        val resolvedMaxFeedTds = activeSpec?.maxFeedTdsPpm ?: activePreset?.maxFeedTdsPpm
        val resolvedNominalRej = activeSpec?.nominalRejectionPercent ?: activePreset?.nominalRejectionPercent
        val resolvedMinRej = activeSpec?.minRejectionPercent ?: activePreset?.minRejectionPercent
        val resolvedTestPsi = activeSpec?.testPressurePsi ?: activePreset?.testPressurePsi
        val resolvedTestNaCl = activeSpec?.testFeedNaClPpm ?: activePreset?.testFeedNaClPpm

        return when (
            val outcome = RoMembraneCalculator.evaluateInputs(
                tdsBakuRaw = state.tdsBakuInput,
                tdsJadiRaw = state.tdsJadiInput,
                gpdPerUnitRaw = state.gpdPerUnitInput,
                actualFlowLpmRaw = state.actualFlowLpmInput,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                presetTypeName = resolvedTypeName,
                presetPsiHint = resolvedPsiHint,
                presetMaxFeedTdsPpm = resolvedMaxFeedTds,
                nominalRejectionPercent = resolvedNominalRej,
                minRejectionPercent = resolvedMinRej,
                testPressurePsi = resolvedTestPsi,
                testFeedNaClPpm = resolvedTestNaCl,
                operatingPsiRaw = state.operatingPsiInput,
                feedTempCelsiusRaw = state.feedTempCelsiusInput,
                maxOperatingPressurePsi = activeSpec?.maxOperatingPressurePsi,
                maxOperatingTempCelsius = activeSpec?.cipMaxTempCelsius,
                category = activeSpec?.category ?: state.selectedCategory,
                testRecoveryPercent = activeSpec?.testRecoveryPercent
            )
        ) {
            is RoMembraneEvaluationOutcome.ValidationError -> {
                state.copy(
                    tdsBakuError = outcome.tdsBakuError,
                    tdsJadiError = outcome.tdsJadiError,
                    gpdError = outcome.gpdError,
                    flowAktualError = outcome.flowAktualError,
                    operatingPsiError = outcome.operatingPsiError,
                    feedTempError = outcome.feedTempError,
                    result = null,
                    isSavedToHistory = false
                )
            }
            is RoMembraneEvaluationOutcome.Success -> {
                val updated = state.copy(
                    tdsBakuError = null,
                    tdsJadiError = null,
                    gpdError = null,
                    flowAktualError = null,
                    operatingPsiError = null,
                    feedTempError = null,
                    result = outcome.result,
                    isSavedToHistory = false
                )
                RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
                updated
            }
        }
    }

    fun reduceOpenCipFromDiagnosis(
        cipState: CipCalculatorUiState,
        roState: RoMembraneUiState,
        result: RoMembraneResult
    ): CipCalculatorUiState {
        val activeSpec = roState.activeSpec
        val mappedHousing = CipHousingSize.fromRoMembraneCategory(roState.selectedCategory)
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        val plan = CipDosageCalculator.buildCipRecommendationPlan(
            status = result.status,
            cause = result.diagnosisCause,
            flowDropPercent = result.flowDropPercent,
            membraneApplicationType = activeSpec?.applicationType
        )
        val recommendedMode = plan.primaryMode
        val defaultConc = CipDosageCalculator.formatDecimalId(recommendedMode.defaultConcentrationPercent, 2)
        val brandModel = activeSpec?.displayTitle
            ?: RoAndCipStateHelper.formatBrandTypeLabel(roState.brandQuery, roState.typeQuery)
            ?: result.presetTypeName
            ?: "Membran RO ${mappedHousing.shortCode}"
        val safePhRange = activeSpec?.cipSafePhRange ?: "pH 2,0 – 12,0"
        val maxTemp = activeSpec?.cipMaxTempCelsius ?: 45
        val maxDeltaPsi = activeSpec?.maxDeltaPsi ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(roState.selectedCategory)

        val keepCustomWater = cipState.isCustomWaterVolume && cipState.selectedHousing == mappedHousing
        val waterInput = if (keepCustomWater) {
            cipState.waterVolumeInput
        } else {
            CipDosageCalculator.formatDecimalId(
                CipDosageCalculator.suggestWaterVolumeLiters(mappedHousing, singleTube),
                1
            )
        }
        return RoAndCipStateHelper.evaluateAndApplyCipState(
            cipState.copy(
                selectedMode = recommendedMode,
                selectedHousing = mappedHousing,
                tubeCount = singleTube,
                waterVolumeInput = waterInput,
                isCustomWaterVolume = keepCustomWater,
                concentrationInput = defaultConc,
                recommendedFromDiagnosis = recommendedMode,
                activeMembraneBrandModel = brandModel,
                activeMembraneSafePhRange = safePhRange,
                activeMembraneMaxTempCelsius = maxTemp,
                activeMembraneMaxDeltaPsi = maxDeltaPsi,
                activeMembraneApplicationType = activeSpec?.applicationType,
                activeMembraneFeedSpacerMil = activeSpec?.feedSpacerMil,
                cipRecommendationPlan = plan
            )
        )
    }

    fun reduceUpdateCipWaterVolume(state: CipCalculatorUiState, value: String): CipCalculatorUiState {
        val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
            state.selectedHousing,
            CipDosageCalculator.MIN_TUBE_COUNT
        )
        val parsed = CipDosageCalculator.parseDecimalInput(value)
        val isCustom = parsed == null || abs(parsed - suggested) > 0.05
        return RoAndCipStateHelper.evaluateAndApplyCipState(
            state.copy(
                waterVolumeInput = value,
                isCustomWaterVolume = isCustom
            )
        )
    }

    fun reduceResetCipCalculator(state: CipCalculatorUiState): CipCalculatorUiState {
        val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
            state.selectedHousing,
            CipDosageCalculator.MIN_TUBE_COUNT
        )
        val waterStr = CipDosageCalculator.formatDecimalId(suggested, 1)
        val concStr = CipDosageCalculator.formatDecimalId(state.selectedMode.defaultConcentrationPercent, 2)
        return RoAndCipStateHelper.evaluateAndApplyCipState(
            state.copy(
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                waterVolumeInput = waterStr,
                isCustomWaterVolume = false,
                concentrationInput = concStr,
                biayaInput = "",
                extraNoteInput = "",
                recommendedFromDiagnosis = null,
                cipRecommendationPlan = null
            )
        )
    }
}
