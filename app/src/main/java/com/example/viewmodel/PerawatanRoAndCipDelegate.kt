package com.example.viewmodel

import android.content.SharedPreferences
import com.example.R
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipHousingSize
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCatalogData
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoValidationFieldError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Delegasi mutasi state untuk Kalkulator Diagnosa Kesehatan Membran RO dan Kalkulator Dosis CIP
 * pada [PerawatanViewModel] agar ViewModel utama tetap ringkas dan modular.
 */
internal object PerawatanRoAndCipDelegate {

    fun syncCipFromRoMembraneConfig(
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        category: RoMembraneCategory,
        activeSpec: RoMembraneInternetSpec? = roMembraneUiState.value.activeSpec,
        fallbackBrandModel: String? = null,
        resetSpecLimitsIfNull: Boolean = false
    ) {
        cipCalculatorUiState.update { state ->
            RoAndCipStateHelper.applySyncFromRoConfig(
                state = state,
                category = category,
                activeSpec = activeSpec,
                fallbackBrandModel = fallbackBrandModel,
                resetSpecLimitsIfNull = resetSpecLimitsIfNull
            )
        }
    }

    fun updateRoBrandQuery(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        brand: String
    ) {
        roMembraneUiState.update { state ->
            val matchedLocal = RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = brand,
                modelQuery = state.typeQuery,
                cachedSpecs = state.cachedSpecs
            )
            val updated = state.copy(
                brandQuery = brand,
                activeSpec = matchedLocal,
                specLookupError = null,
                result = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = matchedLocal,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = matchedLocal == null
            )
            updated
        }
    }

    fun selectRoBrand(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        brand: String
    ) {
        val cleanBrand = brand.trim()
        roMembraneUiState.update { state ->
            val updated = PerawatanViewModelReducer.reduceSelectRoBrand(state, cleanBrand, roCalcPrefs)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun updateRoTypeQuery(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        type: String
    ) {
        roMembraneUiState.update { state ->
            val (updated, matchedLocal) = PerawatanViewModelReducer.reduceUpdateRoTypeQuery(state, type, roCalcPrefs)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = matchedLocal,
                fallbackBrandModel = matchedLocal?.displayTitle
                    ?: RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = matchedLocal == null
            )
            updated
        }
    }

    fun selectRoModelSpec(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        spec: RoMembraneInternetSpec
    ) {
        roMembraneUiState.update { state ->
            val updated = state.copy(
                brandQuery = spec.brand,
                typeQuery = spec.modelCode,
                activeSpec = spec,
                selectedCategory = spec.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                gpdPerUnitInput = spec.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                result = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = spec,
                fallbackBrandModel = spec.displayTitle
            )
            updated
        }
    }

    fun selectRoCategory(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        category: RoMembraneCategory
    ) {
        roMembraneUiState.update { state ->
            if (state.selectedCategory == category) return@update state
            val updated = PerawatanViewModelReducer.reduceSelectRoCategory(state, category, roCalcPrefs)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = updated.activeSpec == null
            )
            updated
        }
    }

    fun resetRoGpdToActiveSpec(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        roCalcPrefs: SharedPreferences
    ) {
        roMembraneUiState.update { state ->
            val spec = state.activeSpec ?: return@update state
            val categoryPresets = RoMembraneCalculator.presetsForCategory(spec.category)
            val matchedPreset = categoryPresets.firstOrNull { it.gpdPerUnit == spec.gpdPerUnit }
            val updated = state.copy(
                gpdPerUnitInput = spec.gpdPerUnit.toString(),
                selectedPresetId = matchedPreset?.id,
                gpdError = null,
                flowAktualError = null,
                result = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            updated
        }
    }

    fun saveCustomRoSpec(
        sharedDeps: ToyaSharedDependencies,
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        rawSpec: RoMembraneInternetSpec
    ) {
        val sanitized = RoMembraneSpecLookupService.validateAndSanitizeInternetSpec(
            rawSpec.copy(
                isCustomLocal = true,
                isFromInternet = false
            )
        )
        roMembraneUiState.update { state ->
            val filtered = state.cachedSpecs.filterNot { existing ->
                existing.id == sanitized.id ||
                    (existing.brand.equals(sanitized.brand, ignoreCase = true) &&
                        existing.modelCode.equals(sanitized.modelCode, ignoreCase = true))
            }
            val nextCached = (listOf(sanitized) + filtered).take(60)
            val updated = state.copy(
                brandQuery = sanitized.brand,
                typeQuery = sanitized.modelCode,
                activeSpec = sanitized,
                selectedCategory = sanitized.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = null,
                cachedSpecs = nextCached,
                gpdPerUnitInput = sanitized.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                operatingPsiError = null,
                feedTempError = null,
                result = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = sanitized,
                fallbackBrandModel = sanitized.displayTitle
            )
            updated
        }
        sharedDeps.showSnackbar(sharedDeps.appString(R.string.ro_custom_spec_saved_msg, sanitized.displayTitle))
    }

    fun deleteCustomRoSpec(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        specId: String
    ) {
        roMembraneUiState.update { state ->
            val updated = PerawatanViewModelReducer.reduceDeleteCustomRoSpec(state, specId, roCalcPrefs)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = updated.activeSpec == null
            )
            updated
        }
    }

    fun toggleRoPreset(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        preset: RoMembranePreset
    ) {
        roMembraneUiState.update { state ->
            val isDeselecting = state.selectedPresetId == preset.id
            val updated = if (isDeselecting) {
                state.copy(
                    selectedPresetId = null,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    gpdPerUnitInput = "",
                    gpdError = null,
                    flowAktualError = if (state.flowAktualError == RoValidationFieldError.PAIR_REQUIRED_WITH_GPD) null else state.flowAktualError,
                    result = null,
                    isSavedToHistory = false
                )
            } else {
                state.copy(
                    selectedCategory = preset.category,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    selectedPresetId = preset.id,
                    gpdPerUnitInput = preset.gpdPerUnit.toString(),
                    gpdError = null,
                    flowAktualError = null,
                    result = null,
                    isSavedToHistory = false
                )
            }
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            syncCipFromRoMembraneConfig(
                cipCalculatorUiState = cipCalculatorUiState,
                roMembraneUiState = roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun updateRoGpdPerUnit(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        roCalcPrefs: SharedPreferences,
        value: String
    ) {
        roMembraneUiState.update { state ->
            val trimmed = value.trim()
            val parsedGpdInt = RoMembraneCalculator.parseDecimalInput(trimmed, allowThousandsDot = true)?.toInt()
            val categoryPresets = RoMembraneCalculator.presetsForCategory(state.selectedCategory)
            val matchedPreset = categoryPresets.firstOrNull {
                (it.gpdPerUnit.toString() == trimmed || it.gpdPerUnit == parsedGpdInt) && it.id == state.selectedPresetId
            } ?: categoryPresets.firstOrNull {
                it.gpdPerUnit.toString() == trimmed || it.gpdPerUnit == parsedGpdInt
            }
            val updated = state.copy(
                gpdPerUnitInput = value,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = matchedPreset?.id,
                gpdError = null,
                flowAktualError = if (state.flowAktualError == RoValidationFieldError.PAIR_REQUIRED_WITH_GPD) null else state.flowAktualError,
                result = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            updated
        }
    }

    fun selectCipMode(
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        mode: CipCleaningMode
    ) {
        cipCalculatorUiState.update { state ->
            if (state.selectedMode == mode && state.recommendedFromDiagnosis == null) return@update state
            val defaultConc = CipDosageCalculator.formatDecimalId(mode.defaultConcentrationPercent, 2)
            RoAndCipStateHelper.evaluateAndApplyCipState(
                state.copy(
                    selectedMode = mode,
                    concentrationInput = defaultConc,
                    recommendedFromDiagnosis = if (state.selectedMode == mode) state.recommendedFromDiagnosis else null,
                    cipRecommendationPlan = if (state.selectedMode == mode) state.cipRecommendationPlan else null
                )
            )
        }
    }

    fun selectCipHousing(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences,
        housing: CipHousingSize
    ) {
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        val currentRo = roMembraneUiState.value
        val targetCategory = housing.toRoMembraneCategory(currentRo.selectedCategory)
        val syncedSpec: RoMembraneInternetSpec? = if (currentRo.selectedCategory == targetCategory) {
            currentRo.activeSpec
        } else {
            val updatedRo = PerawatanViewModelReducer.reduceSelectRoCategory(currentRo, targetCategory, roCalcPrefs)
            roMembraneUiState.value = updatedRo
            updatedRo.activeSpec
        }

        cipCalculatorUiState.update { state ->
            val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(housing, singleTube)
            val newWaterStr = CipDosageCalculator.formatDecimalId(newSuggested, 1)
            val updatedRo = roMembraneUiState.value
            val brandModel = syncedSpec?.displayTitle
                ?: RoAndCipStateHelper.formatBrandTypeLabel(updatedRo.brandQuery, updatedRo.typeQuery)
                ?: "Membran RO ${housing.shortCode}"
            RoAndCipStateHelper.evaluateAndApplyCipState(
                state.copy(
                    selectedHousing = housing,
                    tubeCount = singleTube,
                    waterVolumeInput = newWaterStr,
                    isCustomWaterVolume = false,
                    activeMembraneBrandModel = brandModel,
                    activeMembraneSafePhRange = syncedSpec?.cipSafePhRange ?: "pH 2,0 – 12,0",
                    activeMembraneMaxTempCelsius = syncedSpec?.cipMaxTempCelsius ?: 45,
                    activeMembraneMaxDeltaPsi = syncedSpec?.maxDeltaPsi
                        ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(targetCategory),
                    activeMembraneApplicationType = syncedSpec?.applicationType,
                    activeMembraneFeedSpacerMil = syncedSpec?.feedSpacerMil
                )
            )
        }
    }

    fun updateCipTubeCount(
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        roCalcPrefs: SharedPreferences
    ) {
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        cipCalculatorUiState.update { state ->
            val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(state.selectedHousing, singleTube)
            val newWaterStr = CipDosageCalculator.formatDecimalId(newSuggested, 1)
            RoAndCipStateHelper.evaluateAndApplyCipState(
                state.copy(
                    tubeCount = singleTube,
                    waterVolumeInput = newWaterStr,
                    isCustomWaterVolume = false
                )
            )
        }
        roMembraneUiState.update { roState ->
            if (roState.parallelCount == singleTube) {
                roState
            } else {
                val updatedRo = roState.copy(
                    parallelCount = singleTube,
                    result = null,
                    isSavedToHistory = false
                )
                RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updatedRo)
                updatedRo
            }
        }
    }

    fun applyCipSuggestedWaterVolume(
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>
    ) {
        cipCalculatorUiState.update { state ->
            val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
                state.selectedHousing,
                CipDosageCalculator.MIN_TUBE_COUNT
            )
            val waterStr = CipDosageCalculator.formatDecimalId(suggested, 1)
            RoAndCipStateHelper.evaluateAndApplyCipState(
                state.copy(
                    waterVolumeInput = waterStr,
                    isCustomWaterVolume = false
                )
            )
        }
    }
}
