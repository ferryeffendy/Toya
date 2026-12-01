package com.example.util

import com.example.data.entity.Pelanggan
import com.example.util.XlsxWorkbookWriter.CellSpec
import com.example.util.XlsxWorkbookWriter.CellValue
import com.example.util.XlsxWorkbookWriter.MergeRange
import com.example.util.XlsxWorkbookWriter.RowSpec
import com.example.util.XlsxWorkbookWriter.SheetSpec

/**
 * Pembentuk sheet rincian (Sheet 3–7) untuk workbook Excel (.xlsx) eksekutif TOYA:
 * - Pelunasan Kasbon
 * - Pengeluaran (+ rekap kategori)
 * - Produk & Wilayah
 * - Komisi Kurir
 * - Piutang Aktif
 */
internal object ExportExcelDetailSheetsBuilder {

    fun buildKasbonLogsSheet(
        depotName: String,
        periodeLabel: String,
        summary: LaporanPeriodSummary
    ): SheetSpec {
        val rows = mutableListOf<RowSpec>()
        val merges = listOf(MergeRange(0, 1, 7, 1), MergeRange(0, 2, 7, 2))
        rows.addAll(
            ExportExcelXlsxBuilder.bannerRows(
                title = "RIWAYAT PELUNASAN & CICILAN KASBON — ${depotName.uppercase()}",
                subtitle = "Periode: $periodeLabel  •  ${summary.filteredKasbonLogs.size} catatan pelunasan",
                spanCols = 8
            )
        )
        rows.add(
            RowSpec(
                4,
                listOf(
                    CellSpec(0, CellValue.Text("No"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(1, CellValue.Text("Tanggal"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(2, CellValue.Text("Pelanggan"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(3, CellValue.Text("Metode Bayar"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(4, CellValue.Text("Jumlah Bayar"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(5, CellValue.Text("Saldo Sebelum"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(6, CellValue.Text("Saldo Sesudah"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(7, CellValue.Text("Catatan"), XlsxWorkbookWriter.STYLE_HEADER_LEFT)
                ),
                heightPt = 23.0
            )
        )

        val dataStart = 5
        var r = dataStart
        summary.filteredKasbonLogs.forEachIndexed { idx, item ->
            val alt = idx % 2 == 1
            val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
            val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
            val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
            val log = item.log
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                        CellSpec(1, CellValue.Text(FormatUtils.formatDateTimeTable(log.tanggal)), ts),
                        CellSpec(2, CellValue.Text(item.namaPelanggan), ts),
                        CellSpec(3, CellValue.Text(FormatUtils.formatMetodeBayarLabel(log.metode_bayar)), tc),
                        CellSpec(4, CellValue.Number(log.jumlah_bayar), cs),
                        CellSpec(5, CellValue.Number(log.sisa_kasbon_sebelum), cs),
                        CellSpec(6, CellValue.Number(log.sisa_kasbon_sesudah), cs),
                        CellSpec(7, CellValue.Text(log.catatan.ifBlank { "-" }), ts)
                    )
                )
            )
        }
        val dataEnd = r - 1
        val filterRef = if (summary.filteredKasbonLogs.isNotEmpty()) "A4:H$dataEnd" else "A4:H4"
        if (summary.filteredKasbonLogs.isNotEmpty()) {
            rows.add(
                RowSpec(
                    r,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Text("${summary.filteredKasbonLogs.size} Pelunasan"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(3, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(4, CellValue.Formula("SUM(E$dataStart:E$dataEnd)", summary.pelunasanKasbonPeriode), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(5, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(6, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(7, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT)
                    ),
                    heightPt = 23.0
                )
            )
        }

        return SheetSpec(
            name = "Pelunasan Kasbon",
            tabColorHex = "0EA5A4",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 4,
            autoFilterRef = filterRef,
            landscape = true,
            minColWidths = mapOf(0 to 6.0, 1 to 18.0, 2 to 22.0, 3 to 15.0, 7 to 26.0)
        )
    }

    fun buildExpensesSheet(
        depotName: String,
        periodeLabel: String,
        summary: LaporanPeriodSummary
    ): SheetSpec {
        val rows = mutableListOf<RowSpec>()
        val merges = mutableListOf(MergeRange(0, 1, 4, 1), MergeRange(0, 2, 4, 2))
        rows.addAll(
            ExportExcelXlsxBuilder.bannerRows(
                title = "PENGELUARAN OPERASIONAL — ${depotName.uppercase()}",
                subtitle = "Periode: $periodeLabel  •  ${summary.filteredExp.size} pos biaya",
                spanCols = 5
            )
        )
        rows.add(
            RowSpec(
                4,
                listOf(
                    CellSpec(0, CellValue.Text("No"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(1, CellValue.Text("Tanggal"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(2, CellValue.Text("Kategori"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(3, CellValue.Text("Nama Item Pengeluaran"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(4, CellValue.Text("Nominal"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                ),
                heightPt = 23.0
            )
        )

        val dataStart = 5
        var r = dataStart
        summary.filteredExp.forEachIndexed { idx, e ->
            val alt = idx % 2 == 1
            val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
            val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
            val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                        CellSpec(1, CellValue.Text(FormatUtils.formatDateTimeTable(e.tanggal)), ts),
                        CellSpec(2, CellValue.Text(e.kategori), ts),
                        CellSpec(3, CellValue.Text(e.nama_item), ts),
                        CellSpec(4, CellValue.Number(e.nominal), cs)
                    )
                )
            )
        }
        val dataEnd = r - 1
        val filterRef = if (summary.filteredExp.isNotEmpty()) "A4:E$dataEnd" else "A4:E4"
        if (summary.filteredExp.isNotEmpty()) {
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(3, CellValue.Text("Total Pengeluaran Operasional"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(4, CellValue.Formula("SUM(E$dataStart:E$dataEnd)", summary.totalPengeluaran), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY)
                    ),
                    heightPt = 23.0
                )
            )
        }

        if (summary.expenseCategories.isNotEmpty()) {
            r += 2
            rows.add(ExportExcelXlsxBuilder.sectionRow(r, "REKAPITULASI PENGELUARAN PER KATEGORI", 5))
            merges.add(MergeRange(0, r, 4, r))
            r++
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Text("No"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                        CellSpec(1, CellValue.Text("Kategori"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                        CellSpec(2, CellValue.Text("Jumlah Item"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                        CellSpec(3, CellValue.Text("Total Nominal"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                        CellSpec(4, CellValue.Text("Porsi (%)"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                    ),
                    heightPt = 22.0
                )
            )
            val catStart = r
            val catEnd = catStart + summary.expenseCategories.size - 1
            val catTotalRow = catEnd + 1
            summary.expenseCategories.forEachIndexed { idx, cat ->
                val alt = idx % 2 == 1
                val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
                val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
                val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
                val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
                val ps = if (alt) XlsxWorkbookWriter.STYLE_PERCENT_ALT else XlsxWorkbookWriter.STYLE_PERCENT
                val curr = r
                rows.add(
                    RowSpec(
                        r++,
                        listOf(
                            CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                            CellSpec(1, CellValue.Text(cat.kategori), ts),
                            CellSpec(2, CellValue.Number(cat.count.toDouble()), istyle),
                            CellSpec(3, CellValue.Number(cat.nominal), cs),
                            CellSpec(4, CellValue.Formula("IFERROR(D$curr/\$D\$$catTotalRow,0)", cat.sharePercent / 100.0), ps)
                        )
                    )
                )
            }
            rows.add(
                RowSpec(
                    r,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Text("${summary.expenseCategories.size} Kategori"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Formula("SUM(C$catStart:C$catEnd)", summary.filteredExp.size.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(3, CellValue.Formula("SUM(D$catStart:D$catEnd)", summary.totalPengeluaran), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(4, CellValue.Formula("SUM(E$catStart:E$catEnd)", 1.0), XlsxWorkbookWriter.STYLE_TOTAL_PERCENT)
                    ),
                    heightPt = 22.0
                )
            )
        }

        return SheetSpec(
            name = "Pengeluaran",
            tabColorHex = "D97706",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 4,
            autoFilterRef = filterRef,
            landscape = false,
            minColWidths = mapOf(0 to 6.0, 1 to 18.0, 2 to 20.0, 3 to 28.0, 4 to 18.0)
        )
    }

    fun buildProductAndAreaSheet(
        depotName: String,
        periodeLabel: String,
        summary: LaporanPeriodSummary,
        desaList: List<RankingEntryUi>
    ): SheetSpec {
        val rows = mutableListOf<RowSpec>()
        val merges = mutableListOf(MergeRange(0, 1, 5, 1), MergeRange(0, 2, 5, 2))
        rows.addAll(
            ExportExcelXlsxBuilder.bannerRows(
                title = "PERFORMA PRODUK & WILAYAH — ${depotName.uppercase()}",
                subtitle = "Periode: $periodeLabel",
                spanCols = 6
            )
        )

        var r = 4
        rows.add(ExportExcelXlsxBuilder.sectionRow(r, "REKAPITULASI PENJUALAN PER PRODUK", 6))
        merges.add(MergeRange(0, r, 5, r))
        r++
        rows.add(
            RowSpec(
                r++,
                listOf(
                    CellSpec(0, CellValue.Text("Nama Produk"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(1, CellValue.Text("Total Galon"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(2, CellValue.Text("Transaksi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(3, CellValue.Text("Harga Rata-Rata"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(4, CellValue.Text("Total Omzet"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(5, CellValue.Text("Porsi Omzet"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                ),
                heightPt = 22.0
            )
        )

        if (summary.productBreakdown.isNotEmpty()) {
            val pStart = r
            val pEnd = pStart + summary.productBreakdown.size - 1
            val pTotal = pEnd + 1
            summary.productBreakdown.forEachIndexed { idx, p ->
                val alt = idx % 2 == 1
                val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
                val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
                val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
                val ps = if (alt) XlsxWorkbookWriter.STYLE_PERCENT_ALT else XlsxWorkbookWriter.STYLE_PERCENT
                val curr = r
                val avgPrice = if (p.totalGalon > 0) p.totalOmzet / p.totalGalon.toDouble() else 0.0
                rows.add(
                    RowSpec(
                        r++,
                        listOf(
                            CellSpec(0, CellValue.Text(p.namaProduk), ts),
                            CellSpec(1, CellValue.Number(p.totalGalon.toDouble()), istyle),
                            CellSpec(2, CellValue.Number(p.totalTransaksi.toDouble()), istyle),
                            CellSpec(3, CellValue.Formula("IFERROR(E$curr/B$curr,0)", avgPrice), cs),
                            CellSpec(4, CellValue.Number(p.totalOmzet), cs),
                            CellSpec(5, CellValue.Formula("IFERROR(E$curr/\$E\$$pTotal,0)", p.sharePercent / 100.0), ps)
                        )
                    )
                )
            }
            val avgTotal = if (summary.totalGalon > 0) summary.totalOmzetPenjualan / summary.totalGalon else 0.0
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Text("Total Produk"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Formula("SUM(B$pStart:B$pEnd)", summary.totalGalon.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(2, CellValue.Formula("SUM(C$pStart:C$pEnd)", summary.filteredTx.size.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(3, CellValue.Formula("IFERROR(E$pTotal/B$pTotal,0)", avgTotal), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(4, CellValue.Formula("SUM(E$pStart:E$pEnd)", summary.totalOmzetPenjualan), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(5, CellValue.Formula("SUM(F$pStart:F$pEnd)", 1.0), XlsxWorkbookWriter.STYLE_TOTAL_PERCENT)
                    ),
                    heightPt = 22.0
                )
            )
        }

        r += 2
        rows.add(ExportExcelXlsxBuilder.sectionRow(r, "PERINGKAT PENJUALAN PER WILAYAH / DESA", 6))
        merges.add(MergeRange(0, r, 5, r))
        r++
        rows.add(
            RowSpec(
                r++,
                listOf(
                    CellSpec(0, CellValue.Text("Peringkat"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(1, CellValue.Text("Wilayah / Desa"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(2, CellValue.Text("Total Galon"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(3, CellValue.Text("Jumlah Transaksi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(4, CellValue.Text("Total Omzet"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(5, CellValue.Text("Kontribusi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                ),
                heightPt = 22.0
            )
        )

        if (desaList.isNotEmpty()) {
            val dStart = r
            val dEnd = dStart + desaList.size - 1
            val dTotal = dEnd + 1
            desaList.forEachIndexed { idx, d ->
                val alt = idx % 2 == 1
                val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
                val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
                val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
                val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
                val ps = if (alt) XlsxWorkbookWriter.STYLE_PERCENT_ALT else XlsxWorkbookWriter.STYLE_PERCENT
                val curr = r
                rows.add(
                    RowSpec(
                        r++,
                        listOf(
                            CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                            CellSpec(1, CellValue.Text(d.title), ts),
                            CellSpec(2, CellValue.Number(d.totalGalon.toDouble()), istyle),
                            CellSpec(3, CellValue.Number(d.totalTransaksi.toDouble()), istyle),
                            CellSpec(4, CellValue.Number(d.totalPendapatan), cs),
                            CellSpec(5, CellValue.Formula("IFERROR(E$curr/\$E\$$dTotal,0)", d.omzetSharePercent / 100.0), ps)
                        )
                    )
                )
            }
            rows.add(
                RowSpec(
                    r,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Text("${desaList.size} Wilayah"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Formula("SUM(C$dStart:C$dEnd)", desaList.sumOf { it.totalGalon }.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(3, CellValue.Formula("SUM(D$dStart:D$dEnd)", desaList.sumOf { it.totalTransaksi }.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(4, CellValue.Formula("SUM(E$dStart:E$dEnd)", desaList.sumOf { it.totalPendapatan }), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(5, CellValue.Formula("SUM(F$dStart:F$dEnd)", 1.0), XlsxWorkbookWriter.STYLE_TOTAL_PERCENT)
                    ),
                    heightPt = 22.0
                )
            )
        }

        return SheetSpec(
            name = "Produk & Wilayah",
            tabColorHex = "16A34A",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 2,
            landscape = false,
            minColWidths = mapOf(0 to 24.0, 1 to 22.0, 2 to 14.0, 3 to 18.0, 4 to 18.0, 5 to 14.0)
        )
    }

    fun buildCourierSheet(
        depotName: String,
        periodeLabel: String,
        summary: LaporanPeriodSummary
    ): SheetSpec {
        val sorted = summary.kurirEntries.sortedByDescending { it.totalGalon }
        val rows = mutableListOf<RowSpec>()
        val merges = listOf(MergeRange(0, 1, 7, 1), MergeRange(0, 2, 7, 2))
        rows.addAll(
            ExportExcelXlsxBuilder.bannerRows(
                title = "REKAPITULASI KOMISI & PENGIRIMAN KURIR — ${depotName.uppercase()}",
                subtitle = "Periode: $periodeLabel  •  ${sorted.size} kurir aktif",
                spanCols = 8
            )
        )
        rows.add(
            RowSpec(
                4,
                listOf(
                    CellSpec(0, CellValue.Text("Rank"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(1, CellValue.Text("Nama Kurir"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(2, CellValue.Text("Total Galon"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(3, CellValue.Text("Jumlah Kirim"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(4, CellValue.Text("Avg Galon/Kirim"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(5, CellValue.Text("Total Omzet"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(6, CellValue.Text("Total Komisi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT),
                    CellSpec(7, CellValue.Text("Rasio Komisi"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                ),
                heightPt = 23.0
            )
        )

        val dataStart = 5
        var r = dataStart
        sorted.forEachIndexed { idx, k ->
            val alt = idx % 2 == 1
            val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
            val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
            val istyle = if (alt) XlsxWorkbookWriter.STYLE_INT_ALT else XlsxWorkbookWriter.STYLE_INT
            val ds = if (alt) XlsxWorkbookWriter.STYLE_DECIMAL_ALT else XlsxWorkbookWriter.STYLE_DECIMAL
            val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
            val ps = if (alt) XlsxWorkbookWriter.STYLE_PERCENT_ALT else XlsxWorkbookWriter.STYLE_PERCENT
            val curr = r
            val avg = if (k.totalTransaksi > 0) k.totalGalon.toDouble() / k.totalTransaksi.toDouble() else 0.0
            val commRatio = if (k.totalPendapatan > 0.0) k.totalKomisi / k.totalPendapatan else 0.0
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                        CellSpec(1, CellValue.Text(k.title), ts),
                        CellSpec(2, CellValue.Number(k.totalGalon.toDouble()), istyle),
                        CellSpec(3, CellValue.Number(k.totalTransaksi.toDouble()), istyle),
                        CellSpec(4, CellValue.Formula("IFERROR(C$curr/D$curr,0)", avg), ds),
                        CellSpec(5, CellValue.Number(k.totalPendapatan), cs),
                        CellSpec(6, CellValue.Number(k.totalKomisi), cs),
                        CellSpec(7, CellValue.Formula("IFERROR(G$curr/F$curr,0)", commRatio), ps)
                    )
                )
            )
        }
        val dataEnd = r - 1
        val filterRef = if (sorted.isNotEmpty()) "A4:H$dataEnd" else "A4:H4"
        if (sorted.isNotEmpty()) {
            val totGal = sorted.sumOf { it.totalGalon }
            val totTx = sorted.sumOf { it.totalTransaksi }
            val totOmz = sorted.sumOf { it.totalPendapatan }
            val totKom = sorted.sumOf { it.totalKomisi }
            val totalRow = r
            rows.add(
                RowSpec(
                    r,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Text("${sorted.size} Kurir"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Formula("SUM(C$dataStart:C$dataEnd)", totGal.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(3, CellValue.Formula("SUM(D$dataStart:D$dataEnd)", totTx.toDouble()), XlsxWorkbookWriter.STYLE_TOTAL_INT),
                        CellSpec(4, CellValue.Formula("IFERROR(C$totalRow/D$totalRow,0)", if (totTx > 0) totGal.toDouble() / totTx else 0.0), XlsxWorkbookWriter.STYLE_DECIMAL),
                        CellSpec(5, CellValue.Formula("SUM(F$dataStart:F$dataEnd)", totOmz), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(6, CellValue.Formula("SUM(G$dataStart:G$dataEnd)", totKom), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY),
                        CellSpec(7, CellValue.Formula("IFERROR(G$totalRow/F$totalRow,0)", if (totOmz > 0.0) totKom / totOmz else 0.0), XlsxWorkbookWriter.STYLE_TOTAL_PERCENT)
                    ),
                    heightPt = 23.0
                )
            )
        }

        return SheetSpec(
            name = "Komisi Kurir",
            tabColorHex = "4F46E5",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 4,
            autoFilterRef = filterRef,
            landscape = true,
            minColWidths = mapOf(0 to 7.0, 1 to 22.0, 2 to 13.0, 3 to 14.0, 4 to 16.0, 5 to 18.0, 6 to 18.0, 7 to 14.0)
        )
    }

    fun buildActiveDebtorsSheet(
        depotName: String,
        periodeLabel: String,
        pelangganList: List<Pelanggan>
    ): SheetSpec {
        val debtors = pelangganList
            .filter { !it.isDeleted && it.sisa_kasbon > 0.0 }
            .sortedByDescending { it.sisa_kasbon }
        val rows = mutableListOf<RowSpec>()
        val merges = listOf(MergeRange(0, 1, 4, 1), MergeRange(0, 2, 4, 2))
        rows.addAll(
            ExportExcelXlsxBuilder.bannerRows(
                title = "DAFTAR PIUTANG KASBON AKTIF — ${depotName.uppercase()}",
                subtitle = "Snapshot Penagihan ($periodeLabel)  •  ${debtors.size} pelanggan berpiutang",
                spanCols = 5
            )
        )
        rows.add(
            RowSpec(
                4,
                listOf(
                    CellSpec(0, CellValue.Text("No"), XlsxWorkbookWriter.STYLE_HEADER_CENTER),
                    CellSpec(1, CellValue.Text("Nama Pelanggan"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(2, CellValue.Text("Alamat"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(3, CellValue.Text("No HP / WA"), XlsxWorkbookWriter.STYLE_HEADER_LEFT),
                    CellSpec(4, CellValue.Text("Sisa Piutang"), XlsxWorkbookWriter.STYLE_HEADER_RIGHT)
                ),
                heightPt = 23.0
            )
        )

        val dataStart = 5
        var r = dataStart
        debtors.forEachIndexed { idx, p ->
            val alt = idx % 2 == 1
            val ts = if (alt) XlsxWorkbookWriter.STYLE_TEXT_ALT else XlsxWorkbookWriter.STYLE_TEXT
            val tc = if (alt) XlsxWorkbookWriter.STYLE_TEXT_CENTER_ALT else XlsxWorkbookWriter.STYLE_TEXT_CENTER
            val cs = if (alt) XlsxWorkbookWriter.STYLE_CURRENCY_ALT else XlsxWorkbookWriter.STYLE_CURRENCY
            val addr = KaryawanScopeHelper.cleanPelangganAlamat(p.alamat).ifBlank { "-" }
            rows.add(
                RowSpec(
                    r++,
                    listOf(
                        CellSpec(0, CellValue.Number((idx + 1).toDouble()), tc),
                        CellSpec(1, CellValue.Text(p.nama.trim().ifBlank { "Pelanggan" }), ts),
                        CellSpec(2, CellValue.Text(addr), ts),
                        CellSpec(3, CellValue.Text(p.no_hp.ifBlank { "-" }), ts),
                        CellSpec(4, CellValue.Number(p.sisa_kasbon), cs)
                    )
                )
            )
        }
        val dataEnd = r - 1
        val filterRef = if (debtors.isNotEmpty()) "A4:E$dataEnd" else "A4:E4"
        if (debtors.isNotEmpty()) {
            rows.add(
                RowSpec(
                    r,
                    listOf(
                        CellSpec(0, CellValue.Text("TOTAL"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(1, CellValue.Text("${debtors.size} Pelanggan Aktif"), XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(2, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(3, CellValue.Blank, XlsxWorkbookWriter.STYLE_TOTAL_TEXT),
                        CellSpec(4, CellValue.Formula("SUM(E$dataStart:E$dataEnd)", debtors.sumOf { it.sisa_kasbon }), XlsxWorkbookWriter.STYLE_TOTAL_CURRENCY)
                    ),
                    heightPt = 23.0
                )
            )
        }

        return SheetSpec(
            name = "Piutang Aktif",
            tabColorHex = "DC2626",
            rows = rows,
            merges = merges,
            freezeHeaderRow = 4,
            autoFilterRef = filterRef,
            landscape = false,
            minColWidths = mapOf(0 to 6.0, 1 to 24.0, 2 to 28.0, 3 to 16.0, 4 to 18.0)
        )
    }
}
