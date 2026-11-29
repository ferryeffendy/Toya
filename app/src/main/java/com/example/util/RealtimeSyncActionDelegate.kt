package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Delegasi operasi akun, profil depot, pemeriksaan ulang tautan karyawan, dan pra-logout flush
 * untuk menjaga `RealtimeSyncEngine` tetap fokus pada siklus hidup sesi dan listener.
 */
internal class RealtimeSyncActionDelegate(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: SharedPreferences,
    private val profileStore: DepotProfileStore,
    private val offlineSessionManager: OfflineSessionManager,
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val accountDeletionHelper: AccountDeletionHelper,
    private val roleResolver: SyncRoleAndAuthResolver,
    private val listenerManager: SyncCollectionListenerManager,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val firestoreProvider: () -> FirebaseFirestore,
    private val checkIsOnline: () -> Boolean,
    private val isOfflineLocalSession: () -> Boolean,
    private val keyLastOwnerUid: String,
    private val keyLastDepotId: String
) {
    suspend fun recheckStaffConnection(
        uid: String?,
        cleanEmail: String,
        lastStaffLinkSnapshot: DocumentSnapshot?,
        onUpdateLastSnapshot: (DocumentSnapshot?) -> Unit
    ): Boolean {
        val activeUid = uid ?: return false
        val firestore = firestoreProvider()
        val freshLinkSnap = if (cleanEmail.isNotBlank() && membershipAndProfileSync.isValidEmailKey(cleanEmail) && checkIsOnline()) {
            try {
                val doc = withTimeout(5_000L) {
                    firestore.collection("staff_links").document(cleanEmail).get().await()
                }
                onUpdateLastSnapshot(doc)
                doc
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Gagal refresh staff_links online, memakai snapshot terakhir: ${e.message}")
                lastStaffLinkSnapshot
            }
        } else {
            lastStaffLinkSnapshot
        }
        return roleResolver.resolveAndApplyDepotRole(firestore, activeUid, cleanEmail, freshLinkSnap)
    }

    suspend fun switchToStaffWaitingMode(
        uid: String?,
        onResetLocalRoleState: () -> Unit,
        onClearLocalDataInternal: suspend () -> Unit,
        onRecheckStaffConnection: suspend () -> Boolean
    ): Boolean {
        val activeUid = uid ?: return false
        roleResolver.clearResolvedRoleCache(activeUid)
        prefs.edit().remove(keyLastDepotId).apply()
        listenerManager.detachCollectionListeners()
        onResetLocalRoleState()
        val firestore = firestoreProvider()
        membershipAndProfileSync.cleanupShadowStaffLinks(firestore, activeUid)
        onClearLocalDataInternal()
        val linked = onRecheckStaffConnection()
        if (!linked) {
            state.update {
                it.copy(
                    status = SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION,
                    role = DepotRole.STAFF,
                    depotId = "",
                    ownerEmail = "",
                    errorMessage = null
                )
            }
        }
        return linked
    }

    suspend fun syncStaffLinksNow(
        uid: String?,
        activeRole: DepotRole,
        activeDepotId: String,
        activeEmail: String,
        onScheduleFlush: (Long) -> Unit
    ) {
        val currentUid = uid ?: return
        if (activeRole != DepotRole.OWNER) return
        val depotId = activeDepotId.ifBlank { "depot_$currentUid" }
        if (!checkIsOnline()) {
            onScheduleFlush(150L)
            return
        }
        val firestore = firestoreProvider()
        try {
            withTimeout(10_000L) {
                membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, currentUid, activeEmail)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Immediate staff_links sync deferred: ${e.message}")
        }
        onScheduleFlush(100L)
    }

    suspend fun flushPendingBeforeSignOut(
        uid: String?,
        depotId: String,
        activeRole: DepotRole,
        timeoutMs: Long,
        onFlushPendingQueueInternal: suspend (String, DepotRole) -> Unit
    ): Int {
        if (!uid.isNullOrBlank() && depotId.isNotBlank() && !isOfflineLocalSession() && checkIsOnline()) {
            try {
                withTimeout(timeoutMs) {
                    onFlushPendingQueueInternal(depotId, activeRole)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Pre-signout flush incomplete: ${e.message}")
            }
        }
        val remainingDbQueue = try {
            db.pendingSyncDao().getQueueSize()
        } catch (_: Exception) {
            0
        }
        val remainingProfileQueue = if (!uid.isNullOrBlank() &&
            !isOfflineLocalSession() &&
            activeRole == DepotRole.OWNER &&
            profileStore.hasPendingSync(uid)
        ) {
            1
        } else {
            0
        }
        return remainingDbQueue + remainingProfileQueue
    }

    suspend fun deleteCloudAccountAndLocalData(
        uid: String,
        activeEmail: String,
        activeDepotId: String,
        activeRole: DepotRole,
        onClearLocalData: suspend () -> Unit,
        onStopEngine: () -> Unit,
        onClearLocalDataInternalNoBackup: suspend () -> Unit
    ): Result<Unit> {
        if (uid.isBlank() || uid == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            onClearLocalData()
            return Result.success(Unit)
        }
        if (!checkIsOnline()) {
            return Result.failure(IllegalStateException("Offline"))
        }
        val firestore = firestoreProvider()
        val depotId = activeDepotId.ifBlank { "depot_$uid" }
        return try {
            accountDeletionHelper.deleteCloudAccountResources(
                firestore = firestore,
                uid = uid,
                email = activeEmail,
                depotId = depotId,
                role = activeRole
            )
            roleResolver.clearResolvedRoleCache(uid)
            onStopEngine()
            onClearLocalDataInternalNoBackup()
            ExportHelper.deleteAutoBackup(context)
            offlineSessionManager.clearAll()
            profileStore.clearProfile(uid)
            profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
            prefs.edit()
                .remove(keyLastOwnerUid)
                .remove(keyLastDepotId)
                .apply()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "deleteCloudAccountAndLocalData gagal: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun saveDepotProfile(
        uid: String?,
        activeRole: DepotRole,
        activeDepotId: String,
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String
    ): Result<DepotProfile> {
        val currentUid = uid ?: return Result.failure(IllegalStateException("Belum masuk ke akun Google nih"))
        if (activeRole != DepotRole.OWNER) {
            return Result.failure(IllegalStateException("Hanya Pemilik Depot yang bisa ubah profil ya"))
        }
        val saved = profileStore.saveOwnerEdit(
            uid = currentUid,
            ownerName = ownerName,
            depotName = depotName,
            phoneNumber = phoneNumber,
            address = address,
            receiptFooter = receiptFooter
        )
        val targetDepotId = activeDepotId.ifBlank { "depot_$currentUid" }
        if (!isOfflineLocalSession() && checkIsOnline()) {
            try {
                withTimeout(10_000L) {
                    membershipAndProfileSync.pushProfileToCloudInternal(
                        firestore = firestoreProvider(),
                        uid = currentUid,
                        depotId = targetDepotId,
                        profile = saved
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Profile cloud sync deferred (saved offline): ${e.message}")
            }
        }
        return Result.success(profileStore.currentProfile())
    }

    companion object {
        private const val TAG = "RealtimeSyncActionDelegate"
    }
}
