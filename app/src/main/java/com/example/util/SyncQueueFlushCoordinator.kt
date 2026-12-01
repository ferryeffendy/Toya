package com.example.util

import android.content.Context
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.entity.FailedSyncEntity
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

internal class SyncQueueFlushCoordinator(
    private val context: Context,
    private val db: AppDatabase,
    private val scope: CoroutineScope,
    private val flushMutex: Mutex,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val profileStore: DepotProfileStore,
    private val documentMapper: FirestoreDocumentMapper,
    private val pendingSyncSupport: PendingSyncSupport,
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val firestoreProvider: () -> FirebaseFirestore,
    private val checkIsOnline: () -> Boolean,
    private val activeUidProvider: () -> String?,
    private val activeEmailProvider: () -> String,
    private val activeDepotIdProvider: () -> String,
    private val activeRoleProvider: () -> DepotRole,
    private val hasActiveCollectionListeners: () -> Boolean,
    private val isTerminalBlockingStatus: (SyncConnectionStatus) -> Boolean,
    private val collectionDisplayLabel: (String) -> String,
    private val friendlyError: (Exception) -> String,
    private val onResetAutoRetryCount: () -> Unit,
    private val onScheduleAutoRetry: () -> Unit,
    private val onRecheckStaffConnection: suspend () -> Boolean
) {
    private val permissionDeniedAttempts = ConcurrentHashMap<String, Int>()

    fun clearPermissionDeniedAttempts() {
        permissionDeniedAttempts.clear()
    }

    suspend fun flushPendingQueueInternal(
        targetDepotId: String = activeDepotIdProvider(),
        targetRole: DepotRole = activeRoleProvider()
    ) {
        val uid = activeUidProvider() ?: return
        if (uid == OfflineSessionManager.OFFLINE_LOCAL_UID) return
        val depotId = targetDepotId.ifBlank { return }
        if (isTerminalBlockingStatus(state.value.status)) return
        if (!checkIsOnline()) {
            state.update { it.copy(isOnline = false, status = SyncConnectionStatus.OFFLINE) }
            return
        }

        flushMutex.withLock {
            if (targetRole == DepotRole.OWNER && profileStore.hasPendingSync(uid)) {
                try {
                    membershipAndProfileSync.pushProfileToCloudInternal(
                        firestore = firestoreProvider(),
                        uid = uid,
                        depotId = depotId,
                        profile = profileStore.currentProfile()
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Pending profile flush failed: ${e.message}")
                }
            }

            val allPending = db.pendingSyncDao().getAllPending()
            if (allPending.isEmpty()) {
                state.update {
                    it.copy(
                        isOnline = true,
                        status = if (hasActiveCollectionListeners()) SyncConnectionStatus.LIVE else it.status
                    )
                }
                return
            }

            state.update { it.copy(status = SyncConnectionStatus.SYNCING, errorMessage = null) }
            val firestore = firestoreProvider()
            val depotRef = firestore.collection("depots").document(depotId)

            val ordered = SyncBatchHelper.sortByPriority(allPending)

            var touchedKurir = false
            var anyWriteSucceeded = false
            var hitTransientError = false
            var lastError: Exception? = null
            var lastPermissionError: Exception? = null
            val skippedPermissionItems = mutableListOf<String>()

            val startedAsActiveDepot = (targetDepotId == activeDepotIdProvider())
            val totalToFlush = ordered.size.coerceAtLeast(1)

            val allowedOrdered = mutableListOf<PendingSyncEntity>()
            val staffBlockedItems = mutableListOf<PendingSyncEntity>()
            for (item in ordered) {
                if (targetRole == DepotRole.STAFF && SyncBatchHelper.isOwnerOnlyCollection(item.collectionName)) {
                    staffBlockedItems.add(item)
                } else {
                    allowedOrdered.add(item)
                }
            }
            if (staffBlockedItems.isNotEmpty()) {
                pendingSyncSupport.removePendingInBatches(staffBlockedItems)
            }

            suspend fun flushSingleItem(
                item: PendingSyncEntity,
                precomputedPayload: Map<String, Any?>? = null
            ): Boolean {
                val itemKey = "${item.collectionName}:${item.syncId}"
                val path = "depots/$depotId/${item.collectionName}/${item.syncId}"
                return try {
                    val payload = precomputedPayload ?: documentMapper.buildDocumentPayload(item)
                    if (payload == null) {
                        db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                        permissionDeniedAttempts.remove(itemKey)
                        return true
                    }

                    withTimeout(20_000L) {
                        pendingSyncSupport.withRetry {
                            depotRef.collection(item.collectionName)
                                .document(item.syncId)
                                .set(payload)
                                .await()
                        }
                    }
                    db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                    db.failedSyncDao().remove(item.collectionName, item.syncId)
                    permissionDeniedAttempts.remove(itemKey)
                    anyWriteSucceeded = true

                    if (item.collectionName == SyncCollections.KURIR) {
                        touchedKurir = true
                    }
                    true
                } catch (e: CancellationException) {
                    state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    val code = pendingSyncSupport.unwrapFirestoreException(e)?.code
                    if (code == FirebaseFirestoreException.Code.INVALID_ARGUMENT ||
                        code == FirebaseFirestoreException.Code.OUT_OF_RANGE ||
                        code == FirebaseFirestoreException.Code.DATA_LOSS
                    ) {
                        db.failedSyncDao().upsert(
                            FailedSyncEntity(
                                collectionName = item.collectionName,
                                syncId = item.syncId,
                                operation = item.operation,
                                updatedAt = item.updatedAt,
                                failedAt = System.currentTimeMillis(),
                                errorCode = code.name,
                                errorMessage = e.message.orEmpty().take(300),
                                attempts = 1
                            )
                        )
                        db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                        permissionDeniedAttempts.remove(itemKey)
                        lastError = e
                        true
                    } else if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        code == FirebaseFirestoreException.Code.FAILED_PRECONDITION
                    ) {
                        lastPermissionError = e
                        lastError = e
                        skippedPermissionItems.add(itemKey)
                        true
                    } else {
                        lastError = e
                        hitTransientError = true
                        false
                    }
                }
            }

            val batches = SyncBatchHelper.partitionIntoBatches(allowedOrdered, role = targetRole)
            var processedCount = staffBlockedItems.size

            batchLoop@ for (batchItems in batches) {
                if (activeUidProvider() != uid || (startedAsActiveDepot && activeDepotIdProvider() != depotId)) {
                    return
                }
                if (batchItems.size == 1) {
                    val item = batchItems.first()
                    processedCount++
                    if (startedAsActiveDepot) {
                        val colLabel = collectionDisplayLabel(item.collectionName)
                        val progress = (processedCount.toFloat() / totalToFlush.toFloat()).coerceIn(0.05f, 1.0f)
                        state.update {
                            it.copy(
                                syncStageLabel = context.getString(
                                    R.string.sync_stage_flushing_item,
                                    colLabel,
                                    processedCount.coerceAtMost(totalToFlush),
                                    totalToFlush
                                ),
                                syncProgressFraction = progress
                            )
                        }
                    }
                    if (!flushSingleItem(item)) break@batchLoop
                    continue
                }

                val prepared = mutableListOf<Pair<PendingSyncEntity, Map<String, Any?>>>()
                val nullPayloadItems = mutableListOf<PendingSyncEntity>()
                for (item in batchItems) {
                    val payload = documentMapper.buildDocumentPayload(item)
                    if (payload == null) {
                        nullPayloadItems.add(item)
                    } else {
                        prepared.add(item to payload)
                    }
                }
                if (nullPayloadItems.isNotEmpty()) {
                    pendingSyncSupport.removePendingInBatches(nullPayloadItems)
                    nullPayloadItems.forEach {
                        permissionDeniedAttempts.remove("${it.collectionName}:${it.syncId}")
                    }
                    processedCount += nullPayloadItems.size
                }
                if (prepared.isEmpty()) continue

                val colName = prepared.first().first.collectionName
                val batchEndIndex = (processedCount + prepared.size).coerceAtMost(totalToFlush)
                if (startedAsActiveDepot) {
                    val colLabel = collectionDisplayLabel(colName)
                    val progress = (batchEndIndex.toFloat() / totalToFlush.toFloat()).coerceIn(0.05f, 1.0f)
                    state.update {
                        it.copy(
                            syncStageLabel = context.getString(
                                R.string.sync_stage_flushing_item,
                                colLabel,
                                batchEndIndex,
                                totalToFlush
                            ),
                            syncProgressFraction = progress
                        )
                    }
                }

                val batchPath = "depots/$depotId/$colName (batch:${prepared.size})"
                try {
                    withTimeout(25_000L) {
                        pendingSyncSupport.withRetry {
                            val writeBatch = firestore.batch()
                            val colRef = depotRef.collection(colName)
                            prepared.forEach { (item, payload) ->
                                writeBatch.set(colRef.document(item.syncId), payload)
                            }
                            writeBatch.commit().await()
                        }
                    }
                    pendingSyncSupport.removePendingInBatches(prepared.map { it.first })
                    db.failedSyncDao().removeByCollectionAndSyncIds(colName, prepared.map { it.first.syncId })
                    prepared.forEach { (item, _) ->
                        permissionDeniedAttempts.remove("${item.collectionName}:${item.syncId}")
                    }
                    anyWriteSucceeded = true
                    if (colName == SyncCollections.KURIR) {
                        touchedKurir = true
                    }
                    processedCount += prepared.size
                } catch (e: CancellationException) {
                    state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
                    throw e
                } catch (e: Exception) {
                    val code = pendingSyncSupport.unwrapFirestoreException(e)?.code
                    if (SyncBatchHelper.shouldFallbackToSingleItem(code)) {
                        for ((item, payload) in prepared) {
                            if (activeUidProvider() != uid || (startedAsActiveDepot && activeDepotIdProvider() != depotId)) {
                                return
                            }
                            processedCount++
                            if (!flushSingleItem(item, precomputedPayload = payload)) break@batchLoop
                        }
                    } else {
                        handleFirestoreError(e, OperationType.WRITE, batchPath)
                        lastError = e
                        hitTransientError = true
                        break@batchLoop
                    }
                }
            }

            val shouldPromotePermissionDenied = if (skippedPermissionItems.isEmpty()) {
                false
            } else if (anyWriteSucceeded || targetRole == DepotRole.OWNER) {
                true
            } else if (targetRole == DepotRole.STAFF) {
                val stillActiveStaff = try {
                    onRecheckStaffConnection()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Staff membership recheck failed: ${e.message}")
                    false
                }
                stillActiveStaff && !isTerminalBlockingStatus(state.value.status)
            } else {
                false
            }

            if (shouldPromotePermissionDenied) {
                for (badKey in skippedPermissionItems) {
                    val attempts = (permissionDeniedAttempts[badKey] ?: 0) + 1
                    permissionDeniedAttempts[badKey] = attempts
                    if (attempts >= 3) {
                        val parts = badKey.split(":", limit = 2)
                        if (parts.size == 2) {
                            val pendingItem = db.pendingSyncDao().getByKey(parts[0], parts[1])
                            db.failedSyncDao().upsert(
                                FailedSyncEntity(
                                    collectionName = parts[0],
                                    syncId = parts[1],
                                    operation = pendingItem?.operation ?: SyncOperations.UPSERT,
                                    updatedAt = pendingItem?.updatedAt ?: System.currentTimeMillis(),
                                    failedAt = System.currentTimeMillis(),
                                    errorCode = FirebaseFirestoreException.Code.PERMISSION_DENIED.name,
                                    errorMessage = lastPermissionError?.message.orEmpty().take(300),
                                    attempts = attempts
                                )
                            )
                            AppLogger.w(TAG, "Moved blocked sync item to failed_sync after $attempts PERMISSION_DENIED attempts: $badKey")
                            db.pendingSyncDao().remove(parts[0], parts[1])
                        }
                        permissionDeniedAttempts.remove(badKey)
                    }
                }
            } else if (!anyWriteSucceeded && lastPermissionError != null && targetRole == DepotRole.STAFF && skippedPermissionItems.isEmpty()) {
                scope.launch { onRecheckStaffConnection() }
            }

            if (touchedKurir && targetRole == DepotRole.OWNER && activeDepotIdProvider() == depotId) {
                try {
                    withTimeout(10_000L) {
                        membershipAndProfileSync.ensureDepotAndStaffLinks(
                            firestore,
                            depotId,
                            uid,
                            activeEmailProvider()
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, "depots/$depotId")
                }
            }

            if (hitTransientError) {
                val err = lastError ?: IllegalStateException("Sync transient error")
                val online = checkIsOnline()
                state.update {
                    it.copy(
                        isOnline = online,
                        status = if (!online) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                        errorMessage = friendlyError(err),
                        syncStageLabel = null,
                        syncProgressFraction = null
                    )
                }
                if (online) {
                    onScheduleAutoRetry()
                }
                return
            }

            val blockingError = lastError
            if (!anyWriteSucceeded && blockingError != null) {
                val online = checkIsOnline()
                state.update {
                    it.copy(
                        isOnline = online,
                        status = if (!online) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                        errorMessage = friendlyError(blockingError),
                        syncStageLabel = null,
                        syncProgressFraction = null
                    )
                }
                if (online && skippedPermissionItems.isNotEmpty()) {
                    onScheduleAutoRetry()
                }
                return
            }

            onResetAutoRetryCount()
            val remaining = db.pendingSyncDao().getQueueSize()
            state.update {
                it.copy(
                    isOnline = true,
                    pendingCount = remaining,
                    status = when {
                        isTerminalBlockingStatus(it.status) -> it.status
                        remaining == 0 -> SyncConnectionStatus.LIVE
                        else -> SyncConnectionStatus.SYNCING
                    },
                    lastSyncedAt = System.currentTimeMillis(),
                    errorMessage = lastError?.let { err -> friendlyError(err) },
                    syncStageLabel = null,
                    syncProgressFraction = null,
                    autoRetryAttempt = 0,
                    isAutoRetryScheduled = false
                )
            }
        }
    }

    companion object {
        private const val TAG = "SyncQueueFlushCoordinator"
    }
}
