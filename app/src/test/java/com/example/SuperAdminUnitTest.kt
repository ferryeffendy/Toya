package com.example

import com.example.data.repository.FirestoreQuotaCalculator
import com.example.data.repository.RawSuperAdminDepotDoc
import com.example.data.repository.RawSuperAdminStaffLinkDoc
import com.example.data.repository.RawSuperAdminUserDoc
import com.example.data.repository.SuperAdminActivityFilter
import com.example.data.repository.SuperAdminActivityStatus
import com.example.data.repository.SuperAdminAggregator
import com.example.data.repository.SuperAdminDepotSortOption
import com.example.data.repository.SuperAdminDepotUsageStats
import com.example.data.repository.SuperAdminQuotaLevel
import com.example.data.repository.SuperAdminRoleFilter
import com.example.util.SuperAdminConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperAdminUnitTest {

    @Test
    fun superAdminConfig_acceptsOnlyVerifiedAllowlistedEmailCaseInsensitively() {
        assertTrue(SuperAdminConfig.isSuperAdminEmail("ferryeffendy@gmail.com", emailVerified = true))
        assertTrue(SuperAdminConfig.isSuperAdminEmail("  FerryEffendy@Gmail.COM  ", emailVerified = true))
        assertFalse(SuperAdminConfig.isSuperAdminEmail("ferryeffendy@gmail.com", emailVerified = false))
        assertFalse(SuperAdminConfig.isSuperAdminEmail("other@gmail.com", emailVerified = true))
        assertFalse(SuperAdminConfig.isSuperAdminEmail("", emailVerified = true))
        assertFalse(SuperAdminConfig.isSuperAdminEmail(null, emailVerified = true))
    }

    @Test
    fun aggregator_buildsMetricsStickinessVersionAdoptionAndFilters() {
        val now = 1_750_000_000_000L
        val twoHoursAgo = now - (2L * 3_600_000L)
        val threeDaysAgo = now - (3L * 86_400_000L)
        val twentyDaysAgo = now - (20L * 86_400_000L)

        val rawUsers = listOf(
            RawSuperAdminUserDoc(
                uid = "u_owner_1",
                email = "owner1@depot.id",
                ownerName = "Pak Budi",
                depotName = "Tirta Jaya RO",
                role = "OWNER",
                subscriptionTier = "PRO",
                appVersion = "1.2.10",
                registeredAtMillis = threeDaysAgo,
                lastActiveAtMillis = twoHoursAgo
            ),
            RawSuperAdminUserDoc(
                uid = "u_staff_1",
                email = "kurir1@depot.id",
                googleDisplayName = "Andi Kurir",
                depotName = "Tirta Jaya RO",
                role = "STAFF",
                subscriptionTier = "FREE",
                appVersion = "1.2.10",
                registeredAtMillis = threeDaysAgo,
                lastActiveAtMillis = threeDaysAgo
            ),
            RawSuperAdminUserDoc(
                uid = "u_owner_2",
                email = "owner2@depot.id",
                ownerName = "Ibu Sari",
                depotName = "Bening Segar",
                role = "OWNER",
                subscriptionTier = "FREE",
                appVersion = "1.2.9",
                registeredAtMillis = twentyDaysAgo,
                lastActiveAtMillis = twentyDaysAgo
            )
        )

        val rawDepots = listOf(
            RawSuperAdminDepotDoc(
                depotId = "depot_u_owner_1",
                ownerUid = "u_owner_1",
                ownerEmail = "owner1@depot.id",
                depotName = "Tirta Jaya RO",
                subscriptionTier = "PRO",
                createdAtMillis = threeDaysAgo,
                updatedAtMillis = twoHoursAgo
            ),
            RawSuperAdminDepotDoc(
                depotId = "depot_u_owner_2",
                ownerUid = "u_owner_2",
                ownerEmail = "owner2@depot.id",
                depotName = "Bening Segar",
                subscriptionTier = "FREE",
                createdAtMillis = twentyDaysAgo,
                updatedAtMillis = twentyDaysAgo
            )
        )

        val rawStaff = listOf(
            RawSuperAdminStaffLinkDoc(
                emailKey = "kurir1@depot.id",
                depotId = "depot_u_owner_1",
                staffEmail = "kurir1@depot.id",
                active = true,
                updatedAtMillis = threeDaysAgo
            ),
            RawSuperAdminStaffLinkDoc(
                emailKey = "oldstaff@depot.id",
                depotId = "depot_u_owner_1",
                staffEmail = "oldstaff@depot.id",
                active = false,
                updatedAtMillis = twentyDaysAgo
            )
        )

        val overview = SuperAdminAggregator.buildOverview(
            rawDepots = rawDepots,
            rawUsers = rawUsers,
            rawStaffLinks = rawStaff,
            nowMillis = now
        )

        assertEquals(2, overview.totalDepots)
        assertEquals(3, overview.totalUsers)
        assertEquals(2, overview.ownerCount)
        assertEquals(1, overview.staffCount)
        assertEquals(1, overview.active24hCount)
        assertEquals(2, overview.active7dCount)
        assertEquals(50, overview.dauWauStickinessPercent)
        assertEquals(1, overview.newDepots7dCount)
        assertEquals(1, overview.multiStaffDepotCount)
        assertEquals("1.2.10", overview.latestDetectedVersion)
        assertEquals(66, overview.latestVersionAdoptionPercent)

        // Most recently active depot comes first
        val topDepot = overview.depots.first()
        assertEquals("depot_u_owner_1", topDepot.depotId)
        assertEquals(SuperAdminActivityStatus.ACTIVE_24H, topDepot.activityStatus)
        assertEquals(1, topDepot.activeStaffCount)
        assertEquals(2, topDepot.staffLinks.size)

        // Role filtering checks
        assertEquals(
            1,
            SuperAdminAggregator.filterUsers(overview.users, "", SuperAdminActivityFilter.ALL, SuperAdminRoleFilter.STAFF).size
        )
        assertEquals(
            2,
            SuperAdminAggregator.filterUsers(overview.users, "", SuperAdminActivityFilter.ALL, SuperAdminRoleFilter.OWNER).size
        )
    }

    @Test
    fun quotaCalculator_computesPerDepotAndGlobalSparkQuotaAccurately() {
        val now = 1_750_000_000_000L
        val rawDepots = listOf(
            RawSuperAdminDepotDoc(
                depotId = "depot_small",
                ownerUid = "u1",
                depotName = "Depot Kecil",
                createdAtMillis = now - (10L * SuperAdminAggregator.MILLIS_24H),
                updatedAtMillis = now - 1000L
            ),
            RawSuperAdminDepotDoc(
                depotId = "depot_heavy",
                ownerUid = "u2",
                depotName = "Depot Ramai",
                createdAtMillis = now - (30L * SuperAdminAggregator.MILLIS_24H),
                updatedAtMillis = now - 2000L
            )
        )
        val overview = SuperAdminAggregator.buildOverview(
            rawDepots = rawDepots,
            rawUsers = emptyList(),
            rawStaffLinks = emptyList(),
            nowMillis = now
        )
        val smallDepot = overview.depots.first { it.depotId == "depot_small" }
        val heavyDepot = overview.depots.first { it.depotId == "depot_heavy" }

        val smallQuota = FirestoreQuotaCalculator.calculateDepotQuota(
            depot = smallDepot,
            stats = SuperAdminDepotUsageStats(
                depotId = "depot_small",
                transaksiCount = 50,
                pelangganCount = 20,
                produkCount = 5,
                kurirCount = 1,
                kasbonLogCount = 4,
                pengeluaranCount = 10,
                perawatanJadwalCount = 3,
                perawatanLogCount = 2
            ),
            nowMillis = now
        )

        val heavyQuota = FirestoreQuotaCalculator.calculateDepotQuota(
            depot = heavyDepot,
            stats = SuperAdminDepotUsageStats(
                depotId = "depot_heavy",
                transaksiCount = 12_000,
                pelangganCount = 900,
                produkCount = 15,
                kurirCount = 5,
                kasbonLogCount = 400,
                pengeluaranCount = 300,
                perawatanJadwalCount = 10,
                perawatanLogCount = 80
            ),
            nowMillis = now
        )

        assertEquals(SuperAdminQuotaLevel.SAFE, smallQuota.quotaLevel)
        assertEquals(SuperAdminQuotaLevel.HEAVY, heavyQuota.quotaLevel)
        assertTrue(heavyQuota.estimatedStorageBytes > smallQuota.estimatedStorageBytes)
        assertEquals(1L, FirestoreQuotaCalculator.estimateCountQueryReads(0L))
        assertEquals(1L, FirestoreQuotaCalculator.estimateCountQueryReads(1_000L))
        assertEquals(2L, FirestoreQuotaCalculator.estimateCountQueryReads(1_001L))

        val quotaMap = mapOf(
            smallDepot.depotId to smallQuota,
            heavyDepot.depotId to heavyQuota
        )
        val sortedByQuota = SuperAdminAggregator.filterAndSortDepots(
            depots = overview.depots,
            query = "",
            activityFilter = SuperAdminActivityFilter.ALL,
            sortOption = SuperAdminDepotSortOption.QUOTA_DESC,
            quotaMap = quotaMap
        )
        assertEquals("depot_heavy", sortedByQuota.first().depotId)

        val globalQuota = FirestoreQuotaCalculator.aggregateGlobalQuota(quotaMap.values, totalDepots = 2)
        assertEquals(2, globalQuota.scannedDepotCount)
        assertEquals(smallQuota.totalDocuments + heavyQuota.totalDocuments, globalQuota.totalDocuments)
        assertEquals(smallQuota.estimatedStorageBytes + heavyQuota.estimatedStorageBytes, globalQuota.totalStorageBytes)
        assertTrue(FirestoreQuotaCalculator.compareAppVersions("1.2.10", "1.2.9") > 0)
    }
}
