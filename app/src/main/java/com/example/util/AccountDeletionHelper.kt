package com.example.util

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Mengelola penghapusan sumber daya akun dan depot di Cloud Firestore secara fail-fast.
 *
 * Jika terjadi kegagalan jaringan atau izin pada salah satu tahap penghapusan cloud,
 * fungsi langsung melempar exception agar data lokal di Room tidak dihapus secara prematur.
 */
internal class AccountDeletionHelper(
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val pendingSyncSupport: PendingSyncSupport,
    private val timeoutMs: Long = 30_000L
) {
    suspend fun deleteCloudAccountResources(
        firestore: FirebaseFirestore,
        uid: String,
        email: String,
        depotId: String,
        role: DepotRole
    ) {
        require(uid.isNotBlank() && uid != OfflineSessionManager.OFFLINE_LOCAL_UID) {
            "UID tidak valid untuk penghapusan akun cloud"
        }

        withTimeout(timeoutMs) {
            val cleanEmail = email.trim().lowercase()
            if (role == DepotRole.OWNER) {
                val resolvedDepotId = depotId.ifBlank { "depot_$uid" }
                deleteOwnerStaffLinksStrict(firestore, uid)
                val depotRef = firestore.collection("depots").document(resolvedDepotId)
                for (col in SyncCollections.ALL_DEPOT_COLLECTIONS) {
                    deleteSubcollectionStrict(firestore, depotRef.collection(col))
                }
                pendingSyncSupport.withRetry {
                    depotRef.delete().await()
                }
            } else {
                if (cleanEmail.isNotBlank() && membershipAndProfileSync.isValidEmailKey(cleanEmail)) {
                    val selfLinkRef = firestore.collection("staff_links").document(cleanEmail)
                    val selfLinkSnap = pendingSyncSupport.withRetry {
                        selfLinkRef.get().await()
                    }
                    if (selfLinkSnap.exists()) {
                        pendingSyncSupport.withRetry {
                            selfLinkRef.delete().await()
                        }
                    }
                }
            }

            pendingSyncSupport.withRetry {
                firestore.collection("users").document(uid).delete().await()
            }
        }
    }

    private suspend fun deleteOwnerStaffLinksStrict(
        firestore: FirebaseFirestore,
        ownerUid: String
    ) {
        val snap = pendingSyncSupport.withRetry {
            firestore.collection("staff_links")
                .whereEqualTo("ownerUid", ownerUid)
                .get()
                .await()
        }
        for (chunk in snap.documents.chunked(BATCH_DELETE_CHUNK_SIZE)) {
            pendingSyncSupport.withRetry {
                val batch = firestore.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
        }
    }

    private suspend fun deleteSubcollectionStrict(
        firestore: FirebaseFirestore,
        colRef: CollectionReference
    ) {
        val colSnap = pendingSyncSupport.withRetry {
            colRef.get().await()
        }
        for (chunk in colSnap.documents.chunked(BATCH_DELETE_CHUNK_SIZE)) {
            pendingSyncSupport.withRetry {
                val batch = firestore.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
        }
    }

    companion object {
        private const val BATCH_DELETE_CHUNK_SIZE = 400
    }
}
