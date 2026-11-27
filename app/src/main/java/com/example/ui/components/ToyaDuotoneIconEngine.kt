package com.example.ui.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.icons.*
import com.example.util.ProdukIconType

/**
 * Delegasi ikon sistem Iconixto Linear untuk kartu KPI, fitur domain RO,
 * dan badge sorotan TOYA agar seluruh aplikasi 100% selaras dan konsisten.
 */
@Composable
fun ToyaDuotoneRoGaugeIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.SpeedGauge,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun ToyaDuotoneCipFlaskIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.Science,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun ToyaDuotoneCloudSyncIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.Sync,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun ToyaDuotoneBackupArchiveIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.CloudDownload,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ilustrasi KPI Laba & Tren Keuangan Harian (Iconixto Linear TrendingUp).
 */
@Composable
fun ToyaDuotoneProfitKpiIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.TrendingUp,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ilustrasi KPI Kasir Penjualan & Nota Air RO (Iconixto Linear PointOfSale).
 */
@Composable
fun ToyaDuotoneKasirKpiIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.PointOfSale,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ilustrasi KPI Piutang / Kasbon Pelanggan (Iconixto Linear AccountBalanceWallet).
 */
@Composable
fun ToyaDuotonePiutangKpiIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.AccountBalanceWallet,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ilustrasi KPI Jadwal Isi Ulang Pelanggan (Iconixto Linear Event / CalendarToday).
 */
@Composable
fun ToyaDuotoneJadwalKpiIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.Event,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ikon kategori produk TOYA (Iconixto Linear).
 */
@Composable
fun ToyaDuotoneProductCategoryIcon(
    iconType: ProdukIconType,
    isRoVariant: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val vector = when (iconType) {
        ProdukIconType.GALON_ISI_ULANG -> if (isRoVariant) IconixtoIcons.Linear.WaterGallonRo else IconixtoIcons.Linear.WaterGallon
        ProdukIconType.GALON_BARU_TUKAR -> IconixtoIcons.Linear.WaterGallonNew
        ProdukIconType.TUTUP_TISU_SEGEL -> IconixtoIcons.Linear.BottleCapSeal
        ProdukIconType.BOTOL_GELAS_KEMASAN -> IconixtoIcons.Linear.WaterBottle
    }
    Icon(
        imageVector = vector,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Ikon roda gigi Pengaturan TOYA (Iconixto Linear Settings).
 */
@Composable
fun ToyaDuotoneSettingsIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.Settings,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}
