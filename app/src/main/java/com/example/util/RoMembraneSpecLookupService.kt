package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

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

        val alias = resolveLegacyAlias(cleanBrand, cleanModel)
        val targetBrand = alias?.first ?: cleanBrand
        val targetModel = alias?.second ?: cleanModel

        if (targetModel.isNotEmpty()) {
            combined.firstOrNull { spec ->
                spec.modelCode.equals(targetModel, ignoreCase = true) &&
                    (targetBrand.isEmpty() ||
                        spec.brand.contains(targetBrand, ignoreCase = true) ||
                        targetBrand.contains(spec.brand, ignoreCase = true))
            }?.let { return it }

            combined.firstOrNull { spec ->
                spec.modelCode.equals(targetModel, ignoreCase = true) ||
                    spec.displayTitle.equals(targetModel, ignoreCase = true)
            }?.let { return it }

            val normModel = normalizeCode(targetModel)
            if (normModel.length >= 4) {
                combined.firstOrNull { spec ->
                    normalizeCode(spec.modelCode) == normModel ||
                        normalizeCode(spec.displayTitle) == normModel
                }?.let { return it }
            }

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

    fun buildComparisonRows(
        left: RoMembraneInternetSpec,
        right: RoMembraneInternetSpec
    ): List<RoSpecComparisonRow> = RoMembraneSpecComparisonAndSerializer.buildComparisonRows(left, right)

    fun formatSpecSummaryText(spec: RoMembraneInternetSpec): String =
        RoMembraneSpecComparisonAndSerializer.formatSpecSummaryText(spec)

    fun formatComparisonSummaryText(
        left: RoMembraneInternetSpec,
        right: RoMembraneInternetSpec
    ): String = RoMembraneSpecComparisonAndSerializer.formatComparisonSummaryText(left, right)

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

    fun validateAndSanitizeInternetSpec(spec: RoMembraneInternetSpec): RoMembraneInternetSpec =
        RoMembraneSpecComparisonAndSerializer.validateAndSanitizeInternetSpec(spec)

    fun serializeCachedSpecs(specs: List<RoMembraneInternetSpec>): String =
        RoMembraneSpecComparisonAndSerializer.serializeCachedSpecs(specs)

    fun deserializeCachedSpecs(rawJson: String?): List<RoMembraneInternetSpec> =
        RoMembraneSpecComparisonAndSerializer.deserializeCachedSpecs(rawJson)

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
