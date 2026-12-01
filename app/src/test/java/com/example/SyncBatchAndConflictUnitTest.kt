package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.FailedSyncEntity
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Transaksi
import android.util.Base64
import com.example.util.DepotRole
import com.example.util.FirestorePayloadBuilder
import com.example.util.GoogleSignInHelper
import com.example.util.RealtimeSyncEngine
import com.example.util.SyncBatchHelper
import com.example.util.SyncCollections
import com.example.util.SyncConflictResolver
import com.example.util.SyncOperations
import com.example.util.SyncableEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx-2", "UPSERT", 200L),
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx-1", "UPSERT", 150L),
            PendingSyncEntity(SyncCollections.PELANGGAN, "pel-1", "UPSERT", 300L),
            PendingSyncEntity(SyncCollections.PRODUK, "prod-1", "UPSERT", 400L),
            PendingSyncEntity(SyncCollections.KURIR, "kur-1", "UPSERT", 250L),
            PendingSyncEntity(SyncCollections.KASBON_LOGS, "kas-1", "UPSERT", 120L)
        )

        val ordered = SyncBatchHelper.sortByPriority(queue)
        assertEquals(
            listOf("prod-1", "kur-1", "pel-1", "tx-1", "tx-2", "kas-1"),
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

    @Test
    fun partitionIntoBatches_capsStaffTransaksiAt5AndKeepsOtherCollectionsAt50() {
        assertEquals(
            SyncBatchHelper.STAFF_TRANSAKSI_BATCH_SIZE,
            SyncBatchHelper.maxBatchSizeFor(SyncCollections.TRANSAKSI, DepotRole.STAFF)
        )
        assertEquals(
            SyncBatchHelper.DEFAULT_BATCH_SIZE,
            SyncBatchHelper.maxBatchSizeFor(SyncCollections.PELANGGAN, DepotRole.STAFF)
        )
        assertEquals(
            SyncBatchHelper.DEFAULT_BATCH_SIZE,
            SyncBatchHelper.maxBatchSizeFor(SyncCollections.KASBON_LOGS, DepotRole.STAFF)
        )
        assertEquals(
            SyncBatchHelper.DEFAULT_BATCH_SIZE,
            SyncBatchHelper.maxBatchSizeFor(SyncCollections.TRANSAKSI, DepotRole.OWNER)
        )

        val fiftyTx = (1..50).map { idx ->
            PendingSyncEntity(SyncCollections.TRANSAKSI, "tx_$idx", SyncOperations.UPSERT, idx.toLong())
        }
        val staffBatches = SyncBatchHelper.partitionIntoBatches(fiftyTx, role = DepotRole.STAFF)
        assertEquals(10, staffBatches.size)
        assertTrue(staffBatches.all { it.size == SyncBatchHelper.STAFF_TRANSAKSI_BATCH_SIZE })

        val ownerBatches = SyncBatchHelper.partitionIntoBatches(fiftyTx, role = DepotRole.OWNER)
        assertEquals(1, ownerBatches.size)
        assertEquals(50, ownerBatches.first().size)
    }

    @Test
    fun googleSignInHelper_generateHashedNonceProducesUniqueSha256Hex() {
        val nonce1 = GoogleSignInHelper.generateHashedNonce()
        val nonce2 = GoogleSignInHelper.generateHashedNonce()

        assertEquals(64, nonce1.length)
        assertEquals(64, nonce2.length)
        assertTrue(nonce1.matches(Regex("^[0-9a-f]{64}$")))
        assertTrue(nonce2.matches(Regex("^[0-9a-f]{64}$")))
        assertNotEquals(nonce1, nonce2)
    }

    @Test
    fun googleSignInHelper_verifyIdTokenNonceAcceptsMatchingAndRejectsTamperedOrMissing() {
        val pair = GoogleSignInHelper.generateNoncePair()
        assertEquals(64, pair.rawNonce.length)
        assertEquals(GoogleSignInHelper.sha256Hex(pair.rawNonce), pair.hashedNonce)

        fun buildFakeJwt(payloadJson: String): String {
            val flags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            val header = Base64.encodeToString("""{"alg":"RS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8), flags)
            val payload = Base64.encodeToString(payloadJson.toByteArray(StandardCharsets.UTF_8), flags)
            return "$header.$payload.fakesig"
        }

        val validJwt = buildFakeJwt("""{"sub":"123","nonce":"${pair.hashedNonce}"}""")
        val mismatchedJwt = buildFakeJwt("""{"sub":"123","nonce":"deadbeef"}""")
        val missingNonceJwt = buildFakeJwt("""{"sub":"123"}""")

        assertTrue(GoogleSignInHelper.verifyIdTokenNonce(validJwt, pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce(mismatchedJwt, pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce(missingNonceJwt, pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce("not.a.valid.jwt.token", pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce("header.!!!invalidbase64!!!.sig", pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce("", pair.hashedNonce))
        assertFalse(GoogleSignInHelper.verifyIdTokenNonce(validJwt, ""))
    }

    @Test
    fun failedSyncDeadLetter_retryMovesItemsToPendingAndDismissClears() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val engine = RealtimeSyncEngine(context = context, db = db)
            db.failedSyncDao().upsert(
                FailedSyncEntity(
                    collectionName = SyncCollections.TRANSAKSI,
                    syncId = "tx_failed_1",
                    operation = "UPSERT",
                    errorCode = "INVALID_ARGUMENT",
                    errorMessage = "Bad field",
                    updatedAt = 1_700_000_000_000L,
                    failedAt = 1_700_000_001_000L
                )
            )
            db.failedSyncDao().upsert(
                FailedSyncEntity(
                    collectionName = SyncCollections.PELANGGAN,
                    syncId = "pel_failed_1",
                    operation = "UPSERT",
                    errorCode = "PERMISSION_DENIED",
                    errorMessage = "Denied",
                    updatedAt = 1_700_000_000_500L,
                    failedAt = 1_700_000_002_000L
                )
            )
            assertEquals(2, db.failedSyncDao().getFailedCount())

            // Retry moves all dead-letter items back to pending_sync and clears failed_sync
            val retried = engine.retryFailedSyncItems()
            assertEquals(2, retried)
            assertEquals(0, db.failedSyncDao().getFailedCount())
            val pendingSyncIds = db.pendingSyncDao().getAllPending().map { it.syncId }.toSet()
            assertEquals(setOf("tx_failed_1", "pel_failed_1"), pendingSyncIds)

            // Dismiss clears failed_sync without touching pending_sync
            db.failedSyncDao().upsert(
                FailedSyncEntity(
                    collectionName = SyncCollections.PENGELUARAN,
                    syncId = "exp_failed_1",
                    operation = "UPSERT",
                    errorCode = "OUT_OF_RANGE",
                    errorMessage = "Out of range",
                    updatedAt = 1_700_000_003_000L,
                    failedAt = 1_700_000_004_000L
                )
            )
            val dismissed = engine.dismissFailedSyncItems()
            assertEquals(1, dismissed)
            assertEquals(0, db.failedSyncDao().getFailedCount())
            assertEquals(0, engine.state.value.failedCount)
            engine.stop()
        } finally {
            db.close()
        }
    }

    @Test
    fun firestorePayloadBuilder_pelangganUpsertEmitsDerivedMultiDeviceSisaKasbon() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val custId = db.pelangganDao().insert(
                Pelanggan(
                    nama = "Pak Rahmat",
                    alamat = "Jl. Melati 10",
                    no_hp = "08123456789",
                    sisa_kasbon = 12_000.0, // Stale LWW value from Device A only
                    syncId = "pel_multi_1",
                    updatedAt = 1_700_000_001_000L
                )
            ).toInt()

            // Device A offline kasbon transaction (12k)
            db.transaksiDao().insert(
                Transaksi(
                    tanggal = 1_700_000_000_000L,
                    id_pelanggan = custId,
                    id_kurir = null,
                    id_produk = null,
                    jumlah = 2,
                    harga_satuan = 6_000.0,
                    total_harga = 12_000.0,
                    total_komisi = 0.0,
                    metode_bayar = "Kasbon",
                    status = "Kasbon",
                    sisaKasbon = 12_000L,
                    syncId = "tx_dev_a",
                    updatedAt = 1_700_000_000_000L
                )
            )
            // Device B offline kasbon transaction (6k) synced in
            db.transaksiDao().insert(
                Transaksi(
                    tanggal = 1_700_000_000_500L,
                    id_pelanggan = custId,
                    id_kurir = null,
                    id_produk = null,
                    jumlah = 1,
                    harga_satuan = 6_000.0,
                    total_harga = 6_000.0,
                    total_komisi = 0.0,
                    metode_bayar = "Kasbon",
                    status = "Kasbon",
                    sisaKasbon = 6_000L,
                    syncId = "tx_dev_b",
                    updatedAt = 1_700_000_000_500L
                )
            )

            val payload = FirestorePayloadBuilder.buildDocumentPayload(
                db = db,
                item = PendingSyncEntity(
                    collectionName = SyncCollections.PELANGGAN,
                    syncId = "pel_multi_1",
                    operation = SyncOperations.UPSERT,
                    updatedAt = 1_700_000_001_000L
                )
            )

            assertTrue(payload != null)
            assertEquals(18_000.0, payload!!["sisa_kasbon"] as Double, 0.001)
        } finally {
            db.close()
        }
    }
}
