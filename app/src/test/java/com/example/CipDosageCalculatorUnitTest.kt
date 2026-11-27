package com.example

import com.example.util.CategoryIconResolver
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipEvaluationOutcome
import com.example.util.CipHousingSize
import com.example.util.CipPhCompatibilityStatus
import com.example.util.CipValidationError
import com.example.util.PerawatanIconType
import com.example.util.RoDiagnosisCause
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test murni untuk [CipDosageCalculator] dan integrasi ikon riwayat CIP.
 */
class CipDosageCalculatorUnitTest {

    @Test
    fun `mode A citric acid 2 percent on 18 liters yields 360 grams and 20 grams per liter`() {
        val outcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "2,0",
            membraneSafePhRange = "pH 2,0 – 12,0",
            membraneMaxTempCelsius = 45
        )
        assertTrue(outcome is CipEvaluationOutcome.Success)
        val result = (outcome as CipEvaluationOutcome.Success).result
        assertEquals(360.0, result.dosageAmount, 0.001)
        assertEquals(20.0, result.dosagePerLiter, 0.001)
        assertEquals("gram", result.unit)
        assertEquals("pH 2,5 – 3,5", result.targetPhRange)
        assertEquals(45, result.maxTemperatureCelsius)
        assertEquals("30 – 38 LPM (8 – 10 GPM)", result.recommendedFlowRange)
        assertFalse(result.isTempCappedByHighPh)
        assertFalse(result.isPhRiskForMembrane)
        assertFalse(result.isHouseholdReplacementRecommended)
        assertFalse(result.isCustomWaterVolume)
        assertFalse(result.isOutsideRecommendedRange)
    }

    @Test
    fun `temperature safety matrix caps NaOH to 35C on 45C membrane and caps Citric Acid to 35C on TapTec`() {
        // NaOH on standard 45°C membrane (DuPont FilmTec TW30-4040) MUST cap at 35°C with isTempCappedByHighPh = true
        val naohOn45 = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CAUSTIC_SODA_NAOH,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "0,1",
            membraneSafePhRange = "pH 1,0 – 13,0",
            membraneMaxTempCelsius = 45
        ) as CipEvaluationOutcome.Success
        assertEquals(35, naohOn45.result.maxTemperatureCelsius)
        assertTrue(naohOn45.result.isTempCappedByHighPh)
        assertFalse(naohOn45.result.isPhRiskForMembrane)

        // Citric Acid on TapTec LC HF-4040 (max temp 35°C) MUST cap at 35°C
        val citricOnTapTec = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "2,0",
            membraneSafePhRange = "pH 2,0 – 12,0",
            membraneMaxTempCelsius = 35
        ) as CipEvaluationOutcome.Success
        assertEquals(35, citricOnTapTec.result.maxTemperatureCelsius)
        assertFalse(citricOnTapTec.result.isTempCappedByHighPh)
        assertFalse(citricOnTapTec.result.isPhRiskForMembrane)
    }

    @Test
    fun `active membrane pH risk detection flags incompatible mode and household housing flags replacement advice`() {
        val phBounds = CipDosageCalculator.parsePhRangeBounds("pH 3,0 – 10,0")
        assertEquals(3.0 to 10.0, phBounds)

        // NaOH (pH 11-12) on narrow pH 3-10 membrane -> isPhRiskForMembrane = true
        val narrowPhNaoh = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CAUSTIC_SODA_NAOH,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "0,1",
            membraneSafePhRange = "pH 3,0 – 10,0",
            membraneMaxTempCelsius = 45
        ) as CipEvaluationOutcome.Success
        assertTrue(narrowPhNaoh.result.isPhRiskForMembrane)

        // Household housing flags replacement guidance & low flow range
        val household = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_HOUSEHOLD,
            tubeCount = 1,
            waterVolumeRaw = "5",
            concentrationRaw = "2,0",
            membraneSafePhRange = "pH 2,0 – 12,0",
            membraneMaxTempCelsius = 45
        ) as CipEvaluationOutcome.Success
        assertTrue(household.result.isHouseholdReplacementRecommended)
        assertEquals("2 – 5 LPM", household.result.recommendedFlowRange)
    }

    @Test
    fun `mode B caustic soda NaOH 0_1 percent on 18 liters yields 18 grams and 1 gram per liter`() {
        val outcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CAUSTIC_SODA_NAOH,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "0,1"
        )
        assertTrue(outcome is CipEvaluationOutcome.Success)
        val result = (outcome as CipEvaluationOutcome.Success).result
        assertEquals(18.0, result.dosageAmount, 0.001)
        assertEquals(1.0, result.dosagePerLiter, 0.001)
        assertEquals("gram", result.unit)
        assertEquals("pH 11,0 – 11,5 (Maks. 12,0)", result.targetPhRange)
        assertEquals(35, result.maxTemperatureCelsius)
        assertFalse(result.isOutsideRecommendedRange)
    }

    @Test
    fun `mode B caustic soda NaOH rejects concentration above 0_2 percent hard safety limit`() {
        val validAtLimit = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CAUSTIC_SODA_NAOH,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "0,2"
        )
        assertTrue(validAtLimit is CipEvaluationOutcome.Success)
        val atLimitResult = (validAtLimit as CipEvaluationOutcome.Success).result
        assertEquals(36.0, atLimitResult.dosageAmount, 0.001)
        assertTrue(atLimitResult.isOutsideRecommendedRange)

        val exceededOutcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CAUSTIC_SODA_NAOH,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "0,21"
        )
        assertTrue(exceededOutcome is CipEvaluationOutcome.ValidationError)
        val error = exceededOutcome as CipEvaluationOutcome.ValidationError
        assertNull(error.volumeError)
        assertEquals(CipValidationError.NAOH_EXCEEDS_MAX_SAFE_LIMIT, error.concentrationError)
    }

    @Test
    fun `mode C specialty liquid 3 percent on 18 liters yields 540 ml and 30 ml per liter`() {
        val outcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.SPECIALTY_LIQUID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "3.0"
        )
        assertTrue(outcome is CipEvaluationOutcome.Success)
        val result = (outcome as CipEvaluationOutcome.Success).result
        assertEquals(540.0, result.dosageAmount, 0.001)
        assertEquals(30.0, result.dosagePerLiter, 0.001)
        assertEquals("ml", result.unit)
        assertFalse(result.isOutsideRecommendedRange)
    }

    @Test
    fun `housing size suggestions multiply per tube and clamp invalid tube count`() {
        assertEquals(
            18.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4040, 1),
            0.001
        )
        assertEquals(
            36.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4040, 2),
            0.001
        )
        assertEquals(
            12.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4021, 1),
            0.001
        )
        assertEquals(
            24.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4021, 2),
            0.001
        )
        assertEquals(
            55.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_8040, 1),
            0.001
        )
        assertEquals(
            110.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_8040, 2),
            0.001
        )
        assertEquals(
            5.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_HOUSEHOLD, 1),
            0.001
        )
        assertEquals(
            15.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_HOUSEHOLD, 3),
            0.001
        )
        assertEquals(
            18.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4040, 0),
            0.001
        )
        assertEquals(
            18.0,
            CipDosageCalculator.suggestWaterVolumeLiters(CipHousingSize.HOUSING_4040, -3),
            0.001
        )
    }

    @Test
    fun `indonesian comma and dot decimal parsing works reliably`() {
        assertEquals(1.5, CipDosageCalculator.parseDecimalInput("1,5") ?: -1.0, 0.0001)
        assertEquals(1.5, CipDosageCalculator.parseDecimalInput("1.5") ?: -1.0, 0.0001)
        assertEquals(0.05, CipDosageCalculator.parseDecimalInput("0,05") ?: -1.0, 0.0001)
        assertEquals(0.05, CipDosageCalculator.parseDecimalInput(" 0.05 ") ?: -1.0, 0.0001)
        assertNull(CipDosageCalculator.parseDecimalInput(""))
        assertNull(CipDosageCalculator.parseDecimalInput("   "))
        assertNull(CipDosageCalculator.parseDecimalInput("abc"))
    }

    @Test
    fun `empty zero or negative inputs return validation error and never NaN`() {
        val emptyOutcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "",
            concentrationRaw = ""
        )
        assertTrue(emptyOutcome is CipEvaluationOutcome.ValidationError)
        val emptyErr = emptyOutcome as CipEvaluationOutcome.ValidationError
        assertEquals(CipValidationError.VOLUME_REQUIRED, emptyErr.volumeError)
        assertEquals(CipValidationError.CONCENTRATION_REQUIRED, emptyErr.concentrationError)

        val zeroOutcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "0",
            concentrationRaw = "0"
        )
        assertTrue(zeroOutcome is CipEvaluationOutcome.ValidationError)
        val zeroErr = zeroOutcome as CipEvaluationOutcome.ValidationError
        assertEquals(CipValidationError.VOLUME_MUST_BE_POSITIVE, zeroErr.volumeError)
        assertEquals(CipValidationError.CONCENTRATION_MUST_BE_POSITIVE, zeroErr.concentrationError)

        val negativeOutcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "-10",
            concentrationRaw = "-1,5"
        )
        assertTrue(negativeOutcome is CipEvaluationOutcome.ValidationError)
        val negErr = negativeOutcome as CipEvaluationOutcome.ValidationError
        assertEquals(CipValidationError.VOLUME_CANNOT_BE_NEGATIVE, negErr.volumeError)
        assertEquals(CipValidationError.CONCENTRATION_CANNOT_BE_NEGATIVE, negErr.concentrationError)

        assertEquals(0.0, CipDosageCalculator.calculateSolidWeightGrams(0.0, 2.0), 0.001)
        assertEquals(0.0, CipDosageCalculator.calculateSolidWeightGrams(-5.0, 2.0), 0.001)
        assertEquals(0.0, CipDosageCalculator.calculateLiquidVolumeMl(0.0, 3.0), 0.001)
        assertEquals(0.0, CipDosageCalculator.calculateLiquidVolumeMl(18.0, Double.NaN), 0.001)
    }

    @Test
    fun `housing size two way mapping maps 4040 4021 8040 and rumahan 1 to 1`() {
        assertEquals(
            CipHousingSize.HOUSING_4040,
            CipHousingSize.fromRoMembraneCategory(RoMembraneCategory.SIZE_4040)
        )
        assertEquals(
            CipHousingSize.HOUSING_4021,
            CipHousingSize.fromRoMembraneCategory(RoMembraneCategory.SIZE_4021)
        )
        assertEquals(
            CipHousingSize.HOUSING_8040,
            CipHousingSize.fromRoMembraneCategory(RoMembraneCategory.SIZE_8040)
        )
        assertEquals(
            CipHousingSize.HOUSING_HOUSEHOLD,
            CipHousingSize.fromRoMembraneCategory(RoMembraneCategory.RUMAHAN)
        )
        assertEquals(
            RoMembraneCategory.SIZE_4040,
            CipHousingSize.HOUSING_4040.toRoMembraneCategory()
        )
        assertEquals(
            RoMembraneCategory.SIZE_4021,
            CipHousingSize.HOUSING_4021.toRoMembraneCategory()
        )
        assertEquals(
            RoMembraneCategory.SIZE_8040,
            CipHousingSize.HOUSING_8040.toRoMembraneCategory()
        )
        assertEquals(
            RoMembraneCategory.RUMAHAN,
            CipHousingSize.HOUSING_HOUSEHOLD.toRoMembraneCategory()
        )
    }

    @Test
    fun `cuci membran ro cip history title resolves to membran ro icon`() {
        val iconType = CategoryIconResolver.resolvePerawatanIconType(
            syncId = "",
            nama = "Cuci Membran RO (CIP)"
        )
        assertEquals(PerawatanIconType.MEMBRAN_RO, iconType)

        val tankIconType = CategoryIconResolver.resolvePerawatanIconType(
            syncId = "",
            nama = "Cuci Tangki Air Baku"
        )
        assertEquals(PerawatanIconType.CUCI_TANGKI, tankIconType)
    }

    @Test
    fun `diagnosis recommendation aligns with 25 percent critical flow threshold and validates max volume`() {
        // At 20% flow drop (<= 25% critical threshold), even if status is KRITIS from TDS, recommend CITRIC_ACID
        val recAt20 = CipDosageCalculator.recommendModeFromDiagnosis(
            status = com.example.util.RoMembraneStatus.KRITIS,
            cause = com.example.util.RoDiagnosisCause.BOTH_DEGRADED,
            flowDropPercent = 20.0
        )
        assertEquals(CipCleaningMode.CITRIC_ACID, recAt20)

        // Above 25% flow drop (28%) with KRITIS BOTH_DEGRADED -> recommend SPECIALTY_LIQUID
        val recAt28 = CipDosageCalculator.recommendModeFromDiagnosis(
            status = com.example.util.RoMembraneStatus.KRITIS,
            cause = com.example.util.RoDiagnosisCause.BOTH_DEGRADED,
            flowDropPercent = 28.0
        )
        assertEquals(CipCleaningMode.SPECIALTY_LIQUID, recAt28)

        // Volume > 5000 L must fail with VOLUME_EXCEEDS_MAX_LIMIT
        val hugeVolume = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "6000",
            concentrationRaw = "2,0"
        )
        assertTrue(hugeVolume is CipEvaluationOutcome.ValidationError)
        assertEquals(
            CipValidationError.VOLUME_EXCEEDS_MAX_LIMIT,
            (hugeVolume as CipEvaluationOutcome.ValidationError).volumeError
        )

        // Large integer formatting uses Long safely without overflow or thousands dot
        assertEquals("5000", CipDosageCalculator.formatDecimalId(5000.0, 0))
        assertEquals("3000000000", CipDosageCalculator.formatDecimalId(3_000_000_000.0, 0))
    }

    @Test
    fun `pre-calc pH compatibility, 2-step FR recommendation plan, and hydraulic CIP limits work accurately`() {
        // Tight pH tolerance (pH 2.0 - 11.5) flags NaOH (target up to 12.0) while keeping Citric Acid compatible
        assertEquals(
            CipPhCompatibilityStatus.COMPATIBLE,
            CipDosageCalculator.evaluateModePhCompatibility(CipCleaningMode.CITRIC_ACID, "pH 2,0 – 11,5")
        )
        assertEquals(
            CipPhCompatibilityStatus.RISK_EXCEEDS_PH,
            CipDosageCalculator.evaluateModePhCompatibility(CipCleaningMode.CAUSTIC_SODA_NAOH, "pH 2,0 – 11,5")
        )
        assertEquals(
            CipPhCompatibilityStatus.SPECIALTY_NEUTRAL,
            CipDosageCalculator.evaluateModePhCompatibility(CipCleaningMode.SPECIALTY_LIQUID, "pH 2,0 – 11,5")
        )

        // BOTH_DEGRADED <= 25% drop recommends 2-step (Citric + NaOH) and flags FR spacer note when FOULING_RESISTANT
        val plan = CipDosageCalculator.buildCipRecommendationPlan(
            status = RoMembraneStatus.WASPADA,
            cause = RoDiagnosisCause.BOTH_DEGRADED,
            flowDropPercent = 18.0,
            membraneApplicationType = RoMembraneApplicationType.FOULING_RESISTANT
        )
        assertEquals(CipCleaningMode.CITRIC_ACID, plan.primaryMode)
        assertEquals(CipCleaningMode.CAUSTIC_SODA_NAOH, plan.secondaryMode)
        assertTrue(plan.isTwoStepRecommended)
        assertTrue(plan.isFoulingResistantFlowNote)

        // Hydraulic ΔP and spacer mil propagate cleanly into CipDosageResult
        val outcome = CipDosageCalculator.evaluateInputs(
            mode = CipCleaningMode.CITRIC_ACID,
            housingSize = CipHousingSize.HOUSING_4040,
            tubeCount = 1,
            waterVolumeRaw = "18",
            concentrationRaw = "2,0",
            membraneSafePhRange = "pH 2,0 – 12,0",
            membraneMaxTempCelsius = 45,
            membraneMaxDeltaPsi = 13,
            membraneApplicationType = RoMembraneApplicationType.FOULING_RESISTANT,
            membraneFeedSpacerMil = 34
        )
        assertTrue(outcome is CipEvaluationOutcome.Success)
        val result = (outcome as CipEvaluationOutcome.Success).result
        assertEquals(13, result.membraneMaxDeltaPsi)
        assertEquals(RoMembraneApplicationType.FOULING_RESISTANT, result.membraneApplicationType)
        assertEquals(34, result.membraneFeedSpacerMil)
    }
}
