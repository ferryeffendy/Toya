package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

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

/**
 * Layanan katalog datasheet resmi pabrikan 100% offline-first untuk membran RO,
 * dilengkapi pemetaan alias kode stiker lapangan, perbandingan side-by-side,
 * serta migrasi otomatis & penyimpanan cache lokal spesifikasi kustom.
 */
object RoMembraneSpecLookupService {

    const val CATALOG_VERSION = 3

    private const val GALLON_19L_VOLUME = 19.0

    val POPULAR_BRANDS: List<String>
        get() = RoMembraneCatalogData.POPULAR_BRANDS

    private val LEGACY_MODEL_ALIASES: Map<String, Pair<String, String>>
        get() = RoMembraneCatalogData.LEGACY_MODEL_ALIASES

    private val LEGACY_STALE_GPD_BY_MODEL: Map<String, Set<Int>>
        get() = RoMembraneCatalogData.LEGACY_STALE_GPD_BY_MODEL

    val BUILT_IN_SPECS: List<RoMembraneInternetSpec>
        get() = RoMembraneCatalogData.BUILT_IN_SPECS

    /**
     * Membersihkan dan memigrasikan cache lokal dari versi katalog lama ke [CATALOG_VERSION].
     * Menghapus entri hasil tebakan (`inferred_*`) dan entri duplikat yang kini tersedia resmi di [BUILT_IN_SPECS],
     * namun tetap mempertahankan spesifikasi kustom lokal ([RoMembraneInternetSpec.isCustomLocal]) dan
     * entri kustom lama yang valid.
     */
    fun migrateCachedSpecs(
        cachedSpecs: List<RoMembraneInternetSpec>,
        storedVersion: Int
    ): List<RoMembraneInternetSpec> {
        if (cachedSpecs.isEmpty()) return emptyList()
        if (storedVersion >= CATALOG_VERSION) return cachedSpecs

        val builtInKeys = BUILT_IN_SPECS.map { specKey(it.brand, it.modelCode) }.toSet()
        val builtInModels = BUILT_IN_SPECS.map { normalizeCode(it.modelCode) }.toSet()

        return cachedSpecs.filter { spec ->
            if (spec.isCustomLocal) return@filter true
            val isInferred = spec.id.startsWith("inferred_", ignoreCase = true)
            val normModel = normalizeCode(spec.modelCode)
            val isLegacyAlias = LEGACY_MODEL_ALIASES.containsKey(normModel) ||
                LEGACY_MODEL_ALIASES.containsKey(normalizeCode("${spec.brand}${spec.modelCode}"))
            val isBuiltInOverride = builtInKeys.contains(specKey(spec.brand, spec.modelCode)) ||
                builtInModels.contains(normModel)
            !isInferred && !isLegacyAlias && !isBuiltInOverride && spec.isFromInternet
        }
    }

    /**
     * Memeriksa apakah angka GPD yang tersimpan pada konfigurasi lama merupakan nilai katalog usang
     * untuk seri membran resmi tertentu, sehingga perlu diperbarui otomatis saat migrasi cache.
     */
    fun isLegacyStaleGpdForSpec(spec: RoMembraneInternetSpec, savedGpd: String): Boolean {
        val parsed = savedGpd.trim().toIntOrNull() ?: return false
        val normModel = normalizeCode(spec.modelCode)
        val staleSet = LEGACY_STALE_GPD_BY_MODEL[normModel] ?: return false
        return parsed in staleSet && parsed != spec.gpdPerUnit
    }

    /**
     * Mengembalikan daftar saran merek berdasarkan ketikan pengguna dan cache lokal.
     */
    fun filterBrands(
        brandQuery: String,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): List<String> {
        val allBrands = (POPULAR_BRANDS + BUILT_IN_SPECS.map { it.brand } + cachedSpecs.map { it.brand })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val cleanQuery = brandQuery.trim()
        if (cleanQuery.isEmpty()) return allBrands

        val matched = allBrands.filter { brand ->
            brand.contains(cleanQuery, ignoreCase = true)
        }
        return matched.ifEmpty { allBrands }
    }

