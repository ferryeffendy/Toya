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

    fun generateLaporanHtml(
        summary: LaporanPeriodSummary,
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        periodeLabel: String,
        isSummaryMode: Boolean,
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList(),
        depotProfile: DepotProfile = DepotProfile(),
        isProUser: Boolean = depotProfile.isProUser()
    ): String {
        val esc: (String?) -> String = LaporanFinanceCalculator::escapeHtml
        val cleanDepotName = depotProfile.effectiveDepotName()
        val cleanAddress = depotProfile.address.trim()
        val cleanPhone = depotProfile.phoneNumber.trim()
        val contactParts = buildList {
            if (cleanAddress.isNotEmpty()) add(cleanAddress)
            if (cleanPhone.isNotEmpty()) add("WA/Telp: $cleanPhone")
        }
        val ownerSignatureName = depotProfile.effectiveOwnerName().ifBlank { "Pemilik $cleanDepotName" }

        return buildString {
            append("<html><head><meta charset='UTF-8'/><style>")
            append("body { font-family: Arial, sans-serif; padding: 24px; color: #0F1B2D; font-size: 11.5px; line-height: 1.45; }")
            append(".kop-container { text-align: center; margin-bottom: 18px; border-bottom: 2px solid #1D78D8; padding-bottom: 12px; }")
            append(".kop-brand { font-size: 22px; font-weight: bold; color: #1D78D8; letter-spacing: 1.5px; margin-bottom: 2px; }")
            append(".kop-tagline { font-size: 11px; color: #4B5E73; font-weight: 500; }")
            append(".kop-address { font-size: 10px; color: #64748B; margin-top: 2px; }")
            append(".report-title-bar { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 14px; border-bottom: 1px solid #E0EBF5; padding-bottom: 6px; }")
            append(".report-title { font-size: 15px; font-weight: bold; color: #0F1B2D; letter-spacing: 0.5px; }")
            append(".report-meta { font-size: 11px; color: #4B5E73; }")
            append("h3 { color: #0F1B2D; font-size: 13px; margin-top: 18px; margin-bottom: 6px; border-bottom: 1px solid #CBD9E6; padding-bottom: 4px; }")
            append(".grid { display: flex; gap: 12px; margin-bottom: 12px; }")
            append(".card { flex: 1; background: #F7FAFD; border: 1px solid #E0EBF5; padding: 12px; border-radius: 8px; page-break-inside: avoid; }")
            append(".highlight { background: #E8F3FE; border-color: #BFDBFE; }")
            append(".card-title { font-weight: bold; font-size: 12px; color: #0F4C8F; margin-bottom: 6px; display: block; }")
            append(".metric-row { display: flex; justify-content: space-between; margin: 4px 0; }")
            append(".muted { color: #64748B; font-size: 10.5px; }")
            append("table { width: 100%; border-collapse: collapse; margin-top: 6px; font-size: 10.5px; }")
            append("th, td { border: 1px solid #CBD5E1; padding: 5px 6px; text-align: left; vertical-align: top; }")
            append("th { background: #F1F5F9; font-weight: bold; color: #0F172A; }")
            append("tr { page-break-inside: avoid; }")
            append(".right { text-align: right; white-space: nowrap; }")
            append(".total-row { background: #F8FAFC; font-weight: bold; }")
            append(".signature-container { display: flex; justify-content: space-between; margin-top: 36px; page-break-inside: avoid; }")
            append(".signature-box { width: 38%; text-align: center; }")
            append(".signature-role { font-size: 11px; color: #475569; font-weight: 500; }")
            append(".signature-space { height: 48px; }")
            append(".signature-line { border-bottom: 1px solid #1E293B; margin: 0 16px 4px 16px; }")
            append(".signature-name { font-size: 11px; font-weight: bold; color: #0F172A; }")
            append(".pdf-watermark { margin-top: 24px; text-align: center; font-size: 10px; color: #94A3B8; }")
            append("</style></head><body>")

            append("<div class='kop-container'>")
            append("<div class='kop-brand'>${esc(cleanDepotName.uppercase())}</div>")
            append("<div class='kop-tagline'>Laporan Penjualan &amp; Keuangan Usaha Air Minum</div>")
            if (contactParts.isNotEmpty()) {
                append("<div class='kop-address'>${esc(contactParts.joinToString(" • "))}</div>")
            }
            append("</div>")

            append("<div class='report-title-bar'>")
            append("<div class='report-title'>LAPORAN ARUS KAS &amp; LABA BERSIH</div>")
            append("<div class='report-meta'>Periode: <b>${esc(periodeLabel)}</b> &bull; Dicetak: ${esc(FormatUtils.formatDateTimeUi(System.currentTimeMillis()))}</div>")
            append("</div>")

            append("<div class='grid'>")
            append("<div class='card highlight'>")
            append("<span class='card-title'>Ringkasan Arus Kas &amp; Laba Bersih</span>")
            append("<div class='metric-row'><span>Total Volume Terjual</span><b>${summary.totalGalon} Galon</b></div>")
            append("<div class='metric-row'><span>Total Omzet Nota</span><span>${esc(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))}</span></div>")
            append("<div class='metric-row'><span>Kas Penjualan Langsung &amp; DP</span><span>${esc(FormatUtils.formatRupiah(summary.penjualanTunaiLangsung))}</span></div>")
            append("<div class='metric-row'><span>Pelunasan Kasbon Masuk</span><span>${esc(FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))}</span></div>")
            append("<div class='metric-row'><b>Total Kas Masuk Riil</b><b>${esc(FormatUtils.formatRupiah(summary.totalKasMasuk))}</b></div>")
            append("<div class='metric-row'><span>Piutang Kasbon Baru</span><span>${esc(FormatUtils.formatRupiah(summary.piutangKasbonPeriode))}</span></div>")
            append("<hr style='border:none;border-top:1px solid #CBD5E1;margin:6px 0;'/>")
            append("<div class='metric-row'><span>Komisi Kurir</span><span>- ${esc(FormatUtils.formatRupiah(summary.totalKomisiKurir))}</span></div>")
            append("<div class='metric-row'><span>Pengeluaran Operasional</span><span>- ${esc(FormatUtils.formatRupiah(summary.totalPengeluaran))}</span></div>")
            val profitColorHex = if (summary.labaBersih >= 0) "#2E7D32" else "#DC2626"
            append("<div class='metric-row'><b>${if (summary.labaBersih >= 0) "Laba Bersih" else "Rugi Bersih"} (Margin ${esc(FormatUtils.formatPercent(summary.marginLabaPersen))})</b><b style='color:$profitColorHex;'>${esc(FormatUtils.formatRupiah(summary.labaBersih))}</b></div>")
            append("</div>")

            append("<div class='card'>")
            append("<span class='card-title'>Rekonsiliasi Kas Masuk</span>")
            append("<div class='metric-row'><span>Kas Tunai (Penjualan)</span><span>${esc(FormatUtils.formatRupiah(summary.kasTunaiDariJual))}</span></div>")
            append("<div class='metric-row'><span>Kas Tunai (Pelunasan)</span><span>${esc(FormatUtils.formatRupiah(summary.kasTunaiDariKasbon))}</span></div>")
            append("<div class='metric-row'><b>Total Tunai (Laci Kas)</b><b>${esc(FormatUtils.formatRupiah(summary.totalKasTunai))}</b></div>")
            append("<hr style='border:none;border-top:1px solid #E2E8F0;margin:6px 0;'/>")
            append("<div class='metric-row'><span>Transfer / Non-Tunai (Penjualan)</span><span>${esc(FormatUtils.formatRupiah(summary.kasTransferDariJual))}</span></div>")
            append("<div class='metric-row'><span>Transfer / Non-Tunai (Pelunasan)</span><span>${esc(FormatUtils.formatRupiah(summary.kasTransferDariKasbon))}</span></div>")
            append("<div class='metric-row'><b>Total Transfer / QRIS (Rekening)</b><b>${esc(FormatUtils.formatRupiah(summary.totalKasNonTunai))}</b></div>")
            append("</div>")
            append("</div>")

            val effectiveAging = kasbonAgingSummary ?: if (allTransaksi.isNotEmpty()) {
                val pelangganList = allTransaksi.mapNotNull { it.pelanggan }.distinctBy { it.id }
                if (pelangganList.isNotEmpty()) {
                    LaporanFinanceCalculator.calculateKasbonAging(
                        allTransaksi = allTransaksi,
                        allPelanggan = pelangganList,
                        nowMillis = System.currentTimeMillis()
                    )
                } else null
            } else null

            if (effectiveAging != null) {
                append("<div class='card' style='margin-bottom:14px;'>")
                append("<span class='card-title'>Kesehatan &amp; Umur Piutang Kasbon</span>")
                append("<div class='grid' style='margin-bottom:0;'>")
                append("<div style='flex:1;'><div class='muted'>Lancar (0–7 Hari)</div><b>${esc(FormatUtils.formatRupiah(effectiveAging.bucket0To7Amount))}</b> <span class='muted'>(${effectiveAging.bucket0To7Count} nota)</span></div>")
                append("<div style='flex:1;'><div class='muted'>Waspada (8–30 Hari)</div><b style='color:#D97706;'>${esc(FormatUtils.formatRupiah(effectiveAging.bucket8To30Amount))}</b> <span class='muted'>(${effectiveAging.bucket8To30Count} nota)</span></div>")
                append("<div style='flex:1;'><div class='muted'>Kritis (&gt;30 Hari)</div><b style='color:#DC2626;'>${esc(FormatUtils.formatRupiah(effectiveAging.bucketOver30Amount))}</b> <span class='muted'>(${effectiveAging.bucketOver30Count} nota)</span></div>")
                append("<div style='flex:1;'><div class='muted'>Total Piutang Aktif</div><b>${esc(FormatUtils.formatRupiah(effectiveAging.totalActiveReceivable))}</b> <span class='muted'>(${effectiveAging.totalActiveNotes} nota)</span></div>")
                append("</div>")
                append("</div>")
            }

            if (summary.productBreakdown.isNotEmpty()) {
                append("<h3>Rekapitulasi Penjualan per Produk</h3>")
                append("<table><thead><tr><th>Produk</th><th class='right'>Galon</th><th class='right'>Transaksi</th><th class='right'>Omzet Nota</th><th class='right'>Porsi Omzet</th></tr></thead><tbody>")
                summary.productBreakdown.forEach { p ->
                    append("<tr>")
                    append("<td>${esc(p.namaProduk)}</td>")
                    append("<td class='right'>${p.totalGalon}</td>")
                    append("<td class='right'>${p.totalTransaksi}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(p.totalOmzet))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatPercent(p.sharePercent))}</td>")
                    append("</tr>")
                }
                append("</tbody></table>")
            }

            val effectiveDesaList = if (rankedDesaEntries.isNotEmpty()) {
                rankedDesaEntries
            } else if (summary.desaEntries.isNotEmpty()) {
                RankingMetricsHelper.buildRankedEntries(summary.desaEntries, RankingSortMode.GALON)
            } else {
                emptyList()
            }
            if (effectiveDesaList.isNotEmpty()) {
                append("<h3>Peringkat Penjualan per Wilayah</h3>")
                append("<table><thead><tr><th>No</th><th>Wilayah</th><th class='right'>Total Galon</th><th class='right'>Jumlah Transaksi</th><th class='right'>Omzet Nota</th><th class='right'>Kontribusi</th></tr></thead><tbody>")
                effectiveDesaList.forEachIndexed { idx, d ->
                    append("<tr>")
                    append("<td>${idx + 1}</td>")
                    append("<td>${esc(d.title)}</td>")
                    append("<td class='right'>${d.totalGalon}</td>")
                    append("<td class='right'>${d.totalTransaksi}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(d.totalPendapatan))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatPercent(d.omzetSharePercent))}</td>")
                    append("</tr>")
                }
                append("</tbody></table>")
            }

            if (isSummaryMode) {
                val dailyRows = LaporanFinanceCalculator.buildDailySummaryRows(
                    summary = summary,
                    allTransaksi = allTransaksi,
                    allKasbonLogs = allKasbonLogs
                )
                append("<h3>Ringkasan Arus Kas Harian (${dailyRows.size} Hari)</h3>")
                append("<table><thead><tr><th>Tanggal</th><th class='right'>Galon</th><th class='right'>Omzet Nota</th><th class='right'>Pelunasan Kasbon</th><th class='right'>Total Kas Masuk</th><th class='right'>Beban &amp; Komisi</th><th class='right'>Laba Harian</th></tr></thead><tbody>")
                dailyRows.forEach { row ->
                    append("<tr>")
                    append("<td>${esc(row.fullDateLabel)}</td>")
                    append("<td class='right'>${row.totalGalon}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(row.totalOmzet))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(row.kasbonMasuk))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(row.kasMasuk))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(row.bebanKeluar))}</td>")
                    append("<td class='right'><b>${esc(FormatUtils.formatRupiah(row.labaBersih))}</b></td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td>Total Periode</td>")
                append("<td class='right'>${summary.totalGalon}</td>")
                append("<td class='right'>${esc(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))}</td>")
                append("<td class='right'>${esc(FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))}</td>")
                append("<td class='right'>${esc(FormatUtils.formatRupiah(summary.totalKasMasuk))}</td>")
                append("<td class='right'>${esc(FormatUtils.formatRupiah(summary.totalBebanKeluar))}</td>")
                append("<td class='right'>${esc(FormatUtils.formatRupiah(summary.labaBersih))}</td>")
                append("</tr>")
                append("</tbody></table>")
            } else {
                append("<h3>Daftar Transaksi Penjualan (${summary.filteredTx.size})</h3>")
                if (summary.filteredTx.isEmpty()) {
                    append("<p class='muted'>Tidak ada transaksi pada periode ini.</p>")
                } else {
                    append("<table><thead><tr><th>No</th><th>Tanggal</th><th>Pelanggan</th><th>Produk</th><th class='right'>Jml</th><th class='right'>Total</th><th>Metode &amp; Status</th></tr></thead><tbody>")
                    summary.filteredTx.forEachIndexed { idx, item ->
                        val trx = item.transaksi
                        val custName = item.pelanggan?.nama?.trim()?.ifBlank { "Umum" } ?: "Umum"
                        val prodName = item.produk?.nama_produk ?: "Galon RO"
                        val statusDetail = if (trx.status.equals("Kasbon", ignoreCase = true) && trx.uangMuka > 0L) {
                            "Kasbon (Terbayar: ${FormatUtils.formatRupiah(trx.uangMuka.toDouble())} • Sisa: ${FormatUtils.formatRupiah(trx.remainingKasbonAmount())})"
                        } else {
                            "${FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)} • ${trx.status}"
                        }
                        append("<tr>")
                        append("<td>${idx + 1}</td>")
                        append("<td>${esc(FormatUtils.formatDateTimeTable(trx.tanggal))}</td>")
                        append("<td>${esc(custName)}</td>")
                        append("<td>${esc(prodName)}</td>")
                        append("<td class='right'>${trx.jumlah}</td>")
                        append("<td class='right'>${esc(FormatUtils.formatRupiah(trx.total_harga))}</td>")
                        append("<td>${esc(statusDetail)}</td>")
                        append("</tr>")
                    }
                    append("</tbody></table>")
                }
            }

            if (summary.filteredKasbonLogs.isNotEmpty()) {
                append("<h3>Riwayat Pelunasan &amp; Cicilan Kasbon (${summary.filteredKasbonLogs.size})</h3>")
                append("<table><thead><tr><th>No</th><th>Tanggal</th><th>Pelanggan</th><th>Metode</th><th class='right'>Nominal Bayar</th><th>Catatan</th></tr></thead><tbody>")
                summary.filteredKasbonLogs.forEachIndexed { idx, item ->
                    append("<tr>")
                    append("<td>${idx + 1}</td>")
                    append("<td>${esc(FormatUtils.formatDateTimeTable(item.log.tanggal))}</td>")
                    append("<td>${esc(item.namaPelanggan)}</td>")
                    append("<td>${esc(FormatUtils.formatMetodeBayarLabel(item.log.metode_bayar))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(item.log.jumlah_bayar))}</td>")
                    append("<td>${esc(item.log.catatan)}</td>")
                    append("</tr>")
                }
                append("</tbody></table>")
            }

            if (summary.filteredExp.isNotEmpty()) {
                append("<h3>Rincian Pengeluaran Operasional (${summary.filteredExp.size})</h3>")
                append("<table><thead><tr><th>No</th><th>Tanggal</th><th>Kategori</th><th>Item Pengeluaran</th><th class='right'>Nominal</th></tr></thead><tbody>")
                summary.filteredExp.forEachIndexed { idx, exp ->
                    append("<tr>")
                    append("<td>${idx + 1}</td>")
                    append("<td>${esc(FormatUtils.formatDateShort(exp.tanggal))}</td>")
                    append("<td>${esc(exp.kategori)}</td>")
                    append("<td>${esc(exp.nama_item)}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(exp.nominal))}</td>")
                    append("</tr>")
                }
                append("</tbody></table>")
            }

            if (summary.kurirEntries.isNotEmpty()) {
                append("<h3>Rekapitulasi Komisi &amp; Pengiriman Kurir</h3>")
                append("<table><thead><tr><th>Kurir</th><th class='right'>Galon</th><th class='right'>Jumlah Kirim</th><th class='right'>Omzet</th><th class='right'>Total Komisi</th></tr></thead><tbody>")
                summary.kurirEntries.sortedByDescending { it.totalGalon }.forEach { k ->
                    append("<tr>")
                    append("<td>${esc(k.title)}</td>")
                    append("<td class='right'>${k.totalGalon}</td>")
                    append("<td class='right'>${k.totalTransaksi}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(k.totalPendapatan))}</td>")
                    append("<td class='right'>${esc(FormatUtils.formatRupiah(k.totalKomisi))}</td>")
                    append("</tr>")
                }
                append("</tbody></table>")
            }

            append("<div class='signature-container'>")
            append("<div class='signature-box'>")
            append("<div class='signature-role'>Dibuat Oleh:</div>")
            append("<div class='signature-space'></div>")
            append("<div class='signature-line'></div>")
            append("<div class='signature-name'>Admin / Kasir</div>")
            append("</div>")
            append("<div class='signature-box'>")
            append("<div class='signature-role'>Disetujui Oleh:</div>")
            append("<div class='signature-space'></div>")
            append("<div class='signature-line'></div>")
            append("<div class='signature-name'>${esc(ownerSignatureName)}</div>")
            append("</div>")
            append("</div>")

            if (!isProUser) {
                append("<div class='pdf-watermark'>${esc(DepotProfile.WATERMARK_TEXT)}</div>")
            }

            append("</body></html>")
        }
    }

    fun shareExportFile(context: Context, filename: String, content: String, mimeType: String) {
        val backupDir = File(context.cacheDir, "backups")
        backupDir.mkdirs()
        pruneStaleBackupFiles(backupDir)
        val safeFilename = File(filename).name.ifBlank { "Laporan_TOYA.txt" }
        val file = File(backupDir, safeFilename)
        FileOutputStream(file).use { fos ->
            fos.write(content.toByteArray(Charsets.UTF_8))
            fos.flush()
        }

        val contentUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "Cadangan Data TOYA: $safeFilename")
            putExtra(Intent.EXTRA_TEXT, "Cadangan data TOYA ($safeFilename)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Simpan / Bagikan Cadangan")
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
