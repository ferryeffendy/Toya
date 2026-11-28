package com.example.util

/**
 * Klasifikasi jenis aplikasi membran RO berdasarkan tekanan kerja, toleransi TDS air baku,
 * dan ketahanan terhadap kekeruhan/fouling.
 */
enum class RoMembraneApplicationType {
    ULTRA_LOW_PRESSURE,
    BRACKISH,
    FOULING_RESISTANT,
    SEAWATER,
    RESIDENTIAL
}

/**
 * Penyimpanan data katalog datasheet resmi pabrikan membran RO beserta alias stiker lapangan
 * dan helper nilai standar hidrolik per kategori ukuran elemen.
 *
 * Dataset katalog dieksternalkan ke resource classpath `/ro_membrane_catalog.tsv` agar tetap
 * ringan dibaca secara sinkron baik di runtime Android maupun plain-JVM unit test.
 */
object RoMembraneCatalogData {

    private const val CATALOG_RESOURCE_PATH = "/ro_membrane_catalog.tsv"

    private data class CatalogBundle(
        val popularBrands: List<String>,
        val legacyAliases: Map<String, Pair<String, String>>,
        val legacyStaleGpdByModel: Map<String, Set<Int>>,
        val builtInSpecs: List<RoMembraneInternetSpec>
    )

    private val catalogBundle: CatalogBundle by lazy { loadCatalogFromResource() }

    val POPULAR_BRANDS: List<String>
        get() = catalogBundle.popularBrands

    /**
     * Pemetaan kode seri legacy atau singkatan stiker lapangan ke merek & kode seri resmi datasheet.
     */
    val LEGACY_MODEL_ALIASES: Map<String, Pair<String, String>>
        get() = catalogBundle.legacyAliases

    /**
     * Nilai GPD katalog lama yang keliru untuk mendeteksi kebutuhan pembaruan otomatis saat migrasi cache.
     */
    val LEGACY_STALE_GPD_BY_MODEL: Map<String, Set<Int>>
        get() = catalogBundle.legacyStaleGpdByModel

    val BUILT_IN_SPECS: List<RoMembraneInternetSpec>
        get() = catalogBundle.builtInSpecs

    private fun loadCatalogFromResource(): CatalogBundle {
        val stream = RoMembraneCatalogData::class.java.getResourceAsStream(CATALOG_RESOURCE_PATH)
            ?: Thread.currentThread().contextClassLoader?.getResourceAsStream(CATALOG_RESOURCE_PATH.removePrefix("/"))
            ?: error("Missing RO membrane catalog resource: $CATALOG_RESOURCE_PATH")

        val brands = mutableListOf<String>()
        val aliases = linkedMapOf<String, Pair<String, String>>()
        val staleGpd = linkedMapOf<String, Set<Int>>()
        val specs = mutableListOf<RoMembraneInternetSpec>()

        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { rawLine ->
                val line = rawLine.trimEnd('\r', '\n')
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val parts = line.split('\t')
                when (parts.firstOrNull()) {
                    "BRAND" -> if (parts.size >= 2) {
                        brands.add(parts[1])
                    }
                    "ALIAS" -> if (parts.size >= 4) {
                        aliases[parts[1]] = parts[2] to parts[3]
                    }
                    "STALE_GPD" -> if (parts.size >= 3) {
                        val values = parts[2].split(',')
                            .mapNotNull { it.trim().toIntOrNull() }
                            .toSet()
                        if (values.isNotEmpty()) {
                            staleGpd[parts[1]] = values
                        }
                    }
                    "SPEC" -> if (parts.size >= 20) {
                        specs.add(parseSpecRow(parts))
                    }
                }
            }
        }

