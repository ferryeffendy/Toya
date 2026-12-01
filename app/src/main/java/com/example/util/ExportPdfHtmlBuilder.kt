package com.example.util

import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.TransaksiDetail
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builder laporan HTML/PDF Eksekutif A4 bergaya Pure Azure & Toska untuk TOYA.
 * Menggunakan print-color-adjust exact, grafik SVG vektor, strip KPI, bilah proporsi,
 * lencana status semantik, dan kompatibel penuh dengan Android PrintManager.
 */
internal object ExportPdfHtmlBuilder {

    fun build(
        summary: LaporanPeriodSummary,
        allTransaksi: List<TransaksiDetail>,
        allKasbonLogs: List<KasbonLog>,
        periodeLabel: String,
        isSummaryMode: Boolean,
        kasbonAgingSummary: KasbonAgingSummary? = null,
        rankedDesaEntries: List<RankingEntryUi> = emptyList(),
        depotProfile: DepotProfile = DepotProfile(),
        isProUser: Boolean = depotProfile.isProUser(),
        prevComparison: PreviousPeriodComparison? = null,
        nowMillis: Long = System.currentTimeMillis()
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
        val depotInitials = depotProfile.avatarInitials()
        val docRef = "DOC-TOYA-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(nowMillis))}"
        val modeLabel = if (isSummaryMode) "Ringkas Harian" else "Rincian Lengkap"
        val avgPricePerGallon = if (summary.totalGalon > 0) {
            summary.totalOmzetPenjualan / summary.totalGalon.toDouble()
        } else 0.0
        val collectionPct = (summary.collectionRatio * 100.0).coerceIn(0.0, 100.0)

        return buildString {
            append("<!DOCTYPE html><html lang='id'><head><meta charset='UTF-8'/><style>")
            appendCss()
            append("</style></head><body>")

            // 1. KOP SURAT EKSEKUTIF PURE AZURE & TOSKA
            append("<div class='kop-banner'>")
            append(ExportPdfChartSvgBuilder.buildHeaderWaveSvg())
            append("<div class='kop-content'>")
            append("<div class='kop-left'>")
            append("<div class='kop-emblem'>${esc(depotInitials)}</div>")
            append("<div>")
            append("<div class='kop-brand'>${esc(cleanDepotName.uppercase())}</div>")
            append("<div class='kop-tagline'>Laporan Penjualan &amp; Keuangan Usaha Air Minum</div>")
            if (contactParts.isNotEmpty()) {
                append("<div class='kop-address'>${esc(contactParts.joinToString(" • "))}</div>")
            }
            append("</div></div>")
            append("<div class='kop-meta-box'>")
            append("<div class='kop-doc-type'>LAPORAN ARUS KAS &amp; LABA BERSIH</div>")
            append("<div class='kop-meta-line'>Periode: <b>${esc(periodeLabel)}</b></div>")
            append("<div class='kop-meta-line'>Mode: ${esc(modeLabel)} &bull; Ref: ${esc(docRef)}</div>")
            append("<div class='kop-meta-line'>Dicetak: ${esc(FormatUtils.formatDateTimeUi(nowMillis))}</div>")
            append("</div></div></div>")

            // 2. STRIP KPI EKSEKUTIF (4 BENTO CARDS)
            append("<div class='kpi-strip'>")
            appendKpiCard(
                label = "Total Kas Masuk Riil",
                value = FormatUtils.formatRupiah(summary.totalKasMasuk),
                sub = buildKasMasukDeltaSub(summary, prevComparison),
                accentClass = "kpi-azure"
            )
            val isProfit = summary.labaBersih >= 0.0
            appendKpiCard(
                label = if (isProfit) "Laba Bersih Kas" else "Rugi Bersih Kas",
                value = FormatUtils.formatRupiah(summary.labaBersih),
                sub = "Margin ${FormatUtils.formatPercent(summary.marginLabaPersen)} &bull; Beban ${FormatUtils.formatCompactRupiah(summary.totalBebanKeluar)}",
                accentClass = if (isProfit) "kpi-emerald" else "kpi-crimson"
            )
            appendKpiCard(
                label = "Volume Terjual",
                value = "${FormatUtils.formatNumber(summary.totalGalon)} Galon",
                sub = "${FormatUtils.formatNumber(summary.filteredTx.size)} transaksi &bull; Rata-rata ${FormatUtils.formatRupiah(avgPricePerGallon)}/Galon",
                accentClass = "kpi-teal"
            )
            appendKpiCard(
                label = "Rasio Koleksi &amp; Piutang",
                value = FormatUtils.formatPercent(collectionPct),
                sub = "Piutang baru: ${FormatUtils.formatRupiah(summary.piutangKasbonPeriode)}",
                accentClass = if (summary.piutangKasbonPeriode > 0.0) "kpi-amber" else "kpi-neutral"
            )
            append("</div>")

            // 3. GRID DUA KOLOM: LABA RUGI & REKONSILIASI KAS
            append("<div class='grid'>")
            append("<div class='card highlight'>")
            append("<span class='card-title'>Ringkasan Arus Kas &amp; Laba Bersih</span>")
            appendMetricRow("Total Volume Terjual", "${FormatUtils.formatNumber(summary.totalGalon)} Galon", boldValue = true)
            appendMetricRow("Total Omzet Nota", FormatUtils.formatRupiah(summary.totalOmzetPenjualan))
            appendMetricRow("Kas Penjualan Langsung &amp; DP", FormatUtils.formatRupiah(summary.penjualanTunaiLangsung))
            appendMetricRow("Pelunasan Kasbon Masuk", FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))
            appendMetricRow("Total Kas Masuk Riil", FormatUtils.formatRupiah(summary.totalKasMasuk), boldAll = true, highlightBg = true)
            appendMetricRow("Piutang Kasbon Baru", FormatUtils.formatRupiah(summary.piutangKasbonPeriode))
            append("<hr class='divider'/>")
            appendMetricRow("Komisi Kurir", "- ${FormatUtils.formatRupiah(summary.totalKomisiKurir)}", valueColor = "#B45309")
            appendMetricRow("Pengeluaran Operasional", "- ${FormatUtils.formatRupiah(summary.totalPengeluaran)}", valueColor = "#B45309")
            val profitColorHex = if (isProfit) "#15803D" else "#DC2626"
            val profitLabel = "${if (isProfit) "Laba Bersih" else "Rugi Bersih"} (Margin ${esc(FormatUtils.formatPercent(summary.marginLabaPersen))})"
            append("<div class='metric-row net-row'><b>$profitLabel</b><b class='num' style='color:$profitColorHex;'>${esc(FormatUtils.formatRupiah(summary.labaBersih))}</b></div>")
            append("</div>")

            append("<div class='card'>")
            append("<span class='card-title'>Rekonsiliasi Kas Masuk</span>")
            append(ExportPdfChartSvgBuilder.buildPaymentSplitHtml(summary.totalKasTunai, summary.totalKasNonTunai))
            appendMetricRow("Kas Tunai (Penjualan)", FormatUtils.formatRupiah(summary.kasTunaiDariJual))
            appendMetricRow("Kas Tunai (Pelunasan)", FormatUtils.formatRupiah(summary.kasTunaiDariKasbon))
            appendMetricRow("Total Tunai (Laci Kas)", FormatUtils.formatRupiah(summary.totalKasTunai), boldAll = true)
            append("<hr class='divider'/>")
            appendMetricRow("Transfer / Non-Tunai (Penjualan)", FormatUtils.formatRupiah(summary.kasTransferDariJual))
            appendMetricRow("Transfer / Non-Tunai (Pelunasan)", FormatUtils.formatRupiah(summary.kasTransferDariKasbon))
            appendMetricRow("Total Transfer / QRIS (Rekening)", FormatUtils.formatRupiah(summary.totalKasNonTunai), boldAll = true)
            append("<div class='status-summary-bar'>")
            append("<span class='pill pill-ok'>${summary.lunasCount} Lunas</span>")
            append("<span class='pill pill-warn'>${summary.dpCount} DP</span>")
            append("<span class='pill pill-bad'>${summary.fullKasbonCount} Kasbon</span>")
            append("</div>")
            append("</div>")
            append("</div>")

            // 4. GRAFIK TREN ARUS KAS SVG (VEKTOR TAJAM)
            if (summary.trendPoints.size >= 2) {
                append(ExportPdfChartSvgBuilder.buildTrendChartSvg(summary.trendPoints, summary.isMonthlyTrendGranularity))
            }

            // 5. KOMPOSISI KATEGORI PENGELUARAN
            if (summary.expenseCategories.isNotEmpty()) {
                append(ExportPdfChartSvgBuilder.buildExpenseCategoriesHtml(summary.expenseCategories, summary.totalPengeluaran))
            }

            // 6. KESEHATAN & UMUR PIUTANG KASBON
            val effectiveAging = kasbonAgingSummary ?: if (allTransaksi.isNotEmpty()) {
                val pelangganList = allTransaksi.mapNotNull { it.pelanggan }.distinctBy { it.id }
                if (pelangganList.isNotEmpty()) {
                    LaporanFinanceCalculator.calculateKasbonAging(
                        allTransaksi = allTransaksi,
                        allPelanggan = pelangganList,
                        nowMillis = nowMillis
                    )
                } else null
            } else null

            if (effectiveAging != null) {
                append("<div class='card' style='margin-bottom:12px;'>")
                append("<span class='card-title'>Kesehatan &amp; Umur Piutang Kasbon</span>")
                append(ExportPdfChartSvgBuilder.buildAgingVisualBarHtml(effectiveAging))
                append("<div class='aging-grid'>")
                appendAgingBucket("Lancar (0–7 Hari)", effectiveAging.bucket0To7Amount, effectiveAging.bucket0To7Count, "#15803D", "#F0FDF4")
                appendAgingBucket("Waspada (8–30 Hari)", effectiveAging.bucket8To30Amount, effectiveAging.bucket8To30Count, "#B45309", "#FFFBEB")
                appendAgingBucket("Kritis (&gt;30 Hari)", effectiveAging.bucketOver30Amount, effectiveAging.bucketOver30Count, "#DC2626", "#FEF2F2")
                appendAgingBucket("Total Piutang Aktif", effectiveAging.totalActiveReceivable, effectiveAging.totalActiveNotes, "#0F4C8F", "#EFF6FF")
                append("</div></div>")
            }

            // 7. REKAPITULASI PENJUALAN PER PRODUK
            if (summary.productBreakdown.isNotEmpty()) {
                appendSectionTitle("Rekapitulasi Penjualan per Produk", "${summary.productBreakdown.size} varian")
                append("<table><thead><tr><th>Produk</th><th class='right'>Galon</th><th class='right'>Transaksi</th><th class='right'>Rata-rata/Galon</th><th class='right'>Omzet Nota</th><th style='width:120px;'>Porsi Omzet</th></tr></thead><tbody>")
                summary.productBreakdown.forEach { p ->
                    val unitAvg = if (p.totalGalon > 0) p.totalOmzet / p.totalGalon.toDouble() else 0.0
                    append("<tr>")
                    append("<td><b>${esc(p.namaProduk)}</b></td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(p.totalGalon)}</td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(p.totalTransaksi)}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(unitAvg))}</td>")
                    append("<td class='right num'><b>${esc(FormatUtils.formatRupiah(p.totalOmzet))}</b></td>")
                    append("<td>${ExportPdfChartSvgBuilder.buildInlineShareBarHtml(p.sharePercent, "#1D78D8")}</td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td>Total Produk</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(summary.totalGalon)}</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(summary.filteredTx.size)}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(avgPricePerGallon))}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))}</td>")
                append("<td class='right num'>100,0%</td>")
                append("</tr></tbody></table>")
            }

            // 8. PERINGKAT PENJUALAN PER WILAYAH
            val effectiveDesaList = if (rankedDesaEntries.isNotEmpty()) {
                rankedDesaEntries
            } else if (summary.desaEntries.isNotEmpty()) {
                RankingMetricsHelper.buildRankedEntries(summary.desaEntries, RankingSortMode.GALON)
            } else {
                emptyList()
            }
            if (effectiveDesaList.isNotEmpty()) {
                appendSectionTitle("Peringkat Penjualan per Wilayah", "${effectiveDesaList.size} wilayah")
                append("<table><thead><tr><th style='width:42px;'>No</th><th>Wilayah</th><th class='right'>Total Galon</th><th class='right'>Jumlah Transaksi</th><th class='right'>Omzet Nota</th><th style='width:120px;'>Kontribusi</th></tr></thead><tbody>")
                effectiveDesaList.forEachIndexed { idx, d ->
                    val rankHtml = when (idx) {
                        0 -> "<span class='rank-pill rank-1'>#1</span>"
                        1 -> "<span class='rank-pill rank-2'>#2</span>"
                        2 -> "<span class='rank-pill rank-3'>#3</span>"
                        else -> "<span class='num'>${idx + 1}</span>"
                    }
                    append("<tr>")
                    append("<td>$rankHtml</td>")
                    append("<td><b>${esc(d.title)}</b></td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(d.totalGalon)}</td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(d.totalTransaksi)}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(d.totalPendapatan))}</td>")
                    append("<td>${ExportPdfChartSvgBuilder.buildInlineShareBarHtml(d.omzetSharePercent, "#0EA5A4")}</td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td colspan='2'>Total Seluruh Wilayah</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(effectiveDesaList.sumOf { it.totalGalon })}</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(effectiveDesaList.sumOf { it.totalTransaksi })}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(effectiveDesaList.sumOf { it.totalPendapatan }))}</td>")
                append("<td class='right num'>100,0%</td>")
                append("</tr></tbody></table>")
            }

            // 9. RINGKASAN HARIAN ATAU RINCIAN TRANSAKSI
            if (isSummaryMode) {
                val dailyRows = LaporanFinanceCalculator.buildDailySummaryRows(
                    summary = summary,
                    allTransaksi = allTransaksi,
                    allKasbonLogs = allKasbonLogs
                )
                append("<h3>Ringkasan Arus Kas Harian (${dailyRows.size} Hari)</h3>")
                append("<table><thead><tr><th>Tanggal</th><th class='right'>Galon</th><th class='right'>Omzet Nota</th><th class='right'>Pelunasan Kasbon</th><th class='right'>Total Kas Masuk</th><th class='right'>Beban &amp; Komisi</th><th class='right'>Laba Harian</th></tr></thead><tbody>")
                dailyRows.forEach { row ->
                    val rowProfitColor = if (row.labaBersih >= 0.0) "#15803D" else "#DC2626"
                    append("<tr>")
                    append("<td>${esc(row.fullDateLabel)}</td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(row.totalGalon)}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(row.totalOmzet))}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(row.kasbonMasuk))}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(row.kasMasuk))}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(row.bebanKeluar))}</td>")
                    append("<td class='right num'><b style='color:$rowProfitColor;'>${esc(FormatUtils.formatRupiah(row.labaBersih))}</b></td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td>Total Periode</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(summary.totalGalon)}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.totalKasMasuk))}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.totalBebanKeluar))}</td>")
                append("<td class='right num' style='color:$profitColorHex;'>${esc(FormatUtils.formatRupiah(summary.labaBersih))}</td>")
                append("</tr></tbody></table>")
            } else {
                append("<h3>Daftar Transaksi Penjualan (${summary.filteredTx.size})</h3>")
                if (summary.filteredTx.isEmpty()) {
                    append("<p class='muted'>Tidak ada transaksi pada periode ini.</p>")
                } else {
                    append("<table><thead><tr><th style='width:28px;'>No</th><th>Tanggal</th><th>Pelanggan</th><th>Produk</th><th class='right'>Jml</th><th class='right'>Total</th><th>Metode &amp; Status</th></tr></thead><tbody>")
                    summary.filteredTx.forEachIndexed { idx, item ->
                        val trx = item.transaksi
                        val custName = item.pelanggan?.nama?.trim()?.ifBlank { "Umum" } ?: "Umum"
                        val prodName = item.produk?.nama_produk ?: "Galon RO"
                        val isKasbon = trx.status.equals("Kasbon", ignoreCase = true)
                        val isDp = isKasbon && trx.uangMuka > 0L
                        val pillClass = when {
                            !isKasbon -> "pill-ok"
                            isDp -> "pill-warn"
                            else -> "pill-bad"
                        }
                        val statusDetail = if (isDp) {
                            "DP ${FormatUtils.formatRupiah(trx.uangMuka.toDouble())} • Sisa ${FormatUtils.formatRupiah(trx.remainingKasbonAmount())}"
                        } else {
                            "${FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)} • ${trx.status}"
                        }
                        append("<tr>")
                        append("<td class='num'>${idx + 1}</td>")
                        append("<td class='num'>${esc(FormatUtils.formatDateTimeTable(trx.tanggal))}</td>")
                        append("<td><b>${esc(custName)}</b></td>")
                        append("<td>${esc(prodName)}</td>")
                        append("<td class='right num'>${trx.jumlah}</td>")
                        append("<td class='right num'><b>${esc(FormatUtils.formatRupiah(trx.total_harga))}</b></td>")
                        append("<td><span class='pill $pillClass'>${esc(statusDetail)}</span></td>")
                        append("</tr>")
                    }
                    append("<tr class='total-row'>")
                    append("<td colspan='4'>Total Transaksi (${summary.filteredTx.size} nota)</td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(summary.totalGalon)}</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(summary.totalOmzetPenjualan))}</td>")
                    append("<td class='muted'>Lunas: ${summary.lunasCount} &bull; DP: ${summary.dpCount} &bull; Kasbon: ${summary.fullKasbonCount}</td>")
                    append("</tr></tbody></table>")
                }
            }

            // 10. RIWAYAT PELUNASAN KASBON
            if (summary.filteredKasbonLogs.isNotEmpty()) {
                append("<h3>Riwayat Pelunasan &amp; Cicilan Kasbon (${summary.filteredKasbonLogs.size})</h3>")
                append("<table><thead><tr><th style='width:28px;'>No</th><th>Tanggal</th><th>Pelanggan</th><th>Metode</th><th class='right'>Nominal Bayar</th><th>Catatan</th></tr></thead><tbody>")
                summary.filteredKasbonLogs.forEachIndexed { idx, item ->
                    append("<tr>")
                    append("<td class='num'>${idx + 1}</td>")
                    append("<td class='num'>${esc(FormatUtils.formatDateTimeTable(item.log.tanggal))}</td>")
                    append("<td><b>${esc(item.namaPelanggan)}</b></td>")
                    append("<td><span class='pill pill-neutral'>${esc(FormatUtils.formatMetodeBayarLabel(item.log.metode_bayar))}</span></td>")
                    append("<td class='right num' style='color:#15803D;'><b>${esc(FormatUtils.formatRupiah(item.log.jumlah_bayar))}</b></td>")
                    append("<td>${esc(item.log.catatan.ifBlank { "-" })}</td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td colspan='4'>Total Pelunasan Kasbon</td>")
                append("<td class='right num' style='color:#15803D;'>${esc(FormatUtils.formatRupiah(summary.pelunasanKasbonPeriode))}</td>")
                append("<td></td>")
                append("</tr></tbody></table>")
            }

            // 11. RINCIAN PENGELUARAN OPERASIONAL
            if (summary.filteredExp.isNotEmpty()) {
                append("<h3>Rincian Pengeluaran Operasional (${summary.filteredExp.size})</h3>")
                append("<table><thead><tr><th style='width:28px;'>No</th><th>Tanggal</th><th>Kategori</th><th>Item Pengeluaran</th><th class='right'>Nominal</th></tr></thead><tbody>")
                summary.filteredExp.forEachIndexed { idx, exp ->
                    append("<tr>")
                    append("<td class='num'>${idx + 1}</td>")
                    append("<td class='num'>${esc(FormatUtils.formatDateShort(exp.tanggal))}</td>")
                    append("<td><span class='pill pill-neutral'>${esc(exp.kategori)}</span></td>")
                    append("<td>${esc(exp.nama_item)}</td>")
                    append("<td class='right num' style='color:#B45309;'><b>${esc(FormatUtils.formatRupiah(exp.nominal))}</b></td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td colspan='4'>Total Pengeluaran Operasional</td>")
                append("<td class='right num' style='color:#B45309;'>${esc(FormatUtils.formatRupiah(summary.totalPengeluaran))}</td>")
                append("</tr></tbody></table>")
            }

            // 12. REKAPITULASI KOMISI & PENGIRIMAN KURIR
            if (summary.kurirEntries.isNotEmpty()) {
                val sortedKurir = summary.kurirEntries.sortedByDescending { it.totalGalon }
                appendSectionTitle("Rekapitulasi Komisi &amp; Pengiriman Kurir", "${sortedKurir.size} kurir")
                append("<table><thead><tr><th style='width:36px;'>No</th><th>Kurir</th><th class='right'>Galon</th><th class='right'>Jumlah Kirim</th><th class='right'>Rata-rata/Kirim</th><th class='right'>Omzet</th><th class='right'>Total Komisi</th></tr></thead><tbody>")
                sortedKurir.forEachIndexed { idx, k ->
                    val avgPerDelivery = if (k.totalTransaksi > 0) k.totalGalon.toDouble() / k.totalTransaksi.toDouble() else 0.0
                    append("<tr>")
                    append("<td class='num'>${idx + 1}</td>")
                    append("<td><b>${esc(k.title)}</b></td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(k.totalGalon)}</td>")
                    append("<td class='right num'>${FormatUtils.formatNumber(k.totalTransaksi)}</td>")
                    append("<td class='right num'>${String.format(Locale.forLanguageTag("id-ID"), "%.1f", avgPerDelivery)} Galon</td>")
                    append("<td class='right num'>${esc(FormatUtils.formatRupiah(k.totalPendapatan))}</td>")
                    append("<td class='right num'><b>${esc(FormatUtils.formatRupiah(k.totalKomisi))}</b></td>")
                    append("</tr>")
                }
                append("<tr class='total-row'>")
                append("<td colspan='2'>Total Pengiriman &amp; Komisi</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(sortedKurir.sumOf { it.totalGalon })}</td>")
                append("<td class='right num'>${FormatUtils.formatNumber(sortedKurir.sumOf { it.totalTransaksi })}</td>")
                append("<td></td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(sortedKurir.sumOf { it.totalPendapatan }))}</td>")
                append("<td class='right num'>${esc(FormatUtils.formatRupiah(sortedKurir.sumOf { it.totalKomisi }))}</td>")
                append("</tr></tbody></table>")
            }

            // 13. BLOK PENGESAHAN & TANDA TANGAN
            append("<div class='signature-wrapper'>")
            append("<div class='verification-note'>Dokumen pembukuan ini dicetak otomatis oleh sistem kasir <b>${esc(cleanDepotName)}</b> pada ${esc(FormatUtils.formatDateTimeUi(nowMillis))}.</div>")
            append("<div class='signature-container'>")
            append("<div class='signature-box'>")
            append("<div class='signature-role'>Dibuat Oleh,</div>")
            append("<div class='signature-space'></div>")
            append("<div class='signature-line'></div>")
            append("<div class='signature-name'>Admin / Kasir</div>")
            append("</div>")
            append("<div class='signature-box'>")
            append("<div class='signature-role'>Disetujui Oleh,</div>")
            append("<div class='signature-space'></div>")
            append("<div class='signature-line'></div>")
            append("<div class='signature-name'>${esc(ownerSignatureName)}</div>")
            append("</div></div></div>")

            if (!isProUser) {
                append("<div class='pdf-watermark'>${esc(DepotProfile.WATERMARK_TEXT)}</div>")
            }

            append("</body></html>")
        }
    }

    private fun buildKasMasukDeltaSub(
        summary: LaporanPeriodSummary,
        prevComparison: PreviousPeriodComparison?
    ): String {
        val delta = prevComparison?.deltaPercent
        if (delta != null && prevComparison.hasPreviousActivity) {
            val sign = if (delta >= 0.0) "+" else ""
            val trendColor = if (delta >= 0.0) "#15803D" else "#DC2626"
            return "<b style='color:$trendColor;'>$sign${FormatUtils.formatPercent(delta)}</b> laba vs periode lalu"
        }
        return "Omzet nota ${FormatUtils.formatCompactRupiah(summary.totalOmzetPenjualan)}"
    }

    private fun StringBuilder.appendKpiCard(
        label: String,
        value: String,
        sub: String,
        accentClass: String
    ) {
        val esc = LaporanFinanceCalculator::escapeHtml
        append("<div class='kpi-card $accentClass'>")
        append("<div class='kpi-label'>$label</div>")
        append("<div class='kpi-val num'>${esc(value)}</div>")
        append("<div class='kpi-sub'>$sub</div>")
        append("</div>")
    }

    private fun StringBuilder.appendMetricRow(
        label: String,
        value: String,
        boldValue: Boolean = false,
        boldAll: Boolean = false,
        highlightBg: Boolean = false,
        valueColor: String? = null
    ) {
        val esc = LaporanFinanceCalculator::escapeHtml
        val rowClass = if (highlightBg) "metric-row metric-highlight" else "metric-row"
        val styleAttr = if (valueColor != null) " style='color:$valueColor;'" else ""
        val labelTag = if (boldAll) "<b>$label</b>" else "<span>$label</span>"
        val valueTag = if (boldAll || boldValue) "<b class='num'$styleAttr>${esc(value)}</b>" else "<span class='num'$styleAttr>${esc(value)}</span>"
        append("<div class='$rowClass'>$labelTag$valueTag</div>")
    }

    private fun StringBuilder.appendAgingBucket(
        title: String,
        amount: Double,
        count: Int,
        colorHex: String,
        bgHex: String
    ) {
        val esc = LaporanFinanceCalculator::escapeHtml
        append("<div class='aging-tile' style='background:$bgHex;border-color:${colorHex}33;'>")
        append("<div class='muted' style='font-weight:600;'>$title</div>")
        append("<div class='num' style='font-size:12.5px;font-weight:800;color:$colorHex;margin-top:2px;'>${esc(FormatUtils.formatRupiah(amount))}</div>")
        append("<div class='muted'>$count nota aktif</div>")
        append("</div>")
    }

    private fun StringBuilder.appendSectionTitle(title: String, countBadge: String) {
        val esc = LaporanFinanceCalculator::escapeHtml
        append("<div class='sec-head'><h3>$title</h3><span class='sec-badge'>${esc(countBadge)}</span></div>")
    }

    private fun StringBuilder.appendCss() {
        append("@page { size: A4 portrait; margin: 12mm 11mm 14mm 11mm; }")
        append("* { box-sizing: border-box; -webkit-print-color-adjust: exact !important; print-color-adjust: exact !important; }")
        append("body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; margin: 0; padding: 0; color: #0F1B2D; font-size: 10.5px; line-height: 1.45; background: #FFFFFF; }")
        append(".num { font-variant-numeric: tabular-nums; }")
        append(".kop-banner { position: relative; overflow: hidden; border-radius: 14px; background: linear-gradient(135deg, #0A3D7A 0%, #1D78D8 58%, #0EA5A4 100%); color: #FFFFFF; padding: 16px 18px 20px 18px; margin-bottom: 14px; page-break-inside: avoid; }")
        append(".kop-wave { position: absolute; left: 0; bottom: 0; width: 100%; height: 34px; pointer-events: none; }")
        append(".kop-content { position: relative; z-index: 1; display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; }")
        append(".kop-left { display: flex; align-items: center; gap: 12px; flex: 1; }")
        append(".kop-emblem { width: 42px; height: 42px; border-radius: 11px; background: rgba(255,255,255,0.18); border: 1.5px solid rgba(255,255,255,0.45); display: flex; align-items: center; justify-content: center; font-size: 16px; font-weight: 800; letter-spacing: 0.5px; color: #FFFFFF; flex-shrink: 0; }")
        append(".kop-brand { font-size: 17px; font-weight: 800; letter-spacing: 0.8px; color: #FFFFFF; line-height: 1.2; }")
        append(".kop-tagline { font-size: 10px; color: rgba(255,255,255,0.9); font-weight: 500; margin-top: 2px; }")
        append(".kop-address { font-size: 9.5px; color: rgba(255,255,255,0.82); margin-top: 3px; }")
        append(".kop-meta-box { text-align: right; background: rgba(15,27,45,0.22); border: 1px solid rgba(255,255,255,0.24); border-radius: 10px; padding: 7px 11px; flex-shrink: 0; }")
        append(".kop-doc-type { font-size: 9.5px; font-weight: 800; letter-spacing: 0.6px; color: #E0F2FE; margin-bottom: 3px; }")
        append(".kop-meta-line { font-size: 9.5px; color: rgba(255,255,255,0.92); line-height: 1.4; }")
        append(".kpi-strip { display: flex; gap: 8px; margin-bottom: 12px; page-break-inside: avoid; }")
        append(".kpi-card { flex: 1; border-radius: 10px; padding: 10px 11px; border: 1px solid #DCE7F3; background: #F8FBFF; }")
        append(".kpi-azure { background: #EFF6FF; border-color: #BFDBFE; border-left: 3.5px solid #1D78D8; }")
        append(".kpi-emerald { background: #F0FDF4; border-color: #BBF7D0; border-left: 3.5px solid #16A34A; }")
        append(".kpi-crimson { background: #FEF2F2; border-color: #FECACA; border-left: 3.5px solid #DC2626; }")
        append(".kpi-teal { background: #F0FDFA; border-color: #99F6E4; border-left: 3.5px solid #0EA5A4; }")
        append(".kpi-amber { background: #FFFBEB; border-color: #FDE68A; border-left: 3.5px solid #D97706; }")
        append(".kpi-neutral { background: #F8FAFC; border-color: #E2E8F0; border-left: 3.5px solid #64748B; }")
        append(".kpi-label { font-size: 9px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.4px; color: #475569; }")
        append(".kpi-val { font-size: 14px; font-weight: 800; color: #0F1B2D; margin: 3px 0 2px 0; }")
        append(".kpi-sub { font-size: 9px; color: #64748B; }")
        append(".grid { display: flex; gap: 10px; margin-bottom: 12px; }")
        append(".card { flex: 1; background: #FAFCFF; border: 1px solid #DCE7F3; padding: 12px 13px; border-radius: 11px; page-break-inside: avoid; }")
        append(".highlight { background: #F0F7FF; border-color: #BFDBFE; }")
        append(".card-title { font-weight: 800; font-size: 11px; color: #0F4C8F; margin-bottom: 8px; display: block; letter-spacing: 0.2px; }")
        append(".metric-row { display: flex; justify-content: space-between; align-items: baseline; padding: 2.5px 0; gap: 8px; }")
        append(".metric-highlight { background: #E0EFFD; border-radius: 6px; padding: 4px 7px; margin: 3px -7px; }")
        append(".net-row { background: #FFFFFF; border: 1px solid #CBD5E1; border-radius: 7px; padding: 6px 8px; margin: 6px -4px 0 -4px; font-size: 11px; }")
        append(".divider { border: none; border-top: 1px dashed #CBD5E1; margin: 6px 0; }")
        append(".muted { color: #64748B; font-size: 9.5px; }")
        append(".split-wrap { margin-bottom: 8px; }")
        append(".split-track { display: flex; width: 100%; height: 7px; border-radius: 99px; overflow: hidden; background: #E2E8F0; }")
        append(".split-legend { display: flex; justify-content: space-between; margin-top: 4px; font-size: 9px; color: #475569; font-weight: 600; }")
        append(".dot { display: inline-block; width: 7px; height: 7px; border-radius: 99px; margin-right: 4px; vertical-align: middle; }")
        append(".status-summary-bar { display: flex; gap: 6px; margin-top: 9px; padding-top: 7px; border-top: 1px dashed #CBD5E1; }")
        append(".chart-card { background: #FFFFFF; border: 1px solid #DCE7F3; border-radius: 11px; padding: 11px 13px 8px 13px; margin-bottom: 12px; page-break-inside: avoid; }")
        append(".chart-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 6px; }")
        append(".chart-legend { display: flex; gap: 10px; font-size: 9.5px; color: #475569; font-weight: 600; }")
        append(".exp-cat-grid { display: flex; flex-wrap: wrap; gap: 8px 14px; }")
        append(".exp-cat-item { width: calc(50% - 7px); }")
        append(".mini-track { width: 100%; height: 5px; background: #E2E8F0; border-radius: 99px; overflow: hidden; }")
        append(".mini-track > div { height: 100%; border-radius: 99px; }")
        append(".aging-grid { display: flex; gap: 8px; }")
        append(".aging-tile { flex: 1; border: 1px solid #E2E8F0; border-radius: 8px; padding: 7px 9px; }")
        append(".sec-head { display: flex; justify-content: space-between; align-items: baseline; margin-top: 14px; margin-bottom: 5px; border-bottom: 2px solid #1D78D8; padding-bottom: 3px; page-break-after: avoid; }")
        append(".sec-head h3 { margin: 0; border: none; padding: 0; }")
        append(".sec-badge { font-size: 9px; font-weight: 700; color: #0F4C8F; background: #E8F3FE; padding: 2px 7px; border-radius: 99px; }")
        append("h3 { color: #0F4C8F; font-size: 11.5px; font-weight: 800; margin-top: 14px; margin-bottom: 5px; border-bottom: 2px solid #1D78D8; padding-bottom: 3px; page-break-after: avoid; }")
        append("table { width: 100%; border-collapse: collapse; margin-top: 4px; margin-bottom: 10px; font-size: 9.8px; }")
        append("thead { display: table-header-group; }")
        append("th { background: #0F4C8F; color: #FFFFFF; font-weight: 700; padding: 6px 7px; text-align: left; border-bottom: 2px solid #0A3D7A; font-size: 9.5px; }")
        append("td { border-bottom: 1px solid #E2E8F0; padding: 5.5px 7px; text-align: left; vertical-align: middle; color: #1E293B; }")
        append("tbody tr:nth-child(even) { background: #F8FBFF; }")
        append("tr { page-break-inside: avoid; }")
        append(".right { text-align: right; white-space: nowrap; }")
        append(".total-row td { background: #E8F3FE !important; font-weight: 800; color: #0F1B2D; border-top: 1.5px solid #1D78D8; border-bottom: 2px solid #0F4C8F; }")
        append(".share-cell { display: flex; align-items: center; gap: 6px; justify-content: flex-end; }")
        append(".share-track { flex: 1; height: 5px; background: #E2E8F0; border-radius: 99px; overflow: hidden; min-width: 44px; }")
        append(".share-track > div { height: 100%; border-radius: 99px; }")
        append(".pill { display: inline-block; padding: 2px 7px; border-radius: 99px; font-size: 8.8px; font-weight: 700; white-space: nowrap; }")
        append(".pill-ok { background: #DCFCE7; color: #166534; }")
        append(".pill-warn { background: #FEF3C7; color: #92400E; }")
        append(".pill-bad { background: #FEE2E2; color: #991B1B; }")
        append(".pill-neutral { background: #EFF6FF; color: #1E40AF; }")
        append(".rank-pill { display: inline-block; padding: 1.5px 6px; border-radius: 99px; font-size: 8.8px; font-weight: 800; }")
        append(".rank-1 { background: #FEF3C7; color: #92400E; }")
        append(".rank-2 { background: #E2E8F0; color: #334155; }")
        append(".rank-3 { background: #FFEDD5; color: #9A3412; }")
        append(".signature-wrapper { margin-top: 22px; page-break-inside: avoid; }")
        append(".verification-note { font-size: 9px; color: #64748B; text-align: center; padding: 6px 10px; background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 8px; margin-bottom: 16px; }")
        append(".signature-container { display: flex; justify-content: space-between; }")
        append(".signature-box { width: 38%; text-align: center; }")
        append(".signature-role { font-size: 10px; color: #475569; font-weight: 600; }")
        append(".signature-space { height: 46px; }")
        append(".signature-line { border-bottom: 1.2px solid #0F1B2D; margin: 0 18px 4px 18px; }")
        append(".signature-name { font-size: 10.5px; font-weight: 800; color: #0F1B2D; }")
        append(".pdf-watermark { margin-top: 16px; text-align: center; font-size: 9.5px; color: #94A3B8; letter-spacing: 0.3px; }")
    }
}
