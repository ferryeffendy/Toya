package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// SANTOYA RO — TEMA PURE AZURE & TOSKA (Light & Dark)
// Biru air utama (#1668C4) untuk aksi utama, CTA, tab aktif (5.68:1 di atas putih)
// Biru air sekunder (#1B72CC) untuk elemen air: indikator TDS, debit, ikon & grafik air
// Putih kebiruan sangat lembut (#EEF4FA) latar layar utama; kartu putih solid (#FFFFFF) + border 1dp
// Hijau daun (#2F7A34, 5.31:1 di atas putih, 4.79:1 di atas #EEF4FA) untuk status lunas, laba, kondisi mesin sehat
// Kuning/Amber (#B05206 teks 5.19:1) & Merah (#C81E1E teks 5.55:1) khusus untuk stok toren rendah, terlambat, & kasbon
// ============================================================================

// Light Mode ("Pure Azure & Toska Light")
val PrimaryLight = Color(0xFF1668C4)             // Biru air utama untuk aksi utama, CTA, elemen aktif (5.68:1)
val OnPrimaryLight = Color(0xFFFFFFFF)           // Putih bersih kontras tinggi
val PrimaryContainerLight = Color(0xFFE3F0FC)    // Sorotan biru air sangat lembut & bersih
val OnPrimaryContainerLight = Color(0xFF0A4180)  // Teks aksen biru air tegas (>9.5:1)

val SecondaryLight = Color(0xFF0E7490)           // Biru toska air (TDS, debit, ikon air — 5.36:1 di atas putih, 4.86:1 di atas #EEF4FA)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDBF4FA)  // Latar lembut biru toska air
val OnSecondaryContainerLight = Color(0xFF0A4D60)

val TertiaryLight = Color(0xFF2F7A34)            // Hijau daun segar untuk Lunas & mesin sehat (5.31:1 di atas putih, 4.79:1 di atas #EEF4FA)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFE4F3E1)   // Latar pil hijau daun lembut
val OnTertiaryContainerLight = Color(0xFF1E5A25) // Teks hijau daun pekat

val ErrorLight = Color(0xFFC81E1E)               // Merah kritis untuk terlambat, stok kritis & kasbon (5.55:1)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEE2E2)      // Latar pil merah lembut
val OnErrorContainerLight = Color(0xFF991B1B)    // Teks merah tegas (>7.4:1)

val BackgroundLight = Color(0xFFEEF4FA)          // Putih kebiruan sangat lembut agar kartu putih solid terpisah jelas
val OnBackgroundLight = Color(0xFF0F1B2D)        // Slate-navy pekat untuk teks utama & angka nominal (>14:1)
val SurfaceLight = Color(0xFFEEF4FA)             // Selaras dengan latar utama
val OnSurfaceLight = Color(0xFF0F1B2D)           // Slate-navy pekat
val SurfaceVariantLight = Color(0xFFE3ECF6)      // Latar lembut filter & input well
val OnSurfaceVariantLight = Color(0xFF33475E)    // Subteks kontras tinggi (>8.5:1) untuk visibilitas luar ruangan
val OutlineLight = Color(0xFF6B86A3)             // Garis kontrol input tegas
val OutlineVariantLight = Color(0xFFC2D4E8)      // Garis tepi kartu 1dp & divider konsisten

// Surface Hierarchy — Light Mode
val StitchHeaderStartLight = Color(0xFFEEF4FA)             // Header non-hero menyatu dengan latar layar
val StitchHeaderEndLight = Color(0xFFEEF4FA)
val StitchOnHeaderLight = Color(0xFF0F1B2D)
val StitchOnHeaderSubtitleLight = Color(0xFF475B70)        // >= 6.4:1 kontras
val StitchIconSurfaceLight = Color(0xFFE3F0FC)
val StitchSurfaceContainerLowestLight = Color(0xFFFFFFFF)  // Kartu putih solid utama (#FFFFFF)
val StitchSurfaceContainerLowLight = Color(0xFFF4F8FD)     // Sub-panel putih biru es lembut
val StitchSurfaceContainerLight = Color(0xFFE6EFF9)        // Kotak pencarian & track kontrol
val StitchSurfaceContainerHighLight = Color(0xFFD7E4F2)    // Track progres & garis pembatas
val StitchSurfaceContainerHighestLight = Color(0xFFA8BDD4)

// Dark Mode Tokens ("Pure Azure & Toska Dark")
val PrimaryDark = Color(0xFF5CB0FF)              // Biru air bercahaya mode gelap (#5CB0FF)
val OnPrimaryDark = Color(0xFF06203B)            // Teks gelap pekat kontras tinggi di atas #5CB0FF
val PrimaryContainerDark = Color(0xFF163659)     // Sorotan pil aktif mode gelap
val OnPrimaryContainerDark = Color(0xFFD6ECFF)