        return CatalogBundle(
            popularBrands = brands.toList(),
            legacyAliases = aliases.toMap(),
            legacyStaleGpdByModel = staleGpd.toMap(),
            builtInSpecs = specs.toList()
        )
    }

    private fun parseSpecRow(cols: List<String>): RoMembraneInternetSpec {
        val category = RoMembraneCategory.valueOf(cols[4])
        val gpdPerUnit = cols[5].toInt()
        val maxFeedTdsPpm = cols[7].toInt()
        val modelCode = cols[3]
        val notes = cols[19]
        val resolvedAppType = cols.getOrNull(20)?.takeIf { it.isNotBlank() }
            ?.let { RoMembraneApplicationType.valueOf(it) }
            ?: inferApplicationType(
                category = category,
                maxFeedTdsPpm = maxFeedTdsPpm,
                modelCode = modelCode,
                notes = notes
            )
        val resolvedTestRecovery = cols.getOrNull(21)?.toIntOrNull()
            ?: defaultTestRecoveryForCategory(category = category, gpdPerUnit = gpdPerUnit)
        val resolvedFeedSpacer = cols.getOrNull(22)?.toIntOrNull()
            ?: defaultFeedSpacerForApplication(appType = resolvedAppType, category = category)

        return RoMembraneInternetSpec(
            id = cols[1],
            brand = cols[2],
            modelCode = modelCode,
            category = category,
            gpdPerUnit = gpdPerUnit,
            psiHint = cols[6],
            maxFeedTdsPpm = maxFeedTdsPpm,
            maxFeedTdsHint = cols[8],
            nominalRejectionPercent = cols[9].toDouble(),
            minRejectionPercent = cols[10].toDouble(),
            testPressurePsi = cols[11].toInt(),
            testFeedNaClPpm = cols[12].toInt(),
            activeAreaSqFt = cols[13].takeIf { it.isNotBlank() }?.toIntOrNull(),
            operatingPhRange = cols[14],
            cipSafePhRange = cols[15],
            cipMaxTempCelsius = cols[16].toInt(),
            maxOperatingPressurePsi = cols[17].toInt(),
            freeChlorineMaxPpm = cols[18].toDouble(),
            notes = notes,
            applicationType = resolvedAppType,
            testRecoveryPercent = resolvedTestRecovery,
            feedSpacerMil = resolvedFeedSpacer
        )
    }

    fun inferApplicationType(
        category: RoMembraneCategory,
        maxFeedTdsPpm: Int,
        modelCode: String,
        notes: String = ""
    ): RoMembraneApplicationType {
        if (category == RoMembraneCategory.RUMAHAN) return RoMembraneApplicationType.RESIDENTIAL
        val norm = modelCode.uppercase()
        val lowerNotes = notes.lowercase()
        return when {
            norm.contains("SW") || maxFeedTdsPpm >= 20000 -> RoMembraneApplicationType.SEAWATER
            norm.contains("FR") || norm.contains("FLN") || norm.contains("AFR") ||
                lowerNotes.contains("fouling") || lowerNotes.contains("anti-fouling") ->
                RoMembraneApplicationType.FOULING_RESISTANT
            maxFeedTdsPpm >= 4000 || norm.contains("BW") || norm.contains("LP") ||
                norm.contains("CPA") || norm.contains("TM710") || norm.contains("TM720") ||
                norm.contains("BE") || norm.contains("HR-4040") ->
                RoMembraneApplicationType.BRACKISH
            else -> RoMembraneApplicationType.ULTRA_LOW_PRESSURE
        }
    }

    fun defaultTestRecoveryForCategory(
        category: RoMembraneCategory,
        gpdPerUnit: Int = 0
    ): Int {
        return when (category) {
            RoMembraneCategory.SIZE_4021 -> 8
            RoMembraneCategory.RUMAHAN -> if (gpdPerUnit >= 800) 50 else 15
            RoMembraneCategory.SIZE_4040, RoMembraneCategory.SIZE_8040 -> 15
        }
    }

    fun defaultMaxRecoveryForCategory(category: RoMembraneCategory): Int {
        return when (category) {
            RoMembraneCategory.SIZE_4021 -> 10
            RoMembraneCategory.SIZE_4040, RoMembraneCategory.SIZE_8040 -> 15
            RoMembraneCategory.RUMAHAN -> 50
        }
    }

    fun defaultDeltaPsiForCategory(category: RoMembraneCategory): Int {
        return when (category) {
            RoMembraneCategory.SIZE_4040, RoMembraneCategory.SIZE_4021 -> 15
            RoMembraneCategory.SIZE_8040 -> 15
            RoMembraneCategory.RUMAHAN -> 10
        }
    }

    fun defaultFeedSpacerForApplication(
        appType: RoMembraneApplicationType,
        category: RoMembraneCategory
    ): Int {
        return when {
            category == RoMembraneCategory.RUMAHAN -> 20
            appType == RoMembraneApplicationType.FOULING_RESISTANT -> 34
            appType == RoMembraneApplicationType.SEAWATER -> 28
            else -> 28
        }
    }

    fun defaultDimensionsForCategory(
        category: RoMembraneCategory,
        modelCode: String = ""
    ): String {
        val upper = modelCode.uppercase()
        return when (category) {
            RoMembraneCategory.SIZE_4040 -> "4\" × 40\" (101 × 1016 mm)"
            RoMembraneCategory.SIZE_4021 -> if (upper.contains("2540")) {
                "2,5\" × 40\" (61 × 1016 mm)"
            } else {
                "4\" × 21\" (101 × 533 mm)"
            }
            RoMembraneCategory.SIZE_8040 -> "8\" × 40\" (201 × 1016 mm)"
            RoMembraneCategory.RUMAHAN -> when {
                upper.contains("3213") -> "3,2\" × 13\" (81 × 330 mm)"
                upper.contains("3013") -> "3,0\" × 13\" (76 × 330 mm)"
                upper.contains("3012") -> "3,0\" × 12\" (76 × 305 mm)"
                upper.contains("2812") -> "2,8\" × 12\" (71 × 305 mm)"
                upper.contains("2012") -> "2,0\" × 12\" (51 × 305 mm)"
                else -> "1,8\" × 12\" (46 × 298 mm)"
            }
        }
    }
}
