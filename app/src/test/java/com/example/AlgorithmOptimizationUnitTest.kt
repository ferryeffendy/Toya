package com.example

import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.AiBusinessSummaryBuilder
import com.example.util.AiPelangganRecord
import com.example.util.AiProdukRecord
import com.example.util.AiTransaksiRecord
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderStatus
import com.example.util.CrmPasifSegment
import com.example.util.FormatUtils
import com.example.util.KasbonReconcileHelper
import com.example.util.KomisiCalculator
import com.example.util.LaporanFinanceCalculator
import com.example.util.PelangganAuditHelper
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.PerawatanScheduleStats
import com.example.util.RoDiagnosisCause
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneStatus
import com.example.util.SearchMatcher
import com.example.util.SyncBatchHelper
import com.example.util.SyncCollections
import com.example.util.SyncConflictResolver
import com.example.util.SyncableEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pengujian unit regresi dan edge-case untuk seluruh optimalisasi algoritma inti TOYA:
 * - Adaptive WMA CRM (konsolidasi split-order harian, WMA volume galon, penyesuaian rasio volume order terakhir, bonus stabilitas)
 * - Sync batch priority (UPSERT parent->child, DELETE child->parent, tie-break deterministik, jitter backoff, clock-skew guard)
 * - Keuangan, kasbon epsilon, dua-pointer alokasi DP, proyeksi ringan, dan guard NaN/Infinity
 * - SearchMatcher (jalur cepat ASCII vs diakritik, rolling 3-row Damerau-Levenshtein)
 * - Depot RO (RoMembraneCalculator O(1) preset & guard Infinity, CipDosageCalculator, PerawatanAnalyticsEngine, AI RO-focused prompt)
 */
class AlgorithmOptimizationUnitTest {

