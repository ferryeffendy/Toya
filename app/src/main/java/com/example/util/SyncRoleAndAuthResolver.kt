package com.example.util

import android.content.SharedPreferences
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

internal class SyncRoleAndAuthResolver(
    private val prefs: SharedPreferences,
    private val offlineSessionManager: OfflineSessionManager,
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val activeUidProvider: () -> String?,
    private val activeEmailProvider: () -> String,
    private val activeDisplayNameProvider: () -> String,
    private val activeDepotIdProvider: () -> String,
    private val activeRoleProvider: () -> DepotRole,
    private val hasActiveCollectionListeners: () -> Boolean,
    private val checkIsOnline: () -> Boolean,
    private val onSwitchToDepot: (String, DepotRole, String) -> Unit,
    private val onTransitionToRevoked: (String, String, String) -> Unit,
    private val onSetAwaitingRoleConfirmation: () -> Unit,
    private val keyConfirmedOwner: (String) -> String,
    private val keyLastRole: (String) -> String,
    private val keyLastDepot: (String) -> String,
    private val keyLastOwnerEmail: (String) -> String,
    private val keyLastDepotId: String
) {
    fun saveResolvedRoleCache(
        uid: String,
        depotId: String,
        role: DepotRole,
        ownerEmail: String
    ) {
        val editor = prefs.edit()
            .putString(keyLastDepot(uid), depotId)
            .putString(keyLastRole(uid), role.name)
            .putString(keyLastOwnerEmail(uid), ownerEmail)
        if (role == DepotRole.OWNER) {
            editor.putBoolean(keyConfirmedOwner(uid), true)
        } else {
            editor.remove(keyConfirmedOwner(uid))
        }
        editor.apply()
        offlineSessionManager.saveLastSession(
            uid = uid,
            email = activeEmailProvider(),
            displayName = activeDisplayNameProvider(),
            isOfflineLocal = false,
            role = role
        )
    }

    fun clearResolvedRoleCache(uid: String) {
        prefs.edit()
            .remove(keyConfirmedOwner(uid))
            .remove(keyLastDepot(uid))
            .remove(keyLastRole(uid))
            .remove(keyLastOwnerEmail(uid))
            .apply()
    }

    suspend fun resolveAndApplyDepotRole(
        firestore: FirebaseFirestore,
        uid: String,
        cleanEmail: String,
        snapshot: DocumentSnapshot?
    ): Boolean {
        if (activeUidProvider() != uid) return false

        val targetDepotId = snapshot?.getString("depotId").orEmpty()
        val linkOwnerUid = snapshot?.getString("ownerUid").orEmpty()
        val linkOwnerEmail = snapshot?.getString("ownerEmail").orEmpty()
        val isActive = snapshot?.getBoolean("active") == true
        val hasExternalStaffLink = snapshot != null &&
            snapshot.exists() &&
            targetDepotId.isNotBlank() &&
            linkOwnerUid != uid

        if (hasExternalStaffLink &&
            isActive &&
            activeRoleProvider() == DepotRole.STAFF &&
            activeDepotIdProvider() == targetDepotId &&
            hasActiveCollectionListeners()
        ) {
            saveResolvedRoleCache(uid, targetDepotId, DepotRole.STAFF, linkOwnerEmail)
            return true
        }

        val isOnlineNow = checkIsOnline()
        val memberDepots = if (cleanEmail.isNotBlank() && isOnlineNow) {
            try {
                val snap = withTimeout(6_000L) {
                    firestore.collection("depots")
                        .whereArrayContains("memberEmails", cleanEmail)
                        .get()
                        .await()
                }
                snap.documents.filter { doc ->
                    val dOwnerUid = doc.getString("ownerUid").orEmpty()
                    dOwnerUid.isNotBlank() && dOwnerUid != uid
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Query memberEmails gagal: ${e.message}")
                emptyList()
            }
        } else {
            emptyList()
        }

        val allStaffEmailsAcrossDepots = memberDepots
            .flatMap { doc ->
                (doc.get("memberEmails") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.lowercase() }
                    .orEmpty()
            }
            .toSet()

        val nonShadowDepots = memberDepots.filter { doc ->
            val docOwnerEmail = doc.getString("ownerEmail")?.trim()?.lowercase().orEmpty()
            docOwnerEmail.isBlank() || docOwnerEmail !in allStaffEmailsAcrossDepots
        }.ifEmpty { memberDepots }

        val authoritativeDepotDoc = nonShadowDepots.maxByOrNull { doc ->
            doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        }

        if (activeUidProvider() != uid) return false

        if (authoritativeDepotDoc != null) {
            val authDepotId = authoritativeDepotDoc.getString("depotId").orEmpty()
                .ifBlank { authoritativeDepotDoc.id }
            val authOwnerEmail = authoritativeDepotDoc.getString("ownerEmail").orEmpty()

            if (hasExternalStaffLink && targetDepotId == authDepotId && !isActive) {
                onTransitionToRevoked(uid, authDepotId, authOwnerEmail)
                return true
            }

            prefs.edit().remove(keyConfirmedOwner(uid)).apply()
            membershipAndProfileSync.cleanupShadowStaffLinks(firestore, uid)
            saveResolvedRoleCache(uid, authDepotId, DepotRole.STAFF, authOwnerEmail)
            onSwitchToDepot(authDepotId, DepotRole.STAFF, authOwnerEmail)
            return true
        }

        if (hasExternalStaffLink) {
            if (isActive) {
                prefs.edit().remove(keyConfirmedOwner(uid)).apply()
                membershipAndProfileSync.cleanupShadowStaffLinks(firestore, uid)
                saveResolvedRoleCache(uid, targetDepotId, DepotRole.STAFF, linkOwnerEmail)
                onSwitchToDepot(targetDepotId, DepotRole.STAFF, linkOwnerEmail)
            } else {
                onTransitionToRevoked(uid, targetDepotId, linkOwnerEmail)
            }
            return true
        }

        val isConfirmedOwner = prefs.getBoolean(keyConfirmedOwner(uid), false)
        if (isConfirmedOwner) {
            saveResolvedRoleCache(uid, "depot_$uid", DepotRole.OWNER, cleanEmail)
            onSwitchToDepot("depot_$uid", DepotRole.OWNER, cleanEmail)
            return true
        }

        val ownDepotExists = if (isOnlineNow) {
            try {
                val ownDoc = withTimeout(5_000L) {
                    firestore.collection("depots").document("depot_$uid").get().await()
                }
                ownDoc.exists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Gagal memeriksa kepemilikan depot online, memakai cache lokal: ${e.message}")
                prefs.getString(keyLastDepotId, null) == "depot_$uid"
            }
        } else {
            prefs.getString(keyLastDepotId, null) == "depot_$uid"
        }

        if (ownDepotExists) {
            saveResolvedRoleCache(uid, "depot_$uid", DepotRole.OWNER, cleanEmail)
            onSwitchToDepot("depot_$uid", DepotRole.OWNER, cleanEmail)
            return true
        }

        val cachedDepot = prefs.getString(keyLastDepot(uid), null).orEmpty()
        val cachedRoleName = prefs.getString(keyLastRole(uid), null)
        val cachedOwnerEmail = prefs.getString(keyLastOwnerEmail(uid), null).orEmpty()
        if (!isOnlineNow) {
            if (cachedDepot.isNotBlank() &&
                cachedRoleName == DepotRole.STAFF.name &&
                cachedDepot != "depot_$uid"
            ) {
                onSwitchToDepot(cachedDepot, DepotRole.STAFF, cachedOwnerEmail)
                return true
            }
        } else if (cachedDepot.isNotBlank() &&
            cachedRoleName == DepotRole.STAFF.name &&
            cachedDepot != "depot_$uid"
        ) {
            onTransitionToRevoked(uid, cachedDepot, cachedOwnerEmail)
            return true
        }

        onSetAwaitingRoleConfirmation()
        state.update {
            it.copy(
                status = SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION,
                role = DepotRole.STAFF,
                depotId = "",
                ownerEmail = "",
                errorMessage = null
            )
        }
        return false
    }

    companion object {
        private const val TAG = "SyncRoleAndAuthResolver"
    }
}
