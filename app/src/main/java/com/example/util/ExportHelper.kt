package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import org.json.JSONObject

object ExportHelper {

    internal const val MAX_IMPORT_FILE_BYTES: Int = 10 * 1024 * 1024 // 10 MB

    /**
     * Memvalidasi dan menormalisasi `syncId` agar mematuhi aturan `isValidId` di `firestore.rules`.
     * Mengembalikan `null` bila string kosong atau mengandung karakter di luar `[a-zA-Z0-9_-]`.
     */
    internal fun sanitizeSyncId(raw: String?): String? =
        ExportJsonImporter.sanitizeSyncId(raw)

    /**
     * Menormalisasi email kurir dari berkas impor JSON dan menolak email pemilik depot aktif
     * agar tidak terjadi kebingungan hak akses (role confusion).
     */
    internal fun sanitizeImportedCourierEmail(raw: String?, ownerEmail: String? = null): String =
        ExportJsonImporter.sanitizeImportedCourierEmail(raw, ownerEmail)

    // --- Nested JSON Export ---
    fun generateNestedJson(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        produkList: List<Produk>,
        kurirList: List<Kurir>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        perawatanList: List<PerawatanItem> = emptyList(),
        perawatanLogList: List<PerawatanLog> = emptyList(),
        depotProfile: DepotProfile? = null
    ): String = ExportBackupJsonBuilder.generateNestedJson(
        pelangganList = pelangganList,
        transaksiList = transaksiList,
        produkList = produkList,
        kurirList = kurirList,
        pengeluaranList = pengeluaranList,
        kasbonLogList = kasbonLogList,
        perawatanList = perawatanList,
        perawatanLogList = perawatanLogList,
        depotProfile = depotProfile
    )

    // --- File Naming & Sanitization ---
    fun sanitizeFileName(name: String): String =
        ExportReportFormatter.sanitizeFileName(name)

    fun buildExportFileName(
        prefix: String = "Laporan_TOYA",
        periodeLabel: String,
        extension: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): String = ExportReportFormatter.buildExportFileName(
        prefix = prefix,
        periodeLabel = periodeLabel,
        extension = extension,
        timestampMillis = timestampMillis
    )

    // --- CSV & HTML Report Export ---
    fun generateCsv(
        transaksiList: List<TransaksiDetail>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        pelangganList: List<Pelanggan> = emptyList(),
        startTime: Long = 0L,
        endTime: Long = Long.MAX_VALUE,
        periodeLabel: String = "Semua Waktu",
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList()
    ): String = ExportReportFormatter.generateCsv(
        transaksiList = transaksiList,
        pengeluaranList = pengeluaranList,
        kasbonLogList = kasbonLogList,
        pelangganList = pelangganList,
        startTime = startTime,
        endTime = endTime,
        periodeLabel = periodeLabel,
        kasbonAgingSummary = kasbonAgingSummary,
        rankedDesaEntries = rankedDesaEntries
    )

    fun generateExcelXlsx(
        transaksiList: List<TransaksiDetail>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        pelangganList: List<Pelanggan> = emptyList(),
        startTime: Long = 0L,
        endTime: Long = Long.MAX_VALUE,
        periodeLabel: String = "Semua Waktu",
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList(),
        depotProfile: DepotProfile = DepotProfile()
    ): ByteArray = ExportReportFormatter.generateExcelXlsx(
        transaksiList = transaksiList,
        pengeluaranList = pengeluaranList,
        kasbonLogList = kasbonLogList,
        pelangganList = pelangganList,
        startTime = startTime,
        endTime = endTime,
        periodeLabel = periodeLabel,
        kasbonAgingSummary = kasbonAgingSummary,
        rankedDesaEntries = rankedDesaEntries,
        depotProfile = depotProfile
    )

