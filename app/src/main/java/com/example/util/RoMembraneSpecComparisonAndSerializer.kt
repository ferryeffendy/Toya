package com.example.util

import org.json.JSONArray
import org.json.JSONObject

enum class RoSpecComparisonWinner {
    LEFT,
    RIGHT,
    TIE,
    NEUTRAL
}

enum class RoComparisonMetric {
    CATEGORY,
    APPLICATION,
    GPD,
    LPM_AND_19L,
    TEST_PRESSURE,
    MAX_PRESSURE,
    MAX_FEED_TDS,
    NOMINAL_REJECTION,
    MIN_REJECTION,
    ACTIVE_AREA,
    TEST_RECOVERY,
    MAX_DELTA_PSI,
    FEED_SPACER,
    CIP_PH_RANGE,
    CIP_MAX_TEMP,
    DIMENSIONS
}

data class RoSpecComparisonRow(
    val metric: RoComparisonMetric,
    val leftValue: String,
    val rightValue: String,
    val winner: RoSpecComparisonWinner = RoSpecComparisonWinner.NEUTRAL
)

/**
 * Data spesifikasi teknis lengkap membran RO mengacu pada datasheet resmi pabrikan
 * maupun spesifikasi kustom offline yang tersimpan di cache lokal.
 */
data class RoMembraneInternetSpec(
    val id: String,
    val brand: String,
    val modelCode: String,
    val category: RoMembraneCategory,
    val gpdPerUnit: Int,
    val psiHint: String,
    val maxFeedTdsPpm: Int,
    val maxFeedTdsHint: String,
    val nominalRejectionPercent: Double = 99.0,
    val minRejectionPercent: Double = (nominalRejectionPercent - 0.5).coerceAtLeast(90.0),
    val testPressurePsi: Int = 150,
    val testFeedNaClPpm: Int = 1500,
    val activeAreaSqFt: Int? = null,
    val operatingPhRange: String = "pH 3,0 – 10,0",
    val cipSafePhRange: String = "pH 2,0 – 12,0",
    val cipMaxTempCelsius: Int = 45,
    val maxOperatingPressurePsi: Int = 600,
    val freeChlorineMaxPpm: Double = 0.1,
    val testConditionSummary: String = "",
    val notes: String = "",
    val isFromInternet: Boolean = false,
    val applicationType: RoMembraneApplicationType = RoMembraneCatalogData.inferApplicationType(
        category = category,
        maxFeedTdsPpm = maxFeedTdsPpm,
        modelCode = modelCode,
        notes = notes
    ),
    val testRecoveryPercent: Int = RoMembraneCatalogData.defaultTestRecoveryForCategory(
        category = category,
        gpdPerUnit = gpdPerUnit
    ),
    val maxRecoveryPercent: Int = RoMembraneCatalogData.defaultMaxRecoveryForCategory(category),
    val maxDeltaPsi: Int = RoMembraneCatalogData.defaultDeltaPsiForCategory(category),
    val feedSpacerMil: Int = RoMembraneCatalogData.defaultFeedSpacerForApplication(
        appType = applicationType,
        category = category
    ),
    val maxFeedSdi: Int = 5,
    val dimensionsLabel: String = RoMembraneCatalogData.defaultDimensionsForCategory(
        category = category,
        modelCode = modelCode
    ),
    val isCustomLocal: Boolean = false
) {
    val displayTitle: String
        get() = if (brand.isNotBlank() && !modelCode.startsWith(brand, ignoreCase = true)) {
            "$brand $modelCode"
        } else {
            modelCode.ifBlank { brand }
        }

    val lpmPerUnit: Double
        get() = RoMembraneCalculator.convertGpdToLpm(gpdPerUnit.toDouble())

    val saltPassagePercent: Double
        get() = (100.0 - nominalRejectionPercent).coerceIn(0.1, 20.0)

    val resolvedTestConditionSummary: String
        get() = testConditionSummary.ifBlank {
            val areaPart = activeAreaSqFt?.let { " • Area $it ft²" } ?: ""
            val naclFormatted = RoMembraneCalculator.formatDecimalId(testFeedNaClPpm.toDouble(), 0)
            "$testPressurePsi PSI • $naclFormatted ppm NaCl • 25°C • Recovery $testRecoveryPercent%$areaPart"
        }
}

