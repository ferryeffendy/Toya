package com.example.viewmodel

import android.content.SharedPreferences
import com.example.util.AppLogger
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipEvaluationOutcome
import com.example.util.CipHousingSize
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCatalogData
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService

internal object RoAndCipStateHelper {
    private const val TAG = "RoAndCipStateHelper"

    fun formatBrandTypeLabel(brand: String, modelCode: String): String? {
        val b = brand.trim()
        val m = modelCode.trim()
        return when {
            b.isNotEmpty() && m.isNotEmpty() -> if (m.startsWith(b, ignoreCase = true)) m else "$b $m"
            m.isNotEmpty() -> m
            b.isNotEmpty() -> b
            else -> null
        }
    }

    fun loadSavedRoMembraneState(roCalcPrefs: SharedPreferences): RoMembraneUiState {
        return try {
            val storedCatalogVersion = roCalcPrefs.getInt("ro_calc_catalog_version", 1)
            val needsMigration = storedCatalogVersion < RoMembraneSpecLookupService.CATALOG_VERSION
            val savedCategoryName = roCalcPrefs.getString("ro_calc_category", null)
            val savedCategory = RoMembraneCategory.fromLegacyOrName(savedCategoryName)
            val cachedSpecsJson = roCalcPrefs.getString("ro_calc_cached_specs_json", null)
            val rawCachedSpecs = RoMembraneSpecLookupService.deserializeCachedSpecs(cachedSpecsJson)
            val cachedSpecs = RoMembraneSpecLookupService.migrateCachedSpecs(
                cachedSpecs = rawCachedSpecs,
                storedVersion = storedCatalogVersion
            )

            val savedBrand = roCalcPrefs.getString("ro_calc_brand_query", null)?.trim()
                ?: "Vontron"
            val savedType = roCalcPrefs.getString("ro_calc_type_query", null)?.trim()
                ?: "ULP21-4040"
            val matchedSpec = RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = savedBrand,
                modelQuery = savedType,
                cachedSpecs = cachedSpecs
            ) ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                it.category == savedCategory
            } ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull()

            val wasLegacyAliasRemapped = matchedSpec != null &&
                savedType.isNotBlank() &&
                !savedType.equals(matchedSpec.modelCode, ignoreCase = true)

            val resolvedBrand = if (matchedSpec != null && (needsMigration || wasLegacyAliasRemapped || savedBrand.isEmpty())) {
                matchedSpec.brand
            } else {
                savedBrand.ifEmpty { matchedSpec?.brand ?: "Vontron" }
            }
            val resolvedType = if (matchedSpec != null && (needsMigration || wasLegacyAliasRemapped || savedType.isEmpty())) {
                matchedSpec.modelCode
            } else {
                savedType.ifEmpty { matchedSpec?.modelCode ?: "ULP21-4040" }
            }

            val rawPresetId = roCalcPrefs.getString("ro_calc_preset_id", null)
            val matchedPreset = RoMembraneCalculator.findPresetById(rawPresetId)
                ?.takeIf { it.category == (matchedSpec?.category ?: savedCategory) }
            val savedPresetId = matchedPreset?.id
                ?: if ((matchedSpec?.category ?: savedCategory) == RoMembraneCategory.SIZE_4040 && rawPresetId == null) "4040_ulp" else null
            val savedGpd = roCalcPrefs.getString("ro_calc_gpd", "") ?: ""
            val shouldRefreshStaleGpd = matchedSpec != null && needsMigration && (
                RoMembraneSpecLookupService.isLegacyStaleGpdForSpec(matchedSpec, savedGpd) ||
                    wasLegacyAliasRemapped
                )
            val resolvedGpd = when {
                matchedSpec != null && shouldRefreshStaleGpd -> matchedSpec.gpdPerUnit.toString()
                savedGpd.isNotBlank() -> savedGpd
                matchedSpec != null -> matchedSpec.gpdPerUnit.toString()
                savedPresetId != null -> RoMembraneCalculator.findPresetById(savedPresetId)?.gpdPerUnit?.toString() ?: "2600"
                else -> "2600"
            }

