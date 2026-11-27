package com.example.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * Status kesehatan membran RO berdasarkan hasil evaluasi Rejeksi TDS dan Penurunan Flow.
 */
enum class RoMembraneStatus {
    SEHAT,
    WASPADA,
    KRITIS
}

/**
 * Klasifikasi akar penyebab penurunan performa membran RO (TDS vs Flow vs Gabungan).
 */
enum class RoDiagnosisCause {
    OPTIMAL,
    FLOW_DEGRADED,
    TDS_DEGRADED,
    BOTH_DEGRADED
}

/**
 * Pengelompokan ukuran fisik membran RO (4040, 4021, 8040, Rumahan).
 */
enum class RoMembraneCategory {
    SIZE_4040,
    SIZE_4021,
    SIZE_8040,
    RUMAHAN;

    companion object {
        /**
         * Mengonversi nama string (termasuk nilai legacy) menjadi enum kategori ukuran membran.
         */
        fun fromLegacyOrName(name: String?): RoMembraneCategory {
            if (name == null) return SIZE_4040
            return when (name) {
                "SIZE_4040", "DEPOT_4021_4040" -> SIZE_4040
                "SIZE_4021" -> SIZE_4021
                "SIZE_8040", "INDUSTRI_8040" -> SIZE_8040
                "RUMAHAN", "RUMAHAN_KAFE" -> RUMAHAN
                else -> entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SIZE_4040
            }
        }
    }
}

/**
 * Jenis kesalahan validasi input pada Kalkulator Kesehatan Membran RO.
 */
enum class RoValidationFieldError {
    REQUIRED,
    MUST_BE_GREATER_THAN_ZERO,
    CANNOT_BE_NEGATIVE,
    INVALID_NUMBER,
    TDS_JADI_EXCEEDS_BAKU,
    PAIR_REQUIRED_WITH_FLOW,
    PAIR_REQUIRED_WITH_GPD,
    OUT_OF_SAFE_RANGE
}

/**
 * Preset kapasitas membran RO populer berbasis datasheet resmi pabrikan.
 */
data class RoMembranePreset(
    val id: String,
    val category: RoMembraneCategory,
    val gpdPerUnit: Int,
    val seriesCode: String,
    val psiHint: String,
    val maxFeedTdsHint: String,
    val maxFeedTdsPpm: Int = 2000,
    val typeName: String? = null,
    val shortTypeLabel: String = typeName ?: seriesCode,
    val brandReference: String? = null,
    val testPressurePsi: Int = 150,
    val testFeedNaClPpm: Int = 1500,
    val nominalRejectionPercent: Double = 99.0,
    val minRejectionPercent: Double = 98.5
)

/**
 * Hasil perhitungan diagnostik kesehatan membran RO lengkap dengan dukungan normalisasi
 * tekanan (NDP dua sisi) dan suhu air (TCF ASTM D4516 / DuPont FilmTec).
 */
data class RoMembraneResult(
    val tdsBakuPpm: Double,
    val tdsJadiPpm: Double,
    val rejectionPercent: Double,
    val parallelCount: Int,
    val gpdPerUnit: Double?,
    val totalGpd: Double?,
    val standardFlowLpm: Double?,
    val actualFlowLpm: Double?,
    val flowDropPercent: Double?,
    val presetTypeName: String?,
    val presetPsiHint: String? = null,
    val presetMaxFeedTdsPpm: Int? = null,
    val status: RoMembraneStatus,
    val tdsStatus: RoMembraneStatus = status,
    val flowStatus: RoMembraneStatus? = null,
    val diagnosisCause: RoDiagnosisCause = RoDiagnosisCause.OPTIMAL,
    val isFeedTdsAbovePresetLimit: Boolean = false,
    val isTdsJadiHigherThanBaku: Boolean = false,
    val isFlowAboveStandard: Boolean = false,
    val isFlowAbnormallyHigh: Boolean = false,
    val isOperatingPsiAboveSpecLimit: Boolean = false,
    val isFeedTempAboveSpecLimit: Boolean = false,
    val specMaxOperatingPsi: Int? = null,
    val specMaxTempCelsius: Int? = null,
    val nominalRejectionPercent: Double? = null,
    val minRejectionPercent: Double? = null,
    val actualOperatingPsi: Double? = null,
    val feedTempCelsius: Double? = null,
    val temperatureCorrectionFactor: Double? = null,
    val correctedStandardFlowLpm: Double? = null,
    val isFlowNormalized: Boolean = false,
    val isNormalizedFlowCapped: Boolean = false,
    val isWithinManufacturerTolerance: Boolean = false,
    val isOperatingPsiBelowOsmotic: Boolean = false,
    val expectedHealthyTdsThresholdPpm: Double? = null
)

/**
 * Keluaran validasi dan perhitungan Kalkulator Kesehatan Membran RO.
 */
sealed class RoMembraneEvaluationOutcome {
    data class Success(val result: RoMembraneResult) : RoMembraneEvaluationOutcome()
    data class ValidationError(
        val tdsBakuError: RoValidationFieldError? = null,
        val tdsJadiError: RoValidationFieldError? = null,
        val gpdError: RoValidationFieldError? = null,
        val flowAktualError: RoValidationFieldError? = null,
        val operatingPsiError: RoValidationFieldError? = null,
        val feedTempError: RoValidationFieldError? = null
    ) : RoMembraneEvaluationOutcome()
}

/**
 * Utilitas logika murni untuk menghitung kesehatan membran Reverse Osmosis (RO).
 * Mendukung spesifikasi datasheet resmi pabrikan, evaluasi rejeksi adaptif,
 * serta normalisasi debit opsional berbasis ASTM D4516 (TCF suhu DuPont FilmTec & NDP dua sisi).
 */
object RoMembraneCalculator {

    const val LITERS_PER_GALLON = 3.78541
    const val MINUTES_PER_DAY = 1440.0
    const val MIN_PARALLEL_MEMBRANES = 1
    const val MAX_PARALLEL_MEMBRANES = 20
    const val PURE_PERMEATE_TDS_MAX_PPM = 10.0
    const val FLOW_DROP_WARNING_PERCENT = 15.0
    const val FLOW_DROP_CRITICAL_PERCENT = 25.0
    const val FLOW_ABNORMALLY_HIGH_EXCESS_PERCENT = 20.0
    const val STANDARD_TEST_TEMP_CELSIUS = 25.0
    const val MIN_VALID_TEMP_CELSIUS = 2.0
    const val MAX_VALID_TEMP_CELSIUS = 45.0
    const val MIN_VALID_OPERATING_PSI = 10.0
    const val MAX_VALID_OPERATING_PSI = 600.0
    private val THOUSANDS_DOT_PATTERN = Regex("""^[+-]?[1-9]\d{0,2}(\.\d{3})+$""")
    private const val OSMOTIC_PSI_PER_PPM_NACL_AT_25C = 0.011
    private const val LAB_FEED_CONCENTRATION_FACTOR = 1.08
    private const val ACTUAL_FEED_CONCENTRATION_FACTOR = 1.35
    const val MAX_UPWARD_NORMALIZATION_MULTIPLIER = 1.20
    const val MAX_PHYSICAL_FLOW_LPM_RUMAHAN = 3.2
    const val MAX_PHYSICAL_FLOW_LPM_4021 = 3.6
    const val MAX_PHYSICAL_FLOW_LPM_4040 = 9.0
    const val MAX_PHYSICAL_FLOW_LPM_8040 = 40.0
    private const val THRESHOLD_EPSILON = 1e-6
    private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

