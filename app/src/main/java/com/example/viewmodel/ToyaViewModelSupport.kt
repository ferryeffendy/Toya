package com.example.viewmodel

import android.app.Application
import android.content.Context
import com.example.R
import com.example.data.dao.PelangganDashboardStats
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.util.ExportExcelXlsxBuilder
import com.example.util.ExportHelper
import com.example.util.FormatUtils
import com.example.util.ImportResult
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
import kotlin.math.roundToInt

/**
 * Pure dashboard summary builder & backup/import helper for [ToyaViewModel].
 */
internal object ToyaViewModelSupport {

    fun buildDashboardSummaryUiState(
        transaksiList: List<TransaksiDetail>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogs: List<KasbonLog>,
        ownedPelangganIds: Set<Int>?,
        pelangganStats: PelangganDashboardStats,
        activeTransaksiCount: Int,
        activeKurirCount: Int,
        produkCount: Int,
        isKaryawan: Boolean,
        activeKaryawan: Kurir?
    ): DashboardSummaryUiState {
        val roleScopedTx = KaryawanScopeHelper.filterTransaksiForRole(
            transaksiList,
            isKaryawan,
            activeKaryawan
        )
        val activeTx = roleScopedTx.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }

        val evalNow = System.currentTimeMillis()
        val evalTodayStart = FormatUtils.getStartOfDay(evalNow)
        val evalTodayEnd = FormatUtils.getEndOfDay(evalNow)
        val todayTransactions = activeTx.filter { it.transaksi.tanggal in evalTodayStart..evalTodayEnd }
        val todayGallons = todayTransactions.sumOf { it.transaksi.jumlah }

