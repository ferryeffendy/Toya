package com.example

import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.KasbonLogDetail
import com.example.util.LaporanAnalyticsHelper
import com.example.util.LaporanDetailFilterHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.LaporanPeriodCompareKind
import com.example.util.LaporanTxStatusFilter
import com.example.viewmodel.LaporanPeriode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class LaporanAnalyticsHelperUnitTest {

    private val zoneId = ZoneId.of("Asia/Jakarta")

    private fun epochMillis(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun endOfDayMillis(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day)
            .atTime(LocalTime.of(23, 59, 59, 999_000_000))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun startOfDayMillis(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun `previous period comparison computes daily profit delta and percent accurately`() {
        val cust = Pelanggan(id = 1, nama = "Ibu Sari", alamat = "Desa Sukamaju")
        val prod = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)

        // Kemarin (15 Nov): Omzet/Kas 100.000 - Pengeluaran 20.000 = Laba 80.000
        val txPrev = Transaksi(
            id = 1,
            tanggal = epochMillis(2026, 11, 15, 11),
            id_pelanggan = cust.id,
            id_kurir = null,
            id_produk = prod.id,
            jumlah = 20,
            harga_satuan = 5000.0,
            total_harga = 100_000.0,
            total_komisi = 0.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 100_000L,
            sisaKasbon = 0L
        )
        val expPrev = Pengeluaran(
            id = 1,
            tanggal = epochMillis(2026, 11, 15, 12),
            nama_item = "Listrik",
            kategori = "Listrik & Air",
            nominal = 20_000.0
        )

        // Hari Ini (16 Nov): Kas 120.000 - Pengeluaran 20.000 = Laba 100.000 (+20.000 / +25%)
        val txCurr = Transaksi(
            id = 2,
            tanggal = epochMillis(2026, 11, 16, 11),
            id_pelanggan = cust.id,
            id_kurir = null,
            id_produk = prod.id,
            jumlah = 24,
            harga_satuan = 5000.0,
            total_harga = 120_000.0,
            total_komisi = 0.0,
            metode_bayar = "Cash",
            status = "Lunas",
            uangMuka = 120_000L,
            sisaKasbon = 0L
        )
        val expCurr = Pengeluaran(
            id = 2,
            tanggal = epochMillis(2026, 11, 16, 12),
            nama_item = "Tisu",
            kategori = "Tisu & Segel Galon",
            nominal = 20_000.0
        )

        val allTx = listOf(TransaksiDetail(txPrev, cust, null, prod), TransaksiDetail(txCurr, cust, null, prod))
        val allExp = listOf(expPrev, expCurr)
        val start = startOfDayMillis(2026, 11, 16)
        val end = endOfDayMillis(2026, 11, 16)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allTx,
            allPengeluaran = allExp,
            allKasbonLogs = emptyList(),
            allPelanggan = listOf(cust),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )

        val comp = LaporanAnalyticsHelper.calculatePreviousPeriodComparison(
            allTransaksi = allTx,
            allPengeluaran = allExp,
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            periode = LaporanPeriode.HARI_INI,
            isCustomDateRange = false,
            currentSummary = summary,
            nowMillis = end,
            zoneId = zoneId
        )

        assertEquals(LaporanPeriodCompareKind.YESTERDAY, comp.kind)
        assertTrue(comp.hasPreviousActivity)
        assertEquals(80_000.0, comp.previousNetProfit, 0.01)
        assertEquals(20_000.0, comp.deltaNetProfit, 0.01)
        assertEquals(25.0, comp.deltaPercent ?: -1.0, 0.01)
        assertEquals(1, comp.periodDayCount)
        assertEquals(24.0, comp.dailyAvgGalon, 0.01)
    }

    @Test
    fun `previous period comparison omits percentage when prior net profit is zero or negative`() {
        val cust = Pelanggan(id = 1, nama = "Pak Budi")
        val prod = Produk(id = 1, nama_produk = "Galon RO", harga = 5000.0)

        // Kemarin rugi: masuk 10.000, keluar 30.000 -> laba -20.000
        val txPrev = Transaksi(
            id = 1, tanggal = epochMillis(2026, 11, 15, 9), id_pelanggan = 1, id_kurir = null, id_produk = 1,
            jumlah = 2, harga_satuan = 5000.0, total_harga = 10_000.0, total_komisi = 0.0,
            metode_bayar = "Cash", status = "Lunas", uangMuka = 10_000L, sisaKasbon = 0L
        )
        val expPrev = Pengeluaran(
            id = 1, tanggal = epochMillis(2026, 11, 15, 10), nama_item = "Membran", kategori = "Filter & Membran", nominal = 30_000.0
        )
        // Hari ini untung +50.000 -> delta = +70.000, deltaPercent = null
        val txCurr = Transaksi(
            id = 2, tanggal = epochMillis(2026, 11, 16, 9), id_pelanggan = 1, id_kurir = null, id_produk = 1,
            jumlah = 10, harga_satuan = 5000.0, total_harga = 50_000.0, total_komisi = 0.0,
            metode_bayar = "Cash", status = "Lunas", uangMuka = 50_000L, sisaKasbon = 0L
        )

        val allTx = listOf(TransaksiDetail(txPrev, cust, null, prod), TransaksiDetail(txCurr, cust, null, prod))
        val allExp = listOf(expPrev)
        val start = startOfDayMillis(2026, 11, 16)
        val end = endOfDayMillis(2026, 11, 16)

        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allTx,
            allPengeluaran = allExp,
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )

        val comp = LaporanAnalyticsHelper.calculatePreviousPeriodComparison(
            allTransaksi = allTx,
            allPengeluaran = allExp,
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            periode = LaporanPeriode.HARI_INI,
            isCustomDateRange = false,
            currentSummary = summary,
            nowMillis = end,
            zoneId = zoneId
        )

        assertTrue(comp.hasPreviousActivity)
        assertEquals(-20_000.0, comp.previousNetProfit, 0.01)
        assertEquals(70_000.0, comp.deltaNetProfit, 0.01)
        assertNull(comp.deltaPercent)
    }

    @Test
    fun `custom range comparison computes matching span and multi-day daily averages`() {
        val cust = Pelanggan(id = 1, nama = "Warung Maju")
        val prod = Produk(id = 1, nama_produk = "Galon Mineral", harga = 6000.0)

        // Custom range: 11 Nov - 14 Nov (4 hari), total 40 galon, kas masuk Rp 240.000 -> avg 10 galon/hari, Rp 60.000/hari
        val tx1 = Transaksi(
            id = 1, tanggal = epochMillis(2026, 11, 11, 10), id_pelanggan = 1, id_kurir = null, id_produk = 1,
            jumlah = 20, harga_satuan = 6000.0, total_harga = 120_000.0, total_komisi = 0.0,
            metode_bayar = "Transfer", status = "Lunas", uangMuka = 120_000L, sisaKasbon = 0L
        )
        val tx2 = Transaksi(
            id = 2, tanggal = epochMillis(2026, 11, 14, 15), id_pelanggan = 1, id_kurir = null, id_produk = 1,
            jumlah = 20, harga_satuan = 6000.0, total_harga = 120_000.0, total_komisi = 0.0,
            metode_bayar = "Cash", status = "Lunas", uangMuka = 120_000L, sisaKasbon = 0L
        )

        val start = startOfDayMillis(2026, 11, 11)
        val end = endOfDayMillis(2026, 11, 14)
        val allTx = listOf(TransaksiDetail(tx1, cust, null, prod), TransaksiDetail(tx2, cust, null, prod))
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = allTx,
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )

        val comp = LaporanAnalyticsHelper.calculatePreviousPeriodComparison(
            allTransaksi = allTx,
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            periode = LaporanPeriode.BULAN_INI,
            isCustomDateRange = true,
            currentSummary = summary,
            nowMillis = end,
            zoneId = zoneId
        )

        assertEquals(LaporanPeriodCompareKind.PREVIOUS_RANGE, comp.kind)
        assertEquals(4, comp.periodDayCount)
        assertEquals(10.0, comp.dailyAvgGalon, 0.01)
        assertEquals(60_000.0, comp.dailyAvgKasMasuk, 0.01)
        assertFalse(comp.hasPreviousActivity)
    }

    @Test
    fun `buildShareableReportText formats depot name totals delta and top products`() {
        val cust = Pelanggan(id = 1, nama = "Ani")
        val prod = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)
        val tx = Transaksi(
            id = 1, tanggal = epochMillis(2026, 11, 16, 10), id_pelanggan = 1, id_kurir = null, id_produk = 1,
            jumlah = 10, harga_satuan = 6000.0, total_harga = 60_000.0, total_komisi = 5000.0,
            metode_bayar = "Cash", status = "Lunas", uangMuka = 60_000L, sisaKasbon = 0L
        )
        val start = startOfDayMillis(2026, 11, 16)
        val end = endOfDayMillis(2026, 11, 16)
        val details = listOf(TransaksiDetail(tx, cust, null, prod))
        val summary = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = details,
            allPengeluaran = emptyList(),
            allKasbonLogs = emptyList(),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )
        val text = LaporanAnalyticsHelper.buildShareableReportText(
            summary = summary,
            periodRangeLabel = "16 Nov 2026",
            depotName = "Depot Tirta Jaya",
            prevComparison = null
        )

        assertTrue(text.contains("*LAPORAN KEUANGAN — Depot Tirta Jaya*"))
        assertTrue(text.contains("Periode: 16 Nov 2026"))
        assertTrue(text.contains("Volume Terjual: 10 Galon"))
        assertTrue(text.contains("Galon RO 19L"))
        assertTrue(text.contains("Laba Bersih"))
    }

    @Test
    fun `detail filter helper filters transactions by status and search query including normalized desa and kurir`() {
        val c1 = Pelanggan(id = 1, nama = "Bu Siti", alamat = "Jl. Raya Sukamaju No. 4")
        val c2 = Pelanggan(id = 2, nama = "Pak Eko", alamat = "Desa Karanganyar")
        val k1 = Kurir(id = 1, nama = "Andi")
        val p1 = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 5000.0)
        val p2 = Produk(id = 2, nama_produk = "Galon Mineral 19L", harga = 6000.0)

        val lunas = TransaksiDetail(
            Transaksi(1, 1000L, 1, 1, 1, 5, 5000.0, 25_000.0, 5000.0, "Cash", "Lunas", 25_000L, 0L),
            c1, k1, p1
        )
        val dp = TransaksiDetail(
            Transaksi(2, 2000L, 2, null, 2, 4, 6000.0, 24_000.0, 0.0, "Bayar Sebagian", "Kasbon", 10_000L, 14_000L),
            c2, null, p2
        )
        val kasbonPenuh = TransaksiDetail(
            Transaksi(3, 3000L, 1, 1, 2, 2, 6000.0, 12_000.0, 2000.0, "Kasbon", "Kasbon", 0L, 12_000L),
            c1, k1, p2
        )
        val all = listOf(lunas, dp, kasbonPenuh)

        val onlyDp = LaporanDetailFilterHelper.filterTransaksiDetails(all, LaporanTxStatusFilter.DP, "")
        assertEquals(1, onlyDp.items.size)
        assertEquals(2, onlyDp.items.first().transaksi.id)
        assertEquals(4, onlyDp.totalGalon)
        assertEquals(24_000.0, onlyDp.totalOmzet, 0.01)

        val onlyFullKasbon = LaporanDetailFilterHelper.filterTransaksiDetails(all, LaporanTxStatusFilter.KASBON, "")
        assertEquals(1, onlyFullKasbon.items.size)
        assertEquals(3, onlyFullKasbon.items.first().transaksi.id)

        val byDesa = LaporanDetailFilterHelper.filterTransaksiDetails(all, LaporanTxStatusFilter.SEMUA, "Sukamaju")
        assertEquals(2, byDesa.items.size)
        assertEquals(7, byDesa.totalGalon)
        assertEquals(37_000.0, byDesa.totalOmzet, 0.01)

        val byProduk = LaporanDetailFilterHelper.filterTransaksiDetails(all, LaporanTxStatusFilter.SEMUA, "Mineral")
        assertEquals(2, byProduk.items.size)
        assertEquals(6, byProduk.totalGalon)

        val byAmbilSendiri = LaporanDetailFilterHelper.filterTransaksiDetails(all, LaporanTxStatusFilter.SEMUA, "Ambil Sendiri")
        assertEquals(1, byAmbilSendiri.items.size)
        assertEquals(2, byAmbilSendiri.items.first().transaksi.id)
    }

    @Test
    fun `detail filter helper filters kasbon logs and pengeluaran with category and calculates subtotals`() {
        val log1 = KasbonLogDetail(
            KasbonLog(1, 1, 1000L, 25_000.0, 25_000.0, 0.0, "Transfer", "Pelunasan BCA"),
            "Toko Berkah"
        )
        val log2 = KasbonLogDetail(
            KasbonLog(2, 2, 2000L, 15_000.0, 30_000.0, 15_000.0, "Cash", "Cicil tunai"),
            "Bu Ani"
        )
        val filteredLogs = LaporanDetailFilterHelper.filterKasbonLogs(listOf(log1, log2), "bca")
        assertEquals(1, filteredLogs.items.size)
        assertEquals(25_000.0, filteredLogs.totalAmount, 0.01)

        val exp1 = Pengeluaran(1, 1000L, "Token Listrik", "Listrik & Air", 100_000.0)
        val exp2 = Pengeluaran(2, 2000L, "Bensin Motor", "Bensin & Transport", 35_000.0)
        val exp3 = Pengeluaran(3, 3000L, "Air PDAM", "Bahan Baku", 50_000.0) // alias Listrik & Air

        val filteredExp = LaporanDetailFilterHelper.filterPengeluaran(
            items = listOf(exp1, exp2, exp3),
            selectedCategory = "Listrik & Air",
            query = ""
        )
        assertEquals(2, filteredExp.items.size)
        assertEquals(150_000.0, filteredExp.totalAmount, 0.01)
        assertTrue(filteredExp.availableCategories.contains("Listrik & Air"))
        assertTrue(filteredExp.availableCategories.contains("Bensin & Transport"))

        val searchedExp = LaporanDetailFilterHelper.filterPengeluaran(
            items = listOf(exp1, exp2, exp3),
            selectedCategory = "Semua",
            query = "Bensin"
        )
        assertEquals(1, searchedExp.items.size)
        assertEquals(35_000.0, searchedExp.totalAmount, 0.01)
    }
}