    fun generateLaporanHtml(
        summary: LaporanPeriodSummary,
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        periodeLabel: String,
        isSummaryMode: Boolean,
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList(),
        depotProfile: DepotProfile = DepotProfile(),
        isProUser: Boolean = depotProfile.isProUser(),
        prevComparison: PreviousPeriodComparison? = null
    ): String = ExportReportFormatter.generateLaporanHtml(
        summary = summary,
        allTransaksi = allTransaksi,
        allKasbonLogs = allKasbonLogs,
        periodeLabel = periodeLabel,
        isSummaryMode = isSummaryMode,
        kasbonAgingSummary = kasbonAgingSummary,
        rankedDesaEntries = rankedDesaEntries,
        depotProfile = depotProfile,
        isProUser = isProUser,
        prevComparison = prevComparison
    )

    fun shareExportFile(context: Context, filename: String, content: String, mimeType: String) =
        ExportReportFormatter.shareExportFile(context, filename, content, mimeType)

    fun shareExportBytes(
        context: Context,
        filename: String,
        bytes: ByteArray,
        mimeType: String,
        subject: String? = null,
        chooserTitle: String? = null
    ) = ExportReportFormatter.shareExportBytes(
        context = context,
        filename = filename,
        bytes = bytes,
        mimeType = mimeType,
        subject = subject,
        chooserTitle = chooserTitle
    )

    fun readTextFromUri(
        context: Context,
        uri: Uri,
        maxBytes: Int = MAX_IMPORT_FILE_BYTES
    ): String? = ExportReportFormatter.readTextFromUri(context, uri, maxBytes)

    fun createAutoBackupBeforeImport(
        context: Context,
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        produkList: List<Produk>,
        kurirList: List<Kurir>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        perawatanList: List<PerawatanItem> = emptyList(),
        perawatanLogList: List<PerawatanLog> = emptyList(),
        depotProfile: DepotProfile? = null
    ) = ExportReportFormatter.createAutoBackupBeforeImport(
        context = context,
        pelangganList = pelangganList,
        transaksiList = transaksiList,
        produkList = produkList,
        kurirList = kurirList,
        pengeluaranList = pengeluaranList,
        kasbonLogList = kasbonLogList,
        perawatanList = perawatanList,
        perawatanLogList = perawatanLogList,
        depotProfile = depotProfile
    )

    suspend fun createAutoBackupFromDatabase(
        context: Context,
        db: AppDatabase,
        depotProfile: DepotProfile? = null
    ): Boolean = ExportReportFormatter.createAutoBackupFromDatabase(context, db, depotProfile)

    data class AutoBackupFileInfo(
        val lastModifiedMillis: Long,
        val sizeBytes: Long
    )

    fun hasAutoBackup(context: Context): Boolean =
        ExportReportFormatter.hasAutoBackup(context)

    fun getAutoBackupInfo(context: Context): AutoBackupFileInfo? =
        ExportReportFormatter.getAutoBackupInfo(context)

    fun readAutoBackupJson(context: Context): String? =
        ExportReportFormatter.readAutoBackupJson(context)

    fun deleteAutoBackup(context: Context): Boolean =
        ExportReportFormatter.deleteAutoBackup(context)

    suspend fun importJsonData(
        context: Context,
        db: AppDatabase,
        jsonString: String,
        ownerEmail: String? = null
    ): ImportResult = ExportJsonImporter.importJsonData(context, db, jsonString, ownerEmail)

    internal fun extractImportedDepotProfile(root: JSONObject?): ImportedDepotProfileData? =
        ExportBackupJsonBuilder.extractImportedDepotProfile(root)
}

data class ImportedDepotProfileData(
    val ownerName: String = "",
    val depotName: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val receiptFooter: String = ""
)

data class ImportResult(
    val success: Boolean,
    val pelangganCount: Int = 0,
    val transaksiCount: Int = 0,
    val produkCount: Int = 0,
    val kurirCount: Int = 0,
    val pengeluaranCount: Int = 0,
    val kasbonLogCount: Int = 0,
    val perawatanCount: Int = 0,
    val perawatanLogCount: Int = 0,
    val message: String = "",
    val importedDepotProfile: ImportedDepotProfileData? = null
)
