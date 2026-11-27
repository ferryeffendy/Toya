package com.example

import com.example.data.entity.PendingSyncEntity
import com.example.util.SyncBatchHelper
import com.example.util.SyncCollections
import com.example.util.SyncConflictResolver
import com.example.util.SyncableEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SyncBatchAndConflictUnitTest {

    private data class DummySyncItem(
        override val syncId: String,
        override val updatedAt: Long,
        val label: String
    ) : SyncableEntity

    @Test
    fun conflictResolver_prefersNewerTimestampAndBreaksTiesForLocal() {
        val localOld = DummySyncItem("id-1", 1_000L, "local")
        val remoteNew = DummySyncItem("id-1", 2_000L, "remote")
        assertEquals("remote", SyncConflictResolver.resolve(localOld, remoteNew).label)

        val localNew = DummySyncItem("id-1", 3_000L, "local")
        val remoteOld = DummySyncItem("id-1", 2_000L, "remote")
        assertEquals("local", SyncConflictResolver.resolve(localNew, remoteOld).label)

        val localTie = DummySyncItem("id-1", 5_000L, "local")
        val remoteTie = DummySyncItem("id-1", 5_000L, "remote")
        assertEquals("local", SyncConflictResolver.resolve(localTie, remoteTie).label)
    }

    @Test
    fun extractLogicalTimestamp_prefersLogicalUpdatedAtOverServerTimestamp() {
        val tenOclockLogical = 1_000_000L
        val tenTwentyServerReceipt = 1_200_000L

        // Normal case: logical client mutation time is preserved as primary timestamp
        val resolvedTs = com.example.util.RealtimeSyncEngine.extractLogicalTimestamp(
            docUpdatedAt = tenOclockLogical,
            serverUpdatedAtMs = tenTwentyServerReceipt
        )
        assertEquals(tenOclockLogical, resolvedTs)

        // Fallback case: if docUpdatedAt is null or 0, fallback to serverUpdatedAt
        val fallbackTs = com.example.util.RealtimeSyncEngine.extractLogicalTimestamp(
            docUpdatedAt = null,
            serverUpdatedAtMs = tenTwentyServerReceipt
        )
        assertEquals(tenTwentyServerReceipt, fallbackTs)

        val fallbackZeroTs = com.example.util.RealtimeSyncEngine.extractLogicalTimestamp(
            docUpdatedAt = 0L,
            serverUpdatedAtMs = tenTwentyServerReceipt
        )
        assertEquals(tenTwentyServerReceipt, fallbackZeroTs)
    }

    @Test
    fun delayedOfflineWrite_doesNotOverwriteNewerLogicalEdit() {
        // Device A mutated locally while offline at 10:00 (ts = 1_000L)
        val deviceAOfflineMutationTs = 1_000L

        // Device B mutated locally and synced at 10:05 (ts = 1_300L)
        val deviceBOnlineMutationTs = 1_300L
        val localItemOnDeviceB = DummySyncItem("tx-1", deviceBOnlineMutationTs, "device_b_edit")

        // Device A reconnects late at 10:20 (serverUpdatedAt = 2_200L)
        val deviceALateServerReceiptTs = 2_200L

        // Using logical timestamp extraction, the remote item from device A has logical updatedAt = 1_000L,
        // NOT the late server arrival time 2_200L
        val remoteEffectiveTs = com.example.util.RealtimeSyncEngine.extractLogicalTimestamp(
            docUpdatedAt = deviceAOfflineMutationTs,
            serverUpdatedAtMs = deviceALateServerReceiptTs
        )
        assertEquals(1_000L, remoteEffectiveTs)

        val remoteItemFromDeviceA = DummySyncItem("tx-1", remoteEffectiveTs, "device_a_stale_edit")

        // SyncConflictResolver compares logical timestamps: Device B's newer edit (1_300L) MUST win
        val winner = SyncConflictResolver.resolveWithClockSkewGuard(
            local = localItemOnDeviceB,
            remote = remoteItemFromDeviceA,
            nowMs = 2_500L
        )
        assertEquals("device_b_edit", winner.label)
        assertEquals(deviceBOnlineMutationTs, winner.updatedAt)
    }


    @Test
    fun sortByPriority_ordersMasterCollectionsBeforeTransactionalAndByTimestamp() {
        val queue = listOf(
            PendingSyncEntity(SyncCollections.TANGKI_REFILL, "ref-1", "UPSERT", 100L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx-2", "UPSERT", 200L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx-1", "UPSERT", 150L),
            PendingSyncEntity(SyncCollections.PELANGGAN, "pel-1", "UPSERT", 300L),
            PendingSyncEntity(SyncCollections.PRODUK, "prod-1", "UPSERT", 400L),
            PendingSyncEntity(SyncCollections.KURIR, "kur-1", "UPSERT", 250L),
            PendingSyncEntity(SyncCollections.KASBON_LOGS, "kas-1", "UPSERT", 120L)
        )

        val ordered = SyncBatchHelper.sortByPriority(queue)
        assertEquals(
            listOf("prod-1", "kur-1", "pel-1", "tx-1", "tx-2", "kas-1", "ref-1"),
            ordered.map { it.syncId }
        )
    }

    @Test
    fun isOwnerOnlyCollection_matchesFirestoreRoleBoundary() {
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.PRODUK))
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.KURIR))
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.PENGELUARAN))
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.PERAWATAN_JADWAL))
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.PERAWATAN_LOG))
        assertTrue(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.TANGKI_REFILL))

        assertFalse(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.PELANGGAN))
        assertFalse(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.TRANSAKSI))
        assertFalse(SyncBatchHelper.isOwnerOnlyCollection(SyncCollections.KASBON_LOGS))
    }

    @Test
    fun partitionIntoBatches_splitsByCollectionAndRespectsMaxSize() {
        val ordered = listOf(
            PendingSyncEntity(SyncCollections.PELANGGAN, "p1", "UPSERT", 1L),
            PendingSyncEntity(SyncCollections.PELANGGAN, "p2", "UPSERT", 2L),
            PendingSyncEntity(SyncCollections.PELANGGAN, "p3", "UPSERT", 3L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "t1", "UPSERT", 4L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "t2", "UPSERT", 5L)
        )

        val batches = SyncBatchHelper.partitionIntoBatches(ordered, maxBatchSize = 2)
        assertEquals(3, batches.size)
        assertEquals(listOf("p1", "p2"), batches[0].map { it.syncId })
        assertEquals(listOf("p3"), batches[1].map { it.syncId })
        assertEquals(listOf("t1", "t2"), batches[2].map { it.syncId })
        assertTrue(SyncBatchHelper.partitionIntoBatches(emptyList()).isEmpty())
    }

    @Test
    fun shouldFallbackToSingleItem_trueForRuleOrValidationErrorsFalseForTransientNetwork() {
        assertTrue(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.PERMISSION_DENIED))
        assertTrue(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.INVALID_ARGUMENT))
        assertTrue(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.OUT_OF_RANGE))
        assertTrue(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.DATA_LOSS))
        assertTrue(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.FAILED_PRECONDITION))

        assertFalse(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.UNAVAILABLE))
        assertFalse(SyncBatchHelper.shouldFallbackToSingleItem(FirebaseFirestoreException.Code.DEADLINE_EXCEEDED))
        assertFalse(SyncBatchHelper.shouldFallbackToSingleItem(null))
    }
}