val SecondaryDark = Color(0xFF2CC8D8)            // Biru toska bercahaya untuk TDS & elemen air mode gelap
val OnSecondaryDark = Color(0xFF032A30)
val SecondaryContainerDark = Color(0xFF0D3842)
val OnSecondaryContainerDark = Color(0xFFBAEBF2)

val TertiaryDark = Color(0xFF2DD4BF)             // Hijau toska cerah mode gelap
val OnTertiaryDark = Color(0xFF042F2E)
val TertiaryContainerDark = Color(0xFF113834)    // Pil hijau toska gelap lembut
val OnTertiaryContainerDark = Color(0xFF99F6E4)

val ErrorDark = Color(0xFFF87171)                // Merah kritis mode gelap
val OnErrorDark = Color(0xFF3B0B10)
val ErrorContainerDark = Color(0xFF3A1820)       // Pil merah gelap lembut (seperti badge piutang)
val OnErrorContainerDark = Color(0xFFFCA5A5)

val BackgroundDark = Color(0xFF0B1522)           // Latar biru-malam jernih mode gelap
val OnBackgroundDark = Color(0xFFF1F6FC)         // Teks utama putih lembut
val SurfaceDark = Color(0xFF0B1522)
val OnSurfaceDark = Color(0xFFF1F6FC)
val SurfaceVariantDark = Color(0xFF172A40)
val OnSurfaceVariantDark = Color(0xFFB0C8E0)     // Subteks mode gelap dengan kontras tinggi
val OutlineDark = Color(0xFF375473)
val OutlineVariantDark = Color(0xFF1E354E)       // Garis tepi kartu mode gelap halus

// Surface Hierarchy — Dark Mode
val StitchHeaderStartDark = Color(0xFF0B1522)
val StitchHeaderEndDark = Color(0xFF0B1522)
val StitchOnHeaderDark = Color(0xFFF1F6FC)
val StitchOnHeaderSubtitleDark = Color(0xFF9DB3C9)
val StitchIconSurfaceDark = Color(0xFF163659)
val StitchSurfaceContainerLowestDark = Color(0xFF122133)   // Kartu mode gelap (#122133)
val StitchSurfaceContainerLowDark = Color(0xFF172A40)      // Sub-panel sedikit lebih terang
val StitchSurfaceContainerDark = Color(0xFF1D334D)         // Track kontrol & search well
val StitchSurfaceContainerHighDark = Color(0xFF25405E)     // Track progres
val StitchSurfaceContainerHighestDark = Color(0xFF345478)

// Dedicated Pure Azure & Toska Accent & Hero Tokens
val AquaCyan = Color(0xFF0E7490)                           // Biru toska air (TDS bar, debit, ikon air — 5.36:1 di atas putih)
val AquaSuccessFillLight = Color(0xFF2F7A34)               // Isi hijau daun bar rejeksi membran (Light)
val AquaSuccessFillDark = Color(0xFF2DD4BF)                // Isi hijau toska bar rejeksi membran (Dark)
val AquaProgressTrackLight = Color(0xFFDCE9F7)             // Track progres lembut (Light)
val AquaProgressTrackDark = Color(0xFF1E3650)              // Track progres lembut (Dark)

// Dedicated High-Contrast Snackbar & Hero Card Surface Tokens
val SnackbarSurfaceLight = Color(0xFF132236)               // Slate-navy pekat kontras tinggi di Mode Terang
val OnSnackbarSurfaceLight = Color(0xFFF4F8FD)             // Teks putih lembut (>14:1)
val SnackbarActionLight = Color(0xFF7CC4FF)                // Aksi biru langit cerah di atas snackbar gelap
val SnackbarSurfaceDark = Color(0xFF1B324C)                // Slate-azure terangkat di Mode Gelap (tanpa silau putih)
val OnSnackbarSurfaceDark = Color(0xFFF1F6FC)              // Teks putih lembut (>11:1)
val SnackbarActionDark = Color(0xFF7CC4FF)                 // Aksi biru langit cerah di Mode Gelap
val HeroCardSurfaceLight = Color(0xFFFFFFFF)               // Permukaan hero putih murni dengan aksen atas biru-toska
val HeroCardSurfaceDark = Color(0xFF162A42)                // Permukaan hero sedikit lebih terang dari kartu standar (#122133)