    val POPULAR_PRESETS: List<RoMembranePreset> = listOf(
        // Ukuran 1: Membran 4040 (Standar Utama Depot Air Minum AMIU) — 5 Tipe
        RoMembranePreset(
            id = "4040_ulp",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2600,
            seriesCode = "ULP21-4040 / RE4040-BLN",
            psiHint = "150 PSI",
            maxFeedTdsHint = "Aplikasi < 2.000 ppm (Uji lab 1.500 ppm NaCl)",
            maxFeedTdsPpm = 2000,
            typeName = "4040 ULP",
            shortTypeLabel = "ULP",
            brandReference = "Vontron ULP21-4040 (100 ft²) / CSM RE4040-BLN / LG BW 4040 ES",
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0
        ),
        RoMembranePreset(
            id = "4040_lp",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2400,
            seriesCode = "LP21-4040 / TW30-4040 / BW30-4040",
            psiHint = "225 PSI",
            maxFeedTdsHint = "Aplikasi payau s.d. 8.000 ppm (Uji lab 2.000 ppm NaCl)",
            maxFeedTdsPpm = 8000,
            typeName = "4040 LP",
            shortTypeLabel = "LP",
            brandReference = "Vontron LP21-4040 / DuPont FilmTec BW30 & TW30 / CSM RE4040-BE",
            testPressurePsi = 225,
            testFeedNaClPpm = 2000,
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.3
        ),
        RoMembranePreset(
            id = "4040_xlp",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2000,
            seriesCode = "XLP11-4040",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "4040 XLP",
            shortTypeLabel = "XLP",
            brandReference = "Vontron XLP11-4040 (85 ft²) / CSM RE4040-BLF",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 98.0,
            minRejectionPercent = 97.5
        ),
        RoMembranePreset(
            id = "4040_xle",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2600,
            seriesCode = "FilmTec XLE-4040",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "4040 XLE",
            shortTypeLabel = "XLE",
            brandReference = "DuPont FilmTec XLE-4040 (87 ft²) / LG BW 4040 UES",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 99.0,
            minRejectionPercent = 97.0
        ),
        RoMembranePreset(
            id = "4040_taptec",
            category = RoMembraneCategory.SIZE_4040,
            gpdPerUnit = 2800,
            seriesCode = "TapTec LC HF-4040",
            psiHint = "150 PSI",
            maxFeedTdsHint = "Aplikasi < 2.000 ppm (Uji lab 1.500 ppm NaCl)",
            maxFeedTdsPpm = 2000,
            typeName = "4040 TapTec",
            shortTypeLabel = "TapTec",
            brandReference = "DuPont TapTec LC HF-4040 (High-Flow Drinking Water)",
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            nominalRejectionPercent = 99.0,
            minRejectionPercent = 98.5
        ),

        // Ukuran 2: Membran 4021 (Depot Skala Ringkas) — 2 Tipe
        RoMembranePreset(
            id = "4021_ulp",
            category = RoMembraneCategory.SIZE_4021,
            gpdPerUnit = 950,
            seriesCode = "ULP21-4021 / RE4021-BLN",
            psiHint = "150 PSI",
            maxFeedTdsHint = "Aplikasi < 2.000 ppm (Uji lab 1.500 ppm NaCl)",
            maxFeedTdsPpm = 2000,
            typeName = "4021 ULP",
            shortTypeLabel = "ULP",
            brandReference = "Vontron ULP21-4021 (950 GPD) / CSM RE4021-BLN (1.050 GPD)",
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            nominalRejectionPercent = 99.0,
            minRejectionPercent = 98.5
        ),
        RoMembranePreset(
            id = "4021_lp",
            category = RoMembraneCategory.SIZE_4021,
            gpdPerUnit = 900,
            seriesCode = "LP21-4021 / RE4021-BE",
            psiHint = "225 PSI",
            maxFeedTdsHint = "Aplikasi s.d. 5.000 ppm (Uji lab 2.000 ppm NaCl)",
            maxFeedTdsPpm = 5000,
            typeName = "4021 LP",
            shortTypeLabel = "LP",
            brandReference = "Vontron LP21-4021 (900 GPD) / CSM RE4021-BE (1.000 GPD)",
            testPressurePsi = 225,
            testFeedNaClPpm = 2000,
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0
        ),

        // Ukuran 3: Membran 8040 (Industri / AMDK Pabrik) — 4 Tipe
        RoMembranePreset(
            id = "8040_lp",
            category = RoMembraneCategory.SIZE_8040,
            gpdPerUnit = 9600,
            seriesCode = "LP21-8040 / BW30-400",
            psiHint = "225 PSI",
            maxFeedTdsHint = "Aplikasi payau s.d. 8.000 ppm (Uji lab 2.000 ppm NaCl)",
            maxFeedTdsPpm = 8000,
            typeName = "8040 LP",
            shortTypeLabel = "LP",
            brandReference = "Vontron LP21-8040 (9.600 GPD) / FilmTec BW30-400 (10.500 GPD)",
            testPressurePsi = 225,
            testFeedNaClPpm = 2000,
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.3
        ),
        RoMembranePreset(
            id = "8040_ulp22",
            category = RoMembraneCategory.SIZE_8040,
            gpdPerUnit = 12100,
            seriesCode = "ULP22-8040",
            psiHint = "150 PSI",
            maxFeedTdsHint = "Aplikasi < 2.000 ppm (Uji lab 1.500 ppm NaCl)",
            maxFeedTdsPpm = 2000,
            typeName = "8040 ULP 22",
            shortTypeLabel = "ULP 22",
            brandReference = "Vontron ULP22-8040 (400 ft²)",
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            nominalRejectionPercent = 99.0,
            minRejectionPercent = 98.5
        ),
        RoMembranePreset(
            id = "8040_ulp32",
            category = RoMembraneCategory.SIZE_8040,
            gpdPerUnit = 10500,
            seriesCode = "ULP32-8040",
            psiHint = "150 PSI",
            maxFeedTdsHint = "Aplikasi < 2.000 ppm (Uji lab 1.500 ppm NaCl)",
            maxFeedTdsPpm = 2000,
            typeName = "8040 ULP 32",
            shortTypeLabel = "ULP 32",
            brandReference = "Vontron ULP32-8040 (400 ft² — High Rejection)",
            testPressurePsi = 150,
            testFeedNaClPpm = 1500,
            nominalRejectionPercent = 99.5,
            minRejectionPercent = 99.0
        ),
        RoMembranePreset(
            id = "8040_xlp",
            category = RoMembraneCategory.SIZE_8040,
            gpdPerUnit = 12800,
            seriesCode = "XLP12-8040",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "8040 XLP",
            shortTypeLabel = "XLP",
            brandReference = "Vontron XLP12-8040 (400 ft²)",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 99.2,
            minRejectionPercent = 97.5
        ),

        // Ukuran 4: Membran Rumahan & Kafe (1812 / 2012 / 3012 / 3013) — 10 Tipe
        RoMembranePreset(
            id = "gpd_50",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 50,
            seriesCode = "1812-50",
            psiHint = "60 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 250 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "1812-50",
            shortTypeLabel = "50 GPD",
            brandReference = "FilmTec TW30-1812-50 (50 PSI) / Vontron ULP1812-50 (60 PSI)",
            testPressurePsi = 60,
            testFeedNaClPpm = 250,
            nominalRejectionPercent = 97.5,
            minRejectionPercent = 96.0
        ),
        RoMembranePreset(
            id = "gpd_75",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 75,
            seriesCode = "1812-75",
            psiHint = "60 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 250 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "1812-75",
            shortTypeLabel = "75 GPD",
            brandReference = "FilmTec TW30-1812-75 (50 PSI) / Vontron ULP1812-75 (60 PSI)",
            testPressurePsi = 60,
            testFeedNaClPpm = 250,
            nominalRejectionPercent = 97.5,
            minRejectionPercent = 96.0
        ),
        RoMembranePreset(
            id = "gpd_100",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 100,
            seriesCode = "ULP2012-100",
            psiHint = "60 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 250 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "2012-100",
            shortTypeLabel = "100 GPD",
            brandReference = "Vontron ULP2012-100 / FilmTec 100 GPD",
            testPressurePsi = 60,
            testFeedNaClPpm = 250,
            nominalRejectionPercent = 97.5,
            minRejectionPercent = 95.0
        ),
        RoMembranePreset(
            id = "gpd_200",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 200,
            seriesCode = "2812/3012-200",
            psiHint = "70 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 250 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3012-200",
            shortTypeLabel = "200 GPD",
            brandReference = "Vontron ULP2812/3012-200",
            testPressurePsi = 70,
            testFeedNaClPpm = 250,
            nominalRejectionPercent = 97.0,
            minRejectionPercent = 95.0
        ),
        RoMembranePreset(
            id = "gpd_300",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 300,
            seriesCode = "3012-300",
            psiHint = "80 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 250 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3012-300",
            shortTypeLabel = "300 GPD",
            brandReference = "Vontron ULP3012-300",
            testPressurePsi = 80,
            testFeedNaClPpm = 250,
            nominalRejectionPercent = 97.0,
            minRejectionPercent = 95.0
        ),
        RoMembranePreset(
            id = "gpd_400",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 400,
            seriesCode = "ULP3013-400",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3013-400",
            shortTypeLabel = "400 GPD",
            brandReference = "Vontron ULP3013-400",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 95.0,
            minRejectionPercent = 93.0
        ),
        RoMembranePreset(
            id = "gpd_500",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 500,
            seriesCode = "3013-500",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3013-500",
            shortTypeLabel = "500 GPD",
            brandReference = "Vontron / CSM 3013-500",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 97.0,
            minRejectionPercent = 95.0
        ),
        RoMembranePreset(
            id = "gpd_600",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 600,
            seriesCode = "ULP3013-600",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3013-600",
            shortTypeLabel = "600 GPD",
            brandReference = "Vontron ULP3013-600",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 98.0,
            minRejectionPercent = 96.0
        ),
        RoMembranePreset(
            id = "gpd_800",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 800,
            seriesCode = "ULP3013-800",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3013-800",
            shortTypeLabel = "800 GPD",
            brandReference = "Vontron ULP3013-800",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 97.0,
            minRejectionPercent = 95.0
        ),
        RoMembranePreset(
            id = "gpd_1000",
            category = RoMembraneCategory.RUMAHAN,
            gpdPerUnit = 1000,
            seriesCode = "3013/3213-1000",
            psiHint = "100 PSI",
            maxFeedTdsHint = "Aplikasi < 1.000 ppm (Uji lab 500 ppm NaCl)",
            maxFeedTdsPpm = 1000,
            typeName = "3213-1000",
            shortTypeLabel = "1000 GPD",
            brandReference = "Vontron 3213-1000",
            testPressurePsi = 100,
            testFeedNaClPpm = 500,
            nominalRejectionPercent = 97.0,
            minRejectionPercent = 95.0
        )
    )