    /**
     * Mengembalikan daftar saran tipe/seri membran berdasarkan merek dan ketikan tipe.
     * Spesifikasi kustom eksplisit pengguna dan katalog datasheet resmi diprioritaskan di atas cache legacy.
     */
    fun filterModels(
        brandQuery: String,
        modelQuery: String,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): List<RoMembraneInternetSpec> {
        val combined = mergedCatalog(cachedSpecs)
        val cleanBrand = brandQuery.trim()
        val cleanModel = modelQuery.trim()

        val brandFiltered = if (cleanBrand.isNotEmpty()) {
            val matchingBrand = combined.filter { spec ->
                spec.brand.contains(cleanBrand, ignoreCase = true) ||
                    cleanBrand.contains(spec.brand, ignoreCase = true)
            }
            matchingBrand.ifEmpty { combined }
        } else {
            combined
        }

        if (cleanModel.isEmpty()) return brandFiltered

        val aliasTarget = resolveLegacyAlias(cleanBrand, cleanModel)
        val effectiveQuery = aliasTarget?.second ?: cleanModel

        val modelMatched = rankSpecsByQuery(brandFiltered, effectiveQuery, cleanModel)
        if (modelMatched.isNotEmpty()) return modelMatched

        return rankSpecsByQuery(combined, effectiveQuery, cleanModel)
    }

    /**
     * Menyaring katalog lengkap berdasarkan pencarian multi-kata/alias, kategori ukuran,
     * jenis aplikasi (ULP, Payau, Anti-Fouling, Air Laut, Rumahan), serta filter kustom lokal.
     */
    fun filterCatalogSpecs(
        query: String = "",
        categoryFilter: RoMembraneCategory? = null,
        applicationFilter: RoMembraneApplicationType? = null,
        customOnly: Boolean = false,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): List<RoMembraneInternetSpec> {
        val combined = mergedCatalog(cachedSpecs)
        val filteredByFacets = combined.filter { spec ->
            (categoryFilter == null || spec.category == categoryFilter) &&
                (applicationFilter == null || spec.applicationType == applicationFilter) &&
                (!customOnly || spec.isCustomLocal || spec.isFromInternet)
        }

        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return filteredByFacets

        val alias = resolveLegacyAlias("", cleanQuery)
        val effectiveAliasModel = alias?.second
        return rankSpecsByQuery(
            specs = filteredByFacets,
            primaryQuery = effectiveAliasModel ?: cleanQuery,
            rawQuery = cleanQuery
        )
    }

    /**
     * Mencari spesifikasi dari katalog resmi bawaan atau cache lokal yang cocok dengan merek/kode tipe,
     * termasuk pemetaan otomatis kode alias legacy (mis. `RE4040-UL` -> `RE4040-BLN`, `BW30-8040` -> `BW30-400`).
     */
    fun findMatchingLocalSpec(
        brandQuery: String,
        modelQuery: String,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): RoMembraneInternetSpec? {
        val cleanBrand = brandQuery.trim()
        val cleanModel = modelQuery.trim()
        if (cleanBrand.isEmpty() && cleanModel.isEmpty()) return null

        val combined = mergedCatalog(cachedSpecs)

        // 0. Resolusi alias kode seri legacy terlebih dahulu
        val alias = resolveLegacyAlias(cleanBrand, cleanModel)
        val targetBrand = alias?.first ?: cleanBrand
        val targetModel = alias?.second ?: cleanModel

        if (targetModel.isNotEmpty()) {
            // 1. Exact match pada modelCode dan brand (jika brand diisi)
            combined.firstOrNull { spec ->
                spec.modelCode.equals(targetModel, ignoreCase = true) &&
                    (targetBrand.isEmpty() ||
                        spec.brand.contains(targetBrand, ignoreCase = true) ||
                        targetBrand.contains(spec.brand, ignoreCase = true))
            }?.let { return it }

            // 2. Exact match pada modelCode lintas brand (deteksi merek otomatis dari kode stiker)
            combined.firstOrNull { spec ->
                spec.modelCode.equals(targetModel, ignoreCase = true) ||
                    spec.displayTitle.equals(targetModel, ignoreCase = true)
            }?.let { return it }

            // 3. Normalized alphanumeric match (mis. "ulp214040" == "ULP21-4040")
            val normModel = normalizeCode(targetModel)
            if (normModel.length >= 4) {
                combined.firstOrNull { spec ->
                    normalizeCode(spec.modelCode) == normModel ||
                        normalizeCode(spec.displayTitle) == normModel
                }?.let { return it }
            }

            // 4. Normalized prefix match untuk input cepat (mis. "sw21" -> "SW21-4040", "sw30" -> "SW30-4040")
            if (normModel.length in 2..8) {
                combined.firstOrNull { spec ->
                    (targetBrand.isEmpty() ||
                        spec.brand.contains(targetBrand, ignoreCase = true) ||
                        targetBrand.contains(spec.brand, ignoreCase = true)) &&
                        normalizeCode(spec.modelCode).startsWith(normModel)
                }?.let { return it }
            }
        }
        return null
    }

