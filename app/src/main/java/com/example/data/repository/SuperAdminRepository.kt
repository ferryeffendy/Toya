package com.example.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

enum class SuperAdminActivityStatus {
    ACTIVE_24H,
    ACTIVE_7D,
    INACTIVE,
    UNKNOWN
}

enum class SuperAdminActivityFilter {
    ALL,
    ACTIVE_24H,
    ACTIVE_7D,
    INACTIVE
}

@Immutable
data class SuperAdminStaffLinkItem(
    val email: String,
    val depotId: String,
    val active: Boolean,
    val updatedAtMillis: Long?
)

@Immutable
data class SuperAdminUserItem(
    val uid: String,
    val email: String,
    val displayName: String,
    val ownerName: String,
    val depotName: String,
    val phoneNumber: String,
    val address: String,
    val role: String,
    val subscriptionTier: String,
    val appVersion: String,
    val registeredAtMillis: Long?,
    val lastActiveAtMillis: Long?,
    val activityStatus: SuperAdminActivityStatus
)

@Immutable
data class SuperAdminDepotItem(
    val depotId: String,
    val depotName: String,
    val ownerUid: String,
    val ownerName: String,
    val ownerEmail: String,
    val phoneNumber: String,
    val address: String,
    val subscriptionTier: String,
    val appVersion: String,
    val registeredAtMillis: Long?,
    val lastActiveAtMillis: Long?,
    val updatedAtMillis: Long?,
    val activeStaffCount: Int,
    val staffLinks: List<SuperAdminStaffLinkItem>,
    val activityStatus: SuperAdminActivityStatus
)

@Immutable
data class SuperAdminVersionStat(
    val version: String,
    val count: Int
)

@Immutable
data class SuperAdminOverview(
    val totalDepots: Int,
    val totalUsers: Int,
    val ownerCount: Int,
    val staffCount: Int,
    val active24hCount: Int,
    val active7dCount: Int,
    val dauWauStickinessPercent: Int,
    val newDepots7dCount: Int,
    val multiStaffDepotCount: Int,
    val freeTierCount: Int,
    val proTierCount: Int,
    val latestDetectedVersion: String,
    val latestVersionAdoptionPercent: Int,
    val versionStats: List<SuperAdminVersionStat>,
    val depots: List<SuperAdminDepotItem>,
    val users: List<SuperAdminUserItem>,
    val fetchedAtMillis: Long,
    val overviewReadsConsumed: Long,
    val isTruncated: Boolean
)

/**
 * Raw DTOs decouple Firestore deserialization from pure aggregation logic so JVM unit tests
 * can validate metrics, sorting, and filtering without an emulator or Android runtime.
 */
data class RawSuperAdminUserDoc(
    val uid: String,
    val email: String = "",
    val googleDisplayName: String = "",
    val ownerName: String = "",
    val depotName: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val role: String = "OWNER",
    val subscriptionTier: String = "FREE",
    val appVersion: String = "",
    val registeredAtMillis: Long? = null,
    val lastActiveAtMillis: Long? = null
)

data class RawSuperAdminDepotDoc(
    val depotId: String,
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val name: String = "",
    val depotName: String = "",
    val ownerName: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val subscriptionTier: String = "FREE",
    val memberEmails: List<String> = emptyList(),
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null
)

data class RawSuperAdminStaffLinkDoc(
    val emailKey: String,
    val depotId: String = "",
    val staffEmail: String = "",
    val active: Boolean = false,
    val updatedAtMillis: Long? = null
)

object SuperAdminAggregator {
    const val MILLIS_24H = 24L * 60L * 60L * 1000L
    const val MILLIS_7D = 7L * MILLIS_24H