val AquaOceanHeroStartLight = Color(0xFF1668C4)            // Gradien merek biru air (WaveHeader & CTA utama)
val AquaOceanHeroEndLight = Color(0xFF0F4FA1)
val AquaOceanHeroStartDark = Color(0xFF12467F)             // Gradien biru malam yang lebih tenang di Mode Gelap
val AquaOceanHeroEndDark = Color(0xFF0B2E59)
val AquaOceanWaveBack = Color(0x3DFFFFFF)                  // Lapisan ombak putih halus di atas WaveHeader gradien (Light)
val AquaOceanWaveFront = Color(0x28FFFFFF)                 // Lapisan ombak putih lembut di atas WaveHeader gradien (Light)
val AquaOceanWaveBackDark = Color(0x1E7CC4FF)              // Lapisan ombak biru langit lembut rendah silau (Dark)
val AquaOceanWaveFrontDark = Color(0x145CB0FF)             // Lapisan ombak biru azure transparan halus (Dark)

// Structural Token Mappings (Preserved public symbols for 100% compatibility)
val FinWiseHeaderLight = StitchHeaderStartLight
val FinWiseHeaderPanelLight = StitchSurfaceContainerLowestLight
val FinWiseSheetLight = Color(0xFFFFFFFF)
val FinWiseSoftInputLight = Color(0xFFF4F8FD)
val FinWiseDockLight = Color(0xFFFFFFFF)
val DockConsoleBorderLight = Color(0xFFC2D4E8)
val DockConsoleActiveKeyLight = Color(0xFFE3F0FC)
val DockConsoleActiveContentLight = Color(0xFF1668C4)
val DockConsoleMutedContentLight = Color(0xFF475B70)
val KeycapPrimaryBevelLight = Color(0xFF1668C4)
val FinWiseSquircleBlueLight = Color(0xFFE3F0FC)
val FinWiseSquircleGreenLight = Color(0xFFE4F3E1)
val FinWiseSquircleRoIdleLight = Color(0xFFE6EFF9)
val StitchOnHeaderPanelLight = Color(0xFF0F1B2D)
val StitchOnHeaderPanelMutedLight = Color(0xFF475B70)

val FinWiseHeaderDark = StitchHeaderStartDark
val FinWiseHeaderPanelDark = StitchSurfaceContainerLowestDark
val FinWiseSheetDark = Color(0xFF122133)
val FinWiseSoftInputDark = Color(0xFF172A40)
val FinWiseDockDark = Color(0xFF102033)
val DockConsoleBorderDark = Color(0xFF284668)
val DockConsoleActiveKeyDark = Color(0xFF163659)
val DockConsoleActiveContentDark = Color(0xFF5CB0FF)
val DockConsoleMutedContentDark = Color(0xFF9DB3C9)
val KeycapPrimaryBevelDark = Color(0xFF5CB0FF)
val FinWiseSquircleBlueDark = Color(0xFF163659)
val FinWiseSquircleGreenDark = Color(0xFF113834)
val FinWiseSquircleRoIdleDark = Color(0xFF172A40)
val StitchOnHeaderPanelDark = Color(0xFFF1F6FC)
val StitchOnHeaderPanelMutedDark = Color(0xFF9DB3C9)

// Semantic Status Tokens — Light Mode
val SuccessLight = Color(0xFF2F7A34)                       // Hijau daun (Lunas & mesin sehat, 5.31:1 di atas putih, 4.79:1 di atas #EEF4FA)
val OnSuccessLight = Color(0xFFFFFFFF)
val SuccessContainerLight = Color(0xFFE4F3E1)
val OnSuccessContainerLight = Color(0xFF1E5A25)

val WarningLight = Color(0xFFB05206)                       // Kuning/Amber peringatan (stok toren, terlambat, 5.19:1)
val OnWarningLight = Color(0xFFFFFFFF)
val WarningContainerLight = Color(0xFFFEF3C7)
val OnWarningContainerLight = Color(0xFF78350F)

val InfoLight = Color(0xFF1668C4)
val OnInfoLight = Color(0xFFFFFFFF)
val InfoContainerLight = Color(0xFFE3F0FC)
val OnInfoContainerLight = Color(0xFF0A4180)

// Semantic Status Tokens — Dark Mode
val SuccessDark = Color(0xFF2DD4BF)
val OnSuccessDark = Color(0xFF042F2E)
val SuccessContainerDark = Color(0xFF113834)
val OnSuccessContainerDark = Color(0xFF99F6E4)

val WarningDark = Color(0xFFFBBF24)
val OnWarningDark = Color(0xFF3B1E06)
val WarningContainerDark = Color(0xFF3A280E)
val OnWarningContainerDark = Color(0xFFFDE68A)

