package com.example

import com.example.util.RoComparisonMetric
import com.example.util.RoDiagnosisCause
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneEvaluationOutcome
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoMembraneStatus
import com.example.util.RoSpecComparisonWinner
import com.example.util.RoValidationFieldError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoMembraneCalculatorUnitTest {

    @Test
    fun `healthy membrane returns SEHAT and OPTIMAL when rejection above 96 and flow drop below 15`() {
        val result = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0, // Rejeksi 98.0%
            gpdPerUnit = 2000.0, // 4040 XLP
            actualFlowLpm = 10.0,
            parallelCount = 2, // 4000 GPD -> 10.5150 LPM -> drop ~4.9%
            presetTypeName = "4040 XLP",
            presetMaxFeedTdsPpm = 1000
        )

        assertEquals(98.0, result.rejectionPercent, 0.001)
        assertEquals(4000.0, requireNotNull(result.totalGpd), 0.001)
        assertEquals(10.5150, requireNotNull(result.standardFlowLpm), 0.01)
        assertEquals(4.90, requireNotNull(result.flowDropPercent), 0.05)
        assertEquals(RoMembraneStatus.SEHAT, result.status)
        assertEquals(RoMembraneStatus.SEHAT, result.tdsStatus)
        assertEquals(RoMembraneStatus.SEHAT, result.flowStatus)
        assertEquals(RoDiagnosisCause.OPTIMAL, result.diagnosisCause)
        assertTrue(result.isWithinManufacturerTolerance)
        assertFalse(result.isFeedTdsAbovePresetLimit)
        assertFalse(result.isTdsJadiHigherThanBaku)
        assertFalse(result.isFlowAboveStandard)
    }

    @Test
    fun `tds only mode evaluates rejection and compensates pure permeate up to 10 ppm`() {
        // High rejection (97%) -> SEHAT
        val healthy = RoMembraneCalculator.evaluate(tdsBakuPpm = 400.0, tdsJadiPpm = 12.0)
        assertNull(healthy.flowDropPercent)
        assertNull(healthy.flowStatus)
        assertEquals(RoMembraneStatus.SEHAT, healthy.status)
        assertEquals(RoDiagnosisCause.OPTIMAL, healthy.diagnosisCause)

        // Low-mineral feed water (120 ppm -> 6 ppm = 95.0% rejection, permeate <= 10 ppm) -> SEHAT
        val lowFeedPurePermeate = RoMembraneCalculator.evaluate(tdsBakuPpm = 120.0, tdsJadiPpm = 6.0)
        assertEquals(95.0, lowFeedPurePermeate.rejectionPercent, 0.001)
        assertEquals(RoMembraneStatus.SEHAT, lowFeedPurePermeate.status)
        assertEquals(RoDiagnosisCause.OPTIMAL, lowFeedPurePermeate.diagnosisCause)

        // Rejection 94% with permeate 24 ppm (> 10 ppm) -> WASPADA (TDS_DEGRADED)
        val warning = RoMembraneCalculator.evaluate(tdsBakuPpm = 400.0, tdsJadiPpm = 24.0)
        assertEquals(94.0, warning.rejectionPercent, 0.001)
        assertEquals(RoMembraneStatus.WASPADA, warning.status)
        assertEquals(RoDiagnosisCause.TDS_DEGRADED, warning.diagnosisCause)

        // Rejection 89% (< 90%) -> KRITIS even if permeate is low
        val critical = RoMembraneCalculator.evaluate(tdsBakuPpm = 400.0, tdsJadiPpm = 44.0)
        assertEquals(89.0, critical.rejectionPercent, 0.001)
        assertEquals(RoMembraneStatus.KRITIS, critical.status)
        assertEquals(RoDiagnosisCause.TDS_DEGRADED, critical.diagnosisCause)
    }

    @Test
    fun `boundary thresholds classify rejection and calibrated 15 to 25 flow drop accurately`() {
        // Rejection exact 96.0% with TDS Jadi 12 ppm (> 10 ppm) -> WASPADA
        val exact96 = RoMembraneCalculator.evaluate(tdsBakuPpm = 300.0, tdsJadiPpm = 12.0)
        assertEquals(RoMembraneStatus.WASPADA, exact96.status)
        assertEquals(RoDiagnosisCause.TDS_DEGRADED, exact96.diagnosisCause)

        // Rejection 96.1% -> SEHAT
        val above96 = RoMembraneCalculator.evaluate(tdsBakuPpm = 1000.0, tdsJadiPpm = 39.0)
        assertEquals(RoMembraneStatus.SEHAT, above96.status)

        // Rejection exact 90.0% with TDS Jadi 20 ppm -> WASPADA
        val exact90 = RoMembraneCalculator.evaluate(tdsBakuPpm = 200.0, tdsJadiPpm = 20.0)
        assertEquals(RoMembraneStatus.WASPADA, exact90.status)

        // Rejection 89.9% -> KRITIS
        val below90 = RoMembraneCalculator.evaluate(tdsBakuPpm = 1000.0, tdsJadiPpm = 101.0)
        assertEquals(RoMembraneStatus.KRITIS, below90.status)

        // Flow drop 12.0% (< 15%) with healthy TDS -> SEHAT
        val std1Unit2000 = RoMembraneCalculator.convertGpdToLpm(2000.0)
        val drop12 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 5.0,
            gpdPerUnit = 2000.0,
            actualFlowLpm = std1Unit2000 * 0.88
        )
        assertEquals(RoMembraneStatus.SEHAT, drop12.status)
        assertEquals(RoDiagnosisCause.OPTIMAL, drop12.diagnosisCause)

        // Flow drop exact 15.0% with healthy TDS -> WASPADA & FLOW_DEGRADED
        val drop15 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 5.0,
            gpdPerUnit = 2000.0,
            actualFlowLpm = std1Unit2000 * 0.85
        )
        assertEquals(RoMembraneStatus.WASPADA, drop15.status)
        assertEquals(RoMembraneStatus.SEHAT, drop15.tdsStatus)
        assertEquals(RoMembraneStatus.WASPADA, drop15.flowStatus)
        assertEquals(RoDiagnosisCause.FLOW_DEGRADED, drop15.diagnosisCause)

        // Flow drop exact 25.0% with healthy TDS -> WASPADA & FLOW_DEGRADED
        val drop25 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 5.0,
            gpdPerUnit = 2000.0,
            actualFlowLpm = std1Unit2000 * 0.75
        )
        assertEquals(RoMembraneStatus.WASPADA, drop25.status)
        assertEquals(RoDiagnosisCause.FLOW_DEGRADED, drop25.diagnosisCause)

        // Flow drop > 25% (26%) with healthy TDS -> KRITIS & FLOW_DEGRADED
        val drop26 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 5.0,
            gpdPerUnit = 2000.0,
            actualFlowLpm = std1Unit2000 * 0.74
        )
        assertEquals(RoMembraneStatus.KRITIS, drop26.status)
        assertEquals(RoMembraneStatus.SEHAT, drop26.tdsStatus)
        assertEquals(RoMembraneStatus.KRITIS, drop26.flowStatus)
        assertEquals(RoDiagnosisCause.FLOW_DEGRADED, drop26.diagnosisCause)

        // Both degraded -> BOTH_DEGRADED
        val bothDegraded = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 35.0, // 93% WASPADA
            gpdPerUnit = 2000.0,
            actualFlowLpm = std1Unit2000 * 0.70 // 30% drop KRITIS
        )
        assertEquals(RoMembraneStatus.KRITIS, bothDegraded.status)
        assertEquals(RoDiagnosisCause.BOTH_DEGRADED, bothDegraded.diagnosisCause)
    }

    @Test
    fun `adaptive TDS rejection threshold follows datasheet minRejectionPercent`() {
        // Vontron ULP3013-400 has minRejectionPercent = 93.0 -> healthy threshold = max(92.0, 91.0) = 92.0%, critical = 86.0%
        // Rejection 93.5% with permeate 26 ppm (> 10 ppm) should be SEHAT for ULP3013-400 (above 92.0%)
        val ulp3013Healthy = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 26.0, // 93.5%
            nominalRejectionPercent = 95.0,
            minRejectionPercent = 93.0
        )
        assertEquals(RoMembraneStatus.SEHAT, ulp3013Healthy.tdsStatus)

        // Same 93.5% on FilmTec TW30-4040 (minRejectionPercent = 99.0 -> healthy = 97.0%, critical = 92.0%) should be WASPADA
        val filmTecWarning = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 26.0, // 93.5%
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0
        )
        assertEquals(RoMembraneStatus.WASPADA, filmTecWarning.tdsStatus)

        // Rejection 91.5% on FilmTec TW30-4040 (below 92.0% critical threshold) should be KRITIS
        val filmTecCritical = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 34.0, // 91.5%
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0
        )
        assertEquals(RoMembraneStatus.KRITIS, filmTecCritical.tdsStatus)
    }

    @Test
    fun `ASTM D4516 pressure and temperature normalization prevents false fouling alarms at low PSI`() {
        // Vontron ULP21-4040 rated 2600 GPD (6.8347 LPM) @ 150 PSI, 1500 ppm NaCl, 25°C
        // Depot operates at 100 PSI, 25°C, feed TDS 400 ppm, permeate 6 ppm.
        // Without normalization, 4.9 LPM would look like ~28% drop (KRITIS).
        // With ASTM D4516 two-sided NDP normalization, corrected reference flow is ~4.90 LPM -> SEHAT!
        val stdFlow2600 = RoMembraneCalculator.convertGpdToLpm(2600.0)
        val unnormalized = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 6.0,
            gpdPerUnit = 2600.0,
            actualFlowLpm = 4.90,
            parallelCount = 1,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500
        )
        assertFalse(unnormalized.isFlowNormalized)
        assertEquals(RoMembraneStatus.KRITIS, unnormalized.flowStatus)

        val normalized = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 6.0,
            gpdPerUnit = 2600.0,
            actualFlowLpm = 4.90,
            parallelCount = 1,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            actualOperatingPsi = 100.0,
            feedTempCelsius = 25.0
        )
        assertTrue(normalized.isFlowNormalized)
        assertEquals(1.0, requireNotNull(normalized.temperatureCorrectionFactor), 0.001)
        assertTrue(requireNotNull(normalized.correctedStandardFlowLpm) < stdFlow2600)
        assertEquals(RoMembraneStatus.SEHAT, normalized.flowStatus)
        assertEquals(RoMembraneStatus.SEHAT, normalized.status)

        // Temperature correction factor: T = 30°C (> 25°C) increases TCF > 1.0 (~1.16); T = 15°C decreases TCF < 1.0 (~0.70)
        val tcf30 = RoMembraneCalculator.calculateTemperatureCorrectionFactor(30.0)
        val tcf15 = RoMembraneCalculator.calculateTemperatureCorrectionFactor(15.0)
        assertEquals(1.158, tcf30, 0.02)
        assertEquals(0.703, tcf15, 0.02)
    }

    @Test
    fun `ASTM D4516 upward normalization caps 1x 4040 to physical hydraulic ceiling while 2x 4040 scales proportionally`() {
        // 1x DuPont FilmTec TapTec LC HF-4040 (2800 GPD = 7.36 LPM @ 150 PSI, 25°C)
        // Operating at 190 PSI and 35°C must NOT extrapolate linearly to ~13 LPM on a single 4040 element.
        val single4040 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 1200.0,
            tdsJadiPpm = 50.0,
            gpdPerUnit = 2800.0,
            actualFlowLpm = 7.0,
            parallelCount = 1,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            actualOperatingPsi = 190.0,
            feedTempCelsius = 35.0
        )
        assertTrue(single4040.isFlowNormalized)
        assertTrue(single4040.isNormalizedFlowCapped)
        val singleRef = requireNotNull(single4040.correctedStandardFlowLpm)
        assertTrue("1x 4040 ref flow ($singleRef LPM) must never exceed 9.0 LPM", singleRef <= 9.0)
        assertEquals(RoMembraneCalculator.convertGpdToLpm(2800.0) * 1.20, singleRef, 0.01)
        assertEquals(RoMembraneStatus.WASPADA, single4040.flowStatus)

        // 2x 4040 TapTec (5600 GPD = 14.72 LPM baseline): 13 LPM is completely realistic and healthy!
        val dual4040 = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 1200.0,
            tdsJadiPpm = 15.0,
            gpdPerUnit = 2800.0,
            actualFlowLpm = 13.0,
            parallelCount = 2,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            actualOperatingPsi = 150.0,
            feedTempCelsius = 25.0
        )
        assertTrue(dual4040.isFlowNormalized)
        assertFalse(dual4040.isNormalizedFlowCapped)
        assertTrue(requireNotNull(dual4040.correctedStandardFlowLpm) > 12.0)
        assertEquals(RoMembraneStatus.SEHAT, dual4040.flowStatus)
    }

    @Test
    fun `evaluateInputs validates optional operating PSI and feed temperature ranges`() {
        val badPsi = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "400",
            tdsJadiRaw = "8",
            gpdPerUnitRaw = "2600",
            actualFlowLpmRaw = "6,0",
            operatingPsiRaw = "5", // below 10 PSI
            feedTempCelsiusRaw = "25"
        )
        assertTrue(badPsi is RoMembraneEvaluationOutcome.ValidationError)
        assertEquals(
            RoValidationFieldError.OUT_OF_SAFE_RANGE,
            (badPsi as RoMembraneEvaluationOutcome.ValidationError).operatingPsiError
        )

        val badTemp = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "400",
            tdsJadiRaw = "8",
            gpdPerUnitRaw = "2600",
            actualFlowLpmRaw = "6,0",
            operatingPsiRaw = "150",
            feedTempCelsiusRaw = "52" // above 45°C
        )
        assertTrue(badTemp is RoMembraneEvaluationOutcome.ValidationError)
        assertEquals(
            RoValidationFieldError.OUT_OF_SAFE_RANGE,
            (badTemp as RoMembraneEvaluationOutcome.ValidationError).feedTempError
        )
    }

    @Test
    fun `evaluateInputs blocks TDS Jadi above TDS Baku and allows TDS only when preset GPD is filled`() {
        val zeroBaku = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "0",
            tdsJadiRaw = "10",
            gpdPerUnitRaw = "",
            actualFlowLpmRaw = ""
        )
        assertTrue(zeroBaku is RoMembraneEvaluationOutcome.ValidationError)
        assertEquals(
            RoValidationFieldError.MUST_BE_GREATER_THAN_ZERO,
            (zeroBaku as RoMembraneEvaluationOutcome.ValidationError).tdsBakuError
        )

        // TDS Jadi > TDS Baku must be blocked at validation
        val invertedTds = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "150",
            tdsJadiRaw = "200",
            gpdPerUnitRaw = "2000",
            actualFlowLpmRaw = ""
        )
        assertTrue(invertedTds is RoMembraneEvaluationOutcome.ValidationError)
        assertEquals(
            RoValidationFieldError.TDS_JADI_EXCEEDS_BAKU,
            (invertedTds as RoMembraneEvaluationOutcome.ValidationError).tdsJadiError
        )

        // Saved preset GPD filled + Flow empty must succeed in TDS-only mode (no error block)
        val savedGpdTdsOnly = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "1400",
            tdsJadiRaw = "15",
            gpdPerUnitRaw = "2000",
            actualFlowLpmRaw = "",
            parallelCount = 2,
            presetTypeName = "4040 XLP",
            presetPsiHint = "100 PSI (Uji) • 80–120 PSI",
            presetMaxFeedTdsPpm = 1000
        )
        assertTrue(savedGpdTdsOnly is RoMembraneEvaluationOutcome.Success)
        val tdsOnlyRes = (savedGpdTdsOnly as RoMembraneEvaluationOutcome.Success).result
        assertNull(tdsOnlyRes.flowDropPercent)
        assertTrue(tdsOnlyRes.isFeedTdsAbovePresetLimit)
        assertEquals(1000, tdsOnlyRes.presetMaxFeedTdsPpm)

        // Flow filled + GPD empty must still require GPD
        val onlyFlow = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "350",
            tdsJadiRaw = "10",
            gpdPerUnitRaw = "",
            actualFlowLpmRaw = "9,5"
        )
        assertTrue(onlyFlow is RoMembraneEvaluationOutcome.ValidationError)
        assertEquals(
            RoValidationFieldError.PAIR_REQUIRED_WITH_FLOW,
            (onlyFlow as RoMembraneEvaluationOutcome.ValidationError).gpdError
        )
    }

    @Test
    fun `comma decimal 2x 2400 GPD at 11_5 LPM calculates flow drop under 15 percent as SEHAT`() {
        val outcome = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "400",
            tdsJadiRaw = "10,5",
            gpdPerUnitRaw = "2400",
            actualFlowLpmRaw = "11,5",
            parallelCount = 2,
            presetTypeName = "4040 LP",
            presetMaxFeedTdsPpm = 2000
        )
        val result = (outcome as RoMembraneEvaluationOutcome.Success).result
        assertEquals(RoMembraneStatus.SEHAT, result.status)
        assertTrue(requireNotNull(result.flowDropPercent) < 15.0)
        assertFalse(result.isFeedTdsAbovePresetLimit)
    }

    @Test
    fun `stopwatch helper converts 19L gallon in 120 seconds to 9_5 LPM`() {
        val lpm = RoMembraneCalculator.calculateFlowLpmFromStopwatch(volumeLiters = 19.0, elapsedSeconds = 120.0)
        assertNotNull(lpm)
        assertEquals(9.5, requireNotNull(lpm), 0.0001)

        assertNull(RoMembraneCalculator.calculateFlowLpmFromStopwatch(volumeLiters = 19.0, elapsedSeconds = 0.0))
        assertNull(RoMembraneCalculator.calculateFlowLpmFromStopwatch(volumeLiters = -5.0, elapsedSeconds = 30.0))
    }

    @Test
    fun `buildHistoryNote formats parallel membrane config, PSI hint, and feed TDS limit warning`() {
        val xlp = requireNotNull(RoMembraneCalculator.findPresetById("4040_xlp"))
        val result = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 1350.0, // Exceeds 1000 ppm limit for XLP
            tdsJadiPpm = 15.0,
            gpdPerUnit = xlp.gpdPerUnit.toDouble(),
            actualFlowLpm = 10.0,
            parallelCount = 2,
            presetTypeName = xlp.typeName,
            presetPsiHint = xlp.psiHint,
            presetMaxFeedTdsPpm = xlp.maxFeedTdsPpm
        )
        assertTrue(result.isFeedTdsAbovePresetLimit)

        val note = RoMembraneCalculator.buildHistoryNote(
            result = result,
            statusLabel = "Membran Sehat",
            diagnosisText = "Kualitas Air & Performa Membran Sangat Baik"
        )
        assertTrue(note.contains("Membran Sehat"))
        assertTrue(note.contains("2x 4040 XLP"))
        assertTrue(note.contains("100 PSI"))
        assertTrue(note.contains("4.000 GPD"))
        assertTrue(note.contains("Peringatan Spek"))
        assertTrue(note.contains("1.000 ppm"))
    }

    @Test
    fun `catalog provides 21 unique Indonesian RO presets synced with official manufacturer datasheets`() {
        val all = RoMembraneCalculator.POPULAR_PRESETS
        assertEquals(21, all.size)
        assertEquals(21, all.map { it.id }.toSet().size)
        assertTrue(
            all.all {
                it.gpdPerUnit > 0 &&
                    it.seriesCode.isNotBlank() &&
                    it.psiHint.isNotBlank() &&
                    it.maxFeedTdsHint.isNotBlank() &&
                    it.maxFeedTdsPpm >= 500 &&
                    it.shortTypeLabel.isNotBlank() &&
                    it.testPressurePsi > 0.0 &&
                    it.nominalRejectionPercent >= it.minRejectionPercent
            }
        )

        val size4040 = RoMembraneCalculator.presetsForCategory(RoMembraneCategory.SIZE_4040)
        assertEquals(5, size4040.size)
        assertTrue(size4040.any { it.shortTypeLabel == "ULP" && it.gpdPerUnit == 2600 && it.testPressurePsi == 150 })
        assertTrue(size4040.any { it.shortTypeLabel == "LP" && it.gpdPerUnit == 2400 && it.testPressurePsi == 225 })
        assertTrue(size4040.any { it.shortTypeLabel == "XLP" && it.gpdPerUnit == 2000 && it.testPressurePsi == 100 })
        assertTrue(size4040.any { it.shortTypeLabel == "XLE" && it.gpdPerUnit == 2600 && it.testPressurePsi == 100 })
        assertTrue(size4040.any { it.shortTypeLabel == "TapTec" && it.gpdPerUnit == 2800 && it.testPressurePsi == 150 })

        val size4021 = RoMembraneCalculator.presetsForCategory(RoMembraneCategory.SIZE_4021)
        assertEquals(2, size4021.size)
        assertTrue(size4021.any { it.id == "4021_ulp" && it.gpdPerUnit == 950 })
        assertTrue(size4021.any { it.id == "4021_lp" && it.gpdPerUnit == 900 })

        val size8040 = RoMembraneCalculator.presetsForCategory(RoMembraneCategory.SIZE_8040)
        assertEquals(4, size8040.size)
        assertTrue(size8040.any { it.id == "8040_ulp22" && it.gpdPerUnit == 12100 })
        assertTrue(size8040.any { it.id == "8040_ulp32" && it.gpdPerUnit == 10500 })
        assertTrue(size8040.any { it.id == "8040_lp" && it.gpdPerUnit == 9600 })
        assertTrue(size8040.any { it.id == "8040_xlp" && it.gpdPerUnit == 12800 })

        assertEquals(10, RoMembraneCalculator.presetsForCategory(RoMembraneCategory.RUMAHAN).size)

        // Legacy preset IDs must resolve correctly
        assertEquals("4040_ulp", RoMembraneCalculator.findPresetById("4040_ulp_lp")?.id)
        assertEquals("4040_lp", RoMembraneCalculator.findPresetById("4040_lp21")?.id)
        assertEquals("8040_lp", RoMembraneCalculator.findPresetById("8040_lp21")?.id)
        assertEquals("8040_xlp", RoMembraneCalculator.findPresetById("8040_xlp12")?.id)
    }

    @Test
    fun `industrial 8040 and depot 4021 presets evaluate parallel flow conversion accurately`() {
        val ulp22 = requireNotNull(RoMembraneCalculator.findPresetById("8040_ulp22")) // 12100 GPD
        val industrialResult = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 900.0,
            tdsJadiPpm = 18.0, // Rejeksi 98.0%
            gpdPerUnit = ulp22.gpdPerUnit.toDouble(),
            actualFlowLpm = 62.0,
            parallelCount = 2, // 24200 GPD -> 63.6159 LPM -> drop ~2.54%
            presetTypeName = ulp22.typeName,
            presetPsiHint = ulp22.psiHint,
            presetMaxFeedTdsPpm = ulp22.maxFeedTdsPpm
        )
        assertEquals(24200.0, requireNotNull(industrialResult.totalGpd), 0.001)
        assertEquals(RoMembraneStatus.SEHAT, industrialResult.status)

        val ulp4021 = requireNotNull(RoMembraneCalculator.findPresetById("4021_ulp")) // 950 GPD
        val depot4021Result = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0,
            gpdPerUnit = ulp4021.gpdPerUnit.toDouble(),
            actualFlowLpm = 1.75, // Std 2.497 LPM -> drop ~29.9% (> 25%) -> KRITIS (FLOW_DEGRADED)
            parallelCount = 1,
            presetTypeName = ulp4021.typeName,
            presetPsiHint = ulp4021.psiHint,
            presetMaxFeedTdsPpm = ulp4021.maxFeedTdsPpm
        )
        assertEquals(RoMembraneStatus.KRITIS, depot4021Result.status)
        assertEquals(RoDiagnosisCause.FLOW_DEGRADED, depot4021Result.diagnosisCause)
    }

    @Test
    fun `built-in datasheet catalog verifies official specs for Vontron, FilmTec, CSM, LG, and Hydranautics`() {
        // Vontron ULP21-4040
        val vontronUlp = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "ULP21-4040"))
        assertEquals(2600, vontronUlp.gpdPerUnit)
        assertEquals(150, vontronUlp.testPressurePsi)
        assertEquals(1500, vontronUlp.testFeedNaClPpm)
        assertEquals(99.5, vontronUlp.nominalRejectionPercent, 0.01)
        assertEquals(99.0, vontronUlp.minRejectionPercent, 0.01)
        assertEquals("pH 3,0 – 10,0", vontronUlp.operatingPhRange)
        assertEquals("pH 2,0 – 12,0", vontronUlp.cipSafePhRange)
        assertEquals(45, vontronUlp.cipMaxTempCelsius)

        // DuPont FilmTec TapTec LC HF-4040 (35°C max temp!)
        val taptec = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("DuPont FilmTec", "TapTec LC HF-4040"))
        assertEquals(2800, taptec.gpdPerUnit)
        assertEquals(150, taptec.testPressurePsi)
        assertEquals(35, taptec.cipMaxTempCelsius)

        // CSM RE4040-BLF (500 ppm NaCl @ 100 PSI)
        val csmBlf = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("CSM", "RE4040-BLF"))
        assertEquals(2500, csmBlf.gpdPerUnit)
        assertEquals(100, csmBlf.testPressurePsi)
        assertEquals(500, csmBlf.testFeedNaClPpm)
        assertEquals("pH 1,0 – 13,0", csmBlf.cipSafePhRange)

        // LG Chem LG BW 4040 ES
        val lgEs = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("LG Chem", "LG BW 4040 ES"))
        assertEquals(2500, lgEs.gpdPerUnit)
        assertEquals(150, lgEs.testPressurePsi)
        assertEquals(99.5, lgEs.nominalRejectionPercent, 0.01)
        assertEquals(99.2, lgEs.minRejectionPercent, 0.01)

        // Household 100 GPD uses official ULP2012-100 & 300 PSI max pressure
        val ulp100 = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "ULP2012-100"))
        assertEquals(100, ulp100.gpdPerUnit)
        assertEquals(300, ulp100.maxOperatingPressurePsi)
    }

    @Test
    fun `legacy series aliases resolve to official datasheet models and cache migrates automatically`() {
        // Legacy aliases from v1 catalog
        assertEquals("RE4040-BLN", RoMembraneSpecLookupService.findMatchingLocalSpec("CSM", "RE4040-UL")?.modelCode)
        assertEquals("RE4021-BLN", RoMembraneSpecLookupService.findMatchingLocalSpec("CSM", "RE4021-UL")?.modelCode)
        assertEquals("BW30-400", RoMembraneSpecLookupService.findMatchingLocalSpec("DuPont FilmTec", "BW30-8040")?.modelCode)
        assertEquals("ULP2012-100", RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "ULP1812-100")?.modelCode)
        assertEquals("Hidrotek", RoMembraneSpecLookupService.findMatchingLocalSpec("Luso", "ULP-4040")?.brand)

        // Stale v1 cached built-in entry (wrong 2400 GPD for ULP21-4040) must be dropped on v1->v2 migration,
        // while valid custom online model is preserved & sanitized
        val staleBuiltIn = RoMembraneInternetSpec(
            id = "stale_vontron_ulp21",
            brand = "Vontron",
            modelCode = "ULP21-4040",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2400,
            psiHint = "150 PSI",
            maxFeedTdsPpm = 1500,
            maxFeedTdsHint = "Maks. 1.500 ppm",
            nominalRejectionPercent = 99.0,
            cipSafePhRange = "pH 3,0 – 10,0",
            cipMaxTempCelsius = 35,
            isFromInternet = true
        )
        val customOnline = RoMembraneInternetSpec(
            id = "custom_suez_ag4040f",
            brand = "Suez",
            modelCode = "AG4040F",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2400,
            psiHint = "225 PSI",
            maxFeedTdsPpm = 2000,
            maxFeedTdsHint = "Maks. 2.000 ppm",
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0,
            testPressurePsi = 225,
            testFeedNaClPpm = 2000,
            cipSafePhRange = "pH 2,0 – 11,5",
            cipMaxTempCelsius = 45,
            isFromInternet = true
        )
        val migrated = RoMembraneSpecLookupService.migrateCachedSpecs(
            cachedSpecs = listOf(staleBuiltIn, customOnline),
            storedVersion = 1
        )
        assertEquals(1, migrated.size)
        assertEquals("AG4040F", migrated.first().modelCode)

        // Stale GPD helper detects old 2400 GPD for ULP21-4040 but respects user custom 2100 GPD
        val ulpOfficial = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "ULP21-4040"))
        assertTrue(RoMembraneSpecLookupService.isLegacyStaleGpdForSpec(ulpOfficial, "2400"))
        assertFalse(RoMembraneSpecLookupService.isLegacyStaleGpdForSpec(ulpOfficial, "2100"))
    }

    @Test
    fun `validateAndSanitizeInternetSpec clamps physically absurd AI outputs into safe category bounds`() {
        val absurd4040 = RoMembraneInternetSpec(
            id = "absurd_fake_4040",
            brand = "Unknown",
            modelCode = "FAKE-4040",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 50000, // Impossible for 4040 element -> clamped to 3600
            psiHint = "1500 PSI",
            testPressurePsi = 1500, // Clamped to 300
            maxFeedTdsPpm = 1500,
            maxFeedTdsHint = "Maks. 1.500 ppm",
            nominalRejectionPercent = 105.0, // Clamped to 99.9
            minRejectionPercent = 102.0, // Clamped <= nominal
            cipMaxTempCelsius = 90, // Clamped to 50
            maxOperatingPressurePsi = 2000, // Clamped to 600
            isFromInternet = true
        )
        val sanitized = RoMembraneSpecLookupService.validateAndSanitizeInternetSpec(absurd4040)
        assertEquals(3600, sanitized.gpdPerUnit)
        assertEquals(300, sanitized.testPressurePsi)
        assertEquals(99.9, sanitized.nominalRejectionPercent, 0.001)
        assertEquals(99.9, sanitized.minRejectionPercent, 0.001)
        assertEquals(50, sanitized.cipMaxTempCelsius)
        assertEquals(600, sanitized.maxOperatingPressurePsi)
    }

    @Test
    fun `spec lookup service filters brands and models, auto-detects brand from series code, and computes 19L fill time`() {
        val brands = RoMembraneSpecLookupService.filterBrands("Von")
        assertTrue(brands.any { it.equals("Vontron", ignoreCase = true) })

        val vontronModels = RoMembraneSpecLookupService.filterModels(
            brandQuery = "Vontron",
            modelQuery = "ULP"
        )
        assertTrue(vontronModels.isNotEmpty())
        assertTrue(vontronModels.all { it.brand.equals("Vontron", ignoreCase = true) })

        // Auto-detect brand from model sticker code
        val detectedFilmTec = RoMembraneSpecLookupService.findMatchingLocalSpec(
            brandQuery = "",
            modelQuery = "TW30-4040"
        )
        assertEquals("DuPont FilmTec", detectedFilmTec?.brand)
        assertEquals(2400, detectedFilmTec?.gpdPerUnit)
        assertEquals("pH 1,0 – 13,0", detectedFilmTec?.cipSafePhRange)
        assertEquals(45, detectedFilmTec?.cipMaxTempCelsius)

        // Ideal permeate TDS preview
        val idealTds = RoMembraneSpecLookupService.estimateIdealPermeateTdsPpm(
            feedTdsPpm = 400.0,
            nominalRejectionPercent = 99.0
        )
        assertEquals(4.0, requireNotNull(idealTds), 0.01)

        // 19L gallon fill duration for 2400 GPD single tube
        val fillSeconds = RoMembraneSpecLookupService.estimate19LFillSeconds(2400.0)
        assertEquals(181, fillSeconds)
        assertEquals("3 mnt 1 dtk", RoMembraneSpecLookupService.format19LFillDuration(2400.0))

        // High feed TDS alternative recommendation
        val xlpSpec = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "XLP11-4040")
        )
        val altSpec = RoMembraneSpecLookupService.recommendAlternativeForHighTds(
            currentSpec = xlpSpec,
            feedTdsPpm = 2500.0
        )
        assertEquals("Vontron", altSpec?.brand)
        assertEquals("LP21-4040", altSpec?.modelCode)

        // Cache serialization roundtrip preserves datasheet metadata
        val serialized = RoMembraneSpecLookupService.serializeCachedSpecs(listOf(xlpSpec))
        val deserialized = RoMembraneSpecLookupService.deserializeCachedSpecs(serialized)
        assertEquals(1, deserialized.size)
        assertEquals("XLP11-4040", deserialized.first().modelCode)
        assertEquals(100, deserialized.first().testPressurePsi)
        assertEquals(500, deserialized.first().testFeedNaClPpm)
        assertEquals(97.5, deserialized.first().minRejectionPercent, 0.01)
    }

    @Test
    fun `offline local catalog detects Vontron SW series, FilmTec SW30, CSM SHN, LG Chem SW, and Nanovita`() {
        // Vontron SW21-4040
        val vontronSw21 = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "SW21-4040")
        )
        assertEquals(1900, vontronSw21.gpdPerUnit)
        assertEquals(800, vontronSw21.testPressurePsi)
        assertEquals(40000, vontronSw21.maxFeedTdsPpm)
        assertEquals(99.5, vontronSw21.nominalRejectionPercent, 0.001)

        // Vontron SW shorthand alias "SW4040"
        val vontronAlias = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "SW4040")
        )
        assertEquals("SW21-4040", vontronAlias.modelCode)

        // DuPont FilmTec SW30-4040
        val filmtecSw = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("DuPont FilmTec", "SW30-4040")
        )
        assertEquals(1950, filmtecSw.gpdPerUnit)
        assertEquals(800, filmtecSw.testPressurePsi)
        assertEquals(45000, filmtecSw.maxFeedTdsPpm)

        // CSM RE4040-SHN (Seawater)
        val csmShn = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("CSM (Toray)", "RE4040-SHN")
        )
        assertEquals(1500, csmShn.gpdPerUnit)
        assertEquals(99.75, csmShn.nominalRejectionPercent, 0.001)

        // LG Chem SW 4040 R
        val lgSw = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("LG Chem", "LG SW 4040 R")
        )
        assertEquals(1600, lgSw.gpdPerUnit)
        assertEquals(99.8, lgSw.nominalRejectionPercent, 0.001)

        // Nanovita ULP-4040
        val nanovita = requireNotNull(
            RoMembraneSpecLookupService.findMatchingLocalSpec("Nanovita", "ULP-4040")
        )
        assertEquals(2400, nanovita.gpdPerUnit)
        assertEquals(150, nanovita.testPressurePsi)
    }

    @Test
    fun `filterModels with SW query immediately returns seawater membranes for all brands`() {
        val swModels = RoMembraneSpecLookupService.filterModels(
            brandQuery = "",
            modelQuery = "SW"
        )
        assertTrue(swModels.isNotEmpty())
        val modelCodes = swModels.map { it.modelCode }
        assertTrue(modelCodes.contains("SW21-4040"))
        assertTrue(modelCodes.contains("SW31-4040"))
        assertTrue(modelCodes.contains("SW30-4040"))
        assertTrue(modelCodes.any { it.contains("SW", ignoreCase = true) })
    }

    @Test
    fun `indonesian thousands dot parsing handles TDS GPD PSI safely while preserving decimals`() {
        assertEquals(1200.0, RoMembraneCalculator.parseDecimalInput("1.200", allowThousandsDot = true) ?: -1.0, 0.001)
        assertEquals(2800.0, RoMembraneCalculator.parseDecimalInput("2.800", allowThousandsDot = true) ?: -1.0, 0.001)
        assertEquals(1500.5, RoMembraneCalculator.parseDecimalInput("1.500,5", allowThousandsDot = true) ?: -1.0, 0.001)
        assertEquals(12000.0, RoMembraneCalculator.parseDecimalInput("12.000", allowThousandsDot = true) ?: -1.0, 0.001)
        // Standard decimals remain decimal even with allowThousandsDot = false
        assertEquals(7.0, RoMembraneCalculator.parseDecimalInput("7.00") ?: -1.0, 0.001)
        assertEquals(0.05, RoMembraneCalculator.parseDecimalInput("0.05") ?: -1.0, 0.001)
        assertEquals(11.5, RoMembraneCalculator.parseDecimalInput("11,5") ?: -1.0, 0.001)

        // End-to-end evaluateInputs with Indonesian thousands dot on TDS & GPD
        val outcome = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "1.200",
            tdsJadiRaw = "12",
            gpdPerUnitRaw = "2.600",
            actualFlowLpmRaw = "6,5",
            parallelCount = 1
        )
        assertTrue(outcome is RoMembraneEvaluationOutcome.Success)
        val result = (outcome as RoMembraneEvaluationOutcome.Success).result
        assertEquals(1200.0, result.tdsBakuPpm, 0.001)
        assertEquals(2600.0, requireNotNull(result.gpdPerUnit), 0.001)
        assertEquals(99.0, result.rejectionPercent, 0.001)
        assertEquals(RoMembraneStatus.SEHAT, result.status)
    }

    @Test
    fun `seawater membrane allows 800 PSI while spec PSI and temp limits flag warnings`() {
        // Seawater SW21-4040 (test 800 PSI, max 1000 PSI) must NOT be rejected at 800 PSI
        val swOutcome = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "32.000",
            tdsJadiRaw = "250",
            gpdPerUnitRaw = "1.900",
            actualFlowLpmRaw = "4,8",
            parallelCount = 1,
            presetTypeName = "Vontron SW21-4040",
            testPressurePsi = 800,
            testFeedNaClPpm = 32000,
            operatingPsiRaw = "800",
            feedTempCelsiusRaw = "25",
            maxOperatingPressurePsi = 1000,
            maxOperatingTempCelsius = 45
        )
        assertTrue(swOutcome is RoMembraneEvaluationOutcome.Success)
        val swResult = (swOutcome as RoMembraneEvaluationOutcome.Success).result
        assertFalse(swResult.isOperatingPsiAboveSpecLimit)
        assertFalse(swResult.isFeedTempAboveSpecLimit)

        // TapTec LC HF-4040 max temp 35°C & ULP2012-100 max PSI 300 PSI -> flag warnings
        val limitWarningOutcome = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "400",
            tdsJadiRaw = "8",
            gpdPerUnitRaw = "100",
            actualFlowLpmRaw = "0,26",
            parallelCount = 1,
            presetTypeName = "Vontron ULP2012-100",
            testPressurePsi = 60,
            testFeedNaClPpm = 250,
            operatingPsiRaw = "350",
            feedTempCelsiusRaw = "40",
            maxOperatingPressurePsi = 300,
            maxOperatingTempCelsius = 35
        )
        assertTrue(limitWarningOutcome is RoMembraneEvaluationOutcome.Success)
        val warnResult = (limitWarningOutcome as RoMembraneEvaluationOutcome.Success).result
        assertTrue(warnResult.isOperatingPsiAboveSpecLimit)
        assertTrue(warnResult.isFeedTempAboveSpecLimit)
        assertEquals(300, warnResult.specMaxOperatingPsi)
        assertEquals(35, warnResult.specMaxTempCelsius)
    }

    @Test
    fun `single membrane flags abnormally high flow above 20 percent excess and formats plain stopwatch decimals`() {
        // 13 LPM on 1x 4040 (2800 GPD = 7.36 LPM) is +76% excess -> abnormally high warning!
        val result = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0,
            gpdPerUnit = 2800.0,
            actualFlowLpm = 13.0,
            parallelCount = 1,
            presetTypeName = "DuPont FilmTec TapTec LC HF-4040"
        )
        assertTrue(result.isFlowAboveStandard)
        assertTrue(result.isFlowAbnormallyHigh)

        // Plain decimal formatting avoids thousands dot so stopwatch >= 1000s parses cleanly
        val plain1200 = RoMembraneCalculator.formatPlainDecimalId(1200.0, 1)
        assertEquals("1200", plain1200)
        assertEquals(1200.0, RoMembraneCalculator.parseDecimalInput(plain1200, allowThousandsDot = true) ?: -1.0, 0.001)

        // Household 50 GPD 19L fill duration formats cleanly in hours & minutes (8673s = 2 jam 24 mnt)
        val fill50Gpd = RoMembraneSpecLookupService.format19LFillDuration(50.0)
        assertEquals("2 jam 24 mnt", fill50Gpd)
    }

    @Test
    fun `catalog v3 covers all 4 categories balanced and resolves new field aliases cleanly`() {
        val allBuiltIn = RoMembraneSpecLookupService.BUILT_IN_SPECS
        assertTrue(allBuiltIn.count { it.category == RoMembraneCategory.SIZE_4040 } >= 25)
        assertTrue(allBuiltIn.count { it.category == RoMembraneCategory.SIZE_4021 } >= 8)
        assertTrue(allBuiltIn.count { it.category == RoMembraneCategory.SIZE_8040 } >= 15)
        assertTrue(allBuiltIn.count { it.category == RoMembraneCategory.RUMAHAN } >= 10)

        // Field aliases resolve to exact manufacturer datasheets
        val bln = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("", "BLN-4040"))
        assertEquals("CSM (Toray)", bln.brand)
        assertEquals("RE4040-BLN", bln.modelCode)

        val bw440 = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("", "BW30-440"))
        assertEquals("DuPont FilmTec", bw440.brand)
        assertEquals("BW30HR-440i", bw440.modelCode)

        val u3013 = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("", "3013-800"))
        assertEquals("Vontron", u3013.brand)
        assertEquals("ULP3013-800", u3013.modelCode)
        assertEquals(RoMembraneCategory.RUMAHAN, u3013.category)

        val tmg10 = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("", "TMG10D"))
        assertEquals("Toray", tmg10.brand)
        assertEquals("TMG10D", tmg10.modelCode)

        // Luso ULP-4040 legacy mapping preserved -> Hidrotek, while Luso LP-4040 stays Luso
        assertEquals("Hidrotek", RoMembraneSpecLookupService.findMatchingLocalSpec("Luso", "ULP-4040")?.brand)
        assertEquals("Luso", RoMembraneSpecLookupService.findMatchingLocalSpec("Luso", "LP-4040")?.brand)
    }

    @Test
    fun `validateAndSanitizeInternetSpec unlocks high pressure and TDS only for SEAWATER`() {
        val swSpec = RoMembraneInternetSpec(
            id = "custom_sw",
            brand = "Vontron",
            modelCode = "SW21-4040-CUSTOM",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 1900,
            psiHint = "800 PSI",
            maxFeedTdsPpm = 40000,
            maxFeedTdsHint = "Air laut",
            testPressurePsi = 800,
            testFeedNaClPpm = 32000,
            maxOperatingPressurePsi = 1000,
            applicationType = RoMembraneApplicationType.SEAWATER,
            isCustomLocal = true
        )
        val sanitizedSw = RoMembraneSpecLookupService.validateAndSanitizeInternetSpec(swSpec)
        assertEquals(800, sanitizedSw.testPressurePsi)
        assertEquals(1000, sanitizedSw.maxOperatingPressurePsi)
        assertEquals(40000, sanitizedSw.maxFeedTdsPpm)
        assertEquals(32000, sanitizedSw.testFeedNaClPpm)

        val brackishSpec = swSpec.copy(
            id = "custom_bw",
            applicationType = RoMembraneApplicationType.BRACKISH
        )
        val sanitizedBw = RoMembraneSpecLookupService.validateAndSanitizeInternetSpec(brackishSpec)
        assertEquals(300, sanitizedBw.testPressurePsi)
        assertEquals(600, sanitizedBw.maxOperatingPressurePsi)
        assertEquals(15000, sanitizedBw.maxFeedTdsPpm)
        assertEquals(5000, sanitizedBw.testFeedNaClPpm)
    }

    @Test
    fun `category hydraulic cap, recovery-aware log-mean NDP, and low osmotic PSI warning behave accurately`() {
        // Explicit category cap prevents residential 1000 GPD element from exceeding RUMAHAN cap (3.2 LPM)
        val householdCap = RoMembraneCalculator.maxRealisticFlowLpm(
            gpdPerUnit = 1000.0,
            parallelCount = 1,
            category = RoMembraneCategory.RUMAHAN
        )
        assertEquals(3.1545, householdCap, 0.05)

        // Higher testRecoveryPercent (50% vs 8%) increases lab concentration polarization -> lowers lab NDP -> higher normalized flow ratio
        val stdFlowLpm = RoMembraneCalculator.convertGpdToLpm(2400.0)
        val flowAt8Recovery = RoMembraneCalculator.calculateNormalizedStandardFlowLpm(
            standardLabFlowLpm = stdFlowLpm,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            actualOperatingPsi = 150.0,
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0,
            feedTempCelsius = 25.0,
            parallelCount = 1,
            gpdPerUnit = 2400.0,
            category = RoMembraneCategory.SIZE_4040,
            testRecoveryPercent = 8
        )
        val flowAt50Recovery = RoMembraneCalculator.calculateNormalizedStandardFlowLpm(
            standardLabFlowLpm = stdFlowLpm,
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            actualOperatingPsi = 150.0,
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0,
            feedTempCelsius = 25.0,
            parallelCount = 1,
            gpdPerUnit = 2400.0,
            category = RoMembraneCategory.SIZE_4040,
            testRecoveryPercent = 50
        )
        assertTrue(flowAt50Recovery > flowAt8Recovery)

        // Operating PSI too low relative to osmotic pressure of 3.000 ppm feed triggers isOperatingPsiBelowOsmotic
        val lowNdpResult = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 3000.0,
            tdsJadiPpm = 45.0,
            gpdPerUnit = 2400.0,
            actualFlowLpm = 3.0,
            parallelCount = 1,
            minRejectionPercent = 99.0,
            testPressurePsi = 225,
            testFeedNaClPpm = 2000,
            actualOperatingPsi = 45.0,
            feedTempCelsius = 25.0
        )
        assertTrue(lowNdpResult.isOperatingPsiBelowOsmotic)
        assertEquals(30.0, requireNotNull(lowNdpResult.expectedHealthyTdsThresholdPpm), 0.1)
    }

    @Test
    fun `catalog v3 serialization preserves custom local specs, facet search, healthy TDS preview, and comparison`() {
        val customSpec = RoMembraneInternetSpec(
            id = "custom_local_ulp",
            brand = "DepotCustom",
            modelCode = "DC-4040-PRO",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2750,
            psiHint = "135 PSI",
            maxFeedTdsPpm = 2500,
            maxFeedTdsHint = "Aplikasi < 2.500 ppm",
            nominalRejectionPercent = 99.4,
            minRejectionPercent = 99.0,
            testPressurePsi = 135,
            testFeedNaClPpm = 1500,
            activeAreaSqFt = 100,
            applicationType = RoMembraneApplicationType.FOULING_RESISTANT,
            testRecoveryPercent = 15,
            maxRecoveryPercent = 18,
            maxDeltaPsi = 15,
            feedSpacerMil = 34,
            maxFeedSdi = 5,
            dimensionsLabel = "4\" × 40\" (101 × 1016 mm)",
            isCustomLocal = true
        )

        val serialized = RoMembraneSpecLookupService.serializeCachedSpecs(listOf(customSpec))
        val deserialized = RoMembraneSpecLookupService.deserializeCachedSpecs(serialized)
        assertEquals(1, deserialized.size)
        val restored = deserialized.first()
        assertTrue(restored.isCustomLocal)
        assertEquals(RoMembraneApplicationType.FOULING_RESISTANT, restored.applicationType)
        assertEquals(34, restored.feedSpacerMil)
        assertEquals(18, restored.maxRecoveryPercent)

        // migrateCachedSpecs preserves isCustomLocal = true even when migrating from v2 -> v3
        val migrated = RoMembraneSpecLookupService.migrateCachedSpecs(deserialized, storedVersion = 2)
        assertEquals(1, migrated.size)
        assertTrue(migrated.first().isCustomLocal)

        // Multi-token + facet filtering
        val customFiltered = RoMembraneSpecLookupService.filterCatalogSpecs(
            query = "DepotCustom 34",
            categoryFilter = RoMembraneCategory.SIZE_4040,
            applicationFilter = RoMembraneApplicationType.FOULING_RESISTANT,
            customOnly = true,
            cachedSpecs = deserialized
        )
        assertEquals(1, customFiltered.size)
        assertEquals("DC-4040-PRO", customFiltered.first().modelCode)

        // Estimate healthy TDS threshold & side-by-side comparison
        val threshold = requireNotNull(
            RoMembraneSpecLookupService.estimateHealthyTdsThresholdPpm(1000.0, restored)
        )
        assertEquals(10.0, threshold, 0.01)

        val ulp21 = requireNotNull(RoMembraneSpecLookupService.findMatchingLocalSpec("Vontron", "ULP21-4040"))
        val rows = RoMembraneSpecLookupService.buildComparisonRows(restored, ulp21)
        val gpdRow = rows.first { it.metric == RoComparisonMetric.GPD }
        assertEquals(RoSpecComparisonWinner.LEFT, gpdRow.winner)
        val spacerRow = rows.first { it.metric == RoComparisonMetric.FEED_SPACER }
        assertEquals(RoSpecComparisonWinner.LEFT, spacerRow.winner)
    }

    @Test
    fun `ro membrane and cip dosage calculators never produce NaN or Infinity on zero, empty, or non-finite inputs`() {
        val zeroTdsOutcome = RoMembraneCalculator.evaluateInputs(
            tdsBakuRaw = "0",
            tdsJadiRaw = "",
            gpdPerUnitRaw = "0",
            actualFlowLpmRaw = "0",
            operatingPsiRaw = "0",
            feedTempCelsiusRaw = ""
        )
        assertTrue(zeroTdsOutcome is RoMembraneEvaluationOutcome.ValidationError)

        val zeroOptionalResult = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 200.0,
            tdsJadiPpm = 0.0,
            gpdPerUnit = 0.0,
            actualFlowLpm = 0.0,
            parallelCount = 0,
            minRejectionPercent = Double.NaN,
            testPressurePsi = 0,
            testFeedNaClPpm = 0,
            actualOperatingPsi = 0.0,
            feedTempCelsius = Double.NaN
        )
        assertTrue(zeroOptionalResult.rejectionPercent.isFinite())
        assertTrue(zeroOptionalResult.standardFlowLpm?.isFinite() ?: true)
        assertTrue(zeroOptionalResult.actualFlowLpm?.isFinite() ?: true)
        assertTrue(zeroOptionalResult.temperatureCorrectionFactor?.isFinite() ?: true)
        assertTrue(zeroOptionalResult.correctedStandardFlowLpm?.isFinite() ?: true)
        assertTrue(zeroOptionalResult.flowDropPercent?.isFinite() ?: true)
        assertTrue(zeroOptionalResult.expectedHealthyTdsThresholdPpm?.isFinite() ?: true)

        val infResult = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 500.0,
            tdsJadiPpm = 10.0,
            gpdPerUnit = Double.POSITIVE_INFINITY,
            actualFlowLpm = Double.NaN,
            parallelCount = -2,
            minRejectionPercent = Double.POSITIVE_INFINITY,
            actualOperatingPsi = Double.POSITIVE_INFINITY,
            feedTempCelsius = Double.NEGATIVE_INFINITY
        )
        assertTrue(infResult.rejectionPercent.isFinite())
        assertTrue(infResult.standardFlowLpm?.isFinite() ?: true)
        assertTrue(infResult.temperatureCorrectionFactor?.isFinite() ?: true)
        assertTrue(infResult.correctedStandardFlowLpm?.isFinite() ?: true)

        assertEquals(0.0, com.example.util.CipDosageCalculator.calculateSolidWeightGrams(0.0, 2.0), 0.001)
        assertEquals(0.0, com.example.util.CipDosageCalculator.calculateSolidWeightGrams(Double.NaN, 2.0), 0.001)
        assertEquals(0.0, com.example.util.CipDosageCalculator.calculateLiquidVolumeMl(50.0, Double.POSITIVE_INFINITY), 0.001)
        assertEquals("0", com.example.util.CipDosageCalculator.formatDecimalId(Double.NaN))
        assertEquals("0", com.example.util.CipDosageCalculator.formatDecimalId(Double.POSITIVE_INFINITY))
        val hugeFormatted = com.example.util.CipDosageCalculator.formatDecimalId(1e20, maxDecimals = 2)
        assertTrue(hugeFormatted.isNotBlank() && !hugeFormatted.contains("NaN"))

        val emptyCipOutcome = com.example.util.CipDosageCalculator.evaluateInputs(
            mode = com.example.util.CipCleaningMode.CITRIC_ACID,
            housingSize = com.example.util.CipHousingSize.HOUSING_4040,
            tubeCount = 0,
            waterVolumeRaw = "",
            concentrationRaw = "0"
        )
        assertTrue(emptyCipOutcome is com.example.util.CipEvaluationOutcome.ValidationError)
    }
}
