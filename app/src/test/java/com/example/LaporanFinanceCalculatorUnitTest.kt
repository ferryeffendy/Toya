package com.example

import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.ExportHelper
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class LaporanFinanceCalculatorUnitTest {

    private val zoneId = ZoneId.of("Asia/Jakarta")

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun sampleCustomer(id: Int = 1, nama: String = "Budi", alamat: String = "Desa Sukamaju", sisa: Double = 0.0): Pelanggan {
        return Pelanggan(id = id, nama = nama, alamat = alamat, no_hp = "0812345", sisa_kasbon = sisa)
    }

    private fun sampleProduk(id: Int = 1, nama: String = "Galon RO 19L", harga: Double = 6000.0): Produk {
        return Produk(id = id, nama_produk = nama, harga = harga)
    }

    private fun sampleKurir(id: Int = 1, nama: String = "Andi"): Kurir {
        return Kurir(id = id, nama = nama, komisi_per_galon = 1000.0)
    }

    @Test
    fun `kasbon settled via FIFO same day or later never double counts in summary`() {
        val day1Morning = epochMillis(2026, 11, 10, 9)
        val day1Evening = epochMillis(2026, 11, 10, 17)
        val cust = sampleCustomer(id = 1, nama = "Ani")
        val prod = sampleProduk()
        val kurir = sampleKurir()

        // Nota dibuat pagi Rp 20.000 (Kasbon DP 0), dilunasi sore via FIFO sehingga uangMuka tertimpa jadi 20.000
        val tx = Transaksi(
            id = 10,
            tanggal = day1Morning,
            id_pelanggan = cust.id,
            id_kurir = kurir.id,
            id_produk = prod.id,
            jumlah = 4,
            harga_satuan = 5000.0,
            total_harga = 20_000.0,
            total_komisi = 4000.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 20_000L,
            sisaKasbon = 0L,
            tanggalBayar = day1Evening
        )
        val log = KasbonLog(
            id = 1,
            id_pelanggan = cust.id,
            tanggal = day1Evening,
            jumlah_bayar = 20_000.0,
            sisa_kasbon_sebelum = 20_000.0,
            sisa_kasbon_sesudah = 0.0,
            metode_bayar = "Transfer",
            catatan = "Pelunasan Kasbon (Transfer) • Nota #10"
        )

        val dayStart = epochMillis(2026, 11, 10, 0)
        val dayEnd = epochMillis(2026, 11, 10, 23)
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(tx, cust, kurir, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(log),
            allPelanggan = listOf(cust),
            startTime = dayStart,
            endTime = dayEnd,
            zoneId = zoneId
        )

        assertEquals(0.0, summary.penjualanTunaiLangsung, 0.01)
        assertEquals(20_000.0, summary.pelunasanKasbonPeriode, 0.01)
        assertEquals(20_000.0, summary.totalKasMasuk, 0.01)
        assertEquals(16_000.0, summary.labaBersih, 0.01)
        assertEquals(0.0, summary.totalKasTunai, 0.01)
        assertEquals(20_000.0, summary.totalKasNonTunai, 0.01)
    }

    @Test
    fun `kasbon with initial DP settled later via Transfer attributes DP to Day1 and settlement to Day2`() {
        val day1 = epochMillis(2026, 11, 1, 10)
        val day5 = epochMillis(2026, 11, 5, 14)
        val cust = sampleCustomer(id = 2, nama = "Budi")
        val prod = sampleProduk()

        // Total Rp 25.000, DP awal Rp 5.000 tunai pada Day 1, dilunasi Rp 20.000 Transfer pada Day 5 via FIFO
        val tx = Transaksi(
            id = 21,
            tanggal = day1,
            id_pelanggan = cust.id,
            id_kurir = null,
            id_produk = prod.id,
            jumlah = 5,
            harga_satuan = 5000.0,
            total_harga = 25_000.0,
            total_komisi = 0.0,
            metode_bayar = "Transfer",
            status = "Lunas",
            uangMuka = 25_000L,
            sisaKasbon = 0L,
            tanggalBayar = day5
        )
        val log = KasbonLog(
            id = 2,
            id_pelanggan = cust.id,
            tanggal = day5,
            jumlah_bayar = 20_000.0,
            sisa_kasbon_sebelum = 20_000.0,
            sisa_kasbon_sesudah = 0.0,
            metode_bayar = "Transfer",
            catatan = "Pelunasan Kasbon (Transfer) • Nota #21"
        )

        val monthSummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(tx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(log),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )
        assertEquals(5_000.0, monthSummary.penjualanTunaiLangsung, 0.01)
        assertEquals(20_000.0, monthSummary.pelunasanKasbonPeriode, 0.01)
        assertEquals(25_000.0, monthSummary.totalKasMasuk, 0.01)

        // Cek Day 5 saja (tanpa transaksi baru, hanya pelunasan kasbon): hasPeriodActivity wajib true
        val day5OnlySummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(tx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(log),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 5, 0),
            endTime = epochMillis(2026, 11, 5, 23),
            zoneId = zoneId
        )
        assertTrue(day5OnlySummary.hasPeriodActivity)
        assertEquals(20_000.0, day5OnlySummary.totalKasMasuk, 0.01)
        assertEquals(1, day5OnlySummary.filteredKasbonLogs.size)
        assertEquals("Budi", day5OnlySummary.filteredKasbonLogs.first().namaPelanggan)
    }

    @Test
    fun `partial installment via FIFO splits original DP from KasbonLog and handles shifted cross-device nota IDs`() {
        val day1 = epochMillis(2026, 11, 2, 10)
        val day3 = epochMillis(2026, 11, 3, 12)
        val cust = sampleCustomer(id = 3, nama = "Citra", sisa = 9_000.0)
        val prod = sampleProduk()

        // Total 20.000, DP awal 5.000, cicil 6.000 di Day 3 -> uangMuka sekarang 11.000, sisa 9.000.
        // Simulasi sync lintas perangkat: local ID 99, catatan masih menyebut Nota #4 dari device asal.
        val tx = Transaksi(
            id = 99,
            tanggal = day1,
            id_pelanggan = cust.id,
            id_kurir = null,
            id_produk = prod.id,
            jumlah = 4,
            harga_satuan = 5000.0,
            total_harga = 20_000.0,
            total_komisi = 0.0,
            metode_bayar = "Bayar Sebagian",
            status = "Kasbon",
            uangMuka = 11_000L,
            sisaKasbon = 9_000L,
            tanggalBayar = null
        )
        val log = KasbonLog(
            id = 15,
            id_pelanggan = cust.id,
            tanggal = day3,
            jumlah_bayar = 6_000.0,
            sisa_kasbon_sebelum = 15_000.0,
            sisa_kasbon_sesudah = 9_000.0,
            metode_bayar = "Cash",
            catatan = "Pelunasan Kasbon (Cash) • Nota #4"
        )

        val monthSummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(tx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(log),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )

        assertEquals(5_000.0, monthSummary.penjualanTunaiLangsung, 0.01)
        assertEquals(6_000.0, monthSummary.pelunasanKasbonPeriode, 0.01)
        assertEquals(11_000.0, monthSummary.totalKasMasuk, 0.01)
        assertEquals(9_000.0, monthSummary.piutangKasbonPeriode, 0.01)
    }

    @Test
    fun `deleted transactions are excluded and desa ranking normalizes case and street prefixes`() {
        val day = epochMillis(2026, 11, 10, 11)
        val c1 = sampleCustomer(id = 1, nama = "C1", alamat = "Jl. Raya Sukamaju No. 12")
        val c2 = sampleCustomer(id = 2, nama = "C2", alamat = "desa sukamaju")
        val c3 = sampleCustomer(id = 3, nama = "C3", alamat = "-")
        val kurir = sampleKurir(id = 1, nama = "Dedi")

        val t1 = Transaksi(1, day, 1, 1, 1, 5, 6000.0, 30_000.0, 5000.0, "Cash", "Lunas", 0L, 0L, day)
        val t2 = Transaksi(2, day, 2, 1, 1, 3, 6000.0, 18_000.0, 3000.0, "Cash", "Lunas", 0L, 0L, day)
        val t3 = Transaksi(3, day, 3, null, 1, 2, 6000.0, 12_000.0, 0.0, "Cash", "Lunas", 0L, 0L, day)
        val deleted = Transaksi(4, day, 1, 1, 1, 99, 6000.0, 594_000.0, 99_000.0, "Cash", KaryawanScopeHelper.STATUS_DIHAPUS, 0L, 0L, day, isDeleted = true)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(
                TransaksiDetail(t1, c1, kurir, null),
                TransaksiDetail(t2, c2, kurir, null),
                TransaksiDetail(t3, c3, null, null),
                TransaksiDetail(deleted, c1, kurir, null)
            ),
            allPengeluaran = listOf(Pengeluaran(id = 1, tanggal = day, nama_item = "Listrik", kategori = "Listrik & Air", nominal = 10_000.0)),
            allKasbonLogs = emptyList(),
            allPelanggan = listOf(c1, c2, c3),
            startTime = epochMillis(2026, 11, 10, 0),
            endTime = epochMillis(2026, 11, 10, 23),
            zoneId = zoneId
        )

        assertEquals(10, summary.totalGalon)
        assertEquals(60_000.0, summary.totalKasMasuk, 0.01)
        assertEquals(8_000.0, summary.totalKomisiKurir, 0.01)
        assertEquals(42_000.0, summary.labaBersih, 0.01)

        val sukamajuEntry = summary.desaEntries.find { it.title == "Sukamaju" }
        assertEquals(8, sukamajuEntry?.totalGalon)
        assertEquals(2, sukamajuEntry?.totalTransaksi)

        val dediEntry = summary.kurirEntries.find { it.title == "Dedi" }
        assertEquals(8_000.0, dediEntry?.totalKomisi ?: 0.0, 0.01)
    }

    @Test
    fun `export csv and pdf html include kasbon repayments and properly escape quotes and html tags`() {
        val day1 = epochMillis(2026, 11, 1, 10)
        val day2 = epochMillis(2026, 11, 2, 15)
        val cust = sampleCustomer(id = 1, nama = "Toko \"Maju\" <Jaya>")
        val kurir = sampleKurir(id = 1, nama = "Rudi")
        val prod = sampleProduk(id = 1, nama = "Galon RO 19L")

        val tx = Transaksi(
            id = 5,
            tanggal = day1,
            id_pelanggan = cust.id,
            id_kurir = kurir.id,
            id_produk = prod.id,
            jumlah = 2,
            harga_satuan = 6000.0,
            total_harga = 12_000.0,
            total_komisi = 2000.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 12_000L,
            sisaKasbon = 0L,
            tanggalBayar = day2
        )
        val log = KasbonLog(
            id = 9,
            id_pelanggan = cust.id,
            tanggal = day2,
            jumlah_bayar = 12_000.0,
            sisa_kasbon_sebelum = 12_000.0,
            sisa_kasbon_sesudah = 0.0,
            metode_bayar = "Cash",
            catatan = "Pelunasan Kasbon • Nota #5"
        )
        val details = listOf(TransaksiDetail(tx, cust, kurir, prod))
        val start = epochMillis(2026, 11, 1, 0)
        val end = epochMillis(2026, 11, 2, 23)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = details,
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(log),
            allPelanggan = listOf(cust),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )

        val csv = ExportHelper.generateCsv(
            transaksiList = details,
            pengeluaranList = emptyList(),
            kasbonLogList = listOf(log),
            pelangganList = listOf(cust),
            startTime = start,
            endTime = end,
            periodeLabel = "01 Nov 2026 - 02 Nov 2026"
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Total Kas Masuk (Pendapatan Riil),12000"))
        assertTrue(csv.contains("=== PELUNASAN & CICILAN KASBON TOYA ==="))
        assertTrue(csv.contains("\"Toko \"\"Maju\"\" <Jaya>\""))

        val html = ExportHelper.generateLaporanHtml(
            summary = summary,
            allTransaksi = details,
            allKasbonLogs = listOf(log),
            periodeLabel = "01 Nov 2026 - 02 Nov 2026",
            isSummaryMode = true
        )
        assertTrue(html.contains("Toko &quot;Maju&quot; &lt;Jaya&gt;"))
        assertTrue(html.contains("Ringkasan Arus Kas Harian (2 Hari)"))
        assertFalse(html.contains("<Jaya>"))
    }

    @Test
    fun `buildExportFileName sanitizes invalid characters and formats descriptive filename`() {
        val fileNamePdf = ExportHelper.buildExportFileName(
            prefix = "Laporan/Toya:Air",
            periodeLabel = "01 Nov 2026 – 16 Nov 2026",
            extension = ".pdf",
            timestampMillis = epochMillis(2026, 11, 16, 12)
        )
        assertTrue(fileNamePdf.endsWith(".pdf"))
        assertFalse(fileNamePdf.contains("/"))
        assertFalse(fileNamePdf.contains(":"))
        assertFalse(fileNamePdf.contains("–"))
        assertTrue(fileNamePdf.contains("20261116"))
        assertTrue(fileNamePdf.startsWith("Laporan_Toya_Air_01_Nov_2026_16_Nov_2026_"))

        val fileNameCsv = ExportHelper.buildExportFileName(
            prefix = "Laporan_TOYA",
            periodeLabel = "Bulan Ini",
            extension = "csv",
            timestampMillis = epochMillis(2026, 11, 16, 12)
        )
        assertEquals("Laporan_TOYA_Bulan_Ini_20261116.csv", fileNameCsv)
    }

    @Test
    fun `export csv and pdf include aging, desa ranking, product breakdown, and official letterhead`() {
        val now = epochMillis(2026, 11, 16, 10)
        val dayTx = epochMillis(2026, 11, 10, 9)
        val cust1 = sampleCustomer(id = 1, nama = "Warung Bu Siti", alamat = "Desa Karanganyar", sisa = 15_000.0)
        val cust2 = sampleCustomer(id = 2, nama = "Pak Joko", alamat = "Desa Sukamaju", sisa = 0.0)
        val kurir = sampleKurir(id = 1, nama = "Budi")
        val prod1 = sampleProduk(id = 1, nama = "Galon RO 19L", harga = 5000.0)
        val prod2 = sampleProduk(id = 2, nama = "Botol 600ml", harga = 3000.0)

        // Nota 1: Kasbon Rp 15.000 (usia 6 hari -> bucket 0-7 hari)
        val tx1 = Transaksi(
            id = 101,
            tanggal = dayTx,
            id_pelanggan = cust1.id,
            id_kurir = kurir.id,
            id_produk = prod1.id,
            jumlah = 3,
            harga_satuan = 5000.0,
            total_harga = 15_000.0,
            total_komisi = 3000.0,
            metode_bayar = "Cash",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 15_000L
        )
        // Nota 2: Lunas Tunai Rp 30.000
        val tx2 = Transaksi(
            id = 102,
            tanggal = dayTx,
            id_pelanggan = cust2.id,
            id_kurir = kurir.id,
            id_produk = prod2.id,
            jumlah = 10,
            harga_satuan = 3000.0,
            total_harga = 30_000.0,
            total_komisi = 5000.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 30_000L,
            sisaKasbon = 0L
        )

        val txList = listOf(
            TransaksiDetail(tx1, cust1, kurir, prod1),
            TransaksiDetail(tx2, cust2, kurir, prod2)
        )
        val pelangganList = listOf(cust1, cust2)

        val aging = LaporanFinanceCalculator.calculateKasbonAging(
            allTransaksi = txList,
            allPelanggan = pelangganList,
            nowMillis = now,
            zoneId = zoneId
        )
        assertEquals(1, aging.bucket0To7Count)
        assertEquals(15_000.0, aging.bucket0To7Amount, 0.01)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = txList,
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            allPelanggan = pelangganList,
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )

        val csv = ExportHelper.generateCsv(
            transaksiList = txList,
            pengeluaranList = emptyList(),
            kasbonLogList = emptyList(),
            pelangganList = pelangganList,
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            periodeLabel = "Bulan Ini",
            kasbonAgingSummary = aging
        )

        assertTrue(csv.contains("=== ANALISIS UMUR PIUTANG KASBON ==="))
        assertTrue(csv.contains("Lancar (0-7 Hari),1,15000"))
        assertTrue(csv.contains("=== PERINGKAT PENJUALAN PER WILAYAH ==="))
        assertTrue(csv.contains("Sukamaju,10,1,30000"))
        assertTrue(csv.contains("Karanganyar,3,1,15000"))
        assertTrue(csv.contains("=== REKAP PENJUALAN PER PRODUK ==="))
        assertTrue(csv.contains("Galon RO 19L,3,1,15000"))
        assertTrue(csv.contains("Botol 600ml,10,1,30000"))

        val html = ExportHelper.generateLaporanHtml(
            summary = summary,
            allTransaksi = txList,
            allKasbonLogs = emptyList(),
            periodeLabel = "Bulan Ini",
            isSummaryMode = false,
            kasbonAgingSummary = aging
        )

        assertTrue(html.contains("<div class='kop-brand'>DEPOT AIR MINUM</div>"))
        assertTrue(html.contains("Kesehatan &amp; Umur Piutang Kasbon"))
        assertTrue(html.contains("Lancar (0–7 Hari)"))
        assertTrue(html.contains("Rekapitulasi Penjualan per Produk"))
        assertTrue(html.contains("Peringkat Penjualan per Wilayah"))
        assertTrue(html.contains("Admin / Kasir"))
        assertTrue(html.contains("Pemilik DEPOT AIR MINUM"))
    }

    @Test
    fun `midnight day boundaries have zero gap and zero overlap without missing or double counting transactions`() {
        val day1Noon = epochMillis(2026, 11, 10, 12)
        val day2Noon = epochMillis(2026, 11, 11, 12)
        val day1Start = com.example.util.FormatUtils.getStartOfDay(day1Noon)
        val day1End = com.example.util.FormatUtils.getEndOfDay(day1Noon)
        val day2Start = com.example.util.FormatUtils.getStartOfDay(day2Noon)
        val day2End = com.example.util.FormatUtils.getEndOfDay(day2Noon)

        assertEquals(day2Start, day1End + 1L)

        val cust = sampleCustomer()
        val prod = sampleProduk()
        val kurir = sampleKurir()

        val txLastMsDay1 = TransaksiDetail(
            Transaksi(
                id = 201,
                tanggal = day1End, // 23:59:59.999
                id_pelanggan = cust.id,
                id_kurir = kurir.id,
                id_produk = prod.id,
                jumlah = 2,
                harga_satuan = 6_000.0,
                total_harga = 12_000.0,
                total_komisi = 2_000.0,
                metode_bayar = "Cash",
                status = "Lunas"
            ),
            cust, kurir, prod
        )
        val txFirstMsDay2 = TransaksiDetail(
            Transaksi(
                id = 202,
                tanggal = day2Start, // 00:00:00.000
                id_pelanggan = cust.id,
                id_kurir = kurir.id,
                id_produk = prod.id,
                jumlah = 3,
                harga_satuan = 6_000.0,
                total_harga = 18_000.0,
                total_komisi = 3_000.0,
                metode_bayar = "Cash",
                status = "Lunas"
            ),
            cust, kurir, prod
        )

        val summaryDay1 = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(txLastMsDay1, txFirstMsDay2),
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            allPelanggan = listOf(cust),
            startTime = day1Start,
            endTime = day1End,
            zoneId = ZoneId.systemDefault()
        )
        val summaryDay2 = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(txLastMsDay1, txFirstMsDay2),
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            allPelanggan = listOf(cust),
            startTime = day2Start,
            endTime = day2End,
            zoneId = ZoneId.systemDefault()
        )

        assertEquals(1, summaryDay1.filteredTx.size)
        assertEquals(12_000.0, summaryDay1.totalOmzetPenjualan, 0.01)
        assertEquals(1, summaryDay2.filteredTx.size)
        assertEquals(18_000.0, summaryDay2.totalOmzetPenjualan, 0.01)
    }

    @Test
    fun `summarizePeriod separates omzet, cash received, kasbon receivable, expenses, and net profit cleanly`() {
        val now = epochMillis(2026, 11, 15, 10)
        val cust1 = sampleCustomer(id = 1, nama = "Ani", sisa = 15_000.0)
        val cust2 = sampleCustomer(id = 2, nama = "Budi", sisa = 0.0)
        val cust3 = sampleCustomer(id = 3, nama = "Citra", sisa = 5_000.0)
        val prod = sampleProduk(harga = 6_000.0)
        val kurir = sampleKurir()

        val txCash = TransaksiDetail(
            Transaksi(
                id = 301, tanggal = now, id_pelanggan = cust2.id, id_kurir = kurir.id, id_produk = prod.id,
                jumlah = 5, harga_satuan = 6_000.0, total_harga = 30_000.0, total_komisi = 5_000.0,
                metode_bayar = "Cash", status = "Lunas"
            ),
            cust2, kurir, prod
        )
        val txPartialKasbon = TransaksiDetail(
            Transaksi(
                id = 302, tanggal = now, id_pelanggan = cust1.id, id_kurir = kurir.id, id_produk = prod.id,
                jumlah = 4, harga_satuan = 6_000.0, total_harga = 24_000.0, total_komisi = 4_000.0,
                metode_bayar = "Bayar Sebagian", status = "Kasbon", uangMuka = 9_000L, sisaKasbon = 15_000L
            ),
            cust1, kurir, prod
        )
        val kasbonPayment = KasbonLog(
            id = 401,
            id_pelanggan = cust3.id,
            tanggal = now,
            jumlah_bayar = 10_000.0,
            sisa_kasbon_sebelum = 15_000.0,
            sisa_kasbon_sesudah = 5_000.0,
            metode_bayar = "QRIS"
        )
        val expense = Pengeluaran(
            id = 501, tanggal = now, nama_item = "Listrik", kategori = "Operasional", nominal = 12_000.0
        )

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(txCash, txPartialKasbon),
            allPengeluaran = listOf(expense),
            allKasbonLogs = listOf(kasbonPayment),
            allPelanggan = listOf(cust1, cust2, cust3),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )

        // Total omzet = 30.000 + 24.000 = 54.000
        assertEquals(54_000.0, summary.totalOmzetPenjualan, 0.01)
        // Penjualan tunai langsung = 30.000 (cash) + 9.000 (DP) = 39.000
        assertEquals(39_000.0, summary.penjualanTunaiLangsung, 0.01)
        // Pelunasan kasbon periode = 10.000
        assertEquals(10_000.0, summary.pelunasanKasbonPeriode, 0.01)
        // Total kas diterima = 39.000 + 10.000 = 49.000
        assertEquals(49_000.0, summary.totalKasMasuk, 0.01)
        // Piutang kasbon periode = 15.000
        assertEquals(15_000.0, summary.piutangKasbonPeriode, 0.01)
        // Beban = 12.000 (pengeluaran) + 9.000 (komisi) = 21.000
        assertEquals(12_000.0, summary.totalPengeluaran, 0.01)
        assertEquals(9_000.0, summary.totalKomisiKurir, 0.01)
        assertEquals(21_000.0, summary.totalBebanKeluar, 0.01)
        // Laba bersih (basis kas) = 49.000 - 21.000 = 28.000
        assertEquals(28_000.0, summary.labaBersih, 0.01)

        // Non-finite guards
        assertEquals(0.0, LaporanFinanceCalculator.calculateGrowthPercent(Double.NaN, 100.0)!!, 0.01)
        val nanSummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(
                txCash.copy(transaksi = txCash.transaksi.copy(total_harga = Double.NaN, total_komisi = Double.POSITIVE_INFINITY))
            ),
            allPengeluaran = listOf(expense.copy(nominal = Double.NaN)),
            allKasbonLogs = listOf(kasbonPayment.copy(jumlah_bayar = Double.NaN)),
            allPelanggan = listOf(cust1.copy(sisa_kasbon = Double.NaN)),
            startTime = epochMillis(2026, 11, 14, 0),
            endTime = epochMillis(2026, 11, 16, 23),
            zoneId = zoneId
        )
        assertTrue(nanSummary.trendPoints.all { it.totalOmzet.isFinite() && it.kasMasuk.isFinite() && it.bebanKeluar.isFinite() && it.labaBersih.isFinite() })
    }

    @Test
    fun `multi-note FIFO kasbon settlement with initial DP never double counts today cash inflow`() {
        val day1 = epochMillis(2026, 11, 10, 9)
        val day2Morning = epochMillis(2026, 11, 11, 9)
        val day2Afternoon = epochMillis(2026, 11, 11, 15)
        val cust = sampleCustomer(id = 7, nama = "Warung Melati", sisa = 25_000.0)
        val prod = sampleProduk(harga = 6_000.0)

        // Nota #1 kemarin: total 30.000, DP awal 10.000, dilunasi sisa 20.000 hari ini -> status Lunas, uangMuka tertimpa 30.000
        val tx1 = Transaksi(
            id = 1, tanggal = day1, id_pelanggan = cust.id, id_kurir = null, id_produk = prod.id,
            jumlah = 5, harga_satuan = 6_000.0, total_harga = 30_000.0, total_komisi = 0.0,
            metode_bayar = "Cash", status = "Lunas", uangMuka = 30_000L, sisaKasbon = 0L, tanggalBayar = day2Afternoon
        )
        // Nota #2 hari ini: total 30.000, DP awal 0, terpotong cicilan 5.000 hari ini -> status Kasbon, uangMuka 5.000, sisa 25.000
        val tx2 = Transaksi(
            id = 2, tanggal = day2Morning, id_pelanggan = cust.id, id_kurir = null, id_produk = prod.id,
            jumlah = 5, harga_satuan = 6_000.0, total_harga = 30_000.0, total_komisi = 0.0,
            metode_bayar = "Bayar Sebagian", status = "Kasbon", uangMuka = 5_000L, sisaKasbon = 25_000L, tanggalBayar = null
        )
        val details = listOf(TransaksiDetail(tx1, cust, null, prod), TransaksiDetail(tx2, cust, null, prod))
        val day2Start = epochMillis(2026, 11, 11, 0)
        val day2End = epochMillis(2026, 11, 11, 23)

        // 1. Format catatan baru dengan nominal eksplisit per nota
        val explicitLog = KasbonLog(
            id = 11, id_pelanggan = cust.id, tanggal = day2Afternoon,
            jumlah_bayar = 25_000.0, sisa_kasbon_sebelum = 50_000.0, sisa_kasbon_sesudah = 25_000.0,
            metode_bayar = "Cash",
            catatan = "Pelunasan Kasbon (Cash) • Nota #1 (Rp 20.000), #2 (Rp 5.000)"
        )
        val summaryExplicit = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = details,
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(explicitLog),
            allPelanggan = listOf(cust),
            startTime = day2Start,
            endTime = day2End,
            zoneId = zoneId
        )
        assertEquals(0.0, summaryExplicit.penjualanTunaiLangsung, 0.01)
        assertEquals(25_000.0, summaryExplicit.pelunasanKasbonPeriode, 0.01)
        assertEquals(25_000.0, summaryExplicit.totalKasMasuk, 0.01)

        // 2. Format catatan legacy tanpa nominal eksplisit per nota tetap bebas double-count via LIFO fallback
        val legacyLog = explicitLog.copy(id = 12, catatan = "Pelunasan Kasbon (Cash) • Nota #1, #2")
        val summaryLegacy = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = details,
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(legacyLog),
            allPelanggan = listOf(cust),
            startTime = day2Start,
            endTime = day2End,
            zoneId = zoneId
        )
        assertEquals(0.0, summaryLegacy.penjualanTunaiLangsung, 0.01)
        assertEquals(25_000.0, summaryLegacy.pelunasanKasbonPeriode, 0.01)
        assertEquals(25_000.0, summaryLegacy.totalKasMasuk, 0.01)
    }

    @Test
    fun `soft-deleted settled transaction excludes its KasbonLog from summary and 7d trend and clamps extreme margin`() {
        val today = epochMillis(2026, 11, 15, 10)
        val cust = sampleCustomer(id = 9, nama = "Pak Tono")
        val prod = sampleProduk(harga = 6_000.0)
        val deletedSettledTx = Transaksi(
            id = 55, tanggal = today, id_pelanggan = cust.id, id_kurir = null, id_produk = prod.id,
            jumlah = 4, harga_satuan = 6_000.0, total_harga = 24_000.0, total_komisi = 0.0,
            metode_bayar = "Cash", status = KaryawanScopeHelper.STATUS_DIHAPUS,
            uangMuka = 24_000L, sisaKasbon = 0L, tanggalBayar = today, isDeleted = true
        )
        val orphanLog = KasbonLog(
            id = 77, id_pelanggan = cust.id, tanggal = today + 60_000L,
            jumlah_bayar = 24_000.0, sisa_kasbon_sebelum = 24_000.0, sisa_kasbon_sesudah = 0.0,
            metode_bayar = "Cash", catatan = "Pelunasan Kasbon (Cash) • Nota #55"
        )

        val dayStart = epochMillis(2026, 11, 15, 0)
        val dayEnd = epochMillis(2026, 11, 15, 23)
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(deletedSettledTx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(orphanLog),
            allPelanggan = listOf(cust),
            startTime = dayStart,
            endTime = dayEnd,
            zoneId = zoneId
        )
        assertEquals(0.0, summary.pelunasanKasbonPeriode, 0.01)
        assertEquals(0.0, summary.totalKasMasuk, 0.01)
        assertEquals(0.0, summary.labaBersih, 0.01)
        assertTrue(summary.filteredKasbonLogs.isEmpty())

        val trend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
            allTransaksi = listOf(TransaksiDetail(deletedSettledTx, cust, null, prod)),
            allKasbonLogs = listOf(orphanLog),
            nowMillis = today,
            zoneId = zoneId
        )
        assertEquals(0.0, trend.totalKasMasuk7d, 0.01)

        // Margin clamp checks
        assertEquals("-999%+", LaporanFinanceCalculator.formatDashboardMarginPercent(1_000.0, -19_900.0))
        assertEquals("-167%", LaporanFinanceCalculator.formatDashboardMarginPercent(12_000.0, -166.67))
        assertEquals("100%", LaporanFinanceCalculator.formatDashboardMarginPercent(10_000.0, 120.0))
        assertEquals("", LaporanFinanceCalculator.formatDashboardMarginPercent(0.0, -50.0))
    }

    @Test
    fun `cross-device KasbonLog correlates via transaksiSyncIds even when local Room ids differ`() {
        val day1 = epochMillis(2026, 11, 10, 9)
        val day2 = epochMillis(2026, 11, 12, 15)
        val cust = sampleCustomer(id = 1, nama = "Bu Siti", sisa = 0.0)
        val prod = sampleProduk(harga = 6_000.0)

        // Perangkat B memberi Room id = 42, sedangkan perangkat A dulu mencatat log "#99"
        val tx = Transaksi(
            id = 42,
            tanggal = day1,
            id_pelanggan = cust.id,
            id_kurir = null,
            id_produk = prod.id,
            jumlah = 5,
            harga_satuan = 6_000.0,
            total_harga = 30_000.0,
            total_komisi = 0.0,
            metode_bayar = "Transfer",
            status = "Lunas",
            uangMuka = 30_000L,
            sisaKasbon = 0L,
            tanggalBayar = day2,
            syncId = "tx_sync_cross_device_1"
        )
        // DP awal Rp 10.000 pada hari 1, dilunasi Rp 20.000 via Transfer pada hari 2 (catatan menunjuk #99 lokal perangkat lama)
        val crossDeviceLog = KasbonLog(
            id = 88,
            id_pelanggan = cust.id,
            tanggal = day2,
            jumlah_bayar = 20_000.0,
            sisa_kasbon_sebelum = 20_000.0,
            sisa_kasbon_sesudah = 0.0,
            metode_bayar = "Transfer",
            catatan = "Pelunasan Kasbon (Transfer) • Nota #99",
            transaksiSyncIds = "tx_sync_cross_device_1:20000"
        )

        val monthSummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(tx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(crossDeviceLog),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )
        assertEquals(10_000.0, monthSummary.penjualanTunaiLangsung, 0.01)
        assertEquals(20_000.0, monthSummary.pelunasanKasbonPeriode, 0.01)
        assertEquals(30_000.0, monthSummary.totalKasMasuk, 0.01)

        // Jika nota tersebut soft-deleted di perangkat B (id tetap berbeda), log ikut tersaring via transaksiSyncIds
        val deletedTx = tx.copy(status = KaryawanScopeHelper.STATUS_DIHAPUS, isDeleted = true)
        val deletedSummary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = listOf(TransaksiDetail(deletedTx, cust, null, prod)),
            allPengeluaran = emptyList(),
            allKasbonLogs = listOf(crossDeviceLog),
            allPelanggan = listOf(cust),
            startTime = epochMillis(2026, 11, 1, 0),
            endTime = epochMillis(2026, 11, 30, 23),
            zoneId = zoneId
        )
        assertEquals(0.0, deletedSummary.pelunasanKasbonPeriode, 0.01)
        assertTrue(deletedSummary.filteredKasbonLogs.isEmpty())

        // Single source of truth resolveEffectiveCustomerKasbon
        val staleProfileCust = cust.copy(sisa_kasbon = 0.0)
        val unpaidDetail = TransaksiDetail(
            tx.copy(status = "Kasbon", sisaKasbon = 15_000L, uangMuka = 15_000L, tanggalBayar = null),
            staleProfileCust, null, prod
        )
        assertEquals(
            15_000.0,
            com.example.util.KasbonReconcileHelper.resolveEffectiveCustomerKasbon(
                staleProfileCust,
                listOf(unpaidDetail)
            ),
            0.01
        )
        val settledDetail = TransaksiDetail(tx, staleProfileCust.copy(sisa_kasbon = 20_000.0), null, prod)
        assertEquals(
            0.0,
            com.example.util.KasbonReconcileHelper.resolveEffectiveCustomerKasbon(
                staleProfileCust.copy(sisa_kasbon = 20_000.0),
                listOf(settledDetail)
            ),
            0.01
        )
    }

    @Test
    fun `buildSevenDayDashboardTrend compares 7 completed days against previous 7 completed days without morning drop`() {
        val todayMorning = epochMillis(2026, 11, 30, 9) // 30 Nov 2026 09:00, hari ini masih 0 nota
        val cust = sampleCustomer(id = 1, nama = "Depot Pelanggan", sisa = 0.0)
        val prod = sampleProduk(harga = 10_000.0)

        // Penjualan identik Rp 100.000/hari selama 14 hari penuh sebelum hari ini (16 Nov .. 29 Nov)
        val txs = (1..14).map { daysAgo ->
            val txDate = epochMillis(2026, 11, 30 - daysAgo, 12)
            val tx = Transaksi(
                id = 500 + daysAgo,
                tanggal = txDate,
                id_pelanggan = cust.id,
                id_kurir = null,
                id_produk = prod.id,
                jumlah = 10,
                harga_satuan = 10_000.0,
                total_harga = 100_000.0,
                total_komisi = 0.0,
                metode_bayar = "Cash",
                status = "Lunas",
                uangMuka = 100_000L,
                sisaKasbon = 0L,
                tanggalBayar = txDate,
                syncId = "tx_7d_flat_$daysAgo"
            )
            TransaksiDetail(tx, cust, null, prod)
        }

        val trend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
            allTransaksi = txs,
            allKasbonLogs = emptyList(),
            nowMillis = todayMorning,
            zoneId = zoneId
        )

        // Grafik tetap menampilkan 7 hari (H-6 s.d. Hari Ini = 6 hari x 100rb + hari ini 0 = 600rb)
        assertEquals(7, trend.points.size)
        assertTrue(trend.points.last().isToday)
        assertEquals(0.0, trend.points.last().kasMasuk, 0.01)
        assertEquals(600_000.0, trend.totalKasMasuk7d, 0.01)

        // Pill tren membandingkan 7 hari lengkap (700rb) vs 7 hari lengkap sebelumnya (700rb) -> 0.0% (Stabil)
        assertEquals(700_000.0, trend.previous7dKasMasuk, 0.01)
        assertEquals(0.0, trend.deltaPercent ?: -999.0, 0.01)
    }
}
