package com.example.util

import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.util.XlsxWorkbookWriter.CellSpec
import com.example.util.XlsxWorkbookWriter.CellValue
import com.example.util.XlsxWorkbookWriter.MergeRange
import com.example.util.XlsxWorkbookWriter.RowSpec
import com.example.util.XlsxWorkbookWriter.SheetSpec

/**
 * Pembentuk Workbook Excel (.xlsx) Eksekutif 7-Sheet bergaya Pure Azure & Toska untuk TOYA:
 * 1. Ringkasan       : Kop depot, KPI, Laba Rugi (rumus aktif), Rekonsiliasi Kas, Umur Piutang, Arus Kas Harian
 * 2. Transaksi       : Seluruh transaksi penjualan ber-AutoFilter, lencana status, dan total =SUM(...)
 * 3. Pelunasan Kasbon: Riwayat cicilan & pelunasan piutang dengan saldo sebelum/sesudah
 * 4. Pengeluaran     : Daftar pengeluaran + rekap komposisi kategori dengan rumus porsi %
 * 5. Produk & Wilayah: Performa produk (harga rata-rata/gln) & peringkat wilayah dengan rumus kontribusi %
 * 6. Komisi Kurir    : Peringkat pengiriman, rata-rata galon/kirim, omzet, komisi, & rasio komisi %
 * 7. Piutang Aktif   : Daftar pelanggan berpiutang diurutkan dari terbesar untuk penagihan cepat
 */
internal object ExportExcelXlsxBuilder {

    const val XLSX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun buildWorkbookBytes(
        transaksiList: List<TransaksiDetail>,
        pengeluaranList: List<Pengeluaran>,
        kasbonLogList: List<KasbonLog> = emptyList(),
        pelangganList: List<Pelanggan> = emptyList(),
        startTime: Long = 0L,
        endTime: Long = Long.MAX_VALUE,
        periodeLabel: String = "Semua Waktu",
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList(),
        depotProfile: DepotProfile = DepotProfile(),
        nowMillis: Long = System.currentTimeMillis()
    ): ByteArray {
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = transaksiList,
            allPengeluaran = pengeluaranList,
            allKasbonLogs = kasbonLogList,
            allPelanggan = pelangganList,
            startTime = startTime,
            endTime = endTime
        )
        val effectiveAging = kasbonAgingSummary ?: if (pelangganList.isNotEmpty()) {
            LaporanFinanceCalculator.calculateKasbonAging(
                allTransaksi = transaksiList,
                allPelanggan = pelangganList,
                nowMillis = if (endTime < Long.MAX_VALUE) endTime else nowMillis
            )
        } else null
        val effectiveDesaList = if (rankedDesaEntries.isNotEmpty()) {
            rankedDesaEntries
        } else if (summary.desaEntries.isNotEmpty()) {
            RankingMetricsHelper.buildRankedEntries(summary.desaEntries, RankingSortMode.GALON)
        } else {
            emptyList()
        }
        val dailyRows = LaporanFinanceCalculator.buildDailySummaryRows(
            summary = summary,
            allTransaksi = transaksiList,
            allKasbonLogs = kasbonLogList
        )

        val depotName = depotProfile.effectiveDepotName()
        val subtitle = buildSubtitle(depotProfile, periodeLabel, nowMillis)

        val sheets = listOf(
            buildSummarySheet(depotName, subtitle, summary, effectiveAging, dailyRows),
            buildTransactionsSheet(depotName, periodeLabel, summary),
            ExportExcelDetailSheetsBuilder.buildKasbonLogsSheet(depotName, periodeLabel, summary),
            ExportExcelDetailSheetsBuilder.buildExpensesSheet(depotName, periodeLabel, summary),
            ExportExcelDetailSheetsBuilder.buildProductAndAreaSheet(depotName, periodeLabel, summary, effectiveDesaList),
            ExportExcelDetailSheetsBuilder.buildCourierSheet(depotName, periodeLabel, summary),
            ExportExcelDetailSheetsBuilder.buildActiveDebtorsSheet(depotName, periodeLabel, pelangganList)
        )

