package com.example.ui.components

import androidx.compose.runtime.Composable
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.TransaksiDetail
import com.example.ui.screens.pelanggan.PelangganDetailScreen
import com.example.util.CustomerSpendStats
import com.example.viewmodel.PelangganUiModel

/**
 * Wrapper kompatibilitas untuk Detail Pelanggan yang kini mendelegasikan tampilan penuh
 * (full-screen modal dengan TopAppBar dan 3 tab: Ringkasan, Kasbon, Riwayat) ke [PelangganDetailScreen].
 */
@Composable
fun PelangganDetailBottomSheet(
    pelangganUiModel: PelangganUiModel,
    customerTransactions: List<TransaksiDetail>,
    kasbonLogs: List<KasbonLog>,
    stats: CustomerSpendStats?,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    onDismiss: () -> Unit,
    onPesanGalon: () -> Unit,
    onBayarKasbon: () -> Unit,
    onEdit: () -> Unit,
    onPrintTagihan: () -> Unit,
    onShareTagihan: () -> Unit,
    onWhatsAppFollowUp: (() -> Unit)? = null,
    onAddContactPhone: (() -> Unit)? = null,
    lastContactedMillis: Long? = null,
    isPassiveContext: Boolean = false,
    onMarkContacted: (Int) -> Unit = {},
    onClearContacted: (Int) -> Unit = {},
    depotName: String? = null,
    depotType: String = DepotProfile.TYPE_RO
) {
    PelangganDetailScreen(
        pelangganUiModel = pelangganUiModel,
        customerTransactions = customerTransactions,
        kasbonLogs = kasbonLogs,
        stats = stats,
        kurirList = kurirList,
        kurirById = kurirById,
        onDismiss = onDismiss,
        onPesanGalon = onPesanGalon,
        onBayarKasbon = onBayarKasbon,
        onEdit = onEdit,
        onPrintTagihan = onPrintTagihan,
        onShareTagihan = onShareTagihan,
        onWhatsAppFollowUp = onWhatsAppFollowUp,
        onAddContactPhone = onAddContactPhone,
        lastContactedMillis = lastContactedMillis,
        isPassiveContext = isPassiveContext,
        onMarkContacted = onMarkContacted,
        onClearContacted = onClearContacted,
        depotName = depotName,
        depotType = depotType
    )
}
