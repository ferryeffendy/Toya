package com.example.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipDosageResult
import com.example.util.CipHousingSize
import com.example.util.CipRecommendationPlan
import com.example.util.CipValidationError
import com.example.util.ComponentCostShare
import com.example.util.DepotHealthLevel
import com.example.util.DepotHealthSummary
import com.example.util.MonthlyCostPoint
import com.example.util.PerawatanComponentMetrics
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanScheduleStats
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoValidationFieldError
import com.example.util.TdsTrendDirection
import com.example.util.TdsTrendPoint

/**
 * State terpusat dan terkomputasi di latar belakang untuk seluruh Menu Perawatan (khusus Pemilik Depot).
 */
@Immutable
data class PerawatanOverviewUiState(
    val evaluations: List<PerawatanEvaluation> = emptyList(),
    val scheduleStats: PerawatanScheduleStats = PerawatanScheduleStats(0, 0, 0, 0, 0, 0, 1f),
    val missingTemplateCount: Int = 0,
    val componentMetricsMap: Map<String, PerawatanComponentMetrics> = emptyMap(),
    val healthSummary: DepotHealthSummary = DepotHealthSummary(
        score = 100,
        level = DepotHealthLevel.PRIMA,
        scheduleScore = 100,
        tdsScore = null,
        latestTdsPoint = null,
        overdueCount = 0,
        dueActionCount = 0,
        safeCount = 0,
        totalCount = 0
    ),
    val tdsTrendPoints: List<TdsTrendPoint> = emptyList(),
    val tdsTrendDirection: TdsTrendDirection = TdsTrendDirection.BELUM_CUKUP_DATA,
    val monthlyCostPoints: List<MonthlyCostPoint> = emptyList(),
    val componentCostBreakdown: List<ComponentCostShare> = emptyList(),
    val availableLogComponents: List<String> = emptyList(),
    val latestMembraneCheckLog: PerawatanLog? = null,
    val linkedCekTdsSchedule: PerawatanItem? = null,
    val linkedMembranSchedule: PerawatanItem? = null,
    val linkedCuciTangkiSchedule: PerawatanItem? = null,
    val pendingSyncCount: Int = 0
)

/**
 * State tampilan untuk tab Kalkulator Kesehatan Membran RO (khusus pemilik depot).
 */
@Immutable
data class RoMembraneUiState(
    val tdsBakuInput: String = "",
    val tdsJadiInput: String = "",
    val selectedCategory: RoMembraneCategory = RoMembraneCategory.SIZE_4040,
    val parallelCount: Int = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
    val selectedPresetId: String? = "4040_ulp",
    val brandQuery: String = "Vontron",
    val typeQuery: String = "ULP21-4040",
    val activeSpec: RoMembraneInternetSpec? = RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull(),
    val cachedSpecs: List<RoMembraneInternetSpec> = emptyList(),
    val isLookingUpSpec: Boolean = false,
    val specLookupError: String? = null,
    val gpdPerUnitInput: String = "2600",
    val actualFlowLpmInput: String = "",
    val operatingPsiInput: String = "",
    val feedTempCelsiusInput: String = "",
    val tdsBakuError: RoValidationFieldError? = null,
    val tdsJadiError: RoValidationFieldError? = null,
    val gpdError: RoValidationFieldError? = null,
    val flowAktualError: RoValidationFieldError? = null,
    val operatingPsiError: RoValidationFieldError? = null,
    val feedTempError: RoValidationFieldError? = null,
    val result: RoMembraneResult? = null,
    val isSavedToHistory: Boolean = false,
    val compareSpecIds: List<String> = emptyList()
) {
    val isGpdOverriddenFromSpec: Boolean
        get() {
            val spec = activeSpec ?: return false
            val parsed = RoMembraneCalculator.parseDecimalInput(
                gpdPerUnitInput,
                allowThousandsDot = true
            )?.toInt()
            return parsed != null && parsed != spec.gpdPerUnit
        }
}

/**
 * State tampilan untuk sub-tab Kalkulator Takaran Pencucian Membran RO (CIP).
 */
@Immutable
data class CipCalculatorUiState(
    val selectedMode: CipCleaningMode = CipCleaningMode.CITRIC_ACID,
    val selectedHousing: CipHousingSize = CipHousingSize.HOUSING_4040,
    val tubeCount: Int = CipDosageCalculator.MIN_TUBE_COUNT,
    val waterVolumeInput: String = "18",
    val isCustomWaterVolume: Boolean = false,
    val concentrationInput: String = "2,0",
    val biayaInput: String = "",
    val extraNoteInput: String = "",
    val volumeError: CipValidationError? = null,
    val concentrationError: CipValidationError? = null,
    val result: CipDosageResult? = null,
    val isSavedToHistory: Boolean = false,
    val recommendedFromDiagnosis: CipCleaningMode? = null,
    val activeMembraneBrandModel: String = "Vontron ULP21-4040",
    val activeMembraneSafePhRange: String = "pH 2,0 – 12,0",
    val activeMembraneMaxTempCelsius: Int = 45,
    val activeMembraneMaxDeltaPsi: Int = 15,
    val activeMembraneApplicationType: RoMembraneApplicationType? = RoMembraneApplicationType.ULTRA_LOW_PRESSURE,
    val activeMembraneFeedSpacerMil: Int? = 28,
    val cipRecommendationPlan: CipRecommendationPlan? = null
)