internal object RoMembraneSpecComparisonAndSerializer {

    fun buildComparisonRows(
        left: RoMembraneInternetSpec,
        right: RoMembraneInternetSpec
    ): List<RoSpecComparisonRow> {
        fun compareHigherBetter(l: Double, r: Double, eps: Double = 0.001): RoSpecComparisonWinner = when {
            kotlin.math.abs(l - r) <= eps -> RoSpecComparisonWinner.TIE
            l > r -> RoSpecComparisonWinner.LEFT
            else -> RoSpecComparisonWinner.RIGHT
        }

        fun compareLowerBetter(l: Double, r: Double, eps: Double = 0.001): RoSpecComparisonWinner = when {
            kotlin.math.abs(l - r) <= eps -> RoSpecComparisonWinner.TIE
            l < r -> RoSpecComparisonWinner.LEFT
            else -> RoSpecComparisonWinner.RIGHT
        }

        fun formatLpmAndFill(spec: RoMembraneInternetSpec): String {
            val lpm = RoMembraneCalculator.formatDecimalId(spec.lpmPerUnit, 2)
            val fill = RoMembraneSpecLookupService.format19LFillDuration(spec.gpdPerUnit.toDouble()) ?: "-"
            return "$lpm LPM ($fill)"
        }

        fun applicationLabel(type: RoMembraneApplicationType): String = when (type) {
            RoMembraneApplicationType.ULTRA_LOW_PRESSURE -> "Ultra Low Pressure"
            RoMembraneApplicationType.BRACKISH -> "Payau (Brackish)"
            RoMembraneApplicationType.FOULING_RESISTANT -> "Anti-Fouling (FR)"
            RoMembraneApplicationType.SEAWATER -> "Air Laut (SWRO)"
            RoMembraneApplicationType.RESIDENTIAL -> "Rumahan"
        }

        fun categoryLabel(category: RoMembraneCategory): String = when (category) {
            RoMembraneCategory.SIZE_4040 -> "4040 (4\"×40\")"
            RoMembraneCategory.SIZE_4021 -> "4021 (4\"×21\")"
            RoMembraneCategory.SIZE_8040 -> "8040 (8\"×40\")"
            RoMembraneCategory.RUMAHAN -> "Rumahan"
        }

        val leftArea = left.activeAreaSqFt?.let { "$it ft²" } ?: "-"
        val rightArea = right.activeAreaSqFt?.let { "$it ft²" } ?: "-"
        val areaWinner = if (left.activeAreaSqFt != null && right.activeAreaSqFt != null) {
            compareHigherBetter(left.activeAreaSqFt.toDouble(), right.activeAreaSqFt.toDouble())
        } else {
            RoSpecComparisonWinner.NEUTRAL
        }

        return listOf(
            RoSpecComparisonRow(
                metric = RoComparisonMetric.CATEGORY,
                leftValue = categoryLabel(left.category),
                rightValue = categoryLabel(right.category)
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.APPLICATION,
                leftValue = applicationLabel(left.applicationType),
                rightValue = applicationLabel(right.applicationType)
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.GPD,
                leftValue = "${RoMembraneCalculator.formatDecimalId(left.gpdPerUnit.toDouble(), 0)} GPD",
                rightValue = "${RoMembraneCalculator.formatDecimalId(right.gpdPerUnit.toDouble(), 0)} GPD",
                winner = compareHigherBetter(left.gpdPerUnit.toDouble(), right.gpdPerUnit.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.LPM_AND_19L,
                leftValue = formatLpmAndFill(left),
                rightValue = formatLpmAndFill(right),
                winner = compareHigherBetter(left.gpdPerUnit.toDouble(), right.gpdPerUnit.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.TEST_PRESSURE,
                leftValue = "${left.testPressurePsi} PSI",
                rightValue = "${right.testPressurePsi} PSI",
                winner = compareLowerBetter(left.testPressurePsi.toDouble(), right.testPressurePsi.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.MAX_PRESSURE,
                leftValue = "${left.maxOperatingPressurePsi} PSI",
                rightValue = "${right.maxOperatingPressurePsi} PSI",
                winner = compareHigherBetter(left.maxOperatingPressurePsi.toDouble(), right.maxOperatingPressurePsi.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.MAX_FEED_TDS,
                leftValue = "${RoMembraneCalculator.formatDecimalId(left.maxFeedTdsPpm.toDouble(), 0)} ppm",
                rightValue = "${RoMembraneCalculator.formatDecimalId(right.maxFeedTdsPpm.toDouble(), 0)} ppm",
                winner = compareHigherBetter(left.maxFeedTdsPpm.toDouble(), right.maxFeedTdsPpm.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.NOMINAL_REJECTION,
                leftValue = "${RoMembraneCalculator.formatDecimalId(left.nominalRejectionPercent, 1)}%",
                rightValue = "${RoMembraneCalculator.formatDecimalId(right.nominalRejectionPercent, 1)}%",
                winner = compareHigherBetter(left.nominalRejectionPercent, right.nominalRejectionPercent, 0.05)
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.MIN_REJECTION,
                leftValue = "${RoMembraneCalculator.formatDecimalId(left.minRejectionPercent, 1)}%",
                rightValue = "${RoMembraneCalculator.formatDecimalId(right.minRejectionPercent, 1)}%",
                winner = compareHigherBetter(left.minRejectionPercent, right.minRejectionPercent, 0.05)
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.ACTIVE_AREA,
                leftValue = leftArea,
                rightValue = rightArea,
                winner = areaWinner
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.TEST_RECOVERY,
                leftValue = "${left.testRecoveryPercent}% (maks ${left.maxRecoveryPercent}%)",
                rightValue = "${right.testRecoveryPercent}% (maks ${right.maxRecoveryPercent}%)"
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.MAX_DELTA_PSI,
                leftValue = "${left.maxDeltaPsi} PSI",
                rightValue = "${right.maxDeltaPsi} PSI"
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.FEED_SPACER,
                leftValue = "${left.feedSpacerMil} mil",
                rightValue = "${right.feedSpacerMil} mil",
                winner = compareHigherBetter(left.feedSpacerMil.toDouble(), right.feedSpacerMil.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.CIP_PH_RANGE,
                leftValue = left.cipSafePhRange,
                rightValue = right.cipSafePhRange
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.CIP_MAX_TEMP,
                leftValue = "${left.cipMaxTempCelsius}°C",
                rightValue = "${right.cipMaxTempCelsius}°C",
                winner = compareHigherBetter(left.cipMaxTempCelsius.toDouble(), right.cipMaxTempCelsius.toDouble())
            ),
            RoSpecComparisonRow(
                metric = RoComparisonMetric.DIMENSIONS,
                leftValue = left.dimensionsLabel,
                rightValue = right.dimensionsLabel
            )
        )
    }

    fun formatSpecSummaryText(spec: RoMembraneInternetSpec): String {
        val fill = RoMembraneSpecLookupService.format19LFillDuration(spec.gpdPerUnit.toDouble()) ?: "-"
        val lpm = RoMembraneCalculator.formatDecimalId(spec.lpmPerUnit, 2)
        val gpd = RoMembraneCalculator.formatDecimalId(spec.gpdPerUnit.toDouble(), 0)
        val tdsMax = RoMembraneCalculator.formatDecimalId(spec.maxFeedTdsPpm.toDouble(), 0)
        val rejNom = RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1)
        val rejMin = RoMembraneCalculator.formatDecimalId(spec.minRejectionPercent, 1)
        return buildString {
            appendLine("Datasheet Membran RO: ${spec.displayTitle}")
            appendLine("• Ukuran & Dimensi: ${spec.category.name.removePrefix("SIZE_")} (${spec.dimensionsLabel})")
            appendLine("• Kapasitas: $gpd GPD ($lpm LPM • isi 19L ≈ $fill)")
            appendLine("• Kondisi Uji: ${spec.resolvedTestConditionSummary}")
            appendLine("• Rejeksi Garam: $rejNom% nominal (min $rejMin%)")
            appendLine("• Batas Kerja: TDS <= $tdsMax ppm • Tekanan maks ${spec.maxOperatingPressurePsi} PSI • ΔP maks ${spec.maxDeltaPsi} PSI • Spacer ${spec.feedSpacerMil} mil")
            append("• Batas CIP: ${spec.cipSafePhRange} • Maks ${spec.cipMaxTempCelsius}°C • Klorin bebas < ${RoMembraneCalculator.formatDecimalId(spec.freeChlorineMaxPpm, 2)} ppm")
        }
    }

    fun formatComparisonSummaryText(
        left: RoMembraneInternetSpec,
        right: RoMembraneInternetSpec
    ): String {
        val rows = buildComparisonRows(left, right)
        return buildString {
            appendLine("Perbandingan Membran RO: ${left.displayTitle} vs ${right.displayTitle}")
            rows.forEach { row ->
                val mark = when (row.winner) {
                    RoSpecComparisonWinner.LEFT -> " [Unggul: ${left.modelCode}]"
                    RoSpecComparisonWinner.RIGHT -> " [Unggul: ${right.modelCode}]"
                    else -> ""
                }
                appendLine("• ${row.metric.name}: ${row.leftValue} | ${row.rightValue}$mark")
            }
        }.trim()
    }

    fun validateAndSanitizeInternetSpec(spec: RoMembraneInternetSpec): RoMembraneInternetSpec {
        val isSeawater = spec.applicationType == RoMembraneApplicationType.SEAWATER
        val (minGpd, maxGpd) = when (spec.category) {
            RoMembraneCategory.SIZE_4040 -> if (isSeawater) 1000 to 3600 else 1500 to 3600
            RoMembraneCategory.SIZE_4021 -> 500 to 1500
            RoMembraneCategory.SIZE_8040 -> if (isSeawater) 4500 to 16000 else 6000 to 16000
            RoMembraneCategory.RUMAHAN -> 25 to 1200
        }
        val safeGpd = spec.gpdPerUnit.coerceIn(minGpd, maxGpd)
        val safeTestPsi = when {
            isSeawater -> spec.testPressurePsi.coerceIn(500, 900)
            spec.category == RoMembraneCategory.RUMAHAN -> spec.testPressurePsi.coerceIn(45, 125)
            else -> spec.testPressurePsi.coerceIn(70, 300)
        }
        val safeMaxOpPsi = when {
            isSeawater -> spec.maxOperatingPressurePsi.coerceIn(750, 1200)
            spec.category == RoMembraneCategory.RUMAHAN -> spec.maxOperatingPressurePsi.coerceIn(125, 300)
            else -> spec.maxOperatingPressurePsi.coerceIn(300, 600)
        }
        val safeNominalRej = spec.nominalRejectionPercent.coerceIn(92.0, 99.9)
        val safeMinRej = spec.minRejectionPercent.coerceIn(88.0, safeNominalRej)
        val safeTestNaCl = if (isSeawater) {
            spec.testFeedNaClPpm.coerceIn(5000, 35000)
        } else {
            spec.testFeedNaClPpm.coerceIn(200, 5000)
        }
        val maxTdsCeiling = if (isSeawater) 45000 else 15000
        val safeMaxFeedTds = spec.maxFeedTdsPpm.coerceIn(safeTestNaCl, maxTdsCeiling)
        val safeTemp = spec.cipMaxTempCelsius.coerceIn(30, 50)
        val safeArea = spec.activeAreaSqFt?.takeIf { it in 10..500 }
        val safeTestRecovery = spec.testRecoveryPercent.coerceIn(5, 65)
        val safeMaxRecovery = spec.maxRecoveryPercent.coerceIn(safeTestRecovery, 75)
        val safeDeltaPsi = spec.maxDeltaPsi.coerceIn(5, 25)
        val safeSpacer = spec.feedSpacerMil.coerceIn(13, 45)
        val safeSdi = spec.maxFeedSdi.coerceIn(1, 5)
        val safeDims = spec.dimensionsLabel.trim().ifBlank {
            RoMembraneCatalogData.defaultDimensionsForCategory(spec.category, spec.modelCode)
        }
        val safeFeedHint = spec.maxFeedTdsHint.trim().ifBlank {
            "Aplikasi maks. ${RoMembraneCalculator.formatDecimalId(safeMaxFeedTds.toDouble(), 0)} ppm"
        }

        return spec.copy(
            gpdPerUnit = safeGpd,
            testPressurePsi = safeTestPsi,
            psiHint = "$safeTestPsi PSI",
            testFeedNaClPpm = safeTestNaCl,
            maxFeedTdsPpm = safeMaxFeedTds,
            maxFeedTdsHint = safeFeedHint,
            nominalRejectionPercent = safeNominalRej,
            minRejectionPercent = safeMinRej,
            cipMaxTempCelsius = safeTemp,
            maxOperatingPressurePsi = safeMaxOpPsi,
            activeAreaSqFt = safeArea,
            testRecoveryPercent = safeTestRecovery,
            maxRecoveryPercent = safeMaxRecovery,
            maxDeltaPsi = safeDeltaPsi,
            feedSpacerMil = safeSpacer,
            maxFeedSdi = safeSdi,
            dimensionsLabel = safeDims
        )
    }

    fun serializeCachedSpecs(specs: List<RoMembraneInternetSpec>): String {
        val limited = specs.take(60)
        return try {
            val arr = JSONArray()
            limited.forEach { spec ->
                val obj = JSONObject()
                    .put("id", spec.id)
                    .put("brand", spec.brand)
                    .put("modelCode", spec.modelCode)
                    .put("category", spec.category.name)
                    .put("gpdPerUnit", spec.gpdPerUnit)
                    .put("psiHint", spec.psiHint)
                    .put("maxFeedTdsPpm", spec.maxFeedTdsPpm)
                    .put("maxFeedTdsHint", spec.maxFeedTdsHint)
                    .put("nominalRejectionPercent", spec.nominalRejectionPercent)
                    .put("minRejectionPercent", spec.minRejectionPercent)
                    .put("testPressurePsi", spec.testPressurePsi)
                    .put("testFeedNaClPpm", spec.testFeedNaClPpm)
                    .put("activeAreaSqFt", spec.activeAreaSqFt ?: 0)
                    .put("operatingPhRange", spec.operatingPhRange)
                    .put("cipSafePhRange", spec.cipSafePhRange)
                    .put("cipMaxTempCelsius", spec.cipMaxTempCelsius)
                    .put("maxOperatingPressurePsi", spec.maxOperatingPressurePsi)
                    .put("freeChlorineMaxPpm", spec.freeChlorineMaxPpm)
                    .put("notes", spec.notes)
                    .put("isFromInternet", spec.isFromInternet)
                    .put("applicationType", spec.applicationType.name)
                    .put("testRecoveryPercent", spec.testRecoveryPercent)
                    .put("maxRecoveryPercent", spec.maxRecoveryPercent)
                    .put("maxDeltaPsi", spec.maxDeltaPsi)
                    .put("feedSpacerMil", spec.feedSpacerMil)
                    .put("maxFeedSdi", spec.maxFeedSdi)
                    .put("dimensionsLabel", spec.dimensionsLabel)
                    .put("isCustomLocal", spec.isCustomLocal)
                arr.put(obj)
            }
            arr.toString()
        } catch (_: Throwable) {
            limited.joinToString(separator = "\n") { spec ->
                listOf(
                    spec.id,
                    spec.brand,
                    spec.modelCode,
                    spec.category.name,
                    spec.gpdPerUnit.toString(),
                    spec.psiHint,
                    spec.maxFeedTdsPpm.toString(),
                    spec.maxFeedTdsHint,
                    spec.nominalRejectionPercent.toString(),
                    spec.cipSafePhRange,
                    spec.cipMaxTempCelsius.toString(),
                    spec.notes.replace("\n", " "),
                    spec.isFromInternet.toString(),
                    spec.minRejectionPercent.toString(),
                    spec.testPressurePsi.toString(),
                    spec.testFeedNaClPpm.toString(),
                    (spec.activeAreaSqFt ?: 0).toString(),
                    spec.operatingPhRange,
                    spec.maxOperatingPressurePsi.toString(),
                    spec.freeChlorineMaxPpm.toString(),
                    spec.applicationType.name,
                    spec.testRecoveryPercent.toString(),
                    spec.maxRecoveryPercent.toString(),
                    spec.maxDeltaPsi.toString(),
                    spec.feedSpacerMil.toString(),
                    spec.maxFeedSdi.toString(),
                    spec.dimensionsLabel,
                    spec.isCustomLocal.toString()
                ).joinToString(separator = "\t")
            }
        }
    }

    fun deserializeCachedSpecs(rawJson: String?): List<RoMembraneInternetSpec> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) {
            return parseTabSeparatedSpecs(trimmed)
        }
        return try {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val brand = obj.optString("brand", "").trim()
                    val modelCode = obj.optString("modelCode", "").trim()
                    if (brand.isEmpty() && modelCode.isEmpty()) continue
                    val category = RoMembraneCategory.fromLegacyOrName(obj.optString("category", "SIZE_4040"))
                    val gpd = obj.optInt("gpdPerUnit", 2400).coerceIn(25, 25000)
                    val maxFeedTds = obj.optInt("maxFeedTdsPpm", 2000)
                    val notes = obj.optString("notes", "")
                    val nominalRej = obj.optDouble("nominalRejectionPercent", 99.0)
                    val defaultTestPsi = if (category == RoMembraneCategory.RUMAHAN) 60 else 150
                    val defaultMaxOpPsi = if (category == RoMembraneCategory.RUMAHAN) 300 else 600
                    val rawArea = obj.optInt("activeAreaSqFt", 0)
                    val appType = parseApplicationTypeOrInfer(
                        raw = obj.optString("applicationType", ""),
                        category = category,
                        maxFeedTdsPpm = maxFeedTds,
                        modelCode = modelCode,
                        notes = notes
                    )
                    val defaultTestRec = RoMembraneCatalogData.defaultTestRecoveryForCategory(category, gpd)
                    add(
                        RoMembraneInternetSpec(
                            id = obj.optString("id", "cached_${normalizeCode(brand)}_${normalizeCode(modelCode)}"),
                            brand = brand,
                            modelCode = modelCode,
                            category = category,
                            gpdPerUnit = gpd,
                            psiHint = obj.optString("psiHint", "$defaultTestPsi PSI"),
                            maxFeedTdsPpm = maxFeedTds,
                            maxFeedTdsHint = obj.optString("maxFeedTdsHint", "Aplikasi < 2.000 ppm"),
                            nominalRejectionPercent = nominalRej,
                            minRejectionPercent = obj.optDouble("minRejectionPercent", (nominalRej - 0.5).coerceAtLeast(90.0)),
                            testPressurePsi = obj.optInt("testPressurePsi", parseFirstPsiFromHint(obj.optString("psiHint", "")) ?: defaultTestPsi),
                            testFeedNaClPpm = obj.optInt("testFeedNaClPpm", if (category == RoMembraneCategory.RUMAHAN) 250 else 1500),
                            activeAreaSqFt = if (rawArea > 0) rawArea else null,
                            operatingPhRange = obj.optString("operatingPhRange", "pH 3,0 – 10,0"),
                            cipSafePhRange = obj.optString("cipSafePhRange", "pH 2,0 – 12,0"),
                            cipMaxTempCelsius = obj.optInt("cipMaxTempCelsius", 45),
                            maxOperatingPressurePsi = obj.optInt("maxOperatingPressurePsi", defaultMaxOpPsi),
                            freeChlorineMaxPpm = obj.optDouble("freeChlorineMaxPpm", 0.1),
                            notes = notes,
                            isFromInternet = obj.optBoolean("isFromInternet", false),
                            applicationType = appType,
                            testRecoveryPercent = obj.optInt("testRecoveryPercent", defaultTestRec),
                            maxRecoveryPercent = obj.optInt("maxRecoveryPercent", RoMembraneCatalogData.defaultMaxRecoveryForCategory(category)),
                            maxDeltaPsi = obj.optInt("maxDeltaPsi", RoMembraneCatalogData.defaultDeltaPsiForCategory(category)),
                            feedSpacerMil = obj.optInt("feedSpacerMil", RoMembraneCatalogData.defaultFeedSpacerForApplication(appType, category)),
                            maxFeedSdi = obj.optInt("maxFeedSdi", 5),
                            dimensionsLabel = obj.optString("dimensionsLabel", "").ifBlank {
                                RoMembraneCatalogData.defaultDimensionsForCategory(category, modelCode)
                            },
                            isCustomLocal = obj.optBoolean("isCustomLocal", false)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parseTabSeparatedSpecs(raw: String): List<RoMembraneInternetSpec> {
        return raw.lines().mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size < 13) return@mapNotNull null
            val brand = parts[1].trim()
            val modelCode = parts[2].trim()
            if (brand.isEmpty() && modelCode.isEmpty()) return@mapNotNull null
            val category = RoMembraneCategory.fromLegacyOrName(parts[3])
            val gpd = (parts[4].toIntOrNull() ?: 2400).coerceIn(25, 25000)
            val maxFeedTds = parts[6].toIntOrNull() ?: 2000
            val notes = parts[11]
            val nominalRej = parts[8].toDoubleOrNull() ?: 99.0
            val defaultTestPsi = if (category == RoMembraneCategory.RUMAHAN) 60 else 150
            val defaultMaxOpPsi = if (category == RoMembraneCategory.RUMAHAN) 300 else 600
            val rawArea = parts.getOrNull(16)?.toIntOrNull() ?: 0
            val appType = parseApplicationTypeOrInfer(
                raw = parts.getOrNull(20).orEmpty(),
                category = category,
                maxFeedTdsPpm = maxFeedTds,
                modelCode = modelCode,
                notes = notes
            )
            RoMembraneInternetSpec(
                id = parts[0].ifBlank { "cached_${normalizeCode(brand)}_${normalizeCode(modelCode)}" },
                brand = brand,
                modelCode = modelCode,
                category = category,
                gpdPerUnit = gpd,
                psiHint = parts[5].ifBlank { "$defaultTestPsi PSI" },
                maxFeedTdsPpm = maxFeedTds,
                maxFeedTdsHint = parts[7].ifBlank { "Aplikasi < 2.000 ppm" },
                nominalRejectionPercent = nominalRej,
                minRejectionPercent = parts.getOrNull(13)?.toDoubleOrNull()
                    ?: (nominalRej - 0.5).coerceAtLeast(90.0),
                testPressurePsi = parts.getOrNull(14)?.toIntOrNull()
                    ?: parseFirstPsiFromHint(parts[5])
                    ?: defaultTestPsi,
                testFeedNaClPpm = parts.getOrNull(15)?.toIntOrNull()
                    ?: if (category == RoMembraneCategory.RUMAHAN) 250 else 1500,
                activeAreaSqFt = if (rawArea > 0) rawArea else null,
                operatingPhRange = parts.getOrNull(17)?.ifBlank { "pH 3,0 – 10,0" } ?: "pH 3,0 – 10,0",
                cipSafePhRange = parts[9].ifBlank { "pH 2,0 – 12,0" },
                cipMaxTempCelsius = parts[10].toIntOrNull() ?: 45,
                maxOperatingPressurePsi = parts.getOrNull(18)?.toIntOrNull() ?: defaultMaxOpPsi,
                freeChlorineMaxPpm = parts.getOrNull(19)?.toDoubleOrNull() ?: 0.1,
                notes = notes,
                isFromInternet = parts[12].toBooleanStrictOrNull() ?: false,
                applicationType = appType,
                testRecoveryPercent = parts.getOrNull(21)?.toIntOrNull()
                    ?: RoMembraneCatalogData.defaultTestRecoveryForCategory(category, gpd),
                maxRecoveryPercent = parts.getOrNull(22)?.toIntOrNull()
                    ?: RoMembraneCatalogData.defaultMaxRecoveryForCategory(category),
                maxDeltaPsi = parts.getOrNull(23)?.toIntOrNull()
                    ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(category),
                feedSpacerMil = parts.getOrNull(24)?.toIntOrNull()
                    ?: RoMembraneCatalogData.defaultFeedSpacerForApplication(appType, category),
                maxFeedSdi = parts.getOrNull(25)?.toIntOrNull() ?: 5,
                dimensionsLabel = parts.getOrNull(26)?.ifBlank { null }
                    ?: RoMembraneCatalogData.defaultDimensionsForCategory(category, modelCode),
                isCustomLocal = parts.getOrNull(27)?.toBooleanStrictOrNull() ?: false
            )
        }
    }

    private fun parseApplicationTypeOrInfer(
        raw: String,
        category: RoMembraneCategory,
        maxFeedTdsPpm: Int,
        modelCode: String,
        notes: String
    ): RoMembraneApplicationType {
        return RoMembraneApplicationType.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: RoMembraneCatalogData.inferApplicationType(category, maxFeedTdsPpm, modelCode, notes)
    }

    private fun parseFirstPsiFromHint(hint: String): Int? {
        return Regex("""(\d{2,3})""").find(hint)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun normalizeCode(raw: String): String {
        return raw.lowercase().filter { it.isLetterOrDigit() }
    }
}
