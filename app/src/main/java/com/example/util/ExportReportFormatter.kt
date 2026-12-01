package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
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
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object ExportReportFormatter {

    private const val TAG = "ExportReportFormatter"
    private const val BACKUP_CACHE_TTL_MILLIS: Long = 24L * 60L * 60L * 1000L // 24 jam
    private const val AUTO_BACKUP_FILE_NAME = "auto_backup_before_import.json"

    private fun pruneStaleBackupFiles(dir: File, nowMillis: Long = System.currentTimeMillis()) {
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isFile && (nowMillis - f.lastModified()) > BACKUP_CACHE_TTL_MILLIS) {
                runCatching { f.delete() }
            }
        }
    }

    fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return cleaned.ifBlank { "Laporan" }
    }

    fun buildExportFileName(
        prefix: String = "Laporan_TOYA",
        periodeLabel: String,
        extension: String,
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val cleanPrefix = sanitizeFileName(prefix)
        val cleanPeriod = sanitizeFileName(periodeLabel)
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timestampMillis))
        val ext = extension.removePrefix(".")
        return "${cleanPrefix}_${cleanPeriod}_$dateStamp.$ext"
    }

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
    ): String {
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = transaksiList,
            allPengeluaran = pengeluaranList,
            allKasbonLogs = kasbonLogList,
            allPelanggan = pelangganList,
            startTime = startTime,
            endTime = endTime
        )
        val esc: (String?) -> String = LaporanFinanceCalculator::escapeCsvField

        val sb = StringBuilder()
        sb.append('\uFEFF')

        sb.append("=== RINGKASAN LABA RUGI & ARUS KAS TOYA ===\n")
        sb.append("Periode,${esc(periodeLabel)}\n")
        sb.append("Komponen,Nilai\n")
        sb.append("Total Galon Terjual,${summary.totalGalon}\n")
        sb.append("Total Omzet Nota Penjualan,${summary.totalOmzetPenjualan.toLong()}\n")
        sb.append("Kas Masuk dari Penjualan Langsung & DP,${summary.penjualanTunaiLangsung.toLong()}\n")
        sb.append("Kas Masuk dari Pelunasan Kasbon,${summary.pelunasanKasbonPeriode.toLong()}\n")
        sb.append("Total Kas Masuk (Pendapatan Riil),${summary.totalKasMasuk.toLong()}\n")
        sb.append("  - Rincian Tunai (Laci Kas),${summary.totalKasTunai.toLong()}\n")
        sb.append("  - Rincian Transfer / Non-Tunai,${summary.totalKasNonTunai.toLong()}\n")
        sb.append("Piutang Kasbon Baru Periode Ini,${summary.piutangKasbonPeriode.toLong()}\n")
        sb.append("Total Komisi Kurir,${summary.totalKomisiKurir.toLong()}\n")
        sb.append("Total Pengeluaran Operasional,${summary.totalPengeluaran.toLong()}\n")
        sb.append("Laba Bersih Kas,${summary.labaBersih.toLong()}\n")
        sb.append("Margin Laba (%),${esc(FormatUtils.formatPercent(summary.marginLabaPersen))}\n")

        val effectiveAging = kasbonAgingSummary ?: if (pelangganList.isNotEmpty()) {
            LaporanFinanceCalculator.calculateKasbonAging(
                allTransaksi = transaksiList,
                allPelanggan = pelangganList,
                nowMillis = if (endTime < Long.MAX_VALUE) endTime else System.currentTimeMillis()
            )
        } else null

        if (effectiveAging != null) {
            sb.append("\n=== ANALISIS UMUR PIUTANG KASBON ===\n")
            sb.append("Kategori,JumlahNota,TotalNominal\n")
            sb.append("Lancar (0-7 Hari),${effectiveAging.bucket0To7Count},${effectiveAging.bucket0To7Amount.toLong()}\n")
            sb.append("Waspada (8-30 Hari),${effectiveAging.bucket8To30Count},${effectiveAging.bucket8To30Amount.toLong()}\n")
            sb.append("Kritis (>30 Hari),${effectiveAging.bucketOver30Count},${effectiveAging.bucketOver30Amount.toLong()}\n")
            sb.append("Total Piutang Aktif,${effectiveAging.totalActiveNotes},${effectiveAging.totalActiveReceivable.toLong()}\n")
        }

        val effectiveDesaList = if (rankedDesaEntries.isNotEmpty()) {
            rankedDesaEntries
        } else if (summary.desaEntries.isNotEmpty()) {
            RankingMetricsHelper.buildRankedEntries(summary.desaEntries, RankingSortMode.GALON)
        } else {
            emptyList()
        }

        if (effectiveDesaList.isNotEmpty()) {
            sb.append("\n=== PERINGKAT PENJUALAN PER WILAYAH ===\n")
            sb.append("Wilayah,TotalGalon,JumlahTransaksi,TotalOmzet,PorsiOmzet\n")
            effectiveDesaList.forEach { d ->
                sb.append(
                    listOf(
                        esc(d.title),
                        d.totalGalon.toString(),
                        d.totalTransaksi.toString(),
                        d.totalPendapatan.toLong().toString(),
                        esc(FormatUtils.formatPercent(d.omzetSharePercent))
                    ).joinToString(",")
                ).append('\n')
            }
        }

        sb.append("\n=== LAPORAN TRANSAKSI TOYA ===\n")
        sb.append("ID,Tanggal,Pelanggan,Alamat,NoHP,Produk,Jumlah,HargaSatuan,TotalHarga,UangMuka,SisaKasbon,Kurir,TotalKomisi,MetodeBayar,Status\n")
        summary.filteredTx.forEach { t ->
            val trx = t.transaksi
            val tgl = FormatUtils.formatDateTimeTable(trx.tanggal)
            val custName = t.pelanggan?.nama?.trim()?.ifBlank { "Umum" } ?: "Umum"
            val custAddr = KaryawanScopeHelper.cleanPelangganAlamat(t.pelanggan?.alamat ?: "-").ifBlank { "-" }
            val custPhone = t.pelanggan?.no_hp ?: "-"
            val prod = t.produk?.nama_produk ?: "Galon RO"
            val kurir = t.kurir?.nama?.takeIf { !ExportBackupJsonBuilder.isGenericFakeKurirName(it) } ?: "Ambil Sendiri"
            val sisaKasbonVal = trx.remainingKasbonAmount().toLong()

            sb.append(
                listOf(
                    trx.id.toString(),
                    esc(tgl),
                    esc(custName),
                    esc(custAddr),
                    esc(custPhone),
                    esc(prod),
                    trx.jumlah.toString(),
                    trx.harga_satuan.toLong().toString(),
                    trx.total_harga.toLong().toString(),
                    trx.uangMuka.toString(),
                    sisaKasbonVal.toString(),
                    esc(kurir),
                    trx.total_komisi.toLong().toString(),
                    esc(FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)),
                    esc(trx.status)
                ).joinToString(",")
            ).append('\n')
        }

        sb.append("\n=== PELUNASAN & CICILAN KASBON TOYA ===\n")
        sb.append("ID,Tanggal,Pelanggan,MetodeBayar,JumlahBayar,SisaSebelum,SisaSesudah,Catatan\n")
        summary.filteredKasbonLogs.forEach { item ->
            val log = item.log
            sb.append(
                listOf(
                    log.id.toString(),
                    esc(FormatUtils.formatDateTimeTable(log.tanggal)),
                    esc(item.namaPelanggan),
                    esc(FormatUtils.formatMetodeBayarLabel(log.metode_bayar)),
                    log.jumlah_bayar.toLong().toString(),
                    log.sisa_kasbon_sebelum.toLong().toString(),
                    log.sisa_kasbon_sesudah.toLong().toString(),
                    esc(log.catatan)
                ).joinToString(",")
            ).append('\n')
        }

        sb.append("\n=== LAPORAN PENGELUARAN TOYA ===\n")
        sb.append("ID,Tanggal,Kategori,NamaItem,Nominal\n")
        summary.filteredExp.forEach { e ->
            sb.append(
                listOf(
                    e.id.toString(),
                    esc(FormatUtils.formatDateTimeTable(e.tanggal)),
                    esc(e.kategori),
                    esc(e.nama_item),
                    e.nominal.toLong().toString()
                ).joinToString(",")
            ).append('\n')
        }

        if (summary.kurirEntries.isNotEmpty()) {
            sb.append("\n=== REKAP KOMISI & PENGANTARAN KURIR ===\n")
            sb.append("Kurir,TotalGalon,JumlahKirim,TotalOmzet,TotalKomisi\n")
            summary.kurirEntries
                .sortedByDescending { it.totalGalon }
                .forEach { k ->
                    sb.append(
                        listOf(
                            esc(k.title),
                            k.totalGalon.toString(),
                            k.totalTransaksi.toString(),
                            k.totalPendapatan.toLong().toString(),
                            k.totalKomisi.toLong().toString()
                        ).joinToString(",")
                    ).append('\n')
                }
        }

        if (summary.productBreakdown.isNotEmpty()) {
            sb.append("\n=== REKAP PENJUALAN PER PRODUK ===\n")
            sb.append("Produk,TotalGalon,JumlahTransaksi,TotalOmzet,PorsiOmzet\n")
            summary.productBreakdown.forEach { p ->
                sb.append(
                    listOf(
                        esc(p.namaProduk),
                        p.totalGalon.toString(),
                        p.totalTransaksi.toString(),
                        p.totalOmzet.toLong().toString(),
                        esc(FormatUtils.formatPercent(p.sharePercent))
                    ).joinToString(",")
                ).append('\n')
            }
        }

        return sb.toString()
    }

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
    ): ByteArray = ExportExcelXlsxBuilder.buildWorkbookBytes(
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
    ): String = ExportPdfHtmlBuilder.build(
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

    fun shareExportFile(context: Context, filename: String, content: String, mimeType: String) {
        shareExportBytes(
            context = context,
            filename = filename,
            bytes = content.toByteArray(Charsets.UTF_8),
            mimeType = mimeType
        )
    }

    fun shareExportBytes(
        context: Context,
        filename: String,
        bytes: ByteArray,
        mimeType: String,
        subject: String? = null,
        chooserTitle: String? = null
    ) {
        val backupDir = File(context.cacheDir, "backups")
        backupDir.mkdirs()
        pruneStaleBackupFiles(backupDir)
        val safeFilename = File(filename).name.ifBlank { "Laporan_TOYA.xlsx" }
        val file = File(backupDir, safeFilename)
        FileOutputStream(file).use { fos ->
            fos.write(bytes)
            fos.flush()
        }

        val contentUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val resolvedSubject = subject ?: "Laporan TOYA: $safeFilename"
        val resolvedChooser = chooserTitle ?: "Simpan / Bagikan Laporan"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, resolvedSubject)
            putExtra(Intent.EXTRA_TEXT, resolvedSubject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, resolvedChooser)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun readTextFromUri(
        context: Context,
        uri: Uri,
        maxBytes: Int = ExportHelper.MAX_IMPORT_FILE_BYTES
    ): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var totalRead = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    totalRead += read
                    if (totalRead > maxBytes) {
                        return null
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal membaca berkas impor dari URI", e)
            null
        }
    }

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
    ) {
        val json = ExportBackupJsonBuilder.generateNestedJson(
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
        context.openFileOutput(AUTO_BACKUP_FILE_NAME, Context.MODE_PRIVATE).use { fos ->
            fos.write(json.toByteArray(Charsets.UTF_8))
            fos.flush()
        }
    }

    suspend fun createAutoBackupFromDatabase(
        context: Context,
        db: AppDatabase,
        depotProfile: DepotProfile? = null
    ): Boolean {
        return try {
            val pelangganList = db.pelangganDao().getAllOnce()
            val produkList = db.produkDao().getAllOnce()
            val kurirList = db.kurirDao().getAllOnce()
            val rawTransaksi = db.transaksiDao().getAllOnce()
            val pengeluaranList = db.pengeluaranDao().getAllOnce()
            val kasbonLogList = db.kasbonLogDao().getAllOnce()
            val perawatanList = db.perawatanDao().getAllOnce()
            val perawatanLogList = db.perawatanLogDao().getAllOnce()

            if (pelangganList.isEmpty() && rawTransaksi.isEmpty() && pengeluaranList.isEmpty()) {
                return false
            }

            val pelangganById = pelangganList.associateBy { it.id }
            val produkById = produkList.associateBy { it.id }
            val kurirById = kurirList.associateBy { it.id }

            val fallbackPelanggan = Pelanggan(id = 0, nama = "Pelanggan", alamat = "", no_hp = "")
            val fallbackProduk = Produk(id = 1, nama_produk = "Galon Air RO 19L", harga = 6000.0)

            val transaksiDetails = rawTransaksi.map { tx ->
                TransaksiDetail(
                    transaksi = tx,
                    pelanggan = pelangganById[tx.id_pelanggan] ?: fallbackPelanggan,
                    kurir = tx.id_kurir?.let { kurirById[it] },
                    produk = tx.id_produk?.let { produkById[it] } ?: fallbackProduk
                )
            }

            createAutoBackupBeforeImport(
                context = context,
                pelangganList = pelangganList,
                transaksiList = transaksiDetails,
                produkList = produkList,
                kurirList = kurirList,
                pengeluaranList = pengeluaranList,
                kasbonLogList = kasbonLogList,
                perawatanList = perawatanList,
                perawatanLogList = perawatanLogList,
                depotProfile = depotProfile
            )
            true
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal membuat auto-backup sebelum bersih data", e)
            false
        }
    }

    fun hasAutoBackup(context: Context): Boolean {
        val file = File(context.filesDir, AUTO_BACKUP_FILE_NAME)
        return file.exists() && file.length() in 1..ExportHelper.MAX_IMPORT_FILE_BYTES.toLong()
    }

    fun getAutoBackupInfo(context: Context): ExportHelper.AutoBackupFileInfo? {
        val file = File(context.filesDir, AUTO_BACKUP_FILE_NAME)
        if (!file.exists() || file.length() !in 1..ExportHelper.MAX_IMPORT_FILE_BYTES.toLong()) return null
        return ExportHelper.AutoBackupFileInfo(
            lastModifiedMillis = file.lastModified(),
            sizeBytes = file.length()
        )
    }

    fun readAutoBackupJson(context: Context): String? {
        val file = File(context.filesDir, AUTO_BACKUP_FILE_NAME)
        if (!file.exists() || file.length() > ExportHelper.MAX_IMPORT_FILE_BYTES.toLong()) return null
        return file.readText(Charsets.UTF_8)
    }

    fun deleteAutoBackup(context: Context): Boolean {
        val file = File(context.filesDir, AUTO_BACKUP_FILE_NAME)
        return if (file.exists()) runCatching { file.delete() }.getOrDefault(false) else true
    }
}
