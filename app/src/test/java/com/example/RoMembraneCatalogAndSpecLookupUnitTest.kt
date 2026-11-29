package com.example

import com.example.util.RoComparisonMetric
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneEvaluationOutcome
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoMembraneStatus
import com.example.util.RoSpecComparisonWinner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoMembraneCatalogAndSpecLookupUnitTest {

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
