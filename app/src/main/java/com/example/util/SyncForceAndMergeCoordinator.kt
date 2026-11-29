package com.example.util

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.R
import com.example.data.database.AppDatabase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

internal class SyncForceAndMergeCoordinator(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: SharedPreferences,
    private val profileStore: DepotProfileStore,
    private val offlineSessionManager: OfflineSessionManager,
    private val pendingSyncSupport: PendingSyncSupport,
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val listenerManager: SyncCollectionListenerManager,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val offlineMergeMessage: MutableSharedFlow<String>,
    private val lastOwnerUidKey: String,
    private val checkIsOnline: () -> Boolean,
    private val expectedCollectionsForRole: (DepotRole) -> List<String>,
    private val collectionDisplayLabel: (String) -> String,
    private val friendlyError: (Exception) -> String,
    private val flushPendingQueue: suspend (String, DepotRole) -> Unit,
    private val applySnapshotsInOrder: suspend (Map<String, List<DocumentSnapshot>>, Boolean, Boolean) -> Unit,
    private val advanceDeltaCursor: (String, String, List<DocumentSnapshot>, Boolean, Boolean) -> Unit,
    private val clearDeltaCursorsForDepot: (String) -> Unit,
    private val hasAnyLocalCoreData: suspend () -> Boolean,
    private val onScheduleAutoRetry: () -> Unit
) {
    private val tag = "SyncForceAndMerge"

    suspend fun executeForceSyncNow(
        firestore: FirebaseFirestore,
        uid: String,
        depotId: String,
        activeRole: DepotRole,
        activeEmail: String,
        pushLocalFirst: Boolean,
        forceReenqueueAll: Boolean
    ): Result<SyncSummary> {
        return try {
            state.update {
                it.copy(
                    status = SyncConnectionStatus.SYNCING,
                    errorMessage = null,
                    autoRetryAttempt = 0,
                    isAutoRetryScheduled = false,
                    syncStageLabel = context.getString(R.string.sync_stage_verifying_access),
                    syncProgressFraction = 0.08f
                )
            }
            if (activeRole == DepotRole.OWNER) {
                membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
            }
            if (forceReenqueueAll && pushLocalFirst) {
                state.update {
                    it.copy(
                        syncStageLabel = context.getString(R.string.sync_stage_reenqueue_local),
                        syncProgressFraction = 0.16f
                    )
                }
                pendingSyncSupport.enqueueAllRoleScopedLocalRecords(uid, activeRole, activeEmail, profileStore)
            }
            val initialPendingToPush = db.pendingSyncDao().getQueueSize()
            if (pushLocalFirst) {
                flushPendingQueue(depotId, activeRole)
            }

            val depotRef = firestore.collection("depots").document(depotId)
            val cols = expectedCollectionsForRole(activeRole)

            withTimeout(30_000L) {
                val fullSnapshots = mutableMapOf<String, List<DocumentSnapshot>>()
                for ((idx, col) in cols.withIndex()) {
                    val stepFraction = 0.25f + (0.55f * ((idx + 1).toFloat() / cols.size.coerceAtLeast(1)))
                    state.update {
                        it.copy(
                            syncStageLabel = context.getString(
                                R.string.sync_stage_pulling_collection,
                                collectionDisplayLabel(col),
                                idx + 1,
                                cols.size
                            ),
                            syncProgressFraction = stepFraction
                        )
                    }
                    val snap = depotRef.collection(col).get().await()
                    fullSnapshots[col] = snap.documents
                }
                state.update {
                    it.copy(
                        syncStageLabel = context.getString(R.string.sync_stage_reconciling),
                        syncProgressFraction = 0.88f
                    )
                }
                applySnapshotsInOrder(
                    fullSnapshots,
                    activeRole == DepotRole.OWNER,
                    !pushLocalFirst
                )
                if (activeRole == DepotRole.OWNER && pushLocalFirst) {
                    pendingSyncSupport.enqueueMissingLocalRecordsForOwner(
                        activeUid = uid,
                        lastOwnerUidKey = lastOwnerUidKey,
                        sourceSnapshots = fullSnapshots,
                        allowedCollections = null
                    )
                    flushPendingQueue(depotId, activeRole)
                }
                for (col in cols) {
                    advanceDeltaCursor(
                        depotId,
                        col,
                        fullSnapshots[col].orEmpty(),
                        false,
                        true
                    )
                }
            }

            if (listenerManager.failedCollections.isNotEmpty() || listenerManager.collectionListeners.size < cols.size) {
                val missing = cols.filter { !listenerManager.collectionListeners.containsKey(it) }
                if (missing.isNotEmpty()) {
                    listenerManager.failedCollections.removeAll(missing.toSet())
                    listenerManager.attachMissingCollectionListeners(firestore, depotId, activeRole, missing)
                }
            }
            listenerManager.updateListenerHealthState()

            val pCount = db.pelangganDao().count()
            val prCount = db.produkDao().count()
            val kCount = db.kurirDao().count()
            val txCount = db.transaksiDao().getAllOnce().size
            val expCount = db.pengeluaranDao().getAllOnce().size
            val kasbonLogCount = db.kasbonLogDao().getAllOnce().size
            val perawatanCount = db.perawatanDao().count() + db.perawatanLogDao().getAllOnce().size

            val remainingPending = db.pendingSyncDao().getQueueSize()
            state.update {
                it.copy(
                    status = when {
                        !it.isOnline -> SyncConnectionStatus.OFFLINE
                        remainingPending > 0 -> SyncConnectionStatus.SYNCING
                        else -> SyncConnectionStatus.LIVE
                    },
                    pendingCount = remainingPending,
                    lastSyncedAt = System.currentTimeMillis(),
                    errorMessage = null,
                    syncStageLabel = null,
                    syncProgressFraction = null,
                    activeListenerCount = listenerManager.collectionListeners.size,
                    expectedListenerCount = cols.size
                )
            }
            Result.success(
                SyncSummary(
                    pelangganCount = pCount,
                    produkCount = prCount,
                    kurirCount = kCount,
                    transaksiCount = txCount,
                    pengeluaranCount = expCount,
                    kasbonLogCount = kasbonLogCount,
                    perawatanCount = perawatanCount,
                    pushedCount = initialPendingToPush,
                    message = "Data online berhasil diperbarui"
                )
            )
        } catch (e: CancellationException) {
            state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "depots/$depotId")
            val isOnline = checkIsOnline()
            state.update {
                it.copy(
                    status = if (!isOnline) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                    isOnline = isOnline,
                    errorMessage = friendlyError(e),
                    syncStageLabel = null,
                    syncProgressFraction = null
                )
            }
            if (isOnline) {
                onScheduleAutoRetry()
            }
            Result.failure(Exception(friendlyError(e), e))
        }
    }

    suspend fun prepareLocalStorageForDepotSwitch(
        sessionUid: String,
        depotId: String,
        role: DepotRole,
        previousDepot: String?,
        previousRole: DepotRole,
        isStillActiveSession: () -> Boolean
    ): Boolean {
        val isMergingFromOffline = offlineSessionManager.hasPendingOfflineMerge() &&
            sessionUid != OfflineSessionManager.OFFLINE_LOCAL_UID
        if (isMergingFromOffline) {
            if (role == DepotRole.OWNER) {
                val hadLocalData = hasAnyLocalCoreData() || db.pendingSyncDao().getQueueSize() > 0
                clearDeltaCursorsForDepot(depotId)
                previousDepot?.let { clearDeltaCursorsForDepot(it) }
                pendingSyncSupport.enqueueAllLocalRecordsForOfflineMerge()
                offlineSessionManager.setHasPendingOfflineMerge(false)
                profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
                if (hadLocalData) {
                    offlineMergeMessage.tryEmit(
                        context.getString(R.string.offline_merge_success)
                    )
                }
            } else {
                pendingSyncSupport.sanitizeOwnerOnlyDataForStaffMerge()
                offlineSessionManager.setHasPendingOfflineMerge(false)
                profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
                offlineMergeMessage.tryEmit(
                    context.getString(R.string.offline_merge_staff_notice)
                )
            }
        } else if (previousDepot != depotId) {
            val lastOwnerUid = prefs.getString(lastOwnerUidKey, null)
            if (previousDepot != null &&
                previousDepot != OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID &&
                lastOwnerUid == sessionUid &&
                checkIsOnline()
            ) {
                try {
                    withTimeout(8_000L) {
                        flushPendingQueue(previousDepot, previousRole)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(tag, "Best-effort flush before switching depot skipped: ${e.message}")
                }
            }
            if (!isStillActiveSession()) return false
            if (previousDepot != null || role == DepotRole.STAFF) {
                try {
                    if (db.pendingSyncDao().getQueueSize() > 0) {
                        ExportHelper.createAutoBackupFromDatabase(
                            context = context,
                            db = db,
                            depotProfile = profileStore.currentProfile()
                        )
                    }
                } catch (e: Exception) {
                    AppLogger.w(tag, "Auto-backup before depot switch skipped: ${e.message}")
                }
                db.withTransaction {
                    db.perawatanLogDao().deleteAll()
                    db.perawatanDao().deleteAll()
                    db.pengeluaranDao().deleteAll()
                    db.transaksiDao().deleteAll()
                    db.kasbonLogDao().deleteAll()
                    db.pelangganDao().deleteAll()
                    db.kurirDao().deleteAll()
                    db.produkDao().deleteAll()
                    db.pendingSyncDao().deleteAll()
                }
                listenerManager.clearCachedSnapshots()
                clearDeltaCursorsForDepot(depotId)
                previousDepot?.let { clearDeltaCursorsForDepot(it) }
            }
        } else if (role == DepotRole.STAFF) {
            db.withTransaction {
                db.pengeluaranDao().deleteAll()
                db.perawatanLogDao().deleteAll()
                db.perawatanDao().deleteAll()
            }
        }
        if (!hasAnyLocalCoreData()) {
            clearDeltaCursorsForDepot(depotId)
        }
        return isStillActiveSession()
    }
}