    private val zoneId = ZoneId.of("Asia/Jakarta")
    private val kurir = Kurir(id = 1, nama = "Kurir RO", komisi_per_galon = 1000.0)
    private val produk = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6000.0)

    private fun epochMillis(date: LocalDate, hour: Int = 10): Long =
        date.atTime(hour, 0).atZone(zoneId).toInstant().toEpochMilli()

    private fun cust(id: Int, nama: String, kasbon: Double = 0.0) = Pelanggan(
        id = id,
        nama = nama,
        alamat = "Jl. Merdeka No. $id",
        no_hp = "0812345678$id",
        sisa_kasbon = kasbon
    )

    private fun txDetail(
        txId: Int,
        pelanggan: Pelanggan,
        date: LocalDate,
        hour: Int = 10,
        jumlah: Int = 2,
        hargaSatuan: Double = 6000.0,
        status: String = "Lunas",
        uangMuka: Long = 0L,
        sisaKasbon: Long = 0L,
        metodeBayar: String = "Tunai"
    ): TransaksiDetail {
        val tx = Transaksi(
            id = txId,
            tanggal = epochMillis(date, hour),
            id_pelanggan = pelanggan.id,
            id_kurir = kurir.id,
            id_produk = produk.id,
            jumlah = jumlah,
            harga_satuan = hargaSatuan,
            total_harga = jumlah * hargaSatuan,
            total_komisi = jumlah * 1000.0,
            metode_bayar = metodeBayar,
            status = status,
            uangMuka = uangMuka,
            sisaKasbon = sisaKasbon
        )
        return TransaksiDetail(tx, pelanggan, kurir, produk)
    }

    // --- 1. CRM Adaptive Weighted Moving Average (WMA) ---

    @Test
    fun `crm adaptive WMA consolidates same-day split orders and weights recent gallon volume higher`() {
        val c = cust(1, "Warung Maju")
        val today = LocalDate.of(2026, 11, 20)
        // Hari 1 & 2 lama: masing-masing 1 galon; Hari 3, 4, 5 terbaru: split order pagi 2 + sore 3 = 5 galon/hari
        val txs = listOf(
            txDetail(1, c, LocalDate.of(2026, 11, 1), hour = 9, jumlah = 1),
            txDetail(2, c, LocalDate.of(2026, 11, 5), hour = 9, jumlah = 1),
            txDetail(3, c, LocalDate.of(2026, 11, 9), hour = 8, jumlah = 2),
            txDetail(4, c, LocalDate.of(2026, 11, 9), hour = 16, jumlah = 3),
            txDetail(5, c, LocalDate.of(2026, 11, 13), hour = 8, jumlah = 2),
            txDetail(6, c, LocalDate.of(2026, 11, 13), hour = 17, jumlah = 3),
            txDetail(7, c, LocalDate.of(2026, 11, 17), hour = 9, jumlah = 5)
        )

        val pred = FormatUtils.calculateCrmPredictionForCustomer(txs, today = today, zone = zoneId)
        assertEquals(5, pred.distinctOrderDays)
        assertEquals(4, pred.averageIntervalDays)
        // WMA galon harian: (1*1 + 1*2 + 5*3 + 5*4 + 5*5) / 15 = 63 / 15 = 4.2 -> 4 galon (jauh lebih akurat daripada rata-rata transaksi 17/7 = 2)
        assertEquals(4, pred.avgGallonsPerOrder)
    }

    @Test
    fun `crm adaptive WMA scales next expected date proportionally when latest order volume doubles or halves`() {
        val c = cust(2, "Kantor Besar")
        val today = LocalDate.of(2026, 11, 20)
        // Rutin 4 hari sekali, biasa beli 2 galon; order terakhir beli 6 galon (borong stok)
        val doubleOrderTxs = listOf(
            txDetail(1, c, LocalDate.of(2026, 11, 4), jumlah = 2),
            txDetail(2, c, LocalDate.of(2026, 11, 8), jumlah = 2),
            txDetail(3, c, LocalDate.of(2026, 11, 12), jumlah = 2),
            txDetail(4, c, LocalDate.of(2026, 11, 16), jumlah = 6)
        )
        val predBig = FormatUtils.calculateCrmPredictionForCustomer(doubleOrderTxs, today = today, zone = zoneId)
        // Siklus dasar tetap 4 hari, tetapi karena terakhir beli 6 galon (vs WMA 3.6 -> ratio ~1.67x), prediksi mundur > 4 hari
        assertEquals(4, predBig.averageIntervalDays)
        assertTrue("Prediksi setelah borong harus mundur (> hari ini Nov 20)", (predBig.daysUntilExpected ?: 0) > 0)
        assertEquals(CrmOrderStatus.ACTIVE, predBig.status)

        // Sebaliknya: rutin 6 hari sekali 4 galon, terakhir cuma beli 1 galon (darurat) -> jadwal maju ~0.5x = 3 hari
        val halfOrderTxs = listOf(
            txDetail(5, c, LocalDate.of(2026, 11, 1), jumlah = 4),
            txDetail(6, c, LocalDate.of(2026, 11, 7), jumlah = 4),
            txDetail(7, c, LocalDate.of(2026, 11, 13), jumlah = 4),
            txDetail(8, c, LocalDate.of(2026, 11, 19), jumlah = 1)
        )
        val predSmall = FormatUtils.calculateCrmPredictionForCustomer(halfOrderTxs, today = today, zone = zoneId)
        assertEquals(6, predSmall.averageIntervalDays)
        // Nov 19 + 3 = Nov 22 -> 2 hari dari Nov 20 (bukan 5 hari)
        assertTrue("Prediksi setelah order kecil harus lebih cepat dari siklus normal", (predSmall.daysUntilExpected ?: 99) <= 3)
    }

    @Test
    fun `crm stability bonus prioritizes consistent customer over erratic customer with same overdue state`() {
        val stableCust = cust(1, "Stabil")
        val erraticCust = cust(2, "Acak")
        val today = LocalDate.of(2026, 11, 20)

        // Sama-sama rata-rata interval ~5 hari, sama-sama 2 galon, sama-sama terakhir 6 hari lalu (overdue 1 hari)
        val stablePred = FormatUtils.calculateCrmPredictionForCustomer(
            listOf(
                txDetail(1, stableCust, LocalDate.of(2026, 10, 30), jumlah = 2),
                txDetail(2, stableCust, LocalDate.of(2026, 11, 4), jumlah = 2),  // +5
                txDetail(3, stableCust, LocalDate.of(2026, 11, 9), jumlah = 2),  // +5
                txDetail(4, stableCust, LocalDate.of(2026, 11, 14), jumlah = 2)  // +5 -> due Nov 19
            ),
            today = today,
            zone = zoneId
        )
        val erraticPred = FormatUtils.calculateCrmPredictionForCustomer(
            listOf(
                txDetail(5, erraticCust, LocalDate.of(2026, 10, 27), jumlah = 2),
                txDetail(6, erraticCust, LocalDate.of(2026, 11, 7), jumlah = 2),  // +11
                txDetail(7, erraticCust, LocalDate.of(2026, 11, 9), jumlah = 2),  // +2
                txDetail(8, erraticCust, LocalDate.of(2026, 11, 14), jumlah = 2)  // +5 -> WMA 30/6=5.0, due Nov 19
            ),
            today = today,
            zone = zoneId
        )
        assertEquals(stablePred.averageIntervalDays, erraticPred.averageIntervalDays)
        assertEquals(stablePred.daysUntilExpected, erraticPred.daysUntilExpected)
        assertTrue("Pelanggan bersiklus stabil harus mendapat priorityScore lebih tinggi", stablePred.priorityScore > erraticPred.priorityScore)
    }

    @Test
    fun `passive customer short-circuit excludes active customers while keeping churn-risk customers`() {
        val today = LocalDate.of(2026, 11, 20)
        val nowMillis = epochMillis(today, 12)
        val active = cust(1, "Aktif")
        val churn = cust(2, "Churn") // siklus 3 hari, terakhir 15 hari lalu -> churn risk meski minDays=30

        val txs = listOf(
            txDetail(1, active, today.minusDays(2), jumlah = 2),
            txDetail(2, churn, today.minusDays(21), jumlah = 2),
            txDetail(3, churn, today.minusDays(18), jumlah = 2),
            txDetail(4, churn, today.minusDays(15), jumlah = 2)
        )

        val semua30 = CrmFollowUpHelper.buildPassiveCustomerEntries(
            pelangganList = listOf(active, churn),
            transaksiList = txs,
            minDays = 30L,
            segment = CrmPasifSegment.SEMUA,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        assertTrue(semua30.isEmpty())

        val churnEntries = CrmFollowUpHelper.buildPassiveCustomerEntries(
            pelangganList = listOf(active, churn),
            transaksiList = txs,
            minDays = 30L,
            segment = CrmPasifSegment.BERISIKO_CHURN,
            nowMillis = nowMillis,
            zoneId = zoneId
        )
        assertEquals(listOf(2), churnEntries.map { it.pelanggan.id })
    }

    // --- 2. Sync Batch Priority, Backoff Jitter, & Conflict Clock-Skew Guard ---

    @Test
    fun `syncBatchHelper orders UPSERT parent-before-child and DELETE child-before-parent with deterministic tie-break`() {
        val items = listOf(
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx_b", "UPSERT", 100L),
            PendingSyncEntity(SyncCollections.PELANGGAN, "pel_del", "DELETE", 100L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx_del", "DELETE", 100L),
            PendingSyncEntity(SyncCollections.PRODUK, "prod_1", "UPSERT", 100L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx_a", "UPSERT", 100L)
        )

        val sorted = SyncBatchHelper.sortByPriority(items)
        // UPSERT: produk -> transaksi (tx_a sebelum tx_b), lalu DELETE: transaksi (child) sebelum pelanggan (parent)
        assertEquals(
            listOf("prod_1", "tx_a", "tx_b", "tx_del", "pel_del"),
            sorted.map { it.syncId }
        )
    }

    @Test
    fun `syncBatchHelper computeRetryDelayMs enforces exponential backoff with bounded jitter and cap`() {
        assertEquals(1_500L, SyncBatchHelper.computeRetryDelayMs(attempt = 1) { 0L })
        assertEquals(1_750L, SyncBatchHelper.computeRetryDelayMs(attempt = 1) { 250L })
        assertEquals(3_000L, SyncBatchHelper.computeRetryDelayMs(attempt = 2) { 0L })
        assertEquals(24_000L, SyncBatchHelper.computeRetryDelayMs(attempt = 5) { 0L })
        // Jitter dibatasi ketat [0, 749ms] sehingga delay maks 24_000 + 749 = 24_749ms (<= 25_000ms)
        assertEquals(24_749L, SyncBatchHelper.computeRetryDelayMs(attempt = 10) { 10_000L })
    }

    private data class TestSyncItem(
        override val syncId: String,
        override val updatedAt: Long
    ) : SyncableEntity

    @Test
    fun `syncConflictResolver clock-skew guard clamps far-future timestamps and preserves monotonic order`() {
        val now = 1_750_000_000_000L
        val remoteFarFuture = TestSyncItem("remote_skew", now + 86_400_000L) // +24 jam di masa depan (clock skew)
        val localAtCap = TestSyncItem("local_valid", now + 60_000L)          // tepat pada batas toleransi 1 menit
        val localOld = TestSyncItem("local_old", now - 10_000L)              // 10 detik lalu (valid)
        val remoteFresh = TestSyncItem("remote_fresh", now + 30_000L)        // +30 detik (dalam toleransi)

        // Remote berjam +24 jam dijepit ke batas maxFutureSkewMs (now + 60s); seri mempertahankan lokal
        val winnerSkew = SyncConflictResolver.resolveWithClockSkewGuard(
            local = localAtCap,
            remote = remoteFarFuture,
            nowMs = now,
            maxFutureSkewMs = 60_000L
        )
        assertEquals("local_valid", winnerSkew.syncId)

        // Remote sah dalam toleransi tetap mengalahkan lokal yang lebih lama
        val winnerValidRemote = SyncConflictResolver.resolveWithClockSkewGuard(
            local = localOld,
            remote = remoteFresh,
            nowMs = now,
            maxFutureSkewMs = 60_000L
        )
        assertEquals("remote_fresh", winnerValidRemote.syncId)

        assertEquals(now + 1L, SyncConflictResolver.nextMonotonicTimestamp(previousUpdatedAt = now, nowMs = now - 5_000L))
        assertEquals(now, SyncConflictResolver.nextMonotonicTimestamp(previousUpdatedAt = now - 1_000L, nowMs = now))
    }

    // --- 3. Finance, Kasbon Epsilon, Two-Pointer DP, & Lightweight Core Totals ---

    @Test
    fun `kasbonReconcileHelper ignores sub-rupiah floating drift and guards NaN values`() {
        val p1 = cust(1, "Drift", kasbon = 10_000.004)
        val p2 = cust(2, "NaN Debt", kasbon = Double.NaN)
        val today = LocalDate.of(2026, 11, 20)
        val txs = listOf(
            txDetail(1, p1, today, jumlah = 2, hargaSatuan = 5000.0, status = "Kasbon", sisaKasbon = 10_000L),
            txDetail(2, p2, today, jumlah = 2, hargaSatuan = 6000.0, status = "Kasbon", sisaKasbon = 12_000L)
        )

        val discrepancies = KasbonReconcileHelper.detectDiscrepancies(listOf(p1, p2), txs, emptyList())
        // p1 selisih 0.004 <= KASBON_EPSILON (0.01) -> tidak memicu penulisan DB tak perlu
        assertFalse(discrepancies.any { it.pelangganId == 1 })
        // p2 memiliki NaN -> dinetralkan aman menjadi 0.0 dan mendeteksi nota aktif Rp 12.000
        val p2Discrepancy = discrepancies.firstOrNull { it.pelangganId == 2 }
        assertNotNull(p2Discrepancy)
        assertEquals(0.0, p2Discrepancy!!.saldoTercatat, 0.001)
        assertEquals(12_000.0, p2Discrepancy.totalNotaBelumLunas, 0.001)
    }

    @Test
    fun `laporanFinanceCalculator coreTotals matches summarizePeriod and two-pointer DP handles multi-log FIFO`() {
        val c = cust(1, "MultiNota")
        val d1 = LocalDate.of(2026, 11, 1)
        val d2 = LocalDate.of(2026, 11, 5)
        val d3 = LocalDate.of(2026, 11, 10)
        val start = epochMillis(d1, 0)
        val end = epochMillis(d3, 23)

        val txs = listOf(
            // Nota 1: total 18k, DP 5k (tidak punya ref log khusus, dicatat lewat log unreferenced 5k + cicilan 13k)
            txDetail(1, c, d1, jumlah = 3, hargaSatuan = 6000.0, status = "Lunas", uangMuka = 0L, sisaKasbon = 0L),
            // Nota 2: kasbon 24k, DP 4k, sisa 20k
            txDetail(2, c, d2, jumlah = 4, hargaSatuan = 6000.0, status = "Kasbon", uangMuka = 4000L, sisaKasbon = 20_000L),
            // Nota 3: tunai 12k
            txDetail(3, c, d3, jumlah = 2, hargaSatuan = 6000.0, status = "Lunas", uangMuka = 0L, sisaKasbon = 0L)
        )
        val logs = listOf(
            KasbonLog(
                id = 1,
                id_pelanggan = 1,
                tanggal = epochMillis(d2, 10),
                jumlah_bayar = 4000.0,
                sisa_kasbon_sebelum = 24000.0,
                sisa_kasbon_sesudah = 20000.0,
                metode_bayar = "Tunai",
                catatan = "Uang Muka / DP"
            ),
            KasbonLog(
                id = 2,
                id_pelanggan = 1,
                tanggal = epochMillis(d3, 12),
                jumlah_bayar = 6000.0,
                sisa_kasbon_sebelum = 20000.0,
                sisa_kasbon_sesudah = 14000.0,
                metode_bayar = "Tunai",
                catatan = "Cicilan kasbon"
            )
        )
        val expenses = listOf(
            Pengeluaran(id = 1, tanggal = epochMillis(d2, 14), nama_item = "Listrik", kategori = "Listrik", nominal = 10_000.0)
        )

        val full = LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = txs,
            allPengeluaran = expenses,
            allKasbonLogs = logs,
            allPelanggan = listOf(c),
            startTime = start,
            endTime = end,
            zoneId = zoneId
        )
        val initialCashMap = LaporanFinanceCalculator.computeInitialCashByTxId(txs, logs)
        val core = LaporanFinanceCalculator.computePeriodCoreTotals(
            activeAllTx = txs,
            allPengeluaran = expenses,
            allKasbonLogs = logs,
            startTime = start,
            endTime = end,
            initialCashByTxId = initialCashMap
        )

        assertEquals(full.totalOmzetPenjualan, core.totalOmzet, 0.01)
        assertEquals(full.totalKasMasuk, core.totalKasMasuk, 0.01)
        assertEquals(full.totalGalon, core.totalGalon)
        assertEquals(full.labaBersih, core.labaBersih, 0.01)
        assertEquals(full.hasPeriodActivity, core.hasActivity)
    }

    @Test
    fun `komisiCalculator and formatUtils safely neutralize NaN and Infinity inputs`() {
        val weirdKurir = Kurir(id = 1, nama = "Test", komisi_per_galon = Double.NaN)
        assertEquals(0.0, KomisiCalculator.calculateTransactionCommission(weirdKurir, 5).totalKomisi, 0.001)
        assertEquals("Rp 0", FormatUtils.formatRupiah(Double.NaN))
        assertEquals("Rp 0", FormatUtils.formatRupiah(Double.POSITIVE_INFINITY))
        assertEquals("0,0%", FormatUtils.formatPercent(Double.NaN, 1))
        assertEquals("0", FormatUtils.formatNumber(Double.NEGATIVE_INFINITY))

        assertEquals("081234567890", PelangganAuditHelper.formatLocalPhoneNumber("+62 812-3456-7890"))
        assertEquals("6281234567890", PelangganAuditHelper.normalizePhoneDigits("0812-3456-7890"))
        assertNull(PelangganAuditHelper.normalizeSpecialPrice(Double.NaN))
        assertNull(PelangganAuditHelper.normalizeSpecialPrice(Double.POSITIVE_INFINITY))
    }

    // --- 4. SearchMatcher ASCII Fast-Path & Rolling 3-Row Damerau-Levenshtein ---

    @Test
    fun `searchMatcher ASCII fast-path matches diacritic normalization and rolling Damerau-Levenshtein handles transpositions`() {
        assertEquals("bp ali santoso 123", SearchMatcher.normalizeText("  Bp. Ali--Santoso, 123! "))
        assertEquals("cafe creme", SearchMatcher.normalizeText("Café Crème"))

        assertEquals(0, SearchMatcher.damerauLevenshtein("slamet", "slamet", 2))
        assertEquals(1, SearchMatcher.damerauLevenshtein("slmaet", "slamet", 2)) // transposition
        assertEquals(1, SearchMatcher.damerauLevenshtein("mawr", "mawar", 2))   // insertion
        assertEquals(2, SearchMatcher.damerauLevenshtein("slmaetx", "slamet", 2))
        assertTrue(SearchMatcher.damerauLevenshtein("abcdef", "uvwxyz", 2) > 2) // early cutoff
    }

    // --- 5. Depot RO Calculators, Analytics & RO-Focused AI Prompt ---

    @Test(expected = IllegalArgumentException::class)
    fun `roMembraneCalculator rejects PositiveInfinity tdsBaku instead of returning NaN`() {
        RoMembraneCalculator.evaluate(
            tdsBakuPpm = Double.POSITIVE_INFINITY,
            tdsJadiPpm = 5.0
        )
    }

    @Test
    fun `roMembraneCalculator O1 preset lookup and finite guards handle non-finite optional flow inputs`() {
        assertEquals("4040_ulp", RoMembraneCalculator.findPresetById("4040_ulp")?.id)
        assertEquals("4040_ulp", RoMembraneCalculator.findPresetById("4040_ulp_lp")?.id)
        assertEquals(5, RoMembraneCalculator.presetsForCategory(RoMembraneCategory.SIZE_4040).size)

        val res = RoMembraneCalculator.evaluate(
            tdsBakuPpm = 400.0,
            tdsJadiPpm = 8.0,
            gpdPerUnit = Double.POSITIVE_INFINITY,
            actualFlowLpm = Double.NaN,
            actualOperatingPsi = Double.POSITIVE_INFINITY,
            feedTempCelsius = Double.NaN
        )
        assertEquals(RoMembraneStatus.SEHAT, res.status)
        assertNull(res.flowDropPercent)
        assertFalse(res.isFlowNormalized)

        assertEquals(
            CipCleaningMode.CITRIC_ACID,
            CipDosageCalculator.recommendModeFromDiagnosis(
                status = RoMembraneStatus.KRITIS,
                cause = RoDiagnosisCause.FLOW_DEGRADED,
                flowDropPercent = Double.NaN
            )
        )
    }

    @Test
    fun `perawatanAnalyticsEngine filters out-of-window logs and guards non-finite biaya`() {
        val now = epochMillis(LocalDate.of(2026, 6, 15))
        val logs = listOf(
            // Di luar jendela 3 bulan (Jan 2025) -> harus dilewati
            PerawatanLog(id = 1, namaPerawatan = "Membran RO", tanggalSelesai = epochMillis(LocalDate.of(2025, 1, 10)), biaya = 500_000.0, syncId = "old"),
            // Biaya NaN di bulan berjalan -> aman jadi 0.0
            PerawatanLog(id = 2, namaPerawatan = "Filter", tanggalSelesai = epochMillis(LocalDate.of(2026, 6, 5)), biaya = Double.NaN, syncId = "nan"),
            // Biaya valid di bulan berjalan
            PerawatanLog(id = 3, namaPerawatan = "Filter", tanggalSelesai = epochMillis(LocalDate.of(2026, 6, 10)), biaya = 80_000.0, syncId = "ok")
        )
        val trend = PerawatanAnalyticsEngine.buildMonthlyCostTrend(logs, months = 3, nowMillis = now, zone = zoneId)
        assertEquals(3, trend.size)
        assertEquals(80_000.0, trend.last().totalBiaya, 0.01)
        assertEquals(2, trend.last().logCount)

        val health = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            depotProfile = DepotProfile(depotType = DepotProfile.TYPE_RO),
            stats = PerawatanScheduleStats(totalCount = 3, overdueCount = 0, dueTodayCount = 0, soonCount = 0, safeCount = 3, dueActionCount = 0, complianceRatio = Float.NaN),
            latestTdsPoint = null
        )
        assertTrue(health.score in 0..100)
        assertNull(health.torenScore)
    }

    @Test
    fun `aiBusinessSummaryBuilder focuses RO prompt on RO operations without toren mineral clutter`() {
        val now = 1_750_000_000_000L
        val summary = AiBusinessSummaryBuilder.buildSummary(
            transaksiList = listOf(
                AiTransaksiRecord(
                    tanggal = now - 86_400_000L,
                    jumlah = 20,
                    totalHarga = 120_000.0,
                    status = "Lunas",
                    uangMuka = 0L,
                    sisaKasbon = 0L,
                    waterType = Transaksi.WATER_TYPE_RO,
                    produkName = "Galon RO 19L",
                    isDeleted = false
                )
            ),
            pelangganList = listOf(AiPelangganRecord(sisaKasbon = 0.0, isDeleted = false)),
            produkList = listOf(AiProdukRecord(namaProduk = "Galon RO 19L", harga = 6000.0, isDeleted = false)),
            pengeluaranList = emptyList(),
            depotType = DepotProfile.TYPE_RO,
            tankCapacityLiters = 0.0,
            currentTankStockLiters = 0.0,
            nowMillis = now
        )
        val prompt = AiBusinessSummaryBuilder.buildPrompt(summary)
        assertTrue(prompt.contains("Depot RO (Reverse Osmosis)"))
        assertTrue(prompt.contains("Total galon RO terjual: 20 galon"))
        assertFalse(prompt.contains("Kondisi stok air toren:"))
        assertFalse(prompt.contains("\"STOK\""))
    }
}