    fun classifyActivity(lastActiveAtMillis: Long?, nowMillis: Long): SuperAdminActivityStatus {
        if (lastActiveAtMillis == null || lastActiveAtMillis <= 0L) {
            return SuperAdminActivityStatus.UNKNOWN
        }
        val delta = (nowMillis - lastActiveAtMillis).coerceAtLeast(0L)
        return when {
            delta <= MILLIS_24H -> SuperAdminActivityStatus.ACTIVE_24H
            delta <= MILLIS_7D -> SuperAdminActivityStatus.ACTIVE_7D
            else -> SuperAdminActivityStatus.INACTIVE
        }
    }

    fun matchesActivityFilter(
        status: SuperAdminActivityStatus,
        filter: SuperAdminActivityFilter
    ): Boolean = when (filter) {
        SuperAdminActivityFilter.ALL -> true
        SuperAdminActivityFilter.ACTIVE_24H -> status == SuperAdminActivityStatus.ACTIVE_24H
        SuperAdminActivityFilter.ACTIVE_7D -> {
            status == SuperAdminActivityStatus.ACTIVE_24H || status == SuperAdminActivityStatus.ACTIVE_7D
        }
        SuperAdminActivityFilter.INACTIVE -> {
            status == SuperAdminActivityStatus.INACTIVE || status == SuperAdminActivityStatus.UNKNOWN
        }
    }