        val todaySummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = roleScopedTx,
            allPengeluaran = pengeluaranList,
            allKasbonLogs = kasbonLogs,
            allPelanggan = emptyList(),
            startTime = evalTodayStart,
            endTime = evalTodayEnd
        )

        val karyawanMetrics = KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
            transaksiList = transaksiList,
            activeKurir = activeKaryawan,
            nowMillis = evalNow,
            kasbonLogs = kasbonLogs,
            ownedPelangganIds = ownedPelangganIds,
            isKaryawan = isKaryawan
        )

        val ownerMarginInt = if (todaySummary.totalKasMasuk > 0.0) {
            todaySummary.marginLabaPersen.roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val marginPercentText = LaporanFinanceCalculator.formatDashboardMarginPercent(
            totalKasMasuk = todaySummary.totalKasMasuk,
            marginLabaPersen = todaySummary.marginLabaPersen
        )

        val (monthGallons, projectedMonthGallons) = LaporanFinanceCalculator.calculateMonthlyGallonProjection(
            allTransaksi = activeTx,
            nowMillis = evalNow
        )

        val sevenDayTrend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
            allTransaksi = roleScopedTx,
            allKasbonLogs = if (isKaryawan) emptyList() else kasbonLogs,
            nowMillis = evalNow
        )

        return DashboardSummaryUiState(
            todayKasMasuk = todaySummary.totalKasMasuk,
            todayLabaBersih = todaySummary.labaBersih,
            todayPengeluaran = todaySummary.totalPengeluaran,
            ownerMarginPercent = ownerMarginInt,
            marginPercentText = marginPercentText,
            todayGallons = todayGallons,
            todayOrderCount = todayTransactions.size,
            monthGallons = monthGallons,
            projectedMonthGallons = projectedMonthGallons,
            totalPiutangAktif = pelangganStats.totalPiutang,
            customerCountText = FormatUtils.formatNumber(pelangganStats.activeCount),
            activeKurirCount = activeKurirCount,
            produkCount = produkCount,
            activeTransaksiCount = activeTransaksiCount,
            activePelangganCount = pelangganStats.activeCount,
            karyawanMetrics = karyawanMetrics,
            sevenDayTrend = sevenDayTrend
        )
    }

    fun exportEmergencyBackupJson(context: Context, sharedDeps: ToyaSharedDependencies) {
        val pelangganList = sharedDeps.allPelanggan.value
        val transaksiList = sharedDeps.allTransaksi.value
        val produkList = sharedDeps.allProduk.value
        val kurirList = sharedDeps.allKurir.value
        val pengeluaranList = sharedDeps.allPengeluaran.value
        val kasbonLogList = sharedDeps.allKasbonLogs.value
        val perawatanList = sharedDeps.allPerawatanRaw.value
        val perawatanLogList = sharedDeps.allPerawatanLogsRaw.value
        val currentProfile = sharedDeps.depotProfile.value

        ExportHelper.createAutoBackupBeforeImport(
            context = context,
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            produkList = produkList,
            kurirList = kurirList,
            pengeluaranList = pengeluaranList,
            kasbonLogList = kasbonLogList,
            perawatanList = perawatanList,
            perawatanLogList = perawatanLogList,
            depotProfile = currentProfile
        )
        val json = ExportHelper.generateNestedJson(
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            produkList = produkList,
            kurirList = kurirList,
            pengeluaranList = pengeluaranList,
            kasbonLogList = kasbonLogList,
            perawatanList = perawatanList,
            perawatanLogList = perawatanLogList,
            depotProfile = currentProfile
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = "toya_backup_darurat_${System.currentTimeMillis()}.json",
            content = json,
            mimeType = "application/json"
        )
        sharedDeps.showSnackbar(context.getString(R.string.sign_out_auto_backup_saved_snackbar))
    }

    fun exportFullBackupJson(
        context: Context,
        sharedDeps: ToyaSharedDependencies,
        pelangganOverride: List<Pelanggan>? = null,
        transaksiOverride: List<TransaksiDetail>? = null,
        produkOverride: List<Produk>? = null,
        kurirOverride: List<Kurir>? = null
    ) {
        val json = ExportHelper.generateNestedJson(
            pelangganList = pelangganOverride ?: sharedDeps.allPelanggan.value,
            transaksiList = transaksiOverride ?: sharedDeps.allTransaksi.value,
            produkList = produkOverride ?: sharedDeps.allProduk.value,
            kurirList = kurirOverride ?: sharedDeps.allKurir.value,
            pengeluaranList = sharedDeps.allPengeluaran.value,
            kasbonLogList = sharedDeps.allKasbonLogs.value,
            perawatanList = sharedDeps.allPerawatanRaw.value,
            perawatanLogList = sharedDeps.allPerawatanLogsRaw.value,
            depotProfile = sharedDeps.depotProfile.value
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = "toya_backup_nested_${System.currentTimeMillis()}.json",
            content = json,
            mimeType = "application/json"
        )
        sharedDeps.showSnackbar(context.getString(R.string.settings_export_json_success))
    }

    fun exportAllDataCsv(
        context: Context,
        sharedDeps: ToyaSharedDependencies,
        transaksiOverride: List<TransaksiDetail>? = null,
        pelangganOverride: List<Pelanggan>? = null
    ) {
        val activeProfile = sharedDeps.depotProfile.value
        val xlsxBytes = ExportHelper.generateExcelXlsx(
            transaksiList = transaksiOverride ?: sharedDeps.allTransaksi.value,
            pengeluaranList = sharedDeps.allPengeluaran.value,
            kasbonLogList = sharedDeps.allKasbonLogs.value,
            pelangganList = pelangganOverride ?: sharedDeps.allPelanggan.value,
            depotProfile = activeProfile
        )
        val safePrefix = activeProfile.effectiveDepotName()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .ifBlank { "TOYA" }
        val xlsxFileName = ExportHelper.buildExportFileName(
            prefix = "Laporan_$safePrefix",
            periodeLabel = "Semua_Waktu",
            extension = "xlsx"
        )
        ExportHelper.shareExportBytes(
            context = context,
            filename = xlsxFileName,
            bytes = xlsxBytes,
            mimeType = ExportExcelXlsxBuilder.XLSX_MIME_TYPE
        )
        sharedDeps.showSnackbar(context.getString(R.string.settings_export_csv_success))
    }

    suspend fun importJsonDataSuspend(
        app: Application,
        sharedDeps: ToyaSharedDependencies,
        jsonString: String
    ): ImportResult {
        val activeOwnerEmail = sharedDeps.realtimeSyncState.value.ownerEmail.ifBlank {
            sharedDeps._currentUserEmail.value
        }
        val result = ExportHelper.importJsonData(
            context = app,
            db = sharedDeps.db,
            jsonString = jsonString,
            ownerEmail = activeOwnerEmail
        )
        if (result.success) {
            result.importedDepotProfile?.let { importedProf ->
                val currentUid = sharedDeps.depotProfile.value.uid
                val merged = sharedDeps.syncEngine.profileStore.mergeFromBackupJson(
                    uid = currentUid,
                    ownerName = importedProf.ownerName,
                    depotName = importedProf.depotName,
                    phoneNumber = importedProf.phoneNumber,
                    address = importedProf.address,
                    receiptFooter = importedProf.receiptFooter
                )
                if (merged.hasConfiguredDepotName()) {
                    sharedDeps.syncEngine.saveDepotProfile(
                        ownerName = merged.effectiveOwnerName(),
                        depotName = merged.depotName,
                        phoneNumber = merged.phoneNumber,
                        address = merged.address,
                        receiptFooter = merged.receiptFooter
                    )
                }
            }
            sharedDeps.repository.reconcileKasbonDiscrepancies()
            sharedDeps.repository.enqueueAllLocalDataForSync()
        }
        return result
    }

    fun mapOnlineError(app: Application, throwable: Throwable?): String {
        val raw = throwable?.message.orEmpty()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                raw.contains("ditolak", ignoreCase = true) ->
                app.getString(R.string.error_permission_denied)
            raw.contains("UNAVAILABLE", ignoreCase = true) ||
                raw.contains("timed out", ignoreCase = true) ||
                raw.contains("network", ignoreCase = true) ||
                raw.contains("koneksi", ignoreCase = true) ||
                raw.contains("terputus", ignoreCase = true) ->
                app.getString(R.string.error_network_disconnected)
            else -> app.getString(R.string.error_online_sync)
        }
    }
}
