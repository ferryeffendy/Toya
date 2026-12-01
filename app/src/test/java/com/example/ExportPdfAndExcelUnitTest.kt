package com.example

import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.ExportHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.LaporanPeriodCompareKind
import com.example.util.PreviousPeriodComparison
import com.example.util.RankingMetricsHelper
import com.example.util.RankingSortMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipInputStream

class ExportPdfAndExcelUnitTest {

    private val zoneId = ZoneId.of("Asia/Jakarta")

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun unzipEntries(bytes: ByteArray): Map<String, String> {
        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                entries[entry.name] = zis.readBytes().toString(StandardCharsets.UTF_8)
                zis.closeEntry()
            }
        }
        return entries
    }

    @Test
    fun `excel xlsx export produces valid 7-sheet OOXML workbook with formulas styles and xml escaping`() {
        val t1 = epochMillis(2026, 11, 10, 9)
        val t2 = epochMillis(2026, 11, 11, 14)

        val custA = Pelanggan(
            id = 1,
            nama = "Toko \"Maju\" <Jaya> & Co",
            alamat = "Desa Sukamaju",
            no_hp = "08123456789",
            sisa_kasbon = 15_000.0
        )
        val custB = Pelanggan(
            id = 2,
            nama = "Warung Berkah",
            alamat = "Desa Karanganyar",
            no_hp = "08987654321",
            sisa_kasbon = 45_000.0
        )
        val prodRo = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)
        val prodMineral = Produk(id = 2, nama_produk = "Galon Mineral 19L", harga = 5000.0)
        val kurirAndi = Kurir(id = 1, nama = "Andi", komisi_per_galon = 1000.0)

        val tx1 = Transaksi(
            id = 101,
            tanggal = t1,
            id_pelanggan = custA.id,
            id_kurir = kurirAndi.id,
            id_produk = prodRo.id,
            jumlah = 5,
            harga_satuan = 6000.0,
            total_harga = 30_000.0,
            total_komisi = 5000.0,
            metode_bayar = "Cash",
            status = "Kasbon",
            uangMuka = 15_000L,
            sisaKasbon = 15_000L
        )
        val tx2 = Transaksi(
            id = 102,
            tanggal = t2,
            id_pelanggan = custB.id,
            id_kurir = kurirAndi.id,
            id_produk = prodMineral.id,
            jumlah = 4,
            harga_satuan = 5000.0,
            total_harga = 20_000.0,
            total_komisi = 4000.0,
            metode_bayar = "Transfer",
            status = "Lunas",
            uangMuka = 20_000L,
            sisaKasbon = 0L
        )
        val kasbonLog = KasbonLog(
            id = 1,
            id_pelanggan = custB.id,
            tanggal = t2,
            jumlah_bayar = 10_000.0,
            sisa_kasbon_sebelum = 55_000.0,
            sisa_kasbon_sesudah = 45_000.0,
            metode_bayar = "QRIS",
            catatan = "Cicilan tahap 1"
        )
        val exp = Pengeluaran(
            id = 1,
            tanggal = t1,
            nama_item = "Listrik & Token",
            kategori = "Utilitas",
            nominal = 12_000.0
        )

        val profile = DepotProfile(
            depotName = "Depot Mutiara Air",
            ownerName = "Hendra",
            phoneNumber = "0812-0000-9999",
            address = "Jl. Merdeka No. 12",
            subscriptionTier = DepotProfile.TIER_PRO
        )

        val bytes = ExportHelper.generateExcelXlsx(
            transaksiList = listOf(
                TransaksiDetail(tx1, custA, kurirAndi, prodRo),
                TransaksiDetail(tx2, custB, kurirAndi, prodMineral)
            ),
            pengeluaranList = listOf(exp),
            kasbonLogList = listOf(kasbonLog),
            pelangganList = listOf(custA, custB),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            periodeLabel = "November 2026",
            depotProfile = profile
        )

        // Verify valid PK ZIP header
        assertTrue("Expected non-empty XLSX bytes", bytes.size > 1000)
        assertEquals('P'.code.toByte(), bytes[0])
        assertEquals('K'.code.toByte(), bytes[1])

        val files = unzipEntries(bytes)
        assertTrue(files.containsKey("[Content_Types].xml"))
        assertTrue(files.containsKey("_rels/.rels"))
        assertTrue(files.containsKey("xl/workbook.xml"))
        assertTrue(files.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(files.containsKey("xl/styles.xml"))
        for (i in 1..7) {
            assertTrue("Missing sheet$i.xml", files.containsKey("xl/worksheets/sheet$i.xml"))
        }

        val workbookXml = files.getValue("xl/workbook.xml")
        assertTrue(workbookXml.contains("name=\"Ringkasan\""))
        assertTrue(workbookXml.contains("name=\"Transaksi\""))
        assertTrue(workbookXml.contains("name=\"Pelunasan Kasbon\""))
        assertTrue(workbookXml.contains("name=\"Pengeluaran\""))
        assertTrue(workbookXml.contains("name=\"Produk &amp; Wilayah\""))
        assertTrue(workbookXml.contains("name=\"Komisi Kurir\""))
        assertTrue(workbookXml.contains("name=\"Piutang Aktif\""))

        val stylesXml = files.getValue("xl/styles.xml")
        assertTrue("Expected Indonesian Rupiah format", stylesXml.contains("&quot;Rp &quot;#,##0"))
        assertTrue("Expected Pure Azure header fill", stylesXml.contains("FF1D78D8"))

        val summarySheet = files.getValue("xl/worksheets/sheet1.xml")
        assertTrue(summarySheet.contains("LAPORAN KEUANGAN EKSEKUTIF — DEPOT MUTIARA AIR"))
        assertTrue("Expected SUM formula in Summary", summarySheet.contains("<f>SUM("))
        assertTrue("Expected IFERROR formula in Summary", summarySheet.contains("<f>IFERROR("))
        assertTrue("Expected freeze panes", summarySheet.contains("state=\"frozen\""))

        val txSheet = files.getValue("xl/worksheets/sheet2.xml")
        assertTrue("Expected XML-escaped customer name", txSheet.contains("Toko &quot;Maju&quot; &lt;Jaya&gt; &amp; Co"))
        assertFalse("Unescaped tag must not leak into XML", txSheet.contains("<Jaya>"))
        assertTrue("Expected AutoFilter on Transaksi sheet", txSheet.contains("<autoFilter ref=\"A4:P6\"/>"))
        assertTrue("Expected DP status label", txSheet.contains("DP / Sebagian"))

        val debtorsSheet = files.getValue("xl/worksheets/sheet7.xml")
        val idxWarung = debtorsSheet.indexOf("Warung Berkah")
        val idxToko = debtorsSheet.indexOf("Toko &quot;Maju&quot;")
        assertTrue("Expected both active debtors present", idxWarung > 0 && idxToko > 0)
        assertTrue("Expected active debtors sorted highest kasbon first", idxWarung < idxToko)
    }

    @Test
    fun `redesigned pdf html includes executive visuals svg trend chart payment split and delta`() {
        val d1 = epochMillis(2026, 11, 10, 9)
        val d2 = epochMillis(2026, 11, 11, 15)

        val cust = Pelanggan(id = 1, nama = "Ibu Sari <VIP>", alamat = "Desa Melati", sisa_kasbon = 10_000.0)
        val prod = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)
        val kurir = Kurir(id = 1, nama = "Budi", komisi_per_galon = 1000.0)

        val tx1 = Transaksi(
            id = 1,
            tanggal = d1,
            id_pelanggan = cust.id,
            id_kurir = kurir.id,
            id_produk = prod.id,
            jumlah = 5,
            harga_satuan = 6000.0,
            total_harga = 30_000.0,
            total_komisi = 5000.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 30_000L
        )
        val tx2 = Transaksi(
            id = 2,
            tanggal = d2,
            id_pelanggan = cust.id,
            id_kurir = kurir.id,
            id_produk = prod.id,
            jumlah = 3,
            harga_satuan = 6000.0,
            total_harga = 18_000.0,
            total_komisi = 3000.0,
            metode_bayar = "Transfer",
            status = "Kasbon",
            uangMuka = 8000L,
            sisaKasbon = 10_000L
        )
        val exp = Pengeluaran(id = 1, tanggal = d1, nama_item = "Tutup Galon", kategori = "Kemasan", nominal = 7500.0)
        val allTx = listOf(
            TransaksiDetail(tx1, cust, kurir, prod),
            TransaksiDetail(tx2, cust, kurir, prod)
        )

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allTx,
            allPengeluaran = listOf(exp),
            allKasbonLogs = emptyList(),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )
        val aging = LaporanFinanceCalculator.calculateKasbonAging(
            allTransaksi = allTx,
            allPelanggan = listOf(cust),
            nowMillis = epochMillis(2026, 11, 15, 12),
            zoneId = zoneId
        )
        val rankedDesa = RankingMetricsHelper.buildRankedEntries(summary.desaEntries, RankingSortMode.GALON)
        val prevComp = PreviousPeriodComparison(
            kind = LaporanPeriodCompareKind.LAST_MONTH,
            previousStartTime = epochMillis(2026, 10, 1, 0),
            previousEndTime = epochMillis(2026, 10, 31, 23),
            previousNetProfit = 15_000.0,
            previousKasMasuk = 20_000.0,
            deltaNetProfit = summary.labaBersih - 15_000.0,
            deltaPercent = 50.0,
            hasPreviousActivity = true,
            periodDayCount = 30,
            dailyAvgGalon = 8.0 / 30.0,
            dailyAvgKasMasuk = summary.totalKasMasuk / 30.0
        )
        val profile = DepotProfile(
            depotName = "Depot Tirta Agung",
            ownerName = "Pak Agung",
            phoneNumber = "0811-2233-4455",
            address = "Jl. Air Bersih No. 7",
            subscriptionTier = DepotProfile.TIER_PRO
        )

        val html = ExportHelper.generateLaporanHtml(
            summary = summary,
            allTransaksi = allTx,
            allKasbonLogs = emptyList(),
            periodeLabel = "November 2026",
            isSummaryMode = false,
            kasbonAgingSummary = aging,
            rankedDesaEntries = rankedDesa,
            depotProfile = profile,
            isProUser = true,
            prevComparison = prevComp
        )

        assertNotNull(html)
        assertTrue("Expected full-color print directive", html.contains("print-color-adjust: exact"))
        assertTrue("Expected Kop brand header", html.contains("<div class='kop-brand'>DEPOT TIRTA AGUNG</div>"))
        assertTrue("Expected executive SVG trend chart", html.contains("<svg"))
        assertTrue("Expected Tunai vs Transfer split bar", html.contains("class='split-track'") && html.contains("Transfer/QRIS"))
        assertTrue("Expected growth delta badge", html.contains("laba vs periode lalu") && html.contains("+50"))
        assertTrue("Expected expense category breakdown", html.contains("Komposisi Biaya Operasional per Kategori"))
        assertTrue("Expected aging visual health bar", html.contains("Kesehatan &amp; Umur Piutang Kasbon"))
        assertTrue("Expected HTML-escaped customer name", html.contains("Ibu Sari &lt;VIP&gt;"))
        assertFalse("Unescaped customer tag must not appear", html.contains("<VIP>"))
        assertFalse("Pro profile must not show free watermark", html.contains("<div class='pdf-watermark'>"))
    }
}