    private val PRESETS_BY_ID: Map<String, RoMembranePreset> = POPULAR_PRESETS.associateBy { it.id }
    private val PRESETS_BY_CATEGORY: Map<RoMembraneCategory, List<RoMembranePreset>> =
        POPULAR_PRESETS.groupBy { it.category }

    /**
     * Mengembalikan daftar preset membran yang termasuk ke dalam kategori tertentu dalam O(1).
     */
    fun presetsForCategory(category: RoMembraneCategory): List<RoMembranePreset> {
        return PRESETS_BY_CATEGORY[category].orEmpty()
    }

    /**
     * Mencari preset berdasarkan ID uniknya dalam O(1) dengan normalisasi ID versi legacy.
     */
    fun findPresetById(id: String?): RoMembranePreset? {
        if (id.isNullOrBlank()) return null
        val normalizedId = when (id) {
            "4040_ulp_lp" -> "4040_ulp"
            "4040_lp21" -> "4040_lp"
            "8040_lp21" -> "8040_lp"
            "8040_xlp12" -> "8040_xlp"
            else -> id
        }
        return PRESETS_BY_ID[normalizedId]
    }

    /**
     * Mem-parsing teks angka pengguna dengan dukungan format lokal Indonesia
     * (koma atau titik desimal, serta titik pemisah ribuan seperti `"1.200"` atau `"2.800"` bila [allowThousandsDot] aktif).
     */
    fun parseDecimalInput(raw: String, allowThousandsDot: Boolean = false): Double? {
        val cleaned = raw.trim().replace(" ", "")
        if (cleaned.isEmpty()) return null
        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.count { it == '.' } > 1 -> {
                if (THOUSANDS_DOT_PATTERN.matches(cleaned)) cleaned.replace(".", "") else return null
            }
            allowThousandsDot && THOUSANDS_DOT_PATTERN.matches(cleaned) -> {
                cleaned.replace(".", "")
            }
            else -> cleaned.replace(',', '.')
        }
        val parsed = normalized.toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) parsed else null
    }

    /**
     * Mengonversi total kapasitas membran dari GPD (Gallon Per Day) menjadi LPM (Liter Per Menit).
     */
    fun convertGpdToLpm(totalGpd: Double): Double {
        if (!totalGpd.isFinite() || totalGpd <= 0.0) return 0.0
        return (totalGpd * LITERS_PER_GALLON) / MINUTES_PER_DAY
    }

    /**
     * Menghitung debit aktual dalam LPM dari volume wadah (Liter) dan durasi stopwatch (Detik).
     */
    fun calculateFlowLpmFromStopwatch(volumeLiters: Double, elapsedSeconds: Double): Double? {
        if (!volumeLiters.isFinite() || !elapsedSeconds.isFinite()) return null
        if (volumeLiters <= 0.0 || elapsedSeconds <= 0.0) return null
        val lpm = (volumeLiters / elapsedSeconds) * 60.0
        return if (lpm.isFinite()) lpm else null
    }

    /**
     * Menghitung Temperature Correction Factor (TCF) resmi DuPont FilmTec / ASTM D4516
     * relatif terhadap suhu uji standar 25°C (298 K).
     * - Untuk T >= 25°C: TCF = exp(2640 * (1/298 - 1/(273 + T)))
     * - Untuk T < 25°C:  TCF = exp(3020 * (1/298 - 1/(273 + T)))
     * Semakin hangat air (> 25°C), TCF > 1 (debit ekspektasi meningkat); semakin dingin (< 25°C), TCF < 1.
     */
    fun calculateTemperatureCorrectionFactor(tempCelsius: Double): Double {
        if (!tempCelsius.isFinite()) return 1.0
        val clamped = tempCelsius.coerceIn(MIN_VALID_TEMP_CELSIUS, MAX_VALID_TEMP_CELSIUS)
        val coeff = if (clamped >= STANDARD_TEST_TEMP_CELSIUS) 2640.0 else 3020.0
        return exp(coeff * ((1.0 / 298.0) - (1.0 / (273.0 + clamped))))
    }

    /**
     * Memperkirakan tekanan osmotik (PSI) larutan air berdasarkan TDS (ppm) dan suhu (°C).
     */
    fun estimateOsmoticPressurePsi(tdsPpm: Double, tempCelsius: Double = STANDARD_TEST_TEMP_CELSIUS): Double {
        if (!tdsPpm.isFinite() || tdsPpm <= 0.0) return 0.0
        val safeTemp = if (tempCelsius.isFinite()) tempCelsius else STANDARD_TEST_TEMP_CELSIUS
        val tempKelvinRatio = (273.0 + safeTemp.coerceIn(MIN_VALID_TEMP_CELSIUS, MAX_VALID_TEMP_CELSIUS)) / 298.0
        val result = tdsPpm * OSMOTIC_PSI_PER_PPM_NACL_AT_25C * tempKelvinRatio
        return if (result.isFinite() && result >= 0.0) result else 0.0
    }

    /**
     * Menghitung batas fisik realistis debit permeat maksimum (LPM) untuk konfigurasi membran
     * guna mencegah ekstrapolasi linear tak masuk akal pada tekanan & suhu tinggi
     * (mis. 1x membran 4040 secara fisik dibatasi hidrolik pipa inti & polarisasi konsentrasi ≤ 9,0 LPM).
     */
    fun maxRealisticFlowLpm(
        gpdPerUnit: Double,
        parallelCount: Int = 1,
        category: RoMembraneCategory? = null
    ): Double {
        if (!gpdPerUnit.isFinite() || gpdPerUnit <= 0.0) return 0.0
        val safeParallel = parallelCount.coerceIn(MIN_PARALLEL_MEMBRANES, MAX_PARALLEL_MEMBRANES)
        val unitStdLpm = convertGpdToLpm(gpdPerUnit)
        val categoryHydraulicCapPerUnit = when (category) {
            RoMembraneCategory.RUMAHAN -> MAX_PHYSICAL_FLOW_LPM_RUMAHAN
            RoMembraneCategory.SIZE_4021 -> MAX_PHYSICAL_FLOW_LPM_4021
            RoMembraneCategory.SIZE_4040 -> MAX_PHYSICAL_FLOW_LPM_4040
            RoMembraneCategory.SIZE_8040 -> MAX_PHYSICAL_FLOW_LPM_8040
            null -> when {
                gpdPerUnit <= 1000.0 -> MAX_PHYSICAL_FLOW_LPM_RUMAHAN
                gpdPerUnit <= 1500.0 -> MAX_PHYSICAL_FLOW_LPM_4021
                gpdPerUnit <= 4000.0 -> MAX_PHYSICAL_FLOW_LPM_4040
                else -> MAX_PHYSICAL_FLOW_LPM_8040
            }
        }
        val unitRealisticMax = minOf(
            unitStdLpm * MAX_UPWARD_NORMALIZATION_MULTIPLIER,
            categoryHydraulicCapPerUnit
        )
        return unitRealisticMax * safeParallel
    }

    private fun logMeanFeedConcentrationFactor(testRecoveryPercent: Int?): Double {
        if (testRecoveryPercent == null) return LAB_FEED_CONCENTRATION_FACTOR
        val recoveryFraction = (testRecoveryPercent / 100.0).coerceIn(0.05, 0.70)
        return (-ln(1.0 - recoveryFraction) / recoveryFraction).coerceIn(1.02, 1.85)
    }

    private fun computeNetDrivingActualPsi(
        actualOperatingPsi: Double,
        tdsBakuPpm: Double,
        tdsJadiPpm: Double,
        effectiveTempCelsius: Double
    ): Double {
        if (!actualOperatingPsi.isFinite() || !tdsBakuPpm.isFinite() || !tdsJadiPpm.isFinite()) return 0.0
        val safeTemp = if (effectiveTempCelsius.isFinite()) effectiveTempCelsius else STANDARD_TEST_TEMP_CELSIUS
        val actualAvgFeedTds = tdsBakuPpm * ACTUAL_FEED_CONCENTRATION_FACTOR
        val actualOsmoticDiff = (
            estimateOsmoticPressurePsi(actualAvgFeedTds, safeTemp) -
                estimateOsmoticPressurePsi(tdsJadiPpm, safeTemp)
            ).coerceAtLeast(0.0)
        val hydraulicLossPsi = (actualOperatingPsi * 0.04).coerceIn(2.0, 8.0)
        val ndp = actualOperatingPsi - actualOsmoticDiff - hydraulicLossPsi
        return if (ndp.isFinite()) ndp else 0.0
    }

    private fun computeNormalizedFlowWithCapStatus(
        standardLabFlowLpm: Double,
        testPressurePsi: Int?,
        testFeedNaClPpm: Int?,
        actualOperatingPsi: Double?,
        tdsBakuPpm: Double,
        tdsJadiPpm: Double,
        feedTempCelsius: Double?,
        parallelCount: Int,
        gpdPerUnit: Double?,
        category: RoMembraneCategory? = null,
        testRecoveryPercent: Int? = null
    ): Pair<Double, Boolean> {
        if (!standardLabFlowLpm.isFinite() || standardLabFlowLpm <= 0.0) {
            return standardLabFlowLpm to false
        }

        val effectiveTemp = feedTempCelsius ?: STANDARD_TEST_TEMP_CELSIUS
        val tcf = if (feedTempCelsius != null) {
            calculateTemperatureCorrectionFactor(effectiveTemp)
        } else {
            1.0
        }

        val ndpRatio = if (actualOperatingPsi != null && actualOperatingPsi > 0.0 && testPressurePsi != null && testPressurePsi > 0) {
            val labFactor = logMeanFeedConcentrationFactor(testRecoveryPercent)
            val labAvgFeedTds = (testFeedNaClPpm ?: 1500).toDouble() * labFactor
            val labOsmotic = estimateOsmoticPressurePsi(labAvgFeedTds, STANDARD_TEST_TEMP_CELSIUS)
            val netActual = computeNetDrivingActualPsi(
                actualOperatingPsi = actualOperatingPsi,
                tdsBakuPpm = tdsBakuPpm,
                tdsJadiPpm = tdsJadiPpm,
                effectiveTempCelsius = effectiveTemp
            )
            val ndpLab = (testPressurePsi.toDouble() - labOsmotic).coerceAtLeast(10.0)
            val ndpActual = netActual.coerceAtLeast(5.0)
            (ndpActual / ndpLab).coerceIn(0.15, 2.0)
        } else {
            1.0
        }

        val uncapped = standardLabFlowLpm * ndpRatio * tcf
        if (!uncapped.isFinite() || uncapped <= 0.0) {
            return standardLabFlowLpm to false
        }

        val maxAllowed = if (gpdPerUnit != null && gpdPerUnit > 0.0) {
            maxRealisticFlowLpm(gpdPerUnit, parallelCount, category)
        } else {
            standardLabFlowLpm * MAX_UPWARD_NORMALIZATION_MULTIPLIER
        }

        return if (uncapped > maxAllowed + THRESHOLD_EPSILON) {
            maxAllowed to true
        } else {
            uncapped to false
        }
    }

    /**
     * Menghitung debit ekspektasi (LPM) yang telah dinormalisasi terhadap kondisi operasi aktual
     * (Tekanan Kerja Aktual PSI & Suhu Air Baku °C) menggunakan NDP dua sisi, faktor konsentrasi
     * feed-concentrate (berbasis recovery uji lab), rugi tekanan hidrolik, TCF ASTM D4516, serta batas fisik elemen.
     */
    fun calculateNormalizedStandardFlowLpm(
        standardLabFlowLpm: Double,
        testPressurePsi: Int?,
        testFeedNaClPpm: Int?,
        actualOperatingPsi: Double?,
        tdsBakuPpm: Double,
        tdsJadiPpm: Double,
        feedTempCelsius: Double?,
        parallelCount: Int = 1,
        gpdPerUnit: Double? = null,
        category: RoMembraneCategory? = null,
        testRecoveryPercent: Int? = null
    ): Double {
        return computeNormalizedFlowWithCapStatus(
            standardLabFlowLpm = standardLabFlowLpm,
            testPressurePsi = testPressurePsi,
            testFeedNaClPpm = testFeedNaClPpm,
            actualOperatingPsi = actualOperatingPsi,
            tdsBakuPpm = tdsBakuPpm,
            tdsJadiPpm = tdsJadiPpm,
            feedTempCelsius = feedTempCelsius,
            parallelCount = parallelCount,
            gpdPerUnit = gpdPerUnit,
            category = category,
            testRecoveryPercent = testRecoveryPercent
        ).first
    }

    /**
     * Memvalidasi seluruh input mentah pengguna lalu menjalankan perhitungan diagnosis membran RO.
     * Mendukung input opsional Tekanan Kerja Aktual (PSI) dan Suhu Air Baku (°C) untuk normalisasi debit.
     */
    fun evaluateInputs(
        tdsBakuRaw: String,
        tdsJadiRaw: String,
        gpdPerUnitRaw: String,
        actualFlowLpmRaw: String,
        parallelCount: Int = 1,
        presetTypeName: String? = null,
        presetPsiHint: String? = null,
        presetMaxFeedTdsPpm: Int? = null,
        nominalRejectionPercent: Double? = null,
        minRejectionPercent: Double? = null,
        testPressurePsi: Int? = null,
        testFeedNaClPpm: Int? = null,
        operatingPsiRaw: String = "",
        feedTempCelsiusRaw: String = "",
        maxOperatingPressurePsi: Int? = null,
        maxOperatingTempCelsius: Int? = null,
        category: RoMembraneCategory? = null,
        testRecoveryPercent: Int? = null
    ): RoMembraneEvaluationOutcome {
        val cleanBaku = tdsBakuRaw.trim()
        val cleanJadi = tdsJadiRaw.trim()
        val cleanGpd = gpdPerUnitRaw.trim()
        val cleanFlow = actualFlowLpmRaw.trim()
        val cleanOpPsi = operatingPsiRaw.trim()
        val cleanTemp = feedTempCelsiusRaw.trim()

        val tdsBaku = parseDecimalInput(cleanBaku, allowThousandsDot = true)
        val tdsJadi = parseDecimalInput(cleanJadi, allowThousandsDot = true)

        val tdsBakuErr = when {
            cleanBaku.isEmpty() -> RoValidationFieldError.REQUIRED
            tdsBaku == null -> RoValidationFieldError.INVALID_NUMBER
            tdsBaku <= 0.0 -> RoValidationFieldError.MUST_BE_GREATER_THAN_ZERO
            else -> null
        }

        val tdsJadiErr = when {
            cleanJadi.isEmpty() -> RoValidationFieldError.REQUIRED
            tdsJadi == null -> RoValidationFieldError.INVALID_NUMBER
            tdsJadi < 0.0 -> RoValidationFieldError.CANNOT_BE_NEGATIVE
            tdsBaku != null && tdsBaku > 0.0 && tdsJadi > tdsBaku + THRESHOLD_EPSILON ->
                RoValidationFieldError.TDS_JADI_EXCEEDS_BAKU
            else -> null
        }

        val hasGpd = cleanGpd.isNotEmpty()
        val hasFlow = cleanFlow.isNotEmpty()
        val parsedGpd = if (hasGpd) parseDecimalInput(cleanGpd, allowThousandsDot = true) else null
        val parsedFlow = if (hasFlow) parseDecimalInput(cleanFlow, allowThousandsDot = false) else null

        val gpdErr = when {
            !hasGpd && hasFlow -> RoValidationFieldError.PAIR_REQUIRED_WITH_FLOW
            hasGpd && parsedGpd == null -> RoValidationFieldError.INVALID_NUMBER
            hasGpd && parsedGpd != null && parsedGpd <= 0.0 -> RoValidationFieldError.MUST_BE_GREATER_THAN_ZERO
            else -> null
        }

        val flowErr = when {
            hasFlow && parsedFlow == null -> RoValidationFieldError.INVALID_NUMBER
            hasFlow && parsedFlow != null && parsedFlow < 0.0 -> RoValidationFieldError.CANNOT_BE_NEGATIVE
            else -> null
        }

        val effectiveMaxValidPsi = maxOf(
            MAX_VALID_OPERATING_PSI,
            (maxOperatingPressurePsi ?: MAX_VALID_OPERATING_PSI.toInt()).toDouble()
        )
        val hasOpPsi = cleanOpPsi.isNotEmpty()
        val parsedOpPsi = if (hasOpPsi) parseDecimalInput(cleanOpPsi, allowThousandsDot = true) else null
        val opPsiErr = when {
            hasOpPsi && parsedOpPsi == null -> RoValidationFieldError.INVALID_NUMBER
            hasOpPsi && parsedOpPsi != null && parsedOpPsi <= 0.0 -> RoValidationFieldError.MUST_BE_GREATER_THAN_ZERO
            hasOpPsi && parsedOpPsi != null && (parsedOpPsi < MIN_VALID_OPERATING_PSI || parsedOpPsi > effectiveMaxValidPsi) ->
                RoValidationFieldError.OUT_OF_SAFE_RANGE
            else -> null
        }

        val hasTemp = cleanTemp.isNotEmpty()
        val parsedTemp = if (hasTemp) parseDecimalInput(cleanTemp, allowThousandsDot = false) else null
        val tempErr = when {
            hasTemp && parsedTemp == null -> RoValidationFieldError.INVALID_NUMBER
            hasTemp && parsedTemp != null && (parsedTemp < MIN_VALID_TEMP_CELSIUS || parsedTemp > MAX_VALID_TEMP_CELSIUS) ->
                RoValidationFieldError.OUT_OF_SAFE_RANGE
            else -> null
        }

        if (tdsBakuErr != null || tdsJadiErr != null || gpdErr != null || flowErr != null ||
            opPsiErr != null || tempErr != null
        ) {
            return RoMembraneEvaluationOutcome.ValidationError(
                tdsBakuError = tdsBakuErr,
                tdsJadiError = tdsJadiErr,
                gpdError = gpdErr,
                flowAktualError = flowErr,
                operatingPsiError = opPsiErr,
                feedTempError = tempErr
            )
        }

        val validTdsBaku = requireNotNull(tdsBaku)
        val validTdsJadi = requireNotNull(tdsJadi)
        val validGpd = if (hasGpd && hasFlow) parsedGpd else null
        val validFlow = if (hasGpd && hasFlow) parsedFlow else null

        return RoMembraneEvaluationOutcome.Success(
            evaluate(
                tdsBakuPpm = validTdsBaku,
                tdsJadiPpm = validTdsJadi,
                gpdPerUnit = validGpd,
                actualFlowLpm = validFlow,
                parallelCount = parallelCount,
                presetTypeName = presetTypeName,
                presetPsiHint = presetPsiHint,
                presetMaxFeedTdsPpm = presetMaxFeedTdsPpm,
                nominalRejectionPercent = nominalRejectionPercent,
                minRejectionPercent = minRejectionPercent,
                testPressurePsi = testPressurePsi,
                testFeedNaClPpm = testFeedNaClPpm,
                actualOperatingPsi = parsedOpPsi,
                feedTempCelsius = parsedTemp,
                maxOperatingPressurePsi = maxOperatingPressurePsi,
                maxOperatingTempCelsius = maxOperatingTempCelsius,
                category = category,
                testRecoveryPercent = testRecoveryPercent
            )
        )
    }

    /**
     * Menghitung Rejeksi TDS (adaptif terhadap spesifikasi minimum datasheet bila tersedia),
     * Penurunan Flow (dengan normalisasi opsional NDP dua sisi + TCF suhu ASTM D4516),
     * matriks akar penyebab, serta pengecekan batas TDS air baku & batas kerja membran.
     */
    fun evaluate(
        tdsBakuPpm: Double,
        tdsJadiPpm: Double,
        gpdPerUnit: Double? = null,
        actualFlowLpm: Double? = null,
        parallelCount: Int = 1,
        presetTypeName: String? = null,
        presetPsiHint: String? = null,
        presetMaxFeedTdsPpm: Int? = null,
        nominalRejectionPercent: Double? = null,
        minRejectionPercent: Double? = null,
        testPressurePsi: Int? = null,
        testFeedNaClPpm: Int? = null,
        actualOperatingPsi: Double? = null,
        feedTempCelsius: Double? = null,
        maxOperatingPressurePsi: Int? = null,
        maxOperatingTempCelsius: Int? = null,
        category: RoMembraneCategory? = null,
        testRecoveryPercent: Int? = null
    ): RoMembraneResult {
        require(tdsBakuPpm.isFinite() && tdsBakuPpm > 0.0) { "TDS Air Baku harus berupa angka valid lebih besar dari 0" }
        require(tdsJadiPpm.isFinite() && tdsJadiPpm >= 0.0) { "TDS Air Jadi harus berupa angka valid tidak negatif" }
        val safeTdsBaku = tdsBakuPpm
        val safeTdsJadi = tdsJadiPpm

        val safeParallelCount = parallelCount.coerceIn(MIN_PARALLEL_MEMBRANES, MAX_PARALLEL_MEMBRANES)
        val rejectionPercent = (((safeTdsBaku - safeTdsJadi) / safeTdsBaku) * 100.0).takeIf { it.isFinite() } ?: 0.0

        val safeGpdPerUnit = gpdPerUnit?.takeIf { it.isFinite() && it > 0.0 }
        val safeActualFlowLpm = actualFlowLpm?.takeIf { it.isFinite() && it >= 0.0 }
        val safeOperatingPsi = actualOperatingPsi?.takeIf { it.isFinite() && it > 0.0 }
        val safeFeedTemp = feedTempCelsius?.takeIf { it.isFinite() }

        val includeFlow = safeGpdPerUnit != null && safeActualFlowLpm != null
        val totalGpd = if (includeFlow) safeGpdPerUnit * safeParallelCount else null
        val standardFlowLpm = totalGpd?.let { convertGpdToLpm(it) }

        val hasNormalizationInputs = includeFlow && (
            (safeOperatingPsi != null && testPressurePsi != null && testPressurePsi > 0) ||
                safeFeedTemp != null
            )
        val tcf = safeFeedTemp?.let { calculateTemperatureCorrectionFactor(it) }
        val normalizedOutcome = if (standardFlowLpm != null && hasNormalizationInputs) {
            computeNormalizedFlowWithCapStatus(
                standardLabFlowLpm = standardFlowLpm,
                testPressurePsi = testPressurePsi,
                testFeedNaClPpm = testFeedNaClPpm,
                actualOperatingPsi = safeOperatingPsi,
                tdsBakuPpm = safeTdsBaku,
                tdsJadiPpm = safeTdsJadi,
                feedTempCelsius = safeFeedTemp,
                parallelCount = safeParallelCount,
                gpdPerUnit = safeGpdPerUnit,
                category = category,
                testRecoveryPercent = testRecoveryPercent
            )
        } else {
            null
        }
        val correctedStdLpm = normalizedOutcome?.first
        val isNormalizedFlowCapped = normalizedOutcome?.second == true

        val referenceFlowLpm = correctedStdLpm ?: standardFlowLpm
        val flowDropPercent = if (referenceFlowLpm != null && referenceFlowLpm > 0.0 && safeActualFlowLpm != null) {
            (((referenceFlowLpm - safeActualFlowLpm) / referenceFlowLpm) * 100.0).takeIf { it.isFinite() }
        } else {
            null
        }

        // Evaluasi status Rejeksi TDS (adaptif terhadap minRejectionPercent datasheet jika tersedia)
        val safeMinRejection = minRejectionPercent?.takeIf { it.isFinite() }
        val effectiveHealthyRejection = if (safeMinRejection != null) {
            (safeMinRejection - 2.0).coerceIn(92.0, 97.5)
        } else {
            96.0
        }
        val effectiveCriticalRejection = if (safeMinRejection != null) {
            (safeMinRejection - 7.0).coerceIn(85.0, 92.0)
        } else {
            90.0
        }

        val tdsStatus = when {
            rejectionPercent < effectiveCriticalRejection - THRESHOLD_EPSILON -> RoMembraneStatus.KRITIS
            rejectionPercent > effectiveHealthyRejection + THRESHOLD_EPSILON ||
                (safeTdsBaku > 0.0 && safeTdsJadi <= PURE_PERMEATE_TDS_MAX_PPM + THRESHOLD_EPSILON) -> RoMembraneStatus.SEHAT
            else -> RoMembraneStatus.WASPADA
        }

        // Evaluasi mandiri status Penurunan Flow (< 15% Sehat & masuk toleransi pabrikan ±15%, 15-25% Waspada, > 25% Kritis)
        val flowStatus = if (flowDropPercent != null) {
            when {
                flowDropPercent > FLOW_DROP_CRITICAL_PERCENT + THRESHOLD_EPSILON -> RoMembraneStatus.KRITIS
                flowDropPercent >= FLOW_DROP_WARNING_PERCENT - THRESHOLD_EPSILON -> RoMembraneStatus.WASPADA
                else -> RoMembraneStatus.SEHAT
            }
        } else {
            null
        }

        val status = when {
            tdsStatus == RoMembraneStatus.KRITIS || flowStatus == RoMembraneStatus.KRITIS ->
                RoMembraneStatus.KRITIS
            tdsStatus == RoMembraneStatus.WASPADA || flowStatus == RoMembraneStatus.WASPADA ->
                RoMembraneStatus.WASPADA
            else -> RoMembraneStatus.SEHAT
        }

        val isTdsDegraded = tdsStatus != RoMembraneStatus.SEHAT
        val isFlowDegraded = flowStatus != null && flowStatus != RoMembraneStatus.SEHAT
        val diagnosisCause = when {
            isTdsDegraded && isFlowDegraded -> RoDiagnosisCause.BOTH_DEGRADED
            isFlowDegraded -> RoDiagnosisCause.FLOW_DEGRADED
            isTdsDegraded -> RoDiagnosisCause.TDS_DEGRADED
            else -> RoDiagnosisCause.OPTIMAL
        }

        val isFeedTdsAbovePresetLimit = presetMaxFeedTdsPpm != null &&
            safeTdsBaku > presetMaxFeedTdsPpm.toDouble() + THRESHOLD_EPSILON
        val isOperatingPsiAboveSpecLimit = maxOperatingPressurePsi != null &&
            safeOperatingPsi != null &&
            safeOperatingPsi > maxOperatingPressurePsi.toDouble() + THRESHOLD_EPSILON
        val isFeedTempAboveSpecLimit = maxOperatingTempCelsius != null &&
            safeFeedTemp != null &&
            safeFeedTemp > maxOperatingTempCelsius.toDouble() + THRESHOLD_EPSILON
        val isFlowAbnormallyHigh = flowDropPercent != null &&
            flowDropPercent < -(FLOW_ABNORMALLY_HIGH_EXCESS_PERCENT + THRESHOLD_EPSILON)

        val withinTolerance = flowDropPercent != null &&
            flowDropPercent >= -FLOW_DROP_WARNING_PERCENT &&
            flowDropPercent < FLOW_DROP_WARNING_PERCENT
        val effectiveTemp = safeFeedTemp ?: STANDARD_TEST_TEMP_CELSIUS
        val isOperatingPsiBelowOsmotic = safeOperatingPsi != null &&
            computeNetDrivingActualPsi(
                actualOperatingPsi = safeOperatingPsi,
                tdsBakuPpm = safeTdsBaku,
                tdsJadiPpm = safeTdsJadi,
                effectiveTempCelsius = effectiveTemp
            ) < 15.0
        val expectedHealthyTdsThresholdPpm = safeMinRejection?.let { minRej ->
            (safeTdsBaku * (1.0 - minRej.coerceIn(85.0, 99.9) / 100.0)).coerceAtLeast(5.0)
        }

        return RoMembraneResult(
            tdsBakuPpm = safeTdsBaku,
            tdsJadiPpm = safeTdsJadi,
            rejectionPercent = rejectionPercent,
            parallelCount = safeParallelCount,
            gpdPerUnit = if (includeFlow) safeGpdPerUnit else null,
            totalGpd = totalGpd,
            standardFlowLpm = standardFlowLpm,
            actualFlowLpm = if (includeFlow) safeActualFlowLpm else null,
            flowDropPercent = flowDropPercent,
            presetTypeName = presetTypeName,
            presetPsiHint = presetPsiHint,
            presetMaxFeedTdsPpm = presetMaxFeedTdsPpm,
            status = status,
            tdsStatus = tdsStatus,
            flowStatus = flowStatus,
            diagnosisCause = diagnosisCause,
            isFeedTdsAbovePresetLimit = isFeedTdsAbovePresetLimit,
            isTdsJadiHigherThanBaku = safeTdsJadi > safeTdsBaku,
            isFlowAboveStandard = flowDropPercent != null && flowDropPercent < 0.0,
            isFlowAbnormallyHigh = isFlowAbnormallyHigh,
            isOperatingPsiAboveSpecLimit = isOperatingPsiAboveSpecLimit,
            isFeedTempAboveSpecLimit = isFeedTempAboveSpecLimit,
            specMaxOperatingPsi = maxOperatingPressurePsi,
            specMaxTempCelsius = maxOperatingTempCelsius,
            nominalRejectionPercent = nominalRejectionPercent,
            minRejectionPercent = minRejectionPercent,
            actualOperatingPsi = if (hasNormalizationInputs) safeOperatingPsi else null,
            feedTempCelsius = if (hasNormalizationInputs) safeFeedTemp else null,
            temperatureCorrectionFactor = if (hasNormalizationInputs) tcf else null,
            correctedStandardFlowLpm = correctedStdLpm,
            isFlowNormalized = hasNormalizationInputs && correctedStdLpm != null,
            isNormalizedFlowCapped = hasNormalizationInputs && isNormalizedFlowCapped,
            isWithinManufacturerTolerance = withinTolerance,
            isOperatingPsiBelowOsmotic = isOperatingPsiBelowOsmotic,
            expectedHealthyTdsThresholdPpm = expectedHealthyTdsThresholdPpm
        )
    }

    /**
     * Memformat nilai desimal memakai koma lokal Indonesia dengan pemisah ribuan (mis. 1.200 ppm atau 7,36 LPM).
     */
    fun formatDecimalId(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "0"
        val roundedLong = kotlin.math.round(value).toLong().toDouble()
        return if (decimals == 0 || abs(value - roundedLong) < 0.0001 && decimals == 1) {
            String.format(ID_LOCALE, "%,.0f", value)
        } else {
            String.format(ID_LOCALE, "%,.${decimals}f", value)
        }
    }

    /**
     * Memformat nilai desimal polos tanpa pemisah ribuan (memakai koma) agar aman dimasukkan ke kolom input teks.
     */
    fun formatPlainDecimalId(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "0"
        val roundedLong = kotlin.math.round(value).toLong()
        if (decimals <= 0 || (decimals == 1 && abs(value - roundedLong.toDouble()) < 0.0001)) {
            return roundedLong.toString()
        }
        return String.format(Locale.US, "%.${decimals}f", value).replace('.', ',')
    }

    /**
     * Menyusun catatan terstruktur untuk disimpan ke Riwayat Perawatan RO.
     * Format baris `Rejeksi TDS: ... (Baku ... ppm -> Jadi ... ppm)` dan `Penurunan Flow: ...%`
     * dipertahankan persis agar selalu kompatibel dengan parser [PerawatanAnalyticsEngine].
     */
    fun buildHistoryNote(
        result: RoMembraneResult,
        statusLabel: String,
        diagnosisText: String
    ): String {
        val tdsBakuText = formatDecimalId(result.tdsBakuPpm, decimals = 1)
        val tdsJadiText = formatDecimalId(result.tdsJadiPpm, decimals = 1)
        val rejectionText = FormatUtils.formatPercent(result.rejectionPercent, decimals = 1)

        val parts = mutableListOf(
            "Status: $statusLabel ($diagnosisText)",
            "Rejeksi TDS: $rejectionText (Baku $tdsBakuText ppm -> Jadi $tdsJadiText ppm)"
        )

        val gpdUnit = result.gpdPerUnit
        val totalGpd = result.totalGpd
        val stdLpm = result.standardFlowLpm
        val actualLpm = result.actualFlowLpm
        val dropPct = result.flowDropPercent
        if (gpdUnit != null && totalGpd != null && stdLpm != null && actualLpm != null && dropPct != null) {
            val typeInfo = result.presetTypeName?.let { "$it • " } ?: ""
            val psiInfo = result.presetPsiHint?.let { " ($it)" } ?: ""
            val configText = "${result.parallelCount}x $typeInfo${formatDecimalId(gpdUnit, 0)} GPD$psiInfo"
            val refLpm = result.correctedStandardFlowLpm ?: stdLpm
            val refLabel = if (result.isFlowNormalized) "Ref Terkoreksi" else "Std"
            val flowInfo = "Penurunan Flow: ${FormatUtils.formatPercent(dropPct, 1)} " +
                "($refLabel ${formatDecimalId(refLpm, 2)} vs Aktual ${formatDecimalId(actualLpm, 2)} LPM)"
            parts.add("Konfigurasi: $configText • Total ${formatDecimalId(totalGpd, 0)} GPD")
            parts.add(flowInfo)
            if (result.isFlowNormalized) {
                val condList = mutableListOf<String>()
                result.actualOperatingPsi?.let { condList.add("${formatDecimalId(it, 0)} PSI") }
                result.feedTempCelsius?.let { condList.add("${formatDecimalId(it, 1)}°C") }
                if (condList.isNotEmpty()) {
                    val capSuffix = if (result.isNormalizedFlowCapped) " • dibatasi maks. fisik elemen" else ""
                    parts.add("Normalisasi Operasi: ${condList.joinToString(" • ")} (Std Lab ${formatDecimalId(stdLpm, 2)} LPM$capSuffix)")
                }
            }
        } else {
            val presetLabel = result.presetTypeName?.let { " ($it)" } ?: ""
            parts.add("Mode: Cek Rejeksi TDS saja$presetLabel")
        }

        if (result.isFeedTdsAbovePresetLimit && result.presetMaxFeedTdsPpm != null) {
            val maxTdsFormatted = formatDecimalId(result.presetMaxFeedTdsPpm.toDouble(), 0)
            parts.add("Peringatan Spek: TDS Air Baku ($tdsBakuText ppm) melebihi anjuran membran (Maks. $maxTdsFormatted ppm)")
        }
        if (result.isFeedTempAboveSpecLimit && result.specMaxTempCelsius != null && result.feedTempCelsius != null) {
            parts.add("Peringatan Suhu: Air baku ${formatDecimalId(result.feedTempCelsius, 1)}°C melebihi batas membran (Maks. ${result.specMaxTempCelsius}°C)")
        }
        if (result.isOperatingPsiAboveSpecLimit && result.specMaxOperatingPsi != null && result.actualOperatingPsi != null) {
            parts.add("Peringatan Tekanan: ${formatDecimalId(result.actualOperatingPsi, 0)} PSI melebihi batas kerja membran (Maks. ${result.specMaxOperatingPsi} PSI)")
        }
        if (result.isOperatingPsiBelowOsmotic && result.actualOperatingPsi != null) {
            parts.add("Peringatan Tekanan Kerja: ${formatDecimalId(result.actualOperatingPsi, 0)} PSI terlalu rendah melawan tekanan osmotik air baku (NDP < 15 PSI)")
        }
        if (result.isFlowAbnormallyHigh) {
            parts.add("Peringatan Debit: Flow aktual melebihi +20% dari kapasitas 1 tabung — cek kebocoran seal O-Ring/membran atau input LPM")
        }

        return parts.joinToString("\n")
    }
}