    /**
     * Merekomendasikan seri membran alternatif yang tahan TDS lebih tinggi apabila TDS Air Baku
     * melampaui rentang aplikasi tipe membran saat ini.
     */
    fun recommendAlternativeForHighTds(
        currentSpec: RoMembraneInternetSpec,
        feedTdsPpm: Double,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): RoMembraneInternetSpec? {
        if (!feedTdsPpm.isFinite() || feedTdsPpm <= currentSpec.maxFeedTdsPpm) return null
        val combined = mergedCatalog(cachedSpecs)
        return combined
            .filter {
                it.id != currentSpec.id &&
                    it.category == currentSpec.category &&
                    it.maxFeedTdsPpm >= feedTdsPpm
            }
            .sortedWith(
                compareByDescending<RoMembraneInternetSpec> {
                    it.brand.equals(currentSpec.brand, ignoreCase = true)
                }.thenBy { it.maxFeedTdsPpm }
            )
            .firstOrNull()
    }

    /**
     * Menghitung estimasi TDS Air Jadi ideal berdasarkan TDS Air Baku dan persentase rejeksi nominal pabrikan.
     */
    fun estimateIdealPermeateTdsPpm(
        feedTdsPpm: Double,
        nominalRejectionPercent: Double
    ): Double? {
        if (!feedTdsPpm.isFinite() || feedTdsPpm <= 0.0) return null
        val safeRejection = nominalRejectionPercent.coerceIn(85.0, 99.9)
        val estimated = feedTdsPpm * (1.0 - safeRejection / 100.0)
        return estimated.coerceAtLeast(1.0)
    }

    /**
     * Menghitung batas atas TDS Air Jadi sehat berdasarkan persentase rejeksi minimum garansi pabrikan.
     */
    fun estimateHealthyTdsThresholdPpm(
        feedTdsPpm: Double,
        spec: RoMembraneInternetSpec
    ): Double? {
        val ideal = estimateIdealPermeateTdsPpm(feedTdsPpm, spec.nominalRejectionPercent) ?: return null
        val safeMinRej = spec.minRejectionPercent.coerceIn(85.0, spec.nominalRejectionPercent)
        val maxHealthy = (feedTdsPpm * (1.0 - safeMinRej / 100.0)).coerceAtLeast(ideal)
        return maxHealthy.coerceAtLeast(5.0)
    }

    fun calculateSaltPassagePercent(rejectionPercent: Double): Double {
        return (100.0 - rejectionPercent).coerceIn(0.1, 20.0)
    }

    /**
     * Menghitung estimasi waktu pengisian 1 galon (19 Liter) dalam detik untuk 1 tabung membran.
     */
    fun estimate19LFillSeconds(gpdPerUnit: Double): Int? {
        val lpm = RoMembraneCalculator.convertGpdToLpm(gpdPerUnit)
        if (lpm <= 0.0) return null
        val seconds = (GALLON_19L_VOLUME / lpm) * 60.0
        return if (seconds.isFinite() && seconds > 0.0) seconds.roundToInt().coerceAtLeast(1) else null
    }

