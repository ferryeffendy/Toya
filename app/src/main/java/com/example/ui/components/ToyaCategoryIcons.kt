package com.example.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.icons.*
import com.example.ui.theme.toyaColors
import com.example.util.CategoryIconResolver
import com.example.util.PengeluaranIconType
import com.example.util.PerawatanIconType
import com.example.util.ProdukIconType

/**
 * Mengembalikan warna aksen semantik Iconixto untuk kategori pengeluaran.
 */
@Composable
fun resolvePengeluaranCategoryColor(
    kategori: String,
    namaItem: String = ""
): Color {
    val toyaColors = MaterialTheme.toyaColors
    return when (CategoryIconResolver.resolvePengeluaranIconType(kategori, namaItem)) {
        PengeluaranIconType.LISTRIK_AIR -> toyaColors.info
        PengeluaranIconType.FILTER_MEMBRAN -> MaterialTheme.colorScheme.primary
        PengeluaranIconType.TUTUP_GALON -> toyaColors.waterCyan
        PengeluaranIconType.TUTUP_TISU_GALON -> toyaColors.success
        PengeluaranIconType.BENSIN_TRANSPORT -> toyaColors.warning
        PengeluaranIconType.PERAWATAN -> MaterialTheme.colorScheme.tertiary
        PengeluaranIconType.OPERASIONAL -> MaterialTheme.colorScheme.secondary
        PengeluaranIconType.LAINNYA -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/**
 * Mengembalikan warna latar kontainer solid berdaya kontras tinggi untuk badge/chip kategori pengeluaran.
 */
@Composable
fun resolvePengeluaranCategoryContainerColor(
    kategori: String,
    namaItem: String = ""
): Color {
    val toyaColors = MaterialTheme.toyaColors
    return when (CategoryIconResolver.resolvePengeluaranIconType(kategori, namaItem)) {
        PengeluaranIconType.LISTRIK_AIR -> toyaColors.infoContainer
        PengeluaranIconType.FILTER_MEMBRAN -> MaterialTheme.colorScheme.primaryContainer
        PengeluaranIconType.TUTUP_GALON -> toyaColors.pastelBlueCard
        PengeluaranIconType.TUTUP_TISU_GALON -> toyaColors.successContainer
        PengeluaranIconType.BENSIN_TRANSPORT -> toyaColors.warningContainer
        PengeluaranIconType.PERAWATAN -> MaterialTheme.colorScheme.tertiaryContainer
        PengeluaranIconType.OPERASIONAL -> MaterialTheme.colorScheme.secondaryContainer
        PengeluaranIconType.LAINNYA -> toyaColors.surfaceContainerHigh
    }
}

/**
 * Mengembalikan warna teks/ikon berdaya kontras tinggi di atas kontainer solid kategori pengeluaran.
 */
@Composable
fun resolvePengeluaranCategoryOnContainerColor(
    kategori: String,
    namaItem: String = ""
): Color {
    val toyaColors = MaterialTheme.toyaColors
    return when (CategoryIconResolver.resolvePengeluaranIconType(kategori, namaItem)) {
        PengeluaranIconType.LISTRIK_AIR -> toyaColors.onInfoContainer
        PengeluaranIconType.FILTER_MEMBRAN -> MaterialTheme.colorScheme.onPrimaryContainer
        PengeluaranIconType.TUTUP_GALON -> toyaColors.onPastelCard
        PengeluaranIconType.TUTUP_TISU_GALON -> toyaColors.onSuccessContainer
        PengeluaranIconType.BENSIN_TRANSPORT -> toyaColors.onWarningContainer
        PengeluaranIconType.PERAWATAN -> MaterialTheme.colorScheme.onTertiaryContainer
        PengeluaranIconType.OPERASIONAL -> MaterialTheme.colorScheme.onSecondaryContainer
        PengeluaranIconType.LAINNYA -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun PengeluaranCategoryIcon(
    kategori: String,
    tint: Color,
    modifier: Modifier = Modifier,
    namaItem: String = ""
) {
    when (CategoryIconResolver.resolvePengeluaranIconType(kategori, namaItem)) {
        PengeluaranIconType.LISTRIK_AIR -> HydroElectricityWaterIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.FILTER_MEMBRAN -> HydroFilterCartridgeIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.TUTUP_GALON -> HydroGalonCapSealIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.TUTUP_TISU_GALON -> HydroGalonCapSealIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.BENSIN_TRANSPORT -> HydroFuelPumpIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.PERAWATAN -> HydroMaintenanceWrenchIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.OPERASIONAL -> HydroOperationalBoardIcon(tint = tint, modifier = modifier)
        PengeluaranIconType.LAINNYA -> HydroExpenseFlowIcon(tint = tint, modifier = modifier)
    }
}

@Composable
fun PerawatanComponentIcon(
    syncId: String,
    nama: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (CategoryIconResolver.resolvePerawatanIconType(syncId = syncId, nama = nama)) {
        PerawatanIconType.CEK_TDS -> HydroTdsMeterIcon(tint = tint, modifier = modifier)
        PerawatanIconType.FILTER_RO -> HydroFilterCartridgeIcon(tint = tint, modifier = modifier)
        PerawatanIconType.CUCI_TANGKI -> HydroWaterTankWaveIcon(tint = tint, modifier = modifier)
        PerawatanIconType.MEMBRAN_RO -> HydroMembraneLayerIcon(tint = tint, modifier = modifier)
        PerawatanIconType.LAMPU_UV -> HydroUvLampIcon(tint = tint, modifier = modifier)
        PerawatanIconType.SERVICE_POMPA -> HydroWaterPumpIcon(tint = tint, modifier = modifier)
        PerawatanIconType.PERAWATAN_UMUM -> HydroMaintenanceWrenchIcon(tint = tint, modifier = modifier)
    }
}

@Composable
fun ProdukCategoryIcon(
    namaProduk: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val iconType = CategoryIconResolver.resolveProdukIconType(namaProduk)
    val isRo = CategoryIconResolver.isRoWaterProduct(namaProduk)
    val vector = when (iconType) {
        ProdukIconType.GALON_ISI_ULANG -> if (isRo) IconixtoIcons.Linear.WaterGallonRo else IconixtoIcons.Linear.WaterGallon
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

@Composable
fun HydroElectricityWaterIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.ElectricityBolt,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroFilterCartridgeIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.FilterCartridge,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroGalonCapSealIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.BottleCapSeal,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroFuelPumpIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.FuelPump,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroMaintenanceWrenchIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.Build,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroOperationalBoardIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.ClipboardNote,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroTdsMeterIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.TdsMeter,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroWaterTankWaveIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterTankFlush,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroMembraneLayerIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.MembraneHousing,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroUvLampIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.UvLamp,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroWaterPumpIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterPump,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroGalonNewSparkIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterGallonNew,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun HydroBottlePackIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterBottle,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}