        return XlsxWorkbookWriter.writeWorkbook(
            sheets = sheets,
            creator = depotName,
            title = "Laporan Keuangan $depotName ($periodeLabel)",
            nowMillis = nowMillis
        )
    }

    private fun buildSubtitle(depotProfile: DepotProfile, periodeLabel: String, nowMillis: Long): String {
        val parts = buildList {
            add("Periode: $periodeLabel")
            add("Diekspor: ${FormatUtils.formatDateTimeUi(nowMillis)}")
            if (depotProfile.phoneNumber.isNotBlank()) add("WA/Telp: ${depotProfile.phoneNumber.trim()}")
        }
        return parts.joinToString("  •  ")
    }

    private fun buildSummarySheet(
        depotName: String,
        subtitle: String,
        summary: LaporanPeriodSummary,
        aging: KasbonAgingSummary?,
        dailyRows: List<FinancialTrendPoint>
    ): SheetSpec {
        val rows = mutableListOf<RowSpec>()
        val merges = mutableListOf<MergeRange>()
        var r = 1

        // Kop Banner (A1:G2)
        rows.addAll(bannerRows("LAPORAN KEUANGAN EKSEKUTIF — ${depotName.uppercase()}", subtitle, 7))
        merges.add(MergeRange(0, 1, 6, 1))
        merges.add(MergeRange(0, 2, 6, 2))
        r = 4

        // Bagian 1: Laba Rugi & Arus Kas (dengan rumus aktif Excel)
        rows.add(sectionRow(r, "RINGKASAN LABA RUGI & ARUS KAS (RUMUS OTOMATIS)", 3))
        merges.add(MergeRange(0, r, 2, r))
        r++
        rows.add(
            RowSpec(
                r,
                listOf(
                    CellSpec(0, CellValue.Text("Komponen Keuangan"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(1, CellValue.Text("Nilai"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(2, CellValue.Text("Keterangan"), XlsxWorkbookWriter.STYLE_HEADER_LEFT)
                ),
                heightPt = 23.0
            )
        )
        r++

        val rowGalon = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Volume Galon Terjual"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Number(summary.totalGalon.toDouble()), XlsxWorkbookWriter.STYLE_INT),
            CellSpec(2, CellValue.Text("${summary.filteredTx.size} transaksi aktif"), XlsxWorkbookWriter.STYLE_TEXT)
        )))

        val rowOmzet = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Omzet Nota Penjualan"), XlsxWorkbookWriter.STYLE_TEXT_ALT),
            CellSpec(1, CellValue.Number(summary.totalOmzetPenjualan), XlsxWorkbookWriter.STYLE_CURRENCY_ALT),
            CellSpec(2, CellValue.Text("Lunas: ${summary.lunasCount} | DP: ${summary.dpCount} | Kasbon: ${summary.fullKasbonCount}"), XlsxWorkbookWriter.STYLE_TEXT_ALT)
        )))

        val rowTunaiLangsung = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Kas Masuk dari Penjualan Langsung & DP"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Number(summary.penjualanTunaiLangsung), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(2, CellValue.Text("Diterima saat transaksi berlangsung"), XlsxWorkbookWriter.STYLE_TEXT)
        )))

        val rowPelunasan = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Kas Masuk dari Pelunasan Kasbon"), XlsxWorkbookWriter.STYLE_TEXT_ALT),
            CellSpec(1, CellValue.Number(summary.pelunasanKasbonPeriode), XlsxWorkbookWriter.STYLE_CURRENCY_ALT),
            CellSpec(2, CellValue.Text("${summary.filteredKasbonLogs.size} kali pelunasan / cicilan"), XlsxWorkbookWriter.STYLE_TEXT_ALT)
        )))

        val rowTotalKasMasuk = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Kas Masuk (Pendapatan Riil)"), XlsxWorkbookWriter.STYLE_KPI_LABEL),
            CellSpec(1, CellValue.Formula("SUM(B$rowTunaiLangsung:B$rowPelunasan)", summary.totalKasMasuk), XlsxWorkbookWriter.STYLE_KPI_CURRENCY),
            CellSpec(2, CellValue.Text("Penjumlahan otomatis Kas Langsung + Pelunasan"), XlsxWorkbookWriter.STYLE_KPI_LABEL)
        ), heightPt = 22.0))

        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Piutang Kasbon Baru Periode Ini"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Number(summary.piutangKasbonPeriode), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(2, CellValue.Text("Sisa tagihan dari penjualan periode aktif"), XlsxWorkbookWriter.STYLE_TEXT)
        )))

        val rowKomisi = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Komisi Kurir"), XlsxWorkbookWriter.STYLE_TEXT_ALT),
            CellSpec(1, CellValue.Number(summary.totalKomisiKurir), XlsxWorkbookWriter.STYLE_CURRENCY_ALT),
            CellSpec(2, CellValue.Text("${summary.kurirEntries.size} kurir berkontribusi"), XlsxWorkbookWriter.STYLE_TEXT_ALT)
        )))

        val rowPengeluaran = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Pengeluaran Operasional"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Number(summary.totalPengeluaran), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(2, CellValue.Text("${summary.filteredExp.size} pos biaya operasional"), XlsxWorkbookWriter.STYLE_TEXT)
        )))

        val rowLaba = r
        val profitStyle = if (summary.labaBersih >= 0.0) XlsxWorkbookWriter.STYLE_PROFIT_POS else XlsxWorkbookWriter.STYLE_PROFIT_NEG
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text(if (summary.labaBersih >= 0.0) "LABA BERSIH KAS" else "RUGI BERSIH KAS"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
            CellSpec(1, CellValue.Formula("B$rowTotalKasMasuk-B$rowKomisi-B$rowPengeluaran", summary.labaBersih), profitStyle),
            CellSpec(2, CellValue.Text("Kas Masuk Riil dikurangi Komisi & Pengeluaran"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT)
        ), heightPt = 24.0))

        val marginFraction = if (summary.totalKasMasuk > 0.0) summary.labaBersih / summary.totalKasMasuk else 0.0
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Margin Laba Bersih (%)"), XlsxWorkbookWriter.STYLE_KPI_LABEL),
            CellSpec(1, CellValue.Formula("IFERROR(B$rowLaba/B$rowTotalKasMasuk,0)", marginFraction), XlsxWorkbookWriter.STYLE_KPI_PERCENT),
            CellSpec(2, CellValue.Text("Rata-rata Rp/galon: ${FormatUtils.formatRupiah(if (summary.totalGalon > 0) summary.totalOmzetPenjualan / summary.totalGalon else 0.0)}"), XlsxWorkbookWriter.STYLE_KPI_LABEL)
        )))
        val avgOmzetPerGalon = if (summary.totalGalon > 0) summary.totalOmzetPenjualan / summary.totalGalon else 0.0
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Harga Jual Rata-Rata per Galon"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Formula("IFERROR(B$rowOmzet/B$rowGalon,0)", avgOmzetPerGalon), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(2, CellValue.Text("Omzet Nota dibagi Total Galon"), XlsxWorkbookWriter.STYLE_TEXT)
        )))

        r++

        // Bagian 2: Rekonsiliasi Kas Masuk (Tunai vs Transfer)
        rows.add(sectionRow(r, "REKONSILIASI KAS MASUK (LACI KAS VS REKENING)", 4))
        merges.add(MergeRange(0, r, 3, r))
        r++
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Kanal Pembayaran"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
            CellSpec(1, CellValue.Text("Dari Penjualan"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
            CellSpec(2, CellValue.Text("Dari Pelunasan"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
            CellSpec(3, CellValue.Text("Total & Porsi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
        ), heightPt = 22.0))

        val rowTunai = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Tunai (Laci Kas)"), XlsxWorkbookWriter.STYLE_TEXT),
            CellSpec(1, CellValue.Number(summary.kasTunaiDariJual), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(2, CellValue.Number(summary.kasTunaiDariKasbon), XlsxWorkbookWriter.STYLE_CURRENCY),
            CellSpec(3, CellValue.Formula("B$rowTunai+C$rowTunai", summary.totalKasTunai), XlsxWorkbookWriter.STYLE_CURRENCY)
        )))
        val rowNonTunai = r
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Transfer / QRIS (Rekening)"), XlsxWorkbookWriter.STYLE_TEXT_ALT),
            CellSpec(1, CellValue.Number(summary.kasTransferDariJual), XlsxWorkbookWriter.STYLE_CURRENCY_ALT),
            CellSpec(2, CellValue.Number(summary.kasTransferDariKasbon), XlsxWorkbookWriter.STYLE_CURRENCY_ALT),
            CellSpec(3, CellValue.Formula("B$rowNonTunai+C$rowNonTunai", summary.totalKasNonTunai), XlsxWorkbookWriter.STYLE_CURRENCY_ALT)
        )))
        rows.add(RowSpec(r++, listOf(
            CellSpec(0, CellValue.Text("Total Rekonsiliasi Kas"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
            CellSpec(1, CellValue.Formula("SUM(B$rowTunai:B$rowNonTunai)", summary.penjualanTunaiLangsung), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
            CellSpec(2, CellValue.Formula("SUM(C$rowTunai:C$rowNonTunai)", summary.pelunasanKasbonPeriode), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
            CellSpec(3, CellValue.Formula("SUM(D$rowTunai:D$rowNonTunai)", summary.totalKasMasuk), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY)
        ), heightPt = 22.0))

        // Bagian 3: Kesehatan & Umur Piutang Kasbon
        if (aging != null) {
            r++
            rows.add(sectionRow(r, "ANALISIS KESEHATAN & UMUR PIUTANG KASBON", 4))
            merges.add(MergeRange(0, r, 3, r))
            r++
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Kategori Umur Piutang"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                CellSpec(1, CellValue.Text("Status"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                CellSpec(2, CellValue.Text("Jumlah Nota"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(3, CellValue.Text("Total Nominal"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
            ), heightPt = 22.0))

            val agStart = r
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Lancar (0 - 7 Hari)"), XlsxWorkbookWriter.STYLE_TEXT),
                CellSpec(1, CellValue.Text("LANCAR"), XlsxWorkbookWriter.STYLE_BADGE_OK),
                CellSpec(2, CellValue.Number(aging.bucket0To7Count.toDouble()), XlsxWorkbookWriter.STYLE_INT),
                CellSpec(3, CellValue.Number(aging.bucket0To7Amount), XlsxWorkbookWriter.STYLE_CURRENCY)
            )))
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Waspada (8 - 30 Hari)"), XlsxWorkbookWriter.STYLE_TEXT_ALT),
                CellSpec(1, CellValue.Text("WASPADA"), XlsxWorkbookWriter.STYLE_BADGE_WARN),
                CellSpec(2, CellValue.Number(aging.bucket8To30Count.toDouble()), XlsxWorkbookWriter.STYLE_INT_ALT),
                CellSpec(3, CellValue.Number(aging.bucket8To30Amount), XlsxWorkbookWriter.STYLE_CURRENCY_ALT)
            )))
            val agEnd = r
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Kritis (> 30 Hari)"), XlsxWorkbookWriter.STYLE_TEXT),
                CellSpec(1, CellValue.Text("KRITIS"), XlsxWorkbookWriter.STYLE_BADGE_BAD),
                CellSpec(2, CellValue.Number(aging.bucketOver30Count.toDouble()), XlsxWorkbookWriter.STYLE_INT),
                CellSpec(3, CellValue.Number(aging.bucketOver30Amount), XlsxWorkbookWriter.STYLE_CURRENCY)
            )))
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Total Piutang Aktif"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(1, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(2, CellValue.Formula("SUM(C$agStart:C$agEnd)", aging.totalActiveNotes.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                CellSpec(3, CellValue.Formula("SUM(D$agStart:D$agEnd)", aging.totalActiveReceivable), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY)
            ), heightPt = 22.0))
        }

        // Bagian 4: Ringkasan Arus Kas Harian
        if (dailyRows.isNotEmpty()) {
            r++
            rows.add(sectionRow(r, "RINGKASAN ARUS KAS HARIAN (${dailyRows.size} HARI)", 7))
            merges.add(MergeRange(0, r, 6, r))
            r++
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Tanggal"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                CellSpec(1, CellValue.Text("Galon"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(2, CellValue.Text("Omzet Nota"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(3, CellValue.Text("Pelunasan Kasbon"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(4, CellValue.Text("Total Kas Masuk"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(5, CellValue.Text("Beban & Komisi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                CellSpec(6, CellValue.Text("Laba Harian"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
            ), heightPt = 22.0))

            val dailyStart = r
            dailyRows.forEachIndexed { idx, d ->
                val alt = idx % 2 == 1
                val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
                val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
                val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
                val currRow = r
                rows.add(RowSpec(r++, listOf(
                    CellSpec(0, CellValue.Text(d.fullDateLabel), ts),
                    CellSpec(1, CellValue.Number(d.totalGalon.toDouble()), istyle),
                    CellSpec(2, CellValue.Number(d.totalOmzet), cs),
                    CellSpec(3, CellValue.Number(d.kasbonMasuk), cs),
                    CellSpec(4, CellValue.Number(d.kasMasuk), cs),
                    CellSpec(5, CellValue.Number(d.bebanKeluar), cs),
                    CellSpec(6, CellValue.Formula("E$currRow-F$currRow", d.labaBersih), cs)
                )))
            }
            val dailyEnd = r - 1
            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Text("Total Periode"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(1, CellValue.Formula("SUM(B$dailyStart:B$dailyEnd)", summary.totalGalon.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                CellSpec(2, CellValue.Formula("SUM(C$dailyStart:C$dailyEnd)", summary.totalOmzetPenjualan), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(3, CellValue.Formula("SUM(D$dailyStart:D$dailyEnd)", summary.pelunasanKasbonPeriode), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(4, CellValue.Formula("SUM(E$dailyStart:E$dailyEnd)", summary.totalKasMasuk), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(5, CellValue.Formula("SUM(F$dailyStart:F$dailyEnd)", summary.totalBebanKeluar), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(6, CellValue.Formula("SUM(G$dailyStart:G$dailyEnd)", summary.labaBersih), profitStyle)
            ), heightPt = 23.0))
        }

        return SheetSpec(
            name = "Ringkasan",
            tabColorHex = "1D78D8",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 2,
            landscape = true,
            minColWidths = mapOf(0 to 36.0, 1 to 18.0, 2 to 28.0, 3 to 18.0, 4 to 18.0, 5 to 18.0, 6 to 18.0)
        )
    }

    private fun buildTransactionsSheet(
        depotName: String,
        periodeLabel: String,
        summary: LaporanPeriodSummary
    ): SheetSpec {
        val rows = mutableListOf<RowSpec>()
        val merges = listOf(MergeRange(0, 1, 15, 1), MergeRange(0, 2, 15, 2))
        rows.addAll(bannerRows("DAFTAR TRANSAKSI PENJUALAN — ${depotName.uppercase()}", "Periode: $periodeLabel  •  Total ${summary.filteredTx.size} transaksi", 16))

        val headers = listOf(
            "No" to XlsxWorkbookWriter.STYLE_HEADER_CENTER,
            "ID" to XlsxWorkbookWriter.STYLE_HEADER_CENTER,
            "Tanggal" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "Pelanggan" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "Alamat" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "No HP" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "Produk" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "Jumlah" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Harga Satuan" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Total Harga" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Uang Muka / DP" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Sisa Kasbon" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Kurir" to XlsxWorkbookWriter.STYLE_HEADER_LEFT,
            "Komisi Kurir" to XlsxWorkbookWriter.STYLE_HEADER_RIGHT,
            "Metode Bayar" to XlsxWorkbookWriter.STYLE_HEADER_CENTER,
            "Status" to XlsxWorkbookWriter.STYLE_HEADER_CENTER
        )
        rows.add(RowSpec(4, headers.mapIndexed { idx, (label, style) -> CellSpec(idx, CellValue.Text(label), style) }, heightPt = 24.0))

        val dataStart = 5
        var r = dataStart
        summary.filteredTx.forEachIndexed { idx, t ->
            val alt = idx % 2 == 1
            val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
            val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
            val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
            val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY

            val trx = t.transaksi
            val custName = t.pelanggan?.nama?.trim()?.ifBlank { "Umum" } ?: "Umum"
            val custAddr = KaryawanScopeHelper.cleanPelangganAlamat(t.pelanggan?.alamat ?: "-").ifBlank { "-" }
            val custPhone = t.pelanggan?.no_hp?.ifBlank { "-" } ?: "-"
            val prod = t.produk?.nama_produk ?: "Galon RO"
            val kurir = t.kurir?.nama?.takeIf { !ExportBackupJsonBuilder.isGenericFakeKurirName(it) } ?: "Ambil Sendiri"
            val sisaKasbonVal = trx.remainingKasbonAmount()
            val isKasbon = trx.status.equals("Kasbon", ignoreCase = true)
            val statusStyle = when {
                !isKasbon -> XlsxWorkbookWriter.STYLE_BADGE_OK
                trx.uangMuka > 0L -> XlsxWorkbookWriter.STYLE_BADGE_WARN
                else -> XlsxWorkbookWriter.STYLE_BADGE_BAD
            }
            val statusLabel = if (isKasbon && trx.uangMuka > 0L) "DP / Sebagian" else trx.status

            rows.add(RowSpec(r++, listOf(
                CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                CellSpec(1, CellValue.Number(trx.id.toDouble()), tc),
                CellSpec(2, CellValue.Text(FormatUtils.formatDateTimeTable(trx.tanggal)), ts),
                CellSpec(3, CellValue.Text(custName), ts),
                CellSpec(4, CellValue.Text(custAddr), ts),
                CellSpec(5, CellValue.Text(custPhone), ts),
                CellSpec(6, CellValue.Text(prod), ts),
                CellSpec(7, CellValue.Number(trx.jumlah.toDouble()), istyle),
                CellSpec(8, CellValue.Number(trx.harga_satuan), cs),
                CellSpec(9, CellValue.Number(trx.total_harga), cs),
                CellSpec(10, CellValue.Number(trx.uangMuka.toDouble()), cs),
                CellSpec(11, CellValue.Number(sisaKasbonVal), cs),
                CellSpec(12, CellValue.Text(kurir), ts),
                CellSpec(13, CellValue.Number(trx.total_komisi), cs),
                CellSpec(14, CellValue.Text(FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)), tc),
                CellSpec(15, CellValue.Text(statusLabel), statusStyle)
            )))
        }

        val dataEnd = r - 1
        val filterRef = if (summary.filteredTx.isNotEmpty()) "A4:P$dataEnd" else "A4:P4"
        if (summary.filteredTx.isNotEmpty()) {
            val totalDp = summary.filteredTx.sumOf { it.transaksi.uangMuka.toDouble() }
            val totalSisa = summary.filteredTx.sumOf { it.transaksi.remainingKasbonAmount() }
            rows.add(RowSpec(r, listOf(
                CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(1, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(2, CellValue.Text("${summary.filteredTx.size} Transaksi"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(3, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(4, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(5, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(6, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(7, CellValue.Formula("SUM(H$dataStart:H$dataEnd)", summary.totalGalon.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                CellSpec(8, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(9, CellValue.Formula("SUM(J$dataStart:J$dataEnd)", summary.totalOmzetPenjualan), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(10, CellValue.Formula("SUM(K$dataStart:K$dataEnd)", totalDp), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(11, CellValue.Formula("SUM(L$dataStart:L$dataEnd)", totalSisa), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(12, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(13, CellValue.Formula("SUM(N$dataStart:N$dataEnd)", summary.totalKomisiKurir), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                CellSpec(14, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                CellSpec(15, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT)
            ), heightPt = 23.0))
        }

        return SheetSpec(
            name = "Transaksi",
            tabColorHex = "0F4C8F",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 4,
            autoFilterRef = filterRef,
            landscape = true,
            minColWidths = mapOf(0 to 6.0, 1 to 7.0, 2 to 18.0, 3 to 20.0, 4 to 22.0, 5 to 15.0, 6 to 18.0, 15 to 14.0)
        )
    }

    internal fun bannerRows(title: String, subtitle: String, spanCols: Int): List<RowSpec> = listOf(
        RowSpec(
            rowNumber = 1,
            cells = (0 until spanCols).map { col ->
                CellSpec(
                    colIndex = col,
                    value = if (col == 0) CellValue.Text(title) else CellValue.Blank,
                    styleIndex = XlsxWorkbookWriter.STYLE_TITLE
                )
            },
            heightPt = 29.0
        ),
        RowSpec(
            rowNumber = 2,
            cells = (0 until spanCols).map { col ->
                CellSpec(
                    colIndex = col,
                    value = if (col == 0) CellValue.Text(subtitle) else CellValue.Blank,
                    styleIndex = XlsxWorkbookWriter.STYLE_SUBTITLE
                )
            },
            heightPt = 21.0
        )
    )

    internal fun sectionRow(rowNum: Int, title: String, spanCols: Int): RowSpec =
        RowSpec(
            rowNumber = rowNum,
            cells = (0 until spanCols).map { col ->
                CellSpec(
                    colIndex = col,
                    value = if (col == 0) CellValue.Text(title) else CellValue.Blank,
                    styleIndex = XlsxWorkbookWriter.STYLE_SECTION
                )
            },
            heightPt = 24.0
        )
}
