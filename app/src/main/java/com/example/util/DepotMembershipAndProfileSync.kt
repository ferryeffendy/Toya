package com.example.util

import com.example.BuildConfig
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

internal class DepotMembershipAndProfileSync(
    private val db: AppDatabase,
    private val profileStore: DepotProfileStore,
    private val pendingSyncSupport: PendingSyncSupport,
    private val isOnlineProvider: () -> Boolean,
    private val activeUidProvider: () -> String?,
    private val activeEmailProvider: () -> String,
    private val activeDisplayNameProvider: () -> String,
    private val activeRoleProvider: () -> DepotRole,
    private val onMirroredTierUpdated: (String) -> Unit
) {
    private val staffLinkSyncMutex = Mutex()
    private val profileSyncMutex = Mutex()

    fun isValidEmailKey(email: String): Boolean {
        return email.length in 3..160 && EMAIL_KEY_REGEX.matches(email)
    }

    suspend fun cleanupShadowStaffLinks(
        firestore: FirebaseFirestore,
        uid: String
    ) {
        if (!isOnlineProvider()) return
        try {
            val snap = withTimeout(5_000L) {
                firestore.collection("staff_links")
                    .whereEqualTo("ownerUid", uid)
                    .get()
                    .await()
            }
            for (doc in snap.documents) {
                try {
                    pendingSyncSupport.withRetry { doc.reference.delete().await() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Gagal menghapus shadow staff_link ${doc.id}: ${e.message}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "cleanupShadowStaffLinks skipped: ${e.message}")
        }
    }

    suspend fun ensureDepotAndStaffLinks(
        firestore: FirebaseFirestore,
        depotId: String,
        ownerUid: String,
        ownerEmail: String
    ) = staffLinkSyncMutex.withLock {
        val allKurirs = db.kurirDao().getAllOnce()
        val validKurirs = allKurirs.mapNotNull { k ->
            val em = KaryawanScopeHelper.normalizeEmail(k.email)
            if (em.isNotBlank() && em != ownerEmail && isValidEmailKey(em)) {
                if (k.email != em) k.copy(email = em) else k
            } else {
                null
            }
        }
        val activeMemberEmails = validKurirs
            .filter { !it.isDeleted && it.akses_aktif }
            .map { it.email }
            .distinct()
            .take(30)

        val depotPath = "depots/$depotId"
        val depotRef = firestore.document(depotPath)
        val existingDepot = try {
            depotRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal memeriksa dokumen depot $depotPath: ${e.message}")
            null
        }
        val currentProfile = profileStore.currentProfile()
        if (existingDepot == null || !existingDepot.exists()) {
            val createPayload = mapOf(
                "depotId" to depotId,
                "ownerUid" to ownerUid,
                "ownerEmail" to ownerEmail.take(160),
                "name" to currentProfile.effectiveDepotName().take(100),
                "depotName" to currentProfile.depotName.take(100),
                "ownerName" to currentProfile.effectiveOwnerName().take(120),
                "phoneNumber" to currentProfile.phoneNumber.take(40),
                "address" to currentProfile.address.take(300),
                "receiptFooter" to currentProfile.receiptFooter.take(200),
                "subscriptionTier" to DepotProfile.TIER_FREE,
                "memberEmails" to activeMemberEmails,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            pendingSyncSupport.withRetry { depotRef.set(createPayload).await() }
        } else {
            val currentMembers = (existingDepot.get("memberEmails") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val currentOwnerEmail = existingDepot.getString("ownerEmail").orEmpty()
            val missingProfileFields = existingDepot.getString("depotName") == null
            if (currentMembers != activeMemberEmails || currentOwnerEmail != ownerEmail || missingProfileFields) {
                val mergePayload = mutableMapOf<String, Any?>(
                    "depotId" to depotId,
                    "ownerUid" to ownerUid,
                    "ownerEmail" to ownerEmail.take(160),
                    "memberEmails" to activeMemberEmails,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingDepot.getTimestamp("createdAt") == null) {
                    mergePayload["createdAt"] = FieldValue.serverTimestamp()
                }
                if (missingProfileFields) {
                    mergePayload["name"] = currentProfile.effectiveDepotName().take(100)
                    mergePayload["depotName"] = currentProfile.depotName.take(100)
                    mergePayload["ownerName"] = currentProfile.effectiveOwnerName().take(120)
                    mergePayload["phoneNumber"] = currentProfile.phoneNumber.take(40)
                    mergePayload["address"] = currentProfile.address.take(300)
                    mergePayload["receiptFooter"] = currentProfile.receiptFooter.take(200)
                    val existingDepotTier = existingDepot.getString("subscriptionTier")
                    if (existingDepotTier == null) {
                        mergePayload["subscriptionTier"] = DepotProfile.TIER_FREE
                    }
                }
                pendingSyncSupport.withRetry {
                    depotRef.set(mergePayload, SetOptions.merge()).await()
                }
            }
        }

        try {
            val existingLinksSnap = firestore.collection("staff_links")
                .whereEqualTo("ownerUid", ownerUid)
                .get()
                .await()
            val existingByEmail = existingLinksSnap.documents.associateBy { it.id }
            val desiredByEmail = validKurirs
                .sortedWith(
                    compareByDescending<Kurir> { !it.isDeleted && it.akses_aktif }
                        .thenByDescending { it.updatedAt }
                )
                .associateBy { it.email.trim().lowercase() }

            for ((emailKey, doc) in existingByEmail) {
                if (!desiredByEmail.containsKey(emailKey)) {
                    val curActive = doc.getBoolean("active") ?: true
                    if (curActive) {
                        val linkCreatedAt = doc.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        try {
                            pendingSyncSupport.withRetry {
                                doc.reference.set(
                                    mapOf(
                                        "depotId" to depotId,
                                        "ownerUid" to ownerUid,
                                        "ownerEmail" to ownerEmail.take(160),
                                        "staffEmail" to emailKey,
                                        "active" to false,
                                        "createdAt" to linkCreatedAt,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        } catch (e: Exception) {
                            AppLogger.w(TAG, "Skip deactivating staff_link $emailKey: ${e.message}")
                        }
                    }
                }
            }

            for ((emailKey, kurir) in desiredByEmail) {
                val effectiveActive = !kurir.isDeleted && kurir.akses_aktif
                val existing = existingByEmail[emailKey]
                val linkRef = firestore.collection("staff_links").document(emailKey)
                try {
                    if (existing == null) {
                        if (effectiveActive) {
                            pendingSyncSupport.withRetry {
                                linkRef.set(
                                    mapOf(
                                        "depotId" to depotId,
                                        "ownerUid" to ownerUid,
                                        "ownerEmail" to ownerEmail.take(160),
                                        "staffEmail" to emailKey,
                                        "active" to true,
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    } else {
                        val curActive = existing.getBoolean("active") ?: true
                        val curOwnerEmail = existing.getString("ownerEmail").orEmpty()
                        val curDepotId = existing.getString("depotId").orEmpty()
                        val curOwnerUid = existing.getString("ownerUid").orEmpty()
                        if (curActive != effectiveActive ||
                            curOwnerEmail != ownerEmail ||
                            curDepotId != depotId ||
                            curOwnerUid != ownerUid
                        ) {
                            val linkCreatedAt = existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                            pendingSyncSupport.withRetry {
                                linkRef.set(
                                    mapOf(
                                        "depotId" to depotId,
                                        "ownerUid" to ownerUid,
                                        "ownerEmail" to ownerEmail.take(160),
                                        "staffEmail" to emailKey,
                                        "active" to effectiveActive,
                                        "createdAt" to linkCreatedAt,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Skip updating staff_link $emailKey: ${e.message}")
                }
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Staff links query/sync deferred: ${e.message}")
        }
    }

    suspend fun touchUserProfileDocument(
        firestore: FirebaseFirestore,
        uid: String,
        email: String,
        googleDisplayName: String,
        appVersion: String
    ) {
        if (uid.isBlank() || activeUidProvider() != uid || !isOnlineProvider()) return
        try {
            val userRef = firestore.collection("users").document(uid)
            val existing = withTimeout(8_000L) {
                userRef.get().await()
            }
            if (activeUidProvider() != uid) return

            val local = profileStore.currentProfile()
            val safeEmail = email.trim().lowercase().take(160)
            val safeGoogleName = googleDisplayName.trim().take(120)
            val defaultRole = if (activeRoleProvider() == DepotRole.STAFF) {
                DepotProfile.ROLE_STAFF
            } else {
                local.role
            }

            if (!existing.exists()) {
                val initialOwnerName = local.ownerName.ifBlank { safeGoogleName }.take(120)
                val createPayload = mapOf(
                    "uid" to uid,
                    "email" to safeEmail,
                    "googleDisplayName" to safeGoogleName,
                    "ownerName" to initialOwnerName,
                    "depotName" to local.depotName.trim().take(100),
                    "phoneNumber" to local.phoneNumber.trim().take(40),
                    "address" to local.address.trim().take(300),
                    "receiptFooter" to local.receiptFooter.trim().take(200),
                    "role" to defaultRole,
                    "subscriptionTier" to DepotProfile.TIER_FREE,
                    "registeredAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "appVersion" to appVersion.take(40)
                )
                withTimeout(10_000L) {
                    pendingSyncSupport.withRetry { userRef.set(createPayload, SetOptions.merge()).await() }
                }
            } else {
                val mergePayload = mutableMapOf<String, Any?>(
                    "uid" to uid,
                    "email" to safeEmail,
                    "googleDisplayName" to safeGoogleName,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "appVersion" to appVersion.take(40)
                )
                val existingOwner = existing.getString("ownerName").orEmpty().trim()
                if (existingOwner.isBlank()) {
                    val fallbackOwner = local.ownerName.ifBlank { safeGoogleName }.take(120)
                    mergePayload["ownerName"] = fallbackOwner
                }
                if (existing.get("depotName") == null) mergePayload["depotName"] = local.depotName.trim().take(100)
                if (existing.get("phoneNumber") == null) mergePayload["phoneNumber"] = local.phoneNumber.trim().take(40)
                if (existing.get("address") == null) mergePayload["address"] = local.address.trim().take(300)
                if (existing.get("receiptFooter") == null) mergePayload["receiptFooter"] = local.receiptFooter.trim().take(200)
                if (existing.get("role") == null) mergePayload["role"] = defaultRole
                if (existing.getTimestamp("registeredAt") == null) {
                    mergePayload["registeredAt"] = FieldValue.serverTimestamp()
                }
                if (existing.get("subscriptionTier") == null) {
                    mergePayload["subscriptionTier"] = DepotProfile.TIER_FREE
                }
                withTimeout(10_000L) {
                    pendingSyncSupport.withRetry { userRef.set(mergePayload, SetOptions.merge()).await() }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Deferred users/$uid touch: ${e.message}")
        }
    }

    suspend fun mirrorTierToDepot(
        firestore: FirebaseFirestore,
        depotId: String,
        tier: String
    ) {
        val depotRef = firestore.collection("depots").document(depotId)
        val snap = withTimeout(5_000L) { depotRef.get().await() }
        if (!snap.exists()) return
        withTimeout(8_000L) {
            pendingSyncSupport.withRetry {
                depotRef.set(
                    mapOf(
                        "subscriptionTier" to tier,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
        }
        onMirroredTierUpdated(tier)
    }

    fun syncResolvedUserRoleInBackground(
        scope: CoroutineScope,
        firestore: FirebaseFirestore,
        uid: String,
        role: DepotRole
    ) {
        if (!isOnlineProvider() || uid.isBlank()) return
        val roleStr = if (role == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER
        scope.launch {
            try {
                val userRef = firestore.collection("users").document(uid)
                val snap = withTimeout(6_000L) { userRef.get().await() }
                if (activeUidProvider() != uid || !snap.exists()) return@launch
                if (snap.getString("role") != roleStr) {
                    withTimeout(8_000L) {
                        pendingSyncSupport.withRetry {
                            userRef.set(
                                mapOf(
                                    "role" to roleStr,
                                    "lastActiveAt" to FieldValue.serverTimestamp()
                                ),
                                SetOptions.merge()
                            ).await()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Role sync on users/$uid deferred: ${e.message}")
            }
        }
    }

    suspend fun pushProfileToCloudInternal(
        firestore: FirebaseFirestore,
        uid: String,
        depotId: String,
        profile: DepotProfile
    ) = profileSyncMutex.withLock {
        if (uid.isBlank() || activeUidProvider() != uid || !isOnlineProvider()) return@withLock

        val activeEmail = activeEmailProvider()
        val activeDisplayName = activeDisplayNameProvider()
        val activeRole = activeRoleProvider()

        val userRef = firestore.collection("users").document(uid)
        val userSnap = withTimeout(8_000L) {
            userRef.get().await()
        }
        val cleanOwner = profile.effectiveOwnerName().take(120)
        val cleanDepot = profile.depotName.trim().take(100)
        val cleanPhone = profile.phoneNumber.trim().take(40)
        val cleanAddress = profile.address.trim().take(300)
        val cleanFooter = profile.receiptFooter.trim().take(200)
        val roleStr = if (activeRole == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER

        if (!userSnap.exists()) {
            val createPayload = mapOf(
                "uid" to uid,
                "email" to activeEmail.take(160),
                "googleDisplayName" to activeDisplayName.take(120),
                "ownerName" to cleanOwner,
                "depotName" to cleanDepot,
                "phoneNumber" to cleanPhone,
                "address" to cleanAddress,
                "receiptFooter" to cleanFooter,
                "role" to roleStr,
                "subscriptionTier" to DepotProfile.TIER_FREE,
                "registeredAt" to FieldValue.serverTimestamp(),
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "appVersion" to BuildConfig.VERSION_NAME.take(40)
            )
            withTimeout(10_000L) {
                pendingSyncSupport.withRetry { userRef.set(createPayload, SetOptions.merge()).await() }
            }
        } else {
            val updatePayload = mutableMapOf<String, Any?>(
                "ownerName" to cleanOwner,
                "depotName" to cleanDepot,
                "phoneNumber" to cleanPhone,
                "address" to cleanAddress,
                "receiptFooter" to cleanFooter,
                "role" to roleStr,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "appVersion" to BuildConfig.VERSION_NAME.take(40)
            )
            if (userSnap.getTimestamp("registeredAt") == null) {
                updatePayload["registeredAt"] = FieldValue.serverTimestamp()
            }
            if (userSnap.get("subscriptionTier") == null) {
                updatePayload["subscriptionTier"] = DepotProfile.TIER_FREE
            }
            withTimeout(10_000L) {
                pendingSyncSupport.withRetry { userRef.set(updatePayload, SetOptions.merge()).await() }
            }
        }

        if (activeRole == DepotRole.OWNER && depotId.isNotBlank()) {
            val depotRef = firestore.collection("depots").document(depotId)
            val depotSnap = withTimeout(8_000L) {
                depotRef.get().await()
            }
            if (!depotSnap.exists()) {
                ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
            } else {
                val existingDepotTier = depotSnap.getString("subscriptionTier")
                val effectiveTier = (existingDepotTier ?: userSnap.getString("subscriptionTier") ?: DepotProfile.TIER_FREE)
                    .trim()
                    .uppercase()
                    .let { if (it == DepotProfile.TIER_PRO) DepotProfile.TIER_PRO else DepotProfile.TIER_FREE }
                val depotPayload = mutableMapOf<String, Any?>(
                    "name" to profile.effectiveDepotName().take(100),
                    "depotName" to cleanDepot,
                    "ownerName" to cleanOwner,
                    "phoneNumber" to cleanPhone,
                    "address" to cleanAddress,
                    "receiptFooter" to cleanFooter,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingDepotTier == null) {
                    depotPayload["subscriptionTier"] = DepotProfile.TIER_FREE
                }
                if (depotSnap.getTimestamp("createdAt") == null) {
                    depotPayload["createdAt"] = FieldValue.serverTimestamp()
                }
                withTimeout(10_000L) {
                    pendingSyncSupport.withRetry { depotRef.set(depotPayload, SetOptions.merge()).await() }
                }
                onMirroredTierUpdated(effectiveTier)
            }
        }
        profileStore.markPendingSync(uid, false)
    }

    companion object {
        private const val TAG = "DepotMembershipSync"
        private val EMAIL_KEY_REGEX = Regex("^[a-zA-Z0-9_.+\\-@]+$")
    }
}