    fun buildOverview(
        rawDepots: List<RawSuperAdminDepotDoc>,
        rawUsers: List<RawSuperAdminUserDoc>,
        rawStaffLinks: List<RawSuperAdminStaffLinkDoc>,
        nowMillis: Long,
        depotLimit: Int = SuperAdminRepository.MAX_DEPOTS_LIMIT,
        userLimit: Int = SuperAdminRepository.MAX_USERS_LIMIT
    ): SuperAdminOverview {
        val users = rawUsers.map { raw ->
            val effectiveLastActive = raw.lastActiveAtMillis ?: raw.registeredAtMillis
            val status = classifyActivity(effectiveLastActive, nowMillis)
            val normalizedRole = raw.role.trim().uppercase(Locale.ROOT).ifBlank { "OWNER" }
            val normalizedTier = raw.subscriptionTier.trim().uppercase(Locale.ROOT).ifBlank { "FREE" }
            SuperAdminUserItem(
                uid = raw.uid,
                email = raw.email.trim(),
                displayName = raw.googleDisplayName.trim().ifBlank { raw.ownerName.trim() },
                ownerName = raw.ownerName.trim(),
                depotName = raw.depotName.trim(),
                phoneNumber = raw.phoneNumber.trim(),
                address = raw.address.trim(),
                role = normalizedRole,
                subscriptionTier = normalizedTier,
                appVersion = raw.appVersion.trim(),
                registeredAtMillis = raw.registeredAtMillis,
                lastActiveAtMillis = effectiveLastActive,
                activityStatus = status
            )
        }.sortedWith(
            compareByDescending<SuperAdminUserItem> { it.lastActiveAtMillis ?: Long.MIN_VALUE }
                .thenByDescending { it.registeredAtMillis ?: Long.MIN_VALUE }
                .thenBy { it.email.lowercase(Locale.ROOT) }
        )

        val userByUid = users.associateBy { it.uid }
        val userByEmail = users
            .filter { it.email.isNotBlank() }
            .associateBy { it.email.lowercase(Locale.ROOT) }

        val staffByDepot = rawStaffLinks
            .filter { it.depotId.isNotBlank() }
            .groupBy { it.depotId }
            .mapValues { (_, list) ->
                list.map { link ->
                    SuperAdminStaffLinkItem(
                        email = link.staffEmail.trim().ifBlank { link.emailKey.trim() },
                        depotId = link.depotId,
                        active = link.active,
                        updatedAtMillis = link.updatedAtMillis
                    )
                }.sortedWith(
                    compareByDescending<SuperAdminStaffLinkItem> { it.active }
                        .thenBy { it.email.lowercase(Locale.ROOT) }
                )
            }

        val depots = rawDepots.map { raw ->
            val ownerUser = userByUid[raw.ownerUid]
                ?: userByEmail[raw.ownerEmail.trim().lowercase(Locale.ROOT)]
            val depotStaff = staffByDepot[raw.depotId].orEmpty()
            val activeStaffCount = depotStaff.count { it.active }
                .coerceAtLeast(raw.memberEmails.count { it.isNotBlank() && depotStaff.isEmpty() })

            val staffLatestActive = depotStaff
                .filter { it.active }
                .mapNotNull { staff -> userByEmail[staff.email.lowercase(Locale.ROOT)]?.lastActiveAtMillis }
                .maxOrNull()

            val effectiveLastActive = listOfNotNull(
                ownerUser?.lastActiveAtMillis,
                staffLatestActive,
                raw.updatedAtMillis,
                raw.createdAtMillis
            ).maxOrNull()

            val effectiveDepotName = raw.depotName.trim()
                .ifBlank { raw.name.trim() }
                .ifBlank { ownerUser?.depotName.orEmpty() }

            val effectiveOwnerName = raw.ownerName.trim()
                .ifBlank { ownerUser?.ownerName.orEmpty() }
                .ifBlank { ownerUser?.displayName.orEmpty() }

            val effectiveOwnerEmail = raw.ownerEmail.trim()
                .ifBlank { ownerUser?.email.orEmpty() }

            val effectiveTier = raw.subscriptionTier.trim()
                .ifBlank { ownerUser?.subscriptionTier.orEmpty() }
                .uppercase(Locale.ROOT)
                .ifBlank { "FREE" }

            SuperAdminDepotItem(
                depotId = raw.depotId,
                depotName = effectiveDepotName,
                ownerUid = raw.ownerUid,
                ownerName = effectiveOwnerName,
                ownerEmail = effectiveOwnerEmail,
                phoneNumber = raw.phoneNumber.trim().ifBlank { ownerUser?.phoneNumber.orEmpty() },
                address = raw.address.trim().ifBlank { ownerUser?.address.orEmpty() },
                subscriptionTier = effectiveTier,
                appVersion = ownerUser?.appVersion.orEmpty(),
                registeredAtMillis = raw.createdAtMillis ?: ownerUser?.registeredAtMillis,
                lastActiveAtMillis = effectiveLastActive,
                updatedAtMillis = raw.updatedAtMillis,
                activeStaffCount = activeStaffCount,
                staffLinks = depotStaff,
                activityStatus = classifyActivity(effectiveLastActive, nowMillis)
            )
        }.sortedWith(
            compareByDescending<SuperAdminDepotItem> { it.lastActiveAtMillis ?: Long.MIN_VALUE }
                .thenByDescending { it.registeredAtMillis ?: Long.MIN_VALUE }
                .thenBy { it.depotName.lowercase(Locale.ROOT) }
        )

        val ownerCount = users.count { it.role == "OWNER" }
        val staffCount = users.count { it.role == "STAFF" }
        val active24hCount = users.count { it.activityStatus == SuperAdminActivityStatus.ACTIVE_24H }
        val active7dCount = users.count {
            it.activityStatus == SuperAdminActivityStatus.ACTIVE_24H ||
                it.activityStatus == SuperAdminActivityStatus.ACTIVE_7D
        }
        val stickiness = if (active7dCount > 0) {
            ((active24hCount.toDouble() / active7dCount.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        val newDepots7d = depots.count { depot ->
            val reg = depot.registeredAtMillis
            reg != null && reg > 0L && (nowMillis - reg) in 0L..MILLIS_7D
        }
        val multiStaffDepotCount = depots.count { it.activeStaffCount > 0 }
        val proTierCount = depots.count { it.subscriptionTier == "PRO" }
        val freeTierCount = (depots.size - proTierCount).coerceAtLeast(0)

        val versionStats = users
            .groupingBy { it.appVersion.ifBlank { "" } }
            .eachCount()
            .entries
            .map { (ver, count) -> SuperAdminVersionStat(version = ver, count = count) }
            .sortedWith(
                compareByDescending<SuperAdminVersionStat> { it.count }
                    .thenByDescending { it.version }
            )

        val latestVersion = users
            .map { it.appVersion }
            .filter { it.isNotBlank() }
            .maxWithOrNull { a, b -> FirestoreQuotaCalculator.compareAppVersions(a, b) }
            .orEmpty()

        val latestVersionUsers = if (latestVersion.isNotBlank()) {
            users.count { it.appVersion == latestVersion }
        } else 0
        val adoptionPct = if (users.isNotEmpty() && latestVersion.isNotBlank()) {
            ((latestVersionUsers.toDouble() / users.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        val overviewReads = (rawDepots.size.coerceAtLeast(1) +
            rawUsers.size.coerceAtLeast(1) +
            rawStaffLinks.size.coerceAtLeast(1)).toLong()

        return SuperAdminOverview(
            totalDepots = depots.size,
            totalUsers = users.size,
            ownerCount = ownerCount,
            staffCount = staffCount,
            active24hCount = active24hCount,
            active7dCount = active7dCount,
            dauWauStickinessPercent = stickiness,
            newDepots7dCount = newDepots7d,
            multiStaffDepotCount = multiStaffDepotCount,
            freeTierCount = freeTierCount,
            proTierCount = proTierCount,
            latestDetectedVersion = latestVersion,
            latestVersionAdoptionPercent = adoptionPct,
            versionStats = versionStats,
            depots = depots,
            users = users,
            fetchedAtMillis = nowMillis,
            overviewReadsConsumed = overviewReads,
            isTruncated = rawDepots.size >= depotLimit || rawUsers.size >= userLimit
        )
    }

    fun filterAndSortDepots(
        depots: List<SuperAdminDepotItem>,
        query: String,
        activityFilter: SuperAdminActivityFilter,
        sortOption: SuperAdminDepotSortOption,
        quotaMap: Map<String, SuperAdminDepotQuotaSummary>
    ): List<SuperAdminDepotItem> {
        val needle = query.trim().lowercase(Locale.ROOT)
        val filtered = depots.filter { depot ->
            if (!matchesActivityFilter(depot.activityStatus, activityFilter)) return@filter false
            if (needle.isEmpty()) return@filter true
            depot.depotName.lowercase(Locale.ROOT).contains(needle) ||
                depot.ownerName.lowercase(Locale.ROOT).contains(needle) ||
                depot.ownerEmail.lowercase(Locale.ROOT).contains(needle) ||
                depot.phoneNumber.lowercase(Locale.ROOT).contains(needle) ||
                depot.address.lowercase(Locale.ROOT).contains(needle) ||
                depot.depotId.lowercase(Locale.ROOT).contains(needle) ||
                depot.appVersion.lowercase(Locale.ROOT).contains(needle)
        }
        return when (sortOption) {
            SuperAdminDepotSortOption.LAST_ACTIVE -> filtered.sortedWith(
                compareByDescending<SuperAdminDepotItem> { it.lastActiveAtMillis ?: Long.MIN_VALUE }
                    .thenBy { it.depotName.lowercase(Locale.ROOT) }
            )
            SuperAdminDepotSortOption.QUOTA_DESC -> filtered.sortedWith(
                compareByDescending<SuperAdminDepotItem> { quotaMap[it.depotId]?.estimatedStorageBytes ?: -1L }
                    .thenByDescending { it.lastActiveAtMillis ?: Long.MIN_VALUE }
            )
            SuperAdminDepotSortOption.NEWEST_REGISTERED -> filtered.sortedWith(
                compareByDescending<SuperAdminDepotItem> { it.registeredAtMillis ?: Long.MIN_VALUE }
                    .thenBy { it.depotName.lowercase(Locale.ROOT) }
            )
            SuperAdminDepotSortOption.MOST_STAFF -> filtered.sortedWith(
                compareByDescending<SuperAdminDepotItem> { it.activeStaffCount }
                    .thenByDescending { it.lastActiveAtMillis ?: Long.MIN_VALUE }
            )
        }
    }

    fun filterUsers(
        users: List<SuperAdminUserItem>,
        query: String,
        activityFilter: SuperAdminActivityFilter,
        roleFilter: SuperAdminRoleFilter = SuperAdminRoleFilter.ALL
    ): List<SuperAdminUserItem> {
        val needle = query.trim().lowercase(Locale.ROOT)
        return users.filter { user ->
            if (!matchesActivityFilter(user.activityStatus, activityFilter)) return@filter false
            when (roleFilter) {
                SuperAdminRoleFilter.ALL -> Unit
                SuperAdminRoleFilter.OWNER -> if (!user.role.equals("OWNER", ignoreCase = true)) return@filter false
                SuperAdminRoleFilter.STAFF -> if (!user.role.equals("STAFF", ignoreCase = true)) return@filter false
            }
            if (needle.isEmpty()) return@filter true
            user.displayName.lowercase(Locale.ROOT).contains(needle) ||
                user.ownerName.lowercase(Locale.ROOT).contains(needle) ||
                user.email.lowercase(Locale.ROOT).contains(needle) ||
                user.depotName.lowercase(Locale.ROOT).contains(needle) ||
                user.appVersion.lowercase(Locale.ROOT).contains(needle) ||
                user.role.lowercase(Locale.ROOT).contains(needle)
        }
    }
}

/**
 * Repositori baca-saja (read-only) untuk Panel Super Admin.
 * Menggunakan named Firestore database ID (`R.string.firestore_database_id`) yang sama dengan [com.example.util.RealtimeSyncEngine].
 */
class SuperAdminRepository(
    context: Context
) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    suspend fun fetchOverview(): Result<SuperAdminOverview> = withContext(Dispatchers.IO) {
        try {
            val (rawDepots, rawUsers, rawStaffLinks) = coroutineScope {
                val depotsDeferred = async {
                    db.collection("depots")
                        .orderBy("updatedAt", Query.Direction.DESCENDING)
                        .limit(MAX_DEPOTS_LIMIT.toLong())
                        .get()
                        .await()
                        .documents
                        .map { it.toRawDepotDoc() }
                }
                val usersDeferred = async {
                    db.collection("users")
                        .limit(MAX_USERS_LIMIT.toLong())
                        .get()
                        .await()
                        .documents
                        .map { it.toRawUserDoc() }
                }
                val staffDeferred = async {
                    db.collection("staff_links")
                        .limit(MAX_STAFF_LINKS_LIMIT.toLong())
                        .get()
                        .await()
                        .documents
                        .map { it.toRawStaffLinkDoc() }
                }
                Triple(depotsDeferred.await(), usersDeferred.await(), staffDeferred.await())
            }

            val overview = SuperAdminAggregator.buildOverview(
                rawDepots = rawDepots,
                rawUsers = rawUsers,
                rawStaffLinks = rawStaffLinks,
                nowMillis = System.currentTimeMillis()
            )
            Result.success(overview)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "depots|users|staff_links")
            Result.failure(e)
        }
    }

    /**
     * Menghitung jumlah dokumen pada seluruh 8 sub-koleksi depot langsung di server Firestore via `count()` aggregation.
     * Hemat kuota baca (1 read per 1.000 index entry) dan tidak pernah mengunduh isi dokumen pribadi depot.
     */
    suspend fun fetchDepotUsageStats(depotId: String): Result<SuperAdminDepotUsageStats> =
        withContext(Dispatchers.IO) {
            if (depotId.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Depot ID kosong"))
            }
            try {
                val depotRef = db.collection("depots").document(depotId)
                val stats = coroutineScope {
                    val tx = async { safeCount(depotRef, "transaksi") }
                    val pel = async { safeCount(depotRef, "pelanggan") }
                    val prod = async { safeCount(depotRef, "produk") }
                    val kurir = async { safeCount(depotRef, "kurir") }
                    val kasbon = async { safeCount(depotRef, "kasbon_logs") }
                    val exp = async { safeCount(depotRef, "pengeluaran") }
                    val roJadwal = async { safeCount(depotRef, "perawatan_jadwal") }
                    val roLog = async { safeCount(depotRef, "perawatan_log") }

                    val txC = tx.await()
                    val pelC = pel.await()
                    val prodC = prod.await()
                    val kurirC = kurir.await()
                    val kasbonC = kasbon.await()
                    val expC = exp.await()
                    val roJadwalC = roJadwal.await()
                    val roLogC = roLog.await()

                    val billedReads = listOf(
                        txC, pelC, prodC, kurirC, kasbonC, expC, roJadwalC, roLogC
                    ).sumOf { FirestoreQuotaCalculator.estimateCountQueryReads(it) }

                    SuperAdminDepotUsageStats(
                        depotId = depotId,
                        transaksiCount = txC,
                        pelangganCount = pelC,
                        produkCount = prodC,
                        kurirCount = kurirC,
                        kasbonLogCount = kasbonC,
                        pengeluaranCount = expC,
                        perawatanJadwalCount = roJadwalC,
                        perawatanLogCount = roLogC,
                        countQueryReadsConsumed = billedReads
                    )
                }
                Result.success(stats)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "depots/$depotId/*#count")
                Result.failure(e)
            }
        }

    private suspend fun safeCount(
        depotRef: com.google.firebase.firestore.DocumentReference,
        collectionName: String
    ): Long {
        return depotRef.collection(collectionName)
            .count()
            .get(AggregateSource.SERVER)
            .await()
            .count
    }

    companion object {
        const val MAX_DEPOTS_LIMIT = 200
        const val MAX_USERS_LIMIT = 300
        const val MAX_STAFF_LINKS_LIMIT = 300
    }
}

private fun DocumentSnapshot.safeString(field: String): String {
    return getString(field)?.trim().orEmpty()
}

private fun DocumentSnapshot.safeTimestampMillis(field: String): Long? {
    val raw = get(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    return when (raw) {
        is Timestamp -> raw.toDate().time
        is Number -> raw.toLong()
        else -> null
    }
}

private fun DocumentSnapshot.toRawUserDoc(): RawSuperAdminUserDoc {
    return RawSuperAdminUserDoc(
        uid = safeString("uid").ifBlank { id },
        email = safeString("email"),
        googleDisplayName = safeString("googleDisplayName"),
        ownerName = safeString("ownerName"),
        depotName = safeString("depotName"),
        phoneNumber = safeString("phoneNumber"),
        address = safeString("address"),
        role = safeString("role").ifBlank { "OWNER" },
        subscriptionTier = safeString("subscriptionTier").ifBlank { "FREE" },
        appVersion = safeString("appVersion"),
        registeredAtMillis = safeTimestampMillis("registeredAt"),
        lastActiveAtMillis = safeTimestampMillis("lastActiveAt")
    )
}

private fun DocumentSnapshot.toRawDepotDoc(): RawSuperAdminDepotDoc {
    val members = (get("memberEmails") as? List<*>)
        ?.mapNotNull { it as? String }
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        .orEmpty()
    return RawSuperAdminDepotDoc(
        depotId = safeString("depotId").ifBlank { id },
        ownerUid = safeString("ownerUid"),
        ownerEmail = safeString("ownerEmail"),
        name = safeString("name"),
        depotName = safeString("depotName"),
        ownerName = safeString("ownerName"),
        phoneNumber = safeString("phoneNumber"),
        address = safeString("address"),
        subscriptionTier = safeString("subscriptionTier").ifBlank { "FREE" },
        memberEmails = members,
        createdAtMillis = safeTimestampMillis("createdAt"),
        updatedAtMillis = safeTimestampMillis("updatedAt")
    )
}

private fun DocumentSnapshot.toRawStaffLinkDoc(): RawSuperAdminStaffLinkDoc {
    return RawSuperAdminStaffLinkDoc(
        emailKey = id,
        depotId = safeString("depotId"),
        staffEmail = safeString("staffEmail"),
        active = getBoolean("active") == true,
        updatedAtMillis = safeTimestampMillis("updatedAt")
    )
}