val InfoDark = Color(0xFF5CB0FF)
val OnInfoDark = Color(0xFF06203B)
val InfoContainerDark = Color(0xFF163659)
val OnInfoContainerDark = Color(0xFFD6ECFF)

// Podium & Ranking Medals
val RankGold = Color(0xFFB05206)
val RankGoldContainer = Color(0xFFFEF3C7)
val OnRankGold = Color(0xFF78350F)

val RankSilver = Color(0xFF475B70)
val RankSilverLight = Color(0xFF6B86A3)
val RankSilverContainer = Color(0xFFEAF1F9)
val OnRankSilver = Color(0xFF0F1B2D)

val RankBronze = Color(0xFF9A3412)
val RankBronzeContainer = Color(0xFFFFEDD5)
val OnRankBronze = Color(0xFF7C2D12)

val RankGoldDark = Color(0xFFFBBF24)
val RankGoldContainerDark = Color(0xFF3A280E)
val OnRankGoldDark = Color(0xFFFDE68A)

val RankSilverDark = Color(0xFFCBD5E1)
val RankSilverContainerDark = Color(0xFF1E3248)
val OnRankSilverDark = Color(0xFFE2E8F0)

val RankBronzeDark = Color(0xFFF59E0B)
val RankBronzeContainerDark = Color(0xFF3B2110)
val OnRankBronzeDark = Color(0xFFFED7AA)

// Hero & Accent Tokens (Preserved public symbols)
val HeroGradientStart = Color(0xFF1668C4)
val HeroGradientMid = Color(0xFF135CB3)
val HeroGradientEnd = Color(0xFF0F4FA1)

val HeroDeficitStart = Color(0xFFFEF2F2)
val HeroDeficitPanel = Color(0xFFFEE2E2)

val HeroOnSurface = Color(0xFFFFFFFF)
val HeroOnSurfaceMuted = Color(0xFFE6F2FF)
val HeroTrackInk = Color(0xFF0F1B2D)
val HeroLeafTint = Color(0xFF2F7A34)

val HeroGlowCyan = Color(0xFF1668C4)
val HeroGlowCyanSoft = Color(0xFF3A93E8)
val HeroGlowEmerald = Color(0xFF2F7A34)
val HeroGlowEmeraldSoft = Color(0xFF74B467)
val HeroGlowAmber = Color(0xFFB05206)
val HeroGlowAmberSoft = Color(0xFFD97706)
val HeroGlowRose = Color(0xFFC81E1E)
val HeroGlowRoseSoft = Color(0xFFEF4444)

// Direct Brand Accent Tokens
val AccentCyan = Color(0xFF1668C4)
val AccentEmerald = Color(0xFF2F7A34)
val AccentAmber = Color(0xFFB05206)
val AccentRose = Color(0xFFC81E1E)
val ToyaNavy = Color(0xFF0B1522)
val ToyaNavyPanel = Color(0xFF122133)
val ToyaNavyBorder = Color(0xFF1E354E)
val ToyaHydroDeepText = Color(0xFF0F1B2D)
val ToyaWaterBlue = Color(0xFF1668C4)
val ToyaMistBlue = Color(0xFFE3F0FC)
val ToyaDewMint = Color(0xFFE4F3E1)
val ToyaLogoBlue = Color(0xFF4B9AE7)   // biru tetes logo, grafis saja
val ToyaLeafGreen = Color(0xFF74B467)  // hijau daun logo, grafis saja

// Dark-aware Module Card Tokens
val ToyaPastelBlueDark = Color(0xFF183B60)       // Kartu pastel biru mode gelap lebih tajam
val ToyaPastelGreenDark = Color(0xFF113834)      // Kartu pastel hijau toska mode gelap lebih tajam

// Theme-aware Receipt Preview Tokens (Crisp Thermal Ledger)
val ReceiptPaperLight = Color(0xFFFFFFFF)
val ReceiptInkLight = Color(0xFF0F1B2D)
val ReceiptMutedLight = Color(0xFF475B70)
val ReceiptDividerLight = Color(0xFFC2D4E8)

val ReceiptPaperDark = Color(0xFF122133)
val ReceiptInkDark = Color(0xFFF1F6FC)
val ReceiptMutedDark = Color(0xFF9DB3C9)
val ReceiptDividerDark = Color(0xFF25405E)

// Google Brand Monogram Tokens
val GoogleBrandRed = Color(0xFFEA4335)
val GoogleBrandYellow = Color(0xFFFBBC05)
val GoogleBrandGreen = Color(0xFF34A853)
val GoogleBrandBlue = Color(0xFF4285F4)
