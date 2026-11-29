package com.example.util

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

internal class SyncCollectionListenerManager(
    private val scope: CoroutineScope,
    private val applyMutex: Mutex,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val pendingSyncSupport: PendingSyncSupport,
    private val activeUidProvider: () -> String?,
    private val activeDepotIdProvider: () -> String,
    private val activeRoleProvider: () -> DepotRole,
    private val isOfflineLocalSession: () -> Boolean,
    private val checkIsOnline: () -> Boolean,
    private val expectedCollectionsForRole: (DepotRole) -> List<String>,
    private val isTerminalBlockingStatus: (SyncConnectionStatus) -> Boolean,
    private val friendlyError: (Exception) -> String,
    private val getDeltaCursor: (String, String) -> Timestamp?,
    private val advanceDeltaCursor: (String, String, List<DocumentSnapshot>, Boolean, Boolean) -> Unit,
    private val applySnapshotsInOrder: suspend (Map<String, List<DocumentSnapshot>>, Boolean) -> Unit,
    private val applyChangedDocuments: suspend (String, List<DocumentChange>) -> Unit,
    private val hasSeededInitialOwnerPushProvider: () -> Boolean,
    private val onMarkSeededInitialOwnerPush: () -> Unit,
    private val lastOwnerUidKey: String,
    private val onFlushPendingQueue: suspend () -> Unit,
    private val onResetAutoRetryCount: () -> Unit,
    private val onScheduleAutoRetry: () -> Unit
) {
    val collectionListeners = ConcurrentHashMap<String, ListenerRegistration>()
    val failedCollections = ConcurrentHashMap.newKeySet<String>()
    private val attachGeneration = AtomicInteger(0)
    private val cachedSnapshots = mutableMapOf<String, List<DocumentSnapshot>>()
    private val receivedInitialCollections = mutableSetOf<String>()

    fun incrementGeneration(): Int = attachGeneration.incrementAndGet()

    fun clearCachedSnapshots() {
        cachedSnapshots.clear()
        receivedInitialCollections.clear()
    }

    fun updateListenerHealthState() {
        val activeDepotId = activeDepotIdProvider()
        val expected = if (activeDepotId.isBlank() || isOfflineLocalSession()) {
            0
        } else {
            expectedCollectionsForRole(activeRoleProvider()).size
        }
        val active = collectionListeners.size
        state.update {
            it.copy(
                activeListenerCount = active,
                expectedListenerCount = expected
            )
        }
    }

    fun detachCollectionListeners() {
        attachGeneration.incrementAndGet()
        collectionListeners.values.forEach { it.remove() }
        collectionListeners.clear()
        failedCollections.clear()
        updateListenerHealthState()
    }

    fun attachDepotListeners(
        firestore: FirebaseFirestore,
        depotId: String,
        role: DepotRole
    ) {
        val collections = expectedCollectionsForRole(role)
        val generation = attachGeneration.incrementAndGet()
        val depotRef = firestore.collection("depots").document(depotId)
        val bootstrapCollections = mutableSetOf<String>()
        var initialBatchDispatched = false
        val pendingCursorAdvance = mutableMapOf<String, List<DocumentSnapshot>>()

        collections.forEach { colName ->
            val path = "depots/$depotId/$colName"
            val cursor = getDeltaCursor(depotId, colName)
            if (cursor == null) {
                bootstrapCollections.add(colName)
            }
            val query = if (cursor != null) {
                depotRef.collection(colName).whereGreaterThan("serverUpdatedAt", cursor)
            } else {
                depotRef.collection(colName)
            }
            var isInitialSnapshotForCol = true
            val registration = query.addSnapshotListener { snapshot, error ->
                if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@addSnapshotListener

                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    collectionListeners.remove(colName)?.remove()
                    failedCollections.add(colName)
                    val isOnline = checkIsOnline()
                    state.update {
                        it.copy(
                            status = if (!isOnline) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                            isOnline = isOnline,
                            errorMessage = friendlyError(error)
                        )
                    }
                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@launch
                        var batchToApply: Map<String, List<DocumentSnapshot>>? = null
                        var shouldFlushBatch = false
                        applyMutex.withLock {
                            if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@withLock
                            if (isInitialSnapshotForCol) {
                                isInitialSnapshotForCol = false
                                receivedInitialCollections.add(colName)
                            }
                            if (!initialBatchDispatched && receivedInitialCollections.containsAll(collections)) {
                                initialBatchDispatched = true
                                shouldFlushBatch = true
                                batchToApply = cachedSnapshots.toMap()
                                cachedSnapshots.clear()
                            }
                        }
                        val batch = batchToApply
                        if (shouldFlushBatch && !batch.isNullOrEmpty()) {
                            applySnapshotsInOrder(
                                batch,
                                role == DepotRole.OWNER &&
                                    SyncCollections.PERAWATAN_JADWAL in bootstrapCollections &&
                                    SyncCollections.PERAWATAN_JADWAL !in failedCollections &&
                                    batch.containsKey(SyncCollections.PERAWATAN_JADWAL)
                            )
                        }
                    }
                    if (isOnline) {
                        onScheduleAutoRetry()
                    }
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val isFromCache = snapshot.metadata.isFromCache
                    if (isInitialSnapshotForCol) {
                        isInitialSnapshotForCol = false
                    }

                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@launch
                        onResetAutoRetryCount()
                        failedCollections.remove(colName)
                        var batchToApply: Map<String, List<DocumentSnapshot>>? = null
                        var allInitialArrived = false
                        var bufferedBeforeBatch = false

                        applyMutex.withLock {
                            if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@withLock
                            if (!initialBatchDispatched) {
                                cachedSnapshots[colName] = snapshot.documents
                                if (!isFromCache) {
                                    pendingCursorAdvance[colName] = snapshot.documents
                                }
                                receivedInitialCollections.add(colName)
                                if (receivedInitialCollections.containsAll(collections)) {
                                    initialBatchDispatched = true
                                    allInitialArrived = true
                                    batchToApply = cachedSnapshots.toMap()
                                    cachedSnapshots.clear()
                                } else {
                                    bufferedBeforeBatch = true
                                }
                            }
                        }

                        if (bufferedBeforeBatch) {
                            return@launch
                        }

                        if (allInitialArrived) {
                            val resolvedBatch = batchToApply.orEmpty()
                            applySnapshotsInOrder(
                                resolvedBatch,
                                role == DepotRole.OWNER &&
                                    SyncCollections.PERAWATAN_JADWAL in bootstrapCollections &&
                                    SyncCollections.PERAWATAN_JADWAL !in failedCollections &&
                                    resolvedBatch.containsKey(SyncCollections.PERAWATAN_JADWAL)
                            )
                            if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@launch
                            pendingCursorAdvance.forEach { (readyCol, readyDocs) ->
                                advanceDeltaCursor(
                                    depotId,
                                    readyCol,
                                    readyDocs,
                                    false,
                                    getDeltaCursor(depotId, readyCol) == null
                                )
                            }
                            pendingCursorAdvance.clear()

                            if (role == DepotRole.OWNER && !hasSeededInitialOwnerPushProvider()) {
                                onMarkSeededInitialOwnerPush()
                                if (bootstrapCollections.isNotEmpty()) {
                                    pendingSyncSupport.enqueueMissingLocalRecordsForOwner(
                                        activeUid = activeUidProvider(),
                                        lastOwnerUidKey = lastOwnerUidKey,
                                        sourceSnapshots = resolvedBatch,
                                        allowedCollections = bootstrapCollections
                                    )
                                }
                                onFlushPendingQueue()
                            }
                        } else {
                            applyChangedDocuments(colName, snapshot.documentChanges)
                            if (!isFromCache) {
                                advanceDeltaCursor(
                                    depotId,
                                    colName,
                                    snapshot.documents,
                                    false,
                                    cursor == null
                                )
                            }
                        }

                        state.update {
                            val onlineNow = checkIsOnline()
                            it.copy(
                                status = when {
                                    isTerminalBlockingStatus(it.status) -> it.status
                                    !onlineNow -> SyncConnectionStatus.OFFLINE
                                    it.pendingCount > 0 -> SyncConnectionStatus.SYNCING
                                    else -> SyncConnectionStatus.LIVE
                                },
                                isOnline = onlineNow,
                                lastSyncedAt = System.currentTimeMillis(),
                                errorMessage = null,
                                activeListenerCount = collectionListeners.size,
                                expectedListenerCount = collections.size
                            )
                        }
                    }
                }
            }
            collectionListeners[colName]?.remove()
            collectionListeners[colName] = registration
        }
        updateListenerHealthState()
    }

    fun attachMissingCollectionListeners(
        firestore: FirebaseFirestore,
        depotId: String,
        role: DepotRole,
        targetCollections: List<String>
    ) {
        val generation = attachGeneration.get()
        val depotRef = firestore.collection("depots").document(depotId)
        val expectedColsCount = expectedCollectionsForRole(role).size
        targetCollections.forEach { colName ->
            if (collectionListeners.containsKey(colName)) return@forEach
            val path = "depots/$depotId/$colName"
            val cursor = getDeltaCursor(depotId, colName)
            val query = if (cursor != null) {
                depotRef.collection(colName).whereGreaterThan("serverUpdatedAt", cursor)
            } else {
                depotRef.collection(colName)
            }
            var isInitialForRecovery = true
            val registration = query.addSnapshotListener { snapshot, error ->
                if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@addSnapshotListener
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    collectionListeners.remove(colName)?.remove()
                    failedCollections.add(colName)
                    updateListenerHealthState()
                    if (checkIsOnline()) onScheduleAutoRetry()
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val isFromCache = snapshot.metadata.isFromCache
                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotIdProvider() != depotId) return@launch
                        failedCollections.remove(colName)
                        if (isInitialForRecovery) {
                            isInitialForRecovery = false
                            applySnapshotsInOrder(
                                mapOf(colName to snapshot.documents),
                                false
                            )
                        } else {
                            applyChangedDocuments(colName, snapshot.documentChanges)
                        }
                        if (!isFromCache) {
                            advanceDeltaCursor(
                                depotId,
                                colName,
                                snapshot.documents,
                                false,
                                cursor == null
                            )
                        }
                        state.update {
                            val onlineNow = checkIsOnline()
                            it.copy(
                                status = when {
                                    isTerminalBlockingStatus(it.status) -> it.status
                                    !onlineNow -> SyncConnectionStatus.OFFLINE
                                    it.pendingCount > 0 -> SyncConnectionStatus.SYNCING
                                    else -> SyncConnectionStatus.LIVE
                                },
                                isOnline = onlineNow,
                                lastSyncedAt = System.currentTimeMillis(),
                                errorMessage = null,
                                activeListenerCount = collectionListeners.size,
                                expectedListenerCount = expectedColsCount
                            )
                        }
                    }
                }
            }
            collectionListeners[colName]?.remove()
            collectionListeners[colName] = registration
        }
        updateListenerHealthState()
    }
}
