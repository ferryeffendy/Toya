package com.example

import com.example.data.entity.DepotProfile
import com.example.data.entity.PerawatanLog
import com.example.util.DepotHealthLevel
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.PerawatanScheduleStats
import com.example.util.TdsTrendDirection
import com.example.util.TdsWaterQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PerawatanAnalyticsEngineUnitTest {

    private val jakartaZone = ZoneId.of("Asia/Jakarta")

    private fun epochOf(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day)
            .atStartOfDay(jakartaZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun `extractTdsPoint parses structured RO calculator note and manual note while ignoring unrelated CIP note`() {
        val structuredLog = PerawatanLog(
            id = 1,
            perawatanSyncId = "default_perawatan_cek_tds",
            namaPerawatan = "Cek Membran RO",
            tanggalSelesai = epochOf(2026, 6, 10),
            biaya = 0.0,
            catatan = "Status Membran: SEHAT. Rejeksi TDS: 96,5% (Baku 320,0 ppm -> Jadi 11,2 ppm). Penurunan Flow: 8,2%.",
            syncId = "log_ro_1"
        )
        val parsedStructured = PerawatanAnalyticsEngine.extractTdsPoint(structuredLog)
        assertNotNull(parsedStructured)
        assertEquals(11.2, parsedStructured!!.tdsJadiPpm, 0.01)
        assertEquals(320.0, parsedStructured.tdsBakuPpm ?: 0.0, 0.01)
        assertEquals(96.5, parsedStructured.rejectionPercent ?: 0.0, 0.01)
        assertEquals(8.2, parsedStructured.flowDropPercent ?: 0.0, 0.01)
        assertEquals(TdsWaterQuality.LAYAK, parsedStructured.quality)

        val manualLog = PerawatanLog(
            id = 2,
            perawatanSyncId = "default_perawatan_cek_tds",
            namaPerawatan = "Cek TDS",
            tanggalSelesai = epochOf(2026, 6, 12),
            biaya = 0.0,
            catatan = "TDS turun ke 8,5 ppm setelah ganti sedimen",
            syncId = "log_manual_1"
        )
        val parsedManual = PerawatanAnalyticsEngine.extractTdsPoint(manualLog)
        assertNotNull(parsedManual)
        assertEquals(8.5, parsedManual!!.tdsJadiPpm, 0.01)
        assertNull(parsedManual.tdsBakuPpm)
        assertEquals(TdsWaterQuality.MURNI, parsedManual.quality)

        val cipLogWithoutTds = PerawatanLog(
            id = 3,
            perawatanSyncId = "default_perawatan_membran_ro",
            namaPerawatan = "Cuci CIP Membran",
            tanggalSelesai = epochOf(2026, 6, 13),
            biaya = 45000.0,
            catatan = "Asam Sitrat 2% (400 g dalam 20 L air), sirkulasi 45 menit",
            syncId = "log_cip_1"
        )
        assertNull(PerawatanAnalyticsEngine.extractTdsPoint(cipLogWithoutTds))
    }

    @Test
    fun `buildTdsTrend orders chronologically, caps maxPoints, and evaluates direction accurately`() {
        val logs = listOf(
            PerawatanLog(
                id = 3,
                namaPerawatan = "Cek TDS",
                tanggalSelesai = epochOf(2026, 6, 15),
                catatan = "TDS 18 ppm",
                syncId = "l3"
            ),
            PerawatanLog(
                id = 1,
                namaPerawatan = "Cek TDS",
                tanggalSelesai = epochOf(2026, 6, 1),
                catatan = "TDS 9 ppm",
                syncId = "l1"
            ),
            PerawatanLog(
                id = 2,
                namaPerawatan = "Cek TDS",
                tanggalSelesai = epochOf(2026, 6, 8),
                catatan = "TDS 10 ppm",
                syncId = "l2"
            )
        )

        val trendAll = PerawatanAnalyticsEngine.buildTdsTrend(logs, maxPoints = 12)
        assertEquals(listOf("l1", "l2", "l3"), trendAll.map { it.logSyncId })
        assertEquals(TdsTrendDirection.MENINGKAT, PerawatanAnalyticsEngine.evaluateTdsTrendDirection(trendAll))

        val capped = PerawatanAnalyticsEngine.buildTdsTrend(logs, maxPoints = 2)
        assertEquals(listOf("l2", "l3"), capped.map { it.logSyncId })

        val improving = PerawatanAnalyticsEngine.buildTdsTrend(
            listOf(
                PerawatanLog(id = 10, namaPerawatan = "Cek TDS", tanggalSelesai = epochOf(2026, 6, 1), catatan = "TDS 22 ppm", syncId = "a"),
                PerawatanLog(id = 11, namaPerawatan = "Cek TDS", tanggalSelesai = epochOf(2026, 6, 8), catatan = "TDS 8 ppm", syncId = "b")
            )
        )
        assertEquals(TdsTrendDirection.MEMBAIK, PerawatanAnalyticsEngine.evaluateTdsTrendDirection(improving))

        val stable = PerawatanAnalyticsEngine.buildTdsTrend(
            listOf(
                PerawatanLog(id = 12, namaPerawatan = "Cek TDS", tanggalSelesai = epochOf(2026, 6, 1), catatan = "TDS 9,5 ppm", syncId = "c"),
                PerawatanLog(id = 13, namaPerawatan = "Cek TDS", tanggalSelesai = epochOf(2026, 6, 8), catatan = "TDS 10,0 ppm", syncId = "d")
            )
        )
        assertEquals(TdsTrendDirection.STABIL, PerawatanAnalyticsEngine.evaluateTdsTrendDirection(stable))

        assertEquals(
            TdsTrendDirection.BELUM_CUKUP_DATA,
            PerawatanAnalyticsEngine.evaluateTdsTrendDirection(stable.take(1))
        )
    }

    @Test
    fun `buildMonthlyCostTrend crosses year boundary and buildComponentCostBreakdown ranks paid items`() {
        val now = epochOf(2026, 2, 18)
        val logs = listOf(
            PerawatanLog(id = 1, namaPerawatan = "Membran RO", tanggalSelesai = epochOf(2025, 11, 5), biaya = 300000.0, syncId = "m1"),
            PerawatanLog(id = 2, namaPerawatan = "Filter Sedimen", tanggalSelesai = epochOf(2026, 1, 10), biaya = 50000.0, syncId = "m2"),
            PerawatanLog(id = 3, namaPerawatan = "Filter Sedimen", tanggalSelesai = epochOf(2026, 2, 12), biaya = 75000.0, syncId = "m3"),
            PerawatanLog(id = 4, namaPerawatan = "Cek TDS", tanggalSelesai = epochOf(2026, 2, 15), biaya = 0.0, syncId = "m4")
        )

        val monthly = PerawatanAnalyticsEngine.buildMonthlyCostTrend(logs, months = 6, nowMillis = now, zone = jakartaZone)
        assertEquals(6, monthly.size)
        assertEquals(listOf("Sep", "Okt", "Nov", "Des", "Jan", "Feb"), monthly.map { it.shortLabel })
        assertEquals(300000.0, monthly[2].totalBiaya, 0.01)
        assertEquals(50000.0, monthly[4].totalBiaya, 0.01)
        assertEquals(75000.0, monthly[5].totalBiaya, 0.01)
        assertEquals(2, monthly[5].logCount)

        val breakdown = PerawatanAnalyticsEngine.buildComponentCostBreakdown(logs, limit = 4)
        assertEquals(2, breakdown.size)
        assertEquals("Membran RO", breakdown[0].componentName)
        assertEquals(300000.0, breakdown[0].totalBiaya, 0.01)
        assertEquals("Filter Sedimen", breakdown[1].componentName)
        assertEquals(125000.0, breakdown[1].totalBiaya, 0.01)
        assertEquals(1.0f, breakdown.sumOf { it.ratio.toDouble() }.toFloat(), 0.001f)

        val components = PerawatanAnalyticsEngine.extractAvailableComponents(logs)
        assertEquals("Filter Sedimen", components.first())
        assertEquals(3, components.size)
    }

    @Test
    fun `computeDepotHealthSummary adapts sub-scores to RO, MINERAL, and BOTH depot types`() {
        val healthyStats = PerawatanScheduleStats(
            totalCount = 5,
            overdueCount = 0,
            dueTodayCount = 0,
            soonCount = 0,
            safeCount = 5,
            dueActionCount = 0,
            complianceRatio = 1f
        )
        val pureTds = PerawatanAnalyticsEngine.extractTdsPoint(
            PerawatanLog(
                id = 1,
                namaPerawatan = "Cek Membran RO",
                tanggalSelesai = epochOf(2026, 6, 10),
                catatan = "Rejeksi TDS: 97,5% (Baku 300 ppm -> Jadi 7,5 ppm)",
                syncId = "tds1"
            )
        )

        val roOnlySummary = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            depotProfile = DepotProfile(depotType = DepotProfile.TYPE_RO),
            stats = healthyStats,
            latestTdsPoint = pureTds
        )
        assertTrue(roOnlySummary.supportsRo)
        assertFalse(roOnlySummary.supportsMineral)
        assertEquals(100, roOnlySummary.score)
        assertEquals(DepotHealthLevel.PRIMA, roOnlySummary.level)
        assertNotNull(roOnlySummary.tdsScore)
        assertNull(roOnlySummary.torenScore)

        val mineralLowStock = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            depotProfile = DepotProfile(
                depotType = DepotProfile.TYPE_MINERAL,
                tankCapacityLiters = 5000.0,
                currentTankStockLiters = 400.0
            ),
            stats = healthyStats,
            latestTdsPoint = pureTds
        )
        assertFalse(mineralLowStock.supportsRo)
        assertTrue(mineralLowStock.supportsMineral)
        assertNull(mineralLowStock.tdsScore)
        assertNotNull(mineralLowStock.torenScore)
        assertTrue(mineralLowStock.isTorenLowStock)
        assertTrue(mineralLowStock.score < 100)

        val overdueStats = PerawatanScheduleStats(
            totalCount = 4,
            overdueCount = 3,
            dueTodayCount = 1,
            soonCount = 0,
            safeCount = 0,
            dueActionCount = 4,
            complianceRatio = 0f
        )
        val badTds = PerawatanAnalyticsEngine.extractTdsPoint(
            PerawatanLog(
                id = 2,
                namaPerawatan = "Cek TDS",
                tanggalSelesai = epochOf(2026, 6, 12),
                catatan = "TDS 85 ppm",
                syncId = "tds2"
            )
        )
        val bothCritical = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            depotProfile = DepotProfile(
                depotType = DepotProfile.TYPE_BOTH,
                tankCapacityLiters = 5000.0,
                currentTankStockLiters = 300.0
            ),
            stats = overdueStats,
            latestTdsPoint = badTds
        )
        assertEquals(DepotHealthLevel.SEGERA_CEK, bothCritical.level)
        assertTrue(bothCritical.score < 55)
    }
}