    /**
     * Memformat durasi pengisian 1 galon 19L menjadi teks ringkas (misal "3 mnt 1 dtk" atau "45 dtk").
     */
    fun format19LFillDuration(gpdPerUnit: Double): String? {
        val totalSeconds = estimate19LFillSeconds(gpdPerUnit) ?: return null
        val hours = totalSeconds / 3600
        val remAfterHours = totalSeconds % 3600
        val minutes = remAfterHours / 60
        val remSeconds = remAfterHours % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours jam $minutes mnt"
            hours > 0 -> "$hours jam"
            minutes <= 0 -> "$totalSeconds dtk"
            remSeconds == 0 -> "$minutes mnt"
            else -> "$minutes mnt $remSeconds dtk"
        }
    }

    /**
     * Membangun daftar baris perbandingan teknis side-by-side antara dua datasheet membran.
     */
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
            val fill = format19LFillDuration(spec.gpdPerUnit.toDouble()) ?: "-"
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

    /**
     * Memformat ringkasan datasheet tunggal untuk disalin ke clipboard/WhatsApp.
     */
    fun formatSpecSummaryText(spec: RoMembraneInternetSpec): String {
        val fill = format19LFillDuration(spec.gpdPerUnit.toDouble()) ?: "-"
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

    /**
     * Memformat ringkasan perbandingan dua membran untuk disalin ke clipboard.
     */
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

    /**
     * Mengambil spesifikasi teknis resmi dari katalog lokal 100% offline tanpa koneksi internet.
     */
    suspend fun lookupSpecFromInternet(
        brandQuery: String,
        modelQuery: String,
        cachedSpecs: List<RoMembraneInternetSpec> = emptyList()
    ): Result<RoMembraneInternetSpec> = withContext(Dispatchers.IO) {
        val cleanBrand = brandQuery.trim()
        val cleanModel = modelQuery.trim()
        if (cleanBrand.isEmpty() && cleanModel.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Pilih atau ketik merek dan tipe membran terlebih dahulu.")
            )
        }

        val localSpec = findMatchingLocalSpec(cleanBrand, cleanModel, cachedSpecs)
            ?: findMatchingLocalSpec("", cleanModel, cachedSpecs)

        if (localSpec != null) {
            return@withContext Result.success(localSpec)
        }

        val candidates = filterModels(cleanBrand, cleanModel, cachedSpecs)
        if (candidates.isNotEmpty()) {
            return@withContext Result.success(candidates.first())
        }

        Result.failure(
            IllegalStateException("Seri membran '$cleanModel' belum terdaftar di katalog. Anda dapat menyimpannya sebagai datasheet kustom offline.")
        )
    }

    /**
     * Memvalidasi kewajaran fisik spesifikasi membran agar bebas angka di luar batas pabrikan.
     * Elemen Air Laut (SEAWATER) memiliki rentang tekanan uji & TDS yang lebih tinggi dari air tawar/payau.
     */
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

    /**
     * Mengonversi daftar spesifikasi kustom di cache lokal ke JSON string untuk disimpan di SharedPreferences.
     */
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
            // Fallback pure-JVM serialization untuk unit test non-Robolectric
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

    /**
     * Membaca kembali daftar spesifikasi membran yang tersimpan di cache lokal SharedPreferences.
     * Kompatibel mundur dengan format cache v1 & v2.
     */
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

    private fun mergedCatalog(cachedSpecs: List<RoMembraneInternetSpec>): List<RoMembraneInternetSpec> {
        val customUserSpecs = cachedSpecs.filter { it.isCustomLocal }
        val legacyOtherCached = cachedSpecs.filter { !it.isCustomLocal }
        return mergeSpecs(customUserSpecs + BUILT_IN_SPECS, legacyOtherCached)
    }

    private fun rankSpecsByQuery(
        specs: List<RoMembraneInternetSpec>,
        primaryQuery: String,
        rawQuery: String
    ): List<RoMembraneInternetSpec> {
        val tokens = rawQuery.trim()
            .lowercase()
            .split(Regex("[\\s/]+"))
            .filter { it.isNotBlank() }
        val normPrimary = normalizeCode(primaryQuery)
        val normRaw = normalizeCode(rawQuery)

        return specs.mapNotNull { spec ->
            val titleLower = spec.displayTitle.lowercase()
            val modelLower = spec.modelCode.lowercase()
            val brandLower = spec.brand.lowercase()
            val notesLower = spec.notes.lowercase()
            val tdsHintLower = spec.maxFeedTdsHint.lowercase()
            val psiHintLower = spec.psiHint.lowercase()
            val spacerLower = "${spec.feedSpacerMil} mil"
            val dimsLower = spec.dimensionsLabel.lowercase()
            val gpdText = spec.gpdPerUnit.toString()
            val normModel = normalizeCode(spec.modelCode)
            val normTitle = normalizeCode(spec.displayTitle)

            val allTokensMatch = tokens.isNotEmpty() && tokens.all { token ->
                val normToken = normalizeCode(token)
                titleLower.contains(token) ||
                    notesLower.contains(token) ||
                    tdsHintLower.contains(token) ||
                    psiHintLower.contains(token) ||
                    spacerLower.contains(token) ||
                    dimsLower.contains(token) ||
                    gpdText.contains(token) ||
                    (normToken.length >= 2 && (normTitle.contains(normToken) || normModel.contains(normToken)))
            }

            val directMatch = spec.modelCode.contains(primaryQuery, ignoreCase = true) ||
                spec.displayTitle.contains(primaryQuery, ignoreCase = true) ||
                spec.modelCode.contains(rawQuery, ignoreCase = true) ||
                spec.displayTitle.contains(rawQuery, ignoreCase = true) ||
                gpdText.contains(rawQuery, ignoreCase = true) ||
                (normPrimary.length >= 2 && (normModel.contains(normPrimary) || normTitle.contains(normPrimary))) ||
                (normRaw.length >= 2 && (normModel.contains(normRaw) || normTitle.contains(normRaw)))

            if (!allTokensMatch && !directMatch) return@mapNotNull null

            val score = when {
                spec.modelCode.equals(primaryQuery, ignoreCase = true) ||
                    normModel == normPrimary -> 100
                modelLower.startsWith(primaryQuery.lowercase()) ||
                    normModel.startsWith(normPrimary) -> 80
                spec.displayTitle.contains(primaryQuery, ignoreCase = true) ||
                    brandLower.contains(rawQuery.lowercase()) -> 60
                allTokensMatch -> 40
                else -> 20
            }
            spec to score
        }
            .sortedWith(
                compareByDescending<Pair<RoMembraneInternetSpec, Int>> { it.second }
                    .thenByDescending { it.first.isCustomLocal }
            )
            .map { it.first }
    }

    private fun resolveLegacyAlias(brand: String, model: String): Pair<String, String>? {
        val normModel = normalizeCode(model)
        val normCombined = normalizeCode("$brand$model")
        return LEGACY_MODEL_ALIASES[normModel] ?: LEGACY_MODEL_ALIASES[normCombined]
    }

    private fun parseFirstPsiFromHint(hint: String): Int? {
        return Regex("""(\d{2,3})""").find(hint)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun mergeSpecs(
        primary: List<RoMembraneInternetSpec>,
        secondary: List<RoMembraneInternetSpec>
    ): List<RoMembraneInternetSpec> {
        val seen = HashSet<String>()
        val result = ArrayList<RoMembraneInternetSpec>(primary.size + secondary.size)
        for (spec in primary + secondary) {
            val key = specKey(spec.brand, spec.modelCode)
            if (seen.add(key)) {
                result.add(spec)
            }
        }
        return result
    }

    private fun specKey(brand: String, modelCode: String): String {
        return "${normalizeCode(brand)}_${normalizeCode(modelCode)}"
    }

    private fun normalizeCode(raw: String): String {
        return raw.lowercase().filter { it.isLetterOrDigit() }
    }
}
