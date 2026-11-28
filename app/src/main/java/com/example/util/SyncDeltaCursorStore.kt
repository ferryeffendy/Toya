package com.example.util

import android.content.SharedPreferences
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

internal class SyncDeltaCursorStore(
    private val prefs: SharedPreferences
) {
    fun getDeltaCursor(depotId: String, colName: String): Timestamp? {
        if (depotId.isBlank() || colName.isBlank()) return null
        val sec = prefs.getLong(deltaCursorSecKey(depotId, colName), -1L)
        if (sec < 0L) return null
        val ns = prefs.getInt(deltaCursorNsKey(depotId, colName), 0)
        return Timestamp(sec, ns)
    }

    fun advanceDeltaCursor(
        depotId: String,
        colName: String,
        docs: List<DocumentSnapshot>,
        isFromCache: Boolean,
        markInitializedIfEmpty: Boolean = false
    ) {
        if (isFromCache || depotId.isBlank() || colName.isBlank()) return
        var maxTs = getDeltaCursor(depotId, colName)
        var changed = false

        for (doc in docs) {
            if (doc.metadata.hasPendingWrites()) continue
            val serverTs = doc.getTimestamp("serverUpdatedAt") ?: continue
            if (maxTs == null || compareTimestamp(serverTs, maxTs) > 0) {
                maxTs = serverTs
                changed = true
            }
        }

        if (!changed && markInitializedIfEmpty && maxTs == null) {
            maxTs = Timestamp(0L, 1)
            changed = true
        }

        if (changed && maxTs != null) {
            prefs.edit()
                .putLong(deltaCursorSecKey(depotId, colName), maxTs.seconds)
                .putInt(deltaCursorNsKey(depotId, colName), maxTs.nanoseconds)
                .apply()
        }
    }

    fun clearDeltaCursorsForDepot(depotId: String) {
        if (depotId.isBlank()) return
        val editor = prefs.edit()
        val secPrefix = "${KEY_DELTA_SEC_PREFIX}${depotId}_"
        val nsPrefix = "${KEY_DELTA_NS_PREFIX}${depotId}_"
        prefs.all.keys.forEach { key ->
            if (key.startsWith(secPrefix) || key.startsWith(nsPrefix)) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun clearAllDeltaCursors() {
        val editor = prefs.edit()
        prefs.all.keys.forEach { key ->
            if (key.startsWith(KEY_DELTA_SEC_PREFIX) || key.startsWith(KEY_DELTA_NS_PREFIX)) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    private fun deltaCursorSecKey(depotId: String, colName: String): String =
        "${KEY_DELTA_SEC_PREFIX}${depotId}_$colName"

    private fun deltaCursorNsKey(depotId: String, colName: String): String =
        "${KEY_DELTA_NS_PREFIX}${depotId}_$colName"

    private fun compareTimestamp(a: Timestamp, b: Timestamp): Int {
        val secCmp = a.seconds.compareTo(b.seconds)
        return if (secCmp != 0) secCmp else a.nanoseconds.compareTo(b.nanoseconds)
    }

    companion object {
        private const val KEY_DELTA_SEC_PREFIX = "delta_sec_"
        private const val KEY_DELTA_NS_PREFIX = "delta_ns_"
    }
}
