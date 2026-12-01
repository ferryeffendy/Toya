package com.example.util

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Generator komponen visual HTML & inline SVG murni (tanpa JavaScript / jaringan eksternal)
 * untuk dokumen PDF Laporan Keuangan Eksekutif TOYA.
 */
internal object ExportPdfChartSvgBuilder {

    fun buildHeaderWaveSvg(): String =
        "<svg class='kop-wave' viewBox='0 0 800 44' preserveAspectRatio='none' xmlns='http://www.w3.org/2000/svg'>" +
            "<path d='M0,22 C160,44 320,2 490,22 C630,38 730,12 800,20 L800,44 L0,44 Z' fill='rgba(255,255,255,0.14)'/>" +
            "<path d='M0,30 C190,10 380,44 580,26 C690,16 755,28 800,26 L800,44 L0,44 Z' fill='rgba(255,255,255,0.22)'/>" +
            "</svg>"

    /**
     * Grafik batang vektor SVG untuk Tren Kas Masuk vs Beban & Komisi.
     * Menyesuaikan kepadatan label otomatis hingga 31 titik agar tidak pernah saling menimpa.
     */
    fun buildTrendChartSvg(
        trendPoints: List<FinancialTrendPoint>,
        isMonthly: Boolean
    ): String {
        if (trendPoints.size < 2) return ""
        val points = if (trendPoints.size > 18) trendPoints.takeLast(18) else trendPoints
        val esc = LaporanFinanceCalculator::escapeHtml

        val svgWidth = 680.0
        val svgHeight = 168.0
        val padLeft = 58.0
        val padRight = 14.0
        val padTop = 16.0
        val padBottom = 30.0
        val plotWidth = svgWidth - padLeft - padRight
        val plotHeight = svgHeight - padTop - padBottom

        val rawMax = points.maxOfOrNull { max(it.kasMasuk, it.bebanKeluar) } ?: 0.0
        val safeMax = if (rawMax <= 0.0) 100_000.0 else rawMax * 1.15
        val count = points.size
        val slotWidth = plotWidth / count.toDouble()
        val pairWidth = min(slotWidth * 0.68, 28.0)
        val barWidth = max(4.0, (pairWidth - 2.0) / 2.0)
        val labelStep = when {
            count <= 8 -> 1
            count <= 14 -> 2
            else -> 3
        }

        val title = if (isMonthly) "Grafik Tren Kas Masuk &amp; Beban Bulanan" else "Grafik Tren Kas Masuk &amp; Beban Harian"
        return buildString {
            append("<div class='chart-card'>")
            append("<div class='chart-head'>")
            append("<div><span class='card-title' style='margin-bottom:0;'>$title</span>")
            append("<div class='muted'>Menampilkan ${points.size} titik periode terbaru (skala proporsional Rupiah)</div></div>")
            append("<div class='chart-legend'>")
            append("<span><i class='dot' style='background:#1D78D8;'></i>Kas Masuk</span>")
            append("<span><i class='dot' style='background:#F59E0B;'></i>Beban &amp; Komisi</span>")
            append("</div></div>")

            append("<svg viewBox='0 0 ${svgWidth.toInt()} ${svgHeight.toInt()}' width='100%' height='162' xmlns='http://www.w3.org/2000/svg'>")
            // Gridlines horizontal (0%, 50%, 100%)
            val ticks = listOf(0.0, 0.5, 1.0)
            ticks.forEach { ratio ->
                val y = padTop + plotHeight * (1.0 - ratio)
                val value = safeMax * ratio
                val dash = if (ratio == 0.0) "" else " stroke-dasharray='3,3'"
                val strokeColor = if (ratio == 0.0) "#CBD5E1" else "#E2E8F0"
                append("<line x1='${fmt1(padLeft)}' y1='${fmt1(y)}' x2='${fmt1(svgWidth - padRight)}' y2='${fmt1(y)}' stroke='$strokeColor' stroke-width='1'$dash/>")
                val tickLabel = if (ratio == 0.0) "0" else FormatUtils.formatCompactRupiah(value)
                append("<text x='${fmt1(padLeft - 6.0)}' y='${fmt1(y + 3.5)}' text-anchor='end' font-size='8.5' fill='#64748B' font-family='Arial,sans-serif'>${esc(tickLabel)}</text>")
            }

            // Grouped bars
            points.forEachIndexed { idx, pt ->
                val centerX = padLeft + slotWidth * idx + slotWidth / 2.0
                val inHeight = ((pt.kasMasuk.coerceAtLeast(0.0) / safeMax) * plotHeight).coerceIn(0.0, plotHeight)
                val outHeight = ((pt.bebanKeluar.coerceAtLeast(0.0) / safeMax) * plotHeight).coerceIn(0.0, plotHeight)

                val inX = centerX - barWidth - 1.0
                val outX = centerX + 1.0
                val baseY = padTop + plotHeight

                if (inHeight > 0.5) {
                    val h = max(inHeight, 2.0)
                    append("<rect x='${fmt1(inX)}' y='${fmt1(baseY - h)}' width='${fmt1(barWidth)}' height='${fmt1(h)}' rx='2' fill='#1D78D8'/>")
                }
                if (outHeight > 0.5) {
                    val h = max(outHeight, 2.0)
                    append("<rect x='${fmt1(outX)}' y='${fmt1(baseY - h)}' width='${fmt1(barWidth)}' height='${fmt1(h)}' rx='2' fill='#F59E0B'/>")
                }

                val showLabel = idx % labelStep == 0 || idx == count - 1
                if (showLabel) {
                    append("<text x='${fmt1(centerX)}' y='${fmt1(baseY + 13.0)}' text-anchor='middle' font-size='8.5' fill='#475569' font-family='Arial,sans-serif'>${esc(pt.label)}</text>")
                }
            }
            append("</svg></div>")
        }
    }