            val savedTdsBaku = roCalcPrefs.getString("ro_calc_last_tds_baku", "") ?: ""
            val savedTdsJadi = roCalcPrefs.getString("ro_calc_last_tds_jadi", "") ?: ""

            val loadedState = RoMembraneUiState(
                tdsBakuInput = savedTdsBaku,
                tdsJadiInput = savedTdsJadi,
                selectedCategory = matchedSpec?.category ?: savedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = savedPresetId,
                brandQuery = resolvedBrand,
                typeQuery = resolvedType,
                activeSpec = matchedSpec,
                cachedSpecs = cachedSpecs,
                gpdPerUnitInput = resolvedGpd
            )
            if (needsMigration) {
                persistRoMembraneConfig(roCalcPrefs, loadedState)
            }
            loadedState
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal memuat konfigurasi kalkulator RO tersimpan: ${e.message}")
            RoMembraneUiState()
        }
    }

    fun persistRoMembraneConfig(roCalcPrefs: SharedPreferences, state: RoMembraneUiState) {
        try {
            roCalcPrefs.edit()
                .putInt("ro_calc_catalog_version", RoMembraneSpecLookupService.CATALOG_VERSION)
                .putString("ro_calc_category", state.selectedCategory.name)
                .putInt("ro_calc_parallel_count", RoMembraneCalculator.MIN_PARALLEL_MEMBRANES)
                .putString("ro_calc_preset_id", state.selectedPresetId)
                .putString("ro_calc_brand_query", state.brandQuery)
                .putString("ro_calc_type_query", state.typeQuery)
                .putString("ro_calc_gpd", state.gpdPerUnitInput)
                .putString("ro_calc_last_tds_baku", state.tdsBakuInput)
                .putString("ro_calc_last_tds_jadi", state.tdsJadiInput)
                .putString(
                    "ro_calc_cached_specs_json",
                    RoMembraneSpecLookupService.serializeCachedSpecs(state.cachedSpecs)
                )
                .apply()
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal menyimpan preferensi kalkulator RO: ${e.message}")
        }
    }

    fun buildInitialCipState(roState: RoMembraneUiState): CipCalculatorUiState {
        val housing = CipHousingSize.fromRoMembraneCategory(roState.selectedCategory)
        val tubes = CipDosageCalculator.MIN_TUBE_COUNT
        val suggestedLiters = CipDosageCalculator.suggestWaterVolumeLiters(housing, tubes)
        val defaultMode = CipCleaningMode.CITRIC_ACID
        val waterStr = CipDosageCalculator.formatDecimalId(suggestedLiters, 1)
        val concStr = CipDosageCalculator.formatDecimalId(defaultMode.defaultConcentrationPercent, 2)
        val spec = roState.activeSpec
        val brandModel = spec?.displayTitle
            ?: formatBrandTypeLabel(roState.brandQuery, roState.typeQuery)
            ?: "Vontron ULP21-4040"
        val safePhRange = spec?.cipSafePhRange ?: "pH 2,0 – 12,0"
        val maxTemp = spec?.cipMaxTempCelsius ?: 45
        val maxDeltaPsi = spec?.maxDeltaPsi ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(roState.selectedCategory)
        val appType = spec?.applicationType
        val feedSpacerMil = spec?.feedSpacerMil
        val initialOutcome = CipDosageCalculator.evaluateInputs(
            mode = defaultMode,
            housingSize = housing,
            tubeCount = tubes,
            waterVolumeRaw = waterStr,
            concentrationRaw = concStr,
            membraneSafePhRange = safePhRange,
            membraneMaxTempCelsius = maxTemp,
            membraneMaxDeltaPsi = maxDeltaPsi,
            membraneApplicationType = appType,
            membraneFeedSpacerMil = feedSpacerMil
        )
        return CipCalculatorUiState(
            selectedMode = defaultMode,
            selectedHousing = housing,
            tubeCount = tubes,
            waterVolumeInput = waterStr,
            isCustomWaterVolume = false,
            concentrationInput = concStr,
            result = (initialOutcome as? CipEvaluationOutcome.Success)?.result,
            activeMembraneBrandModel = brandModel,
            activeMembraneSafePhRange = safePhRange,
            activeMembraneMaxTempCelsius = maxTemp,
            activeMembraneMaxDeltaPsi = maxDeltaPsi,
            activeMembraneApplicationType = appType,
            activeMembraneFeedSpacerMil = feedSpacerMil
        )
    }

    fun evaluateAndApplyCipState(base: CipCalculatorUiState): CipCalculatorUiState {
        return when (
            val outcome = CipDosageCalculator.evaluateInputs(
                mode = base.selectedMode,
                housingSize = base.selectedHousing,
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                waterVolumeRaw = base.waterVolumeInput,
                concentrationRaw = base.concentrationInput,
                membraneSafePhRange = base.activeMembraneSafePhRange,
                membraneMaxTempCelsius = base.activeMembraneMaxTempCelsius,
                membraneMaxDeltaPsi = base.activeMembraneMaxDeltaPsi,
                membraneApplicationType = base.activeMembraneApplicationType,
                membraneFeedSpacerMil = base.activeMembraneFeedSpacerMil
            )
        ) {
            is CipEvaluationOutcome.Success -> base.copy(
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                volumeError = null,
                concentrationError = null,
                result = outcome.result,
                isSavedToHistory = false
            )
            is CipEvaluationOutcome.ValidationError -> base.copy(
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                volumeError = outcome.volumeError,
                concentrationError = outcome.concentrationError,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    fun applySyncFromRoConfig(
        state: CipCalculatorUiState,
        category: RoMembraneCategory,
        activeSpec: RoMembraneInternetSpec?,
        fallbackBrandModel: String?,
        resetSpecLimitsIfNull: Boolean
    ): CipCalculatorUiState {
        val mappedHousing = CipHousingSize.fromRoMembraneCategory(category)
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(mappedHousing, singleTube)
        val newWaterInput = if (state.isCustomWaterVolume && state.selectedHousing == mappedHousing) {
            state.waterVolumeInput
        } else {
            CipDosageCalculator.formatDecimalId(newSuggested, 1)
        }
        val brandModel = activeSpec?.displayTitle
            ?: fallbackBrandModel?.takeIf { it.isNotBlank() }
            ?: if (resetSpecLimitsIfNull) "Membran RO ${mappedHousing.shortCode}" else state.activeMembraneBrandModel
        val safePhRange = activeSpec?.cipSafePhRange
            ?: if (resetSpecLimitsIfNull) "pH 2,0 – 12,0" else state.activeMembraneSafePhRange
        val maxTemp = activeSpec?.cipMaxTempCelsius
            ?: if (resetSpecLimitsIfNull) 45 else state.activeMembraneMaxTempCelsius
        val maxDeltaPsi = activeSpec?.maxDeltaPsi
            ?: if (resetSpecLimitsIfNull) RoMembraneCatalogData.defaultDeltaPsiForCategory(category) else state.activeMembraneMaxDeltaPsi
        val appType = activeSpec?.applicationType
            ?: if (resetSpecLimitsIfNull) null else state.activeMembraneApplicationType
        val feedSpacerMil = activeSpec?.feedSpacerMil
            ?: if (resetSpecLimitsIfNull) null else state.activeMembraneFeedSpacerMil
        return evaluateAndApplyCipState(
            state.copy(
                selectedHousing = mappedHousing,
                tubeCount = singleTube,
                waterVolumeInput = newWaterInput,
                isCustomWaterVolume = state.isCustomWaterVolume && state.selectedHousing == mappedHousing,
                activeMembraneBrandModel = brandModel,
                activeMembraneSafePhRange = safePhRange,
                activeMembraneMaxTempCelsius = maxTemp,
                activeMembraneMaxDeltaPsi = maxDeltaPsi,
                activeMembraneApplicationType = appType,
                activeMembraneFeedSpacerMil = feedSpacerMil
            )
        )
    }
}
