package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Kelas lebar layar responsif untuk tata letak adaptif HP, foldable, dan tablet.
 */
enum class ToyaWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Ambang batas responsif standar di seluruh aplikasi TOYA.
 */
object ToyaBreakpoint {
    val compactMax = 600.dp
    val mediumMax = 720.dp
    val listDetailMin = 840.dp
    val shortHeightMax = 520.dp
    val sheetMaxWidth = 600.dp
    val contentMaxWidth = 1080.dp
    val splitPaneMaxWidth = 1280.dp
    val formCardMaxWidth = 880.dp
}

fun resolveToyaWidthClass(width: Dp): ToyaWidthClass = when {
    width < ToyaBreakpoint.compactMax -> ToyaWidthClass.COMPACT
    width < ToyaBreakpoint.mediumMax -> ToyaWidthClass.MEDIUM
    else -> ToyaWidthClass.EXPANDED
}

/**
 * Jarak (spacing) proporsional bergaya Utilitarian Komersial agar layar HP vertikal muat rapi tanpa teks terpotong.
 */
object ToyaSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp

    /** Margin kiri-kanan standar halaman operasional kasir (16dp). */
    val pageHorizontal = 16.dp

    /** Jarak atas standar dari app bar/tab bar ke kartu pertama (12dp). */
    val pageTop = 12.dp

    /** Jarak standar antar-kartu vertikal di layar operasional (12dp). */
    val cardGap = 12.dp

    /** Jarak standar antar-kolom di grid adaptif tablet/HP (12dp). */
    val gridGap = 12.dp

    /** Jarak standar antar-elemen di dalam kartu (8dp). */
    val itemGap = 8.dp

    /** Jarak rapat antar-baris atau label-nilai (6dp). */
    val compactGap = 6.dp

    /**
     * Jarak napas bawah daftar tanpa FAB (24dp).
     * ToyaAppShell Scaffold sudah memotong tinggi FloatingBottomNav & system nav bar via innerPadding.
     */
    val listBottom = 24.dp

    /**
     * Jarak aman bawah daftar pada layar yang memiliki FAB (56dp FAB + 16dp margin + 16dp napas = 88dp).
     */
    val listBottomWithFab = 88.dp
}

/**
 * Skala radius sudut Soft Organic Air yang konsentris (8dp–28dp, pill 9999dp)
 * untuk tampilan halus, tenang, dan profesional ala studio produk.
 */
object ToyaRadius {
    val xs = 8.dp
    val sm = 12.dp
    val DEFAULT = 14.dp
    val chip = 12.dp
    val md = 16.dp
    val input = 16.dp
    val squircle = 16.dp
    val card = 20.dp
    val lg = 20.dp
    val xl = 22.dp
    val xxl = 28.dp
    val dockTop = 28.dp
    val sheetTop = 28.dp
    val bentoCard = 20.dp
    val pill = 9999.dp
    val full = 9999.dp
}

/**
 * Ketebalan garis tepi standar untuk kartu, kontainer, dan pembatas.
 */
object ToyaBorder {
    val thin = 1.dp
    val standard = 1.dp
}

/**
 * Skala elevasi standar Santoya RO: kartu informasi datar (0dp) dengan garis tepi 1dp.
 */
object ToyaElevation {
    val none = 0.dp
    val subtle = 3.dp
    val floating = 6.dp
}

/**
 * Token terpadu untuk kartu permukaan solid Santoya RO dengan 3 tingkat kedalaman:
 * - Hero card: elevasi ambien halus ([heroElevation]) + garis aksen/border berwarna
 * - Standard card: datar ([elevation]) + border 1dp
 * - Recessed tile: permukaan `surfaceContainerLow` tanpa elevasi
 */
object ToyaCardDefaults {
    val cornerRadius = ToyaRadius.card
    val borderWidth = ToyaBorder.thin
    val elevation = ToyaElevation.none
    val heroElevation = ToyaElevation.subtle
    val contentPaddingHorizontal = 14.dp
    val contentPaddingVertical = 12.dp
    val compactPaddingHorizontal = 12.dp
    val compactPaddingVertical = 10.dp
    val sectionGap = ToyaSpacing.cardGap
    val itemGap = ToyaSpacing.itemGap
    val compactGap = ToyaSpacing.compactGap
}

/**
 * Ukuran sentuh & komponen antarmuka TOYA (aksesibilitas minimum 48dp).
 */
object ToyaSize {
    /** Ukuran minimum area sentuh yang disarankan (aksesibilitas). */
    val touchTarget = 48.dp

    /** Wadah visual tombol ikon di dalam area sentuh 48dp. */
    val iconButtonVisual = 40.dp

    /** Wadah tombol aksi di TopAppBar (di dalam area sentuh 48dp). */
    val topBarCircle = 40.dp

    /** Ukuran ikon standar di tombol & formulir (20dp). */
    val iconGlyph = 20.dp

    /** Ukuran ikon navigasi & kontrol sentuh utama (24dp). */
    val iconAction = 24.dp
}

/**
 * Skala ukuran glyph ikon dan bingkai ikon TOYA.
 */
object ToyaIconSize {
    val xs = 16.dp
    val sm = 18.dp
    val md = 20.dp
    val lg = 22.dp
    val xl = 24.dp
    val xxl = 26.dp
    val featured = 28.dp

    val badgeXs = 28.dp
    val badgeSm = 36.dp
    val badgeMd = 40.dp
    val badgeLg = 44.dp
    val badgeFeatured = 48.dp
}

/**
 * Bentuk bawaan Material 3 dengan radius Soft Organic Air yang konsentris.
 */
val ToyaShapes = Shapes(
    extraSmall = RoundedCornerShape(ToyaRadius.xs),
    small = RoundedCornerShape(ToyaRadius.sm),
    medium = RoundedCornerShape(ToyaRadius.md),
    large = RoundedCornerShape(ToyaRadius.card),
    extraLarge = RoundedCornerShape(ToyaRadius.xxl)
)
