package com.example.util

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

internal object RoMembranePopularPresets {
    val LIST: List<RoMembranePreset> = listOf(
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
}
