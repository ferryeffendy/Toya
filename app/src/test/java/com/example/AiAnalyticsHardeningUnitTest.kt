package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.entity.AiBusinessInsight
import com.example.data.entity.DepotProfile
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.AiBusinessSummaryBuilder
import com.example.util.AiInsightLocalCache
import com.example.util.AiReportWindow
import com.example.util.AppCheckProviderMode
import com.example.util.isAppCheckServerError
import com.example.util.isPlausibleAppCheckJwt
import com.example.util.resolveAppCheckProviderMode
import com.example.util.resolveRealDeviceProviderOrder
import com.example.util.resolveRecaptchaSiteKey
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiAnalyticsHardeningUnitTest {

    @Test
    fun appCheckProviderMode_preventsStaleDebugSecretFromBreakingPhysicalPhones() {
        // 1. Emulator AI Studio dengan intent debug token valid -> DEBUG_INTENT
        assertEquals(
            AppCheckProviderMode.DEBUG_INTENT,
            resolveAppCheckProviderMode(
                isDebugBuild = true,
                hasIntentDebugToken = true,
                hasVerifiedIntentStoredToken = false,
                hasRecaptchaSiteKey = true
            )
        )

        // 2. HP user asli memasang APK debug tanpa intent token (meski sebelumnya ada DEBUG_SECRET lama) -> RECAPTCHA
        assertEquals(
            AppCheckProviderMode.RECAPTCHA,
            resolveAppCheckProviderMode(
                isDebugBuild = true,
                hasIntentDebugToken = false,
                hasVerifiedIntentStoredToken = false,
                hasRecaptchaSiteKey = true
            )
        )

        // 3. Emulator yang sudah pernah menerima token intent terverifikasi -> DEBUG_INTENT
        assertEquals(
            AppCheckProviderMode.DEBUG_INTENT,
            resolveAppCheckProviderMode(
                isDebugBuild = true,
                hasIntentDebugToken = false,
                hasVerifiedIntentStoredToken = true,
                hasRecaptchaSiteKey = true
            )
        )

        // 4. Release build dengan siteKey -> RECAPTCHA
        assertEquals(
            AppCheckProviderMode.RECAPTCHA,
            resolveAppCheckProviderMode(
                isDebugBuild = false,
                hasIntentDebugToken = true,
                hasVerifiedIntentStoredToken = true,
                hasRecaptchaSiteKey = true
            )
        )

        // 5. Release build tanpa siteKey -> PLAY_INTEGRITY fallback
        assertEquals(
            AppCheckProviderMode.PLAY_INTEGRITY,
            resolveAppCheckProviderMode(
                isDebugBuild = false,
                hasIntentDebugToken = false,
                hasVerifiedIntentStoredToken = false,
                hasRecaptchaSiteKey = false
            )
        )

        // 6. HP fisik yang sebelumnya berhasil via PLAY_INTEGRITY -> prioritaskan PLAY_INTEGRITY
        assertEquals(
            AppCheckProviderMode.PLAY_INTEGRITY,
            resolveAppCheckProviderMode(
                isDebugBuild = true,
                hasIntentDebugToken = false,
                hasVerifiedIntentStoredToken = false,
                hasRecaptchaSiteKey = true,
                preferredRealDeviceMode = AppCheckProviderMode.PLAY_INTEGRITY
            )
        )
    }

    @Test
    fun appCheckJwtValidationAndFailoverOrder_rejectsDummyTokenAndSupportsDualProviders() {
        // Dummy token internal Firebase SDK ketika provider gagal harus ditolak
        assertFalse(isPlausibleAppCheckJwt("eyJlcnJvciI6IlVOS05PV05fRVJST1IifQ=="))
        assertFalse(isPlausibleAppCheckJwt(""))
        assertFalse(isPlausibleAppCheckJwt("short.jwt.tok"))
        assertFalse(isPlausibleAppCheckJwt("not-a-jwt-token-at-all-even-if-long-enough-1234567890"))

        // Token JWT 3-segmen valid harus lolos
        val validJwt = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwiZXhwIjoxOTAwMDAwMDAwfQ.signature_segment_payload_12345"
        assertTrue(isPlausibleAppCheckJwt(validJwt))

        // Urutan failover HP fisik selalu mencoba kedua provider produksi
        assertEquals(
            listOf(AppCheckProviderMode.RECAPTCHA, AppCheckProviderMode.PLAY_INTEGRITY),
            resolveRealDeviceProviderOrder(preferredMode = null, hasRecaptchaSiteKey = true)
        )
        assertEquals(
            listOf(AppCheckProviderMode.PLAY_INTEGRITY, AppCheckProviderMode.RECAPTCHA),
            resolveRealDeviceProviderOrder(
                preferredMode = AppCheckProviderMode.PLAY_INTEGRITY,
                hasRecaptchaSiteKey = true
            )
        )
        assertEquals(
            listOf(AppCheckProviderMode.PLAY_INTEGRITY),
            resolveRealDeviceProviderOrder(preferredMode = null, hasRecaptchaSiteKey = false)
        )

        // Deteksi error server App Check
        assertTrue(isAppCheckServerError(RuntimeException("Firebase App Check token is invalid.")))
        assertTrue(isAppCheckServerError(RuntimeException("HTTP 403 Forbidden: invalid token")))
        assertFalse(isAppCheckServerError(RuntimeException("RESOURCE_EXHAUSTED: quota exceeded")))

        // Pastikan recaptcha_site_key terbundel dengan benar di resource APK
        val context = ApplicationProvider.getApplicationContext<Context>()
        val siteKey = resolveRecaptchaSiteKey(context)
        assertTrue(siteKey.isNotBlank())
    }

    @Test
    fun buildSummaryFromEntitiesForWindow_respectsCustomRangeAndTopExpenseAndAllTime() {
        val dayMs = 86_400_000L
        val now = 1_750_000_000_000L
        val insideRange = now - dayMs
        val outsideRange = now - (20L * dayMs)

        val produk = Produk(id = 1, nama_produk = "Galon RO 19L", harga = 6_000.0)
        val pelanggan = Pelanggan(id = 1, nama = "Budi", sisa_kasbon = 12_000.0)
        val depotProfile = DepotProfile(
            depotType = DepotProfile.TYPE_RO,
            tankCapacityLiters = 5_000.0,
            currentTankStockLiters = 0.0
        )
        val txInside = TransaksiDetail(
            transaksi = Transaksi(
                id = 1,
                id_pelanggan = 1,
                id_produk = 1,
                id_kurir = null,
                jumlah = 8,
                harga_satuan = 6_000.0,
                total_harga = 48_000.0,
                total_komisi = 0.0,
                metode_bayar = "Tunai",
                status = "Lunas",
                tanggal = insideRange,
                waterType = Transaksi.WATER_TYPE_RO
            ),
            pelanggan = pelanggan,
            produk = produk,
            kurir = null
        )
        val txOutside = TransaksiDetail(
            transaksi = Transaksi(
                id = 2,
                id_pelanggan = 1,
                id_produk = 1,
                id_kurir = null,
                jumlah = 15,
                harga_satuan = 6_000.0,
                total_harga = 90_000.0,
                total_komisi = 0.0,
                metode_bayar = "Tunai",
                status = "Lunas",
                tanggal = outsideRange,
                waterType = Transaksi.WATER_TYPE_RO
            ),
            pelanggan = pelanggan,
            produk = produk,
            kurir = null
        )
        val expenses = listOf(
            Pengeluaran(id = 1, kategori = "Listrik", nominal = 18_000.0, tanggal = insideRange),
            Pengeluaran(id = 2, kategori = "Tutup Galon", nominal = 5_000.0, tanggal = insideRange),
            Pengeluaran(id = 3, kategori = "Sewa", nominal = 200_000.0, tanggal = outsideRange)
        )

        val customWindow = AiReportWindow(
            startTimeMillis = now - (5L * dayMs),
            endTimeMillis = now,
            periodLabel = "5 Hari Khusus",
            isAllTime = false
        )

        val customSummary = AiBusinessSummaryBuilder.buildSummaryFromEntitiesForWindow(
            transaksiList = listOf(txInside, txOutside),
            pelangganList = listOf(pelanggan),
            produkList = listOf(produk),
            pengeluaranList = expenses,
            kasbonLogs = emptyList(),
            perawatanItems = emptyList(),
            tangkiRefillList = emptyList(),
            depotProfile = depotProfile,
            window = customWindow,
            nowMillis = now
        )

        assertEquals("5 Hari Khusus", customSummary.periodLabel)
        assertEquals(5, customSummary.periodDays)
        assertEquals(48_000.0, customSummary.totalOmzet30d, 0.01)
        assertEquals(23_000.0, customSummary.totalPengeluaran30d, 0.01)
        assertEquals("Listrik", customSummary.topExpenseCategories.first().first)
        assertEquals(18_000.0, customSummary.topExpenseCategories.first().second, 0.01)
        assertTrue(customSummary.hasSufficientData)

        val allTimeWindow = AiReportWindow(
            startTimeMillis = 0L,
            endTimeMillis = now,
            periodLabel = "Semua waktu",
            isAllTime = true
        )
        val allTimeSummary = AiBusinessSummaryBuilder.buildSummaryFromEntitiesForWindow(
            transaksiList = listOf(txInside, txOutside),
            pelangganList = listOf(pelanggan),
            produkList = listOf(produk),
            pengeluaranList = expenses,
            kasbonLogs = emptyList(),
            perawatanItems = emptyList(),
            tangkiRefillList = emptyList(),
            depotProfile = depotProfile,
            window = allTimeWindow,
            nowMillis = now
        )
        assertEquals(138_000.0, allTimeSummary.totalOmzet30d, 0.01)
        assertFalse(allTimeSummary.hasComparisonBaseline)
    }

    @Test
    fun aiInsightLocalCache_savesLoadsAndClearsOnLogout() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = AiInsightLocalCache(context)
        cache.clearAll()

        val insight = AiBusinessInsight(
            id = "latest_owner_1",
            ownerId = "owner_1",
            depotId = "owner_1",
            periodDays = 30,
            periodLabel = "Bulanan",
            insights = listOf(
                "Laba bersih meningkat dibanding bulan lalu.",
                "Piutang macet di atas 30 hari perlu diprioritaskan.",
                "Beban listrik menjadi komponen biaya terbesar."
            ),
            stockAdvice = "Jadwalkan penagihan kasbon minggu ini dan cek efisiensi pompa RO.",
            healthStatus = AiBusinessInsight.HEALTH_WASPADA,
            priorityActionTitle = "Cek & Tagih Kasbon",
            priorityActionTarget = AiBusinessInsight.TARGET_KASBON,
            totalOmzet = 1_500_000.0,
            totalPengeluaran = 320_000.0,
            topExpenseCategory = "Listrik",
            topExpenseAmount = 180_000.0,
            labaBersih = 980_000.0,
            marginLabaPersen = 65.3,
            totalGalon = 250,
            activeCustomers = 42,
            totalPiutang = 240_000.0,
            overduePiutangOver30d = 90_000.0,
            timestamp = Timestamp(Date(1_750_000_000_000L))
        )

        cache.save("owner_1", insight, pendingCloudSync = true)
        val loaded = cache.load("owner_1")
        assertNotNull(loaded)
        val (restored, pendingSync) = loaded!!
        assertTrue(pendingSync)
        assertEquals("Bulanan", restored.effectivePeriodLabel())
        assertEquals("Listrik", restored.topExpenseCategory)
        assertEquals(180_000.0, restored.topExpenseAmount, 0.01)
        assertEquals(3, restored.insights.size)
        assertEquals(AiBusinessInsight.HEALTH_WASPADA, restored.normalizedHealthStatus())
        assertEquals(90_000.0, restored.overduePiutangOver30d, 0.01)

        // Scope lain tidak bocor
        assertNull(cache.load("owner_2"))

        // Clear saat logout / active=false
        cache.clearAll()
        assertNull(cache.load("owner_1"))
    }

    @Test
    fun buildDeterministicLocalInsight_generatesAccurateInsightsAndPriorityTargetsForRoAndMineral() {
        val healthySummary = com.example.util.AiBusinessSummary(
            totalOmzet30d = 2_400_000.0,
            totalKasMasuk30d = 2_400_000.0,
            totalGalon30d = 400,
            galonRo30d = 400,
            galonMineral30d = 0,
            totalTransaksi30d = 85,
            activeCustomerCount = 50,
            kasbonCustomerCount = 0,
            totalPiutang = 0.0,
            totalPengeluaran30d = 400_000.0,
            topProducts = listOf("Galon RO 19L" to 400),
            topExpenseCategories = listOf("Listrik" to 250_000.0),
            depotType = DepotProfile.TYPE_RO,
            tankCapacityLiters = 5_000.0,
            currentTankStockLiters = 0.0,
            periodDays = 30,
            totalBebanKeluar = 500_000.0,
            totalKomisiKurir = 100_000.0,
            labaBersih = 1_900_000.0,
            marginLabaPersen = 79.2,
            collectionRatioPercent = 100.0,
            deliveryGalonCount = 280,
            pickupGalonCount = 120,
            transactingCustomerCount = 42,
            hasSufficientData = true,
            periodLabel = "Bulanan"
        )

        val healthyParsed = AiBusinessSummaryBuilder.buildDeterministicLocalInsight(healthySummary)
        assertEquals(AiBusinessInsight.HEALTH_SEHAT, healthyParsed.healthStatus)
        assertEquals(3, healthyParsed.insights.size)
        assertTrue(healthyParsed.insights.all { it.isNotBlank() })
        assertTrue(healthyParsed.stockAdvice.isNotBlank())
        assertEquals(AiBusinessInsight.TARGET_LAPORAN, healthyParsed.priorityActionTarget)

        val criticalRoSummary = healthySummary.copy(
            perawatanOverdueCount = 2,
            overduePerawatanNames = listOf("Membran RO", "Sedimen 5 Mikron")
        )
        val criticalParsed = AiBusinessSummaryBuilder.buildDeterministicLocalInsight(criticalRoSummary)
        assertEquals(AiBusinessInsight.HEALTH_KRITIS, criticalParsed.healthStatus)
        assertEquals(AiBusinessInsight.TARGET_PERAWATAN, criticalParsed.priorityActionTarget)
        assertTrue(criticalParsed.stockAdvice.contains("Membran RO"))

        val warningKasbonSummary = healthySummary.copy(
            totalPiutang = 180_000.0,
            kasbonCustomerCount = 4,
            overduePiutangOver30d = 90_000.0,
            overduePiutangOver30Count = 2
        )
        val warningParsed = AiBusinessSummaryBuilder.buildDeterministicLocalInsight(warningKasbonSummary)
        assertEquals(AiBusinessInsight.HEALTH_WASPADA, warningParsed.healthStatus)
        assertEquals(AiBusinessInsight.TARGET_KASBON, warningParsed.priorityActionTarget)
    }

    @Test
    fun realDeviceAppCheckCooldown_activatesAndResetsCleanly() {
        com.example.util.resetRealDeviceAppCheckCooldown()
        val now = 1_800_000_000_000L
        assertFalse(com.example.util.isRealDeviceAppCheckInCooldown(now))

        com.example.util.markRealDeviceAppCheckCooldown(now)
        assertTrue(com.example.util.isRealDeviceAppCheckInCooldown(now + 30_000L))
        // Setelah >10 menit cooldown otomatis berakhir
        assertFalse(com.example.util.isRealDeviceAppCheckInCooldown(now + 11 * 60 * 1000L))

        com.example.util.resetRealDeviceAppCheckCooldown()
        assertFalse(com.example.util.isRealDeviceAppCheckInCooldown(now + 30_000L))
    }
}