    /**
     * Bilah proporsi visual Kas Tunai vs Transfer/QRIS di dalam kartu Rekonsiliasi Kas.
     */
    fun buildPaymentSplitHtml(totalTunai: Double, totalNonTunai: Double): String {
        val total = (totalTunai.coerceAtLeast(0.0) + totalNonTunai.coerceAtLeast(0.0))
        val tunaiPct = if (total > 0.0) (totalTunai.coerceAtLeast(0.0) / total) * 100.0 else 50.0
        val nonTunaiPct = if (total > 0.0) 100.0 - tunaiPct else 50.0
        return buildString {
            append("<div class='split-wrap'>")
            append("<div class='split-track'>")
            if (total > 0.0) {
                if (tunaiPct > 0.0) {
                    append("<div style='width:${fmt1(tunaiPct)}%;background:#1D78D8;'></div>")
                }
                if (nonTunaiPct > 0.0) {
                    append("<div style='width:${fmt1(nonTunaiPct)}%;background:#0EA5A4;'></div>")
                }
            } else {
                append("<div style='width:100%;background:#E2E8F0;'></div>")
            }
            append("</div>")
            append("<div class='split-legend'>")
            append("<span><i class='dot' style='background:#1D78D8;'></i>Tunai ${FormatUtils.formatPercent(if (total > 0.0) tunaiPct else 0.0)}</span>")
            append("<span><i class='dot' style='background:#0EA5A4;'></i>Transfer/QRIS ${FormatUtils.formatPercent(if (total > 0.0) nonTunaiPct else 0.0)}</span>")
            append("</div></div>")
        }
    }

    /**
     * Kartu visual proporsi Kategori Pengeluaran Operasional.
     */
    fun buildExpenseCategoriesHtml(
        categories: List<ExpenseCategorySummary>,
        totalExpense: Double
    ): String {
        if (categories.isEmpty()) return ""
        val esc = LaporanFinanceCalculator::escapeHtml
        val palette = listOf("#1D78D8", "#0EA5A4", "#F59E0B", "#7C3AED", "#EC4899", "#64748B")
        return buildString {
            append("<div class='card' style='margin-bottom:12px;'>")
            append("<div style='display:flex;justify-content:space-between;align-items:baseline;margin-bottom:8px;'>")
            append("<span class='card-title' style='margin-bottom:0;'>Komposisi Biaya Operasional per Kategori</span>")
            append("<span class='muted'>Total: <b>${esc(FormatUtils.formatRupiah(totalExpense))}</b></span>")
            append("</div>")
            append("<div class='exp-cat-grid'>")
            categories.take(6).forEachIndexed { idx, cat ->
                val color = palette[idx % palette.size]
                val barW = cat.sharePercent.coerceIn(2.0, 100.0)
                append("<div class='exp-cat-item'>")
                append("<div class='metric-row' style='margin:0 0 3px 0;'>")
                append("<span style='font-weight:600;color:#0F1B2D;'>${esc(cat.kategori)} <span class='muted'>(${cat.count}x)</span></span>")
                append("<span class='num' style='font-weight:700;'>${esc(FormatUtils.formatRupiah(cat.nominal))} <span class='muted'>(${FormatUtils.formatPercent(cat.sharePercent)})</span></span>")
                append("</div>")
                append("<div class='mini-track'><div style='width:${fmt1(barW)}%;background:$color;'></div></div>")
                append("</div>")
            }
            append("</div></div>")
        }
    }

    /**
     * Bilah tumpuk kesehatan umur piutang kasbon (Lancar / Waspada / Kritis).
     */
    fun buildAgingVisualBarHtml(aging: KasbonAgingSummary): String {
        val total = aging.totalActiveReceivable.coerceAtLeast(0.0)
        if (total <= 0.0) return ""
        val p1 = (aging.bucket0To7Amount.coerceAtLeast(0.0) / total) * 100.0
        val p2 = (aging.bucket8To30Amount.coerceAtLeast(0.0) / total) * 100.0
        val p3 = (aging.bucketOver30Amount.coerceAtLeast(0.0) / total) * 100.0
        return buildString {
            append("<div class='split-track' style='height:8px;margin-bottom:10px;'>")
            if (p1 > 0.0) append("<div style='width:${fmt1(p1)}%;background:#16A34A;'></div>")
            if (p2 > 0.0) append("<div style='width:${fmt1(p2)}%;background:#D97706;'></div>")
            if (p3 > 0.0) append("<div style='width:${fmt1(p3)}%;background:#DC2626;'></div>")
            append("</div>")
        }
    }

    /**
     * Sel persentase dengan bilah kontribusi mini untuk tabel Produk & Wilayah.
     */
    fun buildInlineShareBarHtml(percent: Double, colorHex: String = "#1D78D8"): String {
        val w = percent.coerceIn(0.0, 100.0)
        return "<div class='share-cell'>" +
            "<div class='share-track'><div style='width:${fmt1(w)}%;background:$colorHex;'></div></div>" +
            "<span class='num'>${FormatUtils.formatPercent(percent)}</span>" +
            "</div>"
    }

    private fun fmt1(value: Double): String = String.format(Locale.US, "%.1f", value)
}
