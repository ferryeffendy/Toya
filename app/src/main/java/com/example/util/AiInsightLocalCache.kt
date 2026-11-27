package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.entity.AiBusinessInsight
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

/**
 * Cache lokal persisten ringan (berbasis SharedPreferences + JSONObject) untuk menyimpan hasil
 * AI Analytics terakhir di perangkat agar tetap langsung tampil saat HP dibuka dalam kondisi offline
 * atau sinyal lemah. Selalu dibersihkan saat logout atau akses karyawan dicabut.
 */
class AiInsightLocalCache(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(scopeKey: String, insight: AiBusinessInsight, pendingCloudSync: Boolean) {
        val cleanScope = scopeKey.trim().ifBlank { DEFAULT_SCOPE }
        runCatching {
            val json = JSONObject().apply {
                put("scope", cleanScope)
                put("pendingCloudSync", pendingCloudSync)
                put("id", insight.id)
                put("ownerId", insight.ownerId)
                put("depotId", insight.depotId)
                put("periodDays", insight.periodDays)
                put("periodLabel", insight.periodLabel)
                put("insights", JSONArray(insight.insights))
                put("stockAdvice", insight.stockAdvice)
                put("healthStatus", insight.healthStatus)
                put("priorityActionTitle", insight.priorityActionTitle)
                put("priorityActionTarget", insight.priorityActionTarget)
                put("totalOmzet", insight.totalOmzet)
                put("totalKasMasuk", insight.totalKasMasuk)
                put("totalKomisiKurir", insight.totalKomisiKurir)
                put("totalPengeluaran", insight.totalPengeluaran)
                put("topExpenseCategory", insight.topExpenseCategory)
                put("topExpenseAmount", insight.topExpenseAmount)
                put("labaBersih", insight.labaBersih)
                put("marginLabaPersen", insight.marginLabaPersen)
                put("totalGalon", insight.totalGalon)
                put("activeCustomers", insight.activeCustomers)
                put("totalPiutang", insight.totalPiutang)
                put("overduePiutangOver30d", insight.overduePiutangOver30d)
                put("omzetGrowthPercent", insight.omzetGrowthPercent)
                put("galonGrowthPercent", insight.galonGrowthPercent)
                put("labaGrowthPercent", insight.labaGrowthPercent)
                put("modelName", insight.modelName)
                put("timestampMillis", insight.timestamp?.toDate()?.time ?: System.currentTimeMillis())
            }
            prefs.edit()
                .putString(KEY_PREFIX + cleanScope, json.toString())
                .commit()
        }.onFailure { err ->
            Log.w(TAG, "Failed persisting local AI insight cache", err)
        }
    }

    fun load(scopeKey: String): Pair<AiBusinessInsight, Boolean>? {
        val cleanScope = scopeKey.trim().ifBlank { DEFAULT_SCOPE }
        val raw = prefs.getString(KEY_PREFIX + cleanScope, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val arr = json.optJSONArray("insights")
            val insightsList = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim()
                        if (item.isNotBlank()) add(item)
                    }
                }
            }
            if (insightsList.isEmpty()) return null
            val tsMillis = json.optLong("timestampMillis", 0L)
            val insight = AiBusinessInsight(
                id = json.optString("id", ""),
                ownerId = json.optString("ownerId", ""),
                depotId = json.optString("depotId", ""),
                periodDays = json.optInt("periodDays", AiBusinessInsight.DEFAULT_PERIOD_DAYS).coerceIn(1, 3650),
                periodLabel = json.optString("periodLabel", ""),
                insights = insightsList,
                stockAdvice = json.optString("stockAdvice", ""),
                healthStatus = AiBusinessInsight.normalizeHealthStatus(json.optString("healthStatus", "")),
                priorityActionTitle = json.optString("priorityActionTitle", ""),
                priorityActionTarget = AiBusinessInsight.normalizePriorityTarget(json.optString("priorityActionTarget", "")),
                totalOmzet = json.optDouble("totalOmzet", 0.0),
                totalKasMasuk = json.optDouble("totalKasMasuk", 0.0),
                totalKomisiKurir = json.optDouble("totalKomisiKurir", 0.0),
                totalPengeluaran = json.optDouble("totalPengeluaran", 0.0),
                topExpenseCategory = json.optString("topExpenseCategory", ""),
                topExpenseAmount = json.optDouble("topExpenseAmount", 0.0),
                labaBersih = json.optDouble("labaBersih", 0.0),
                marginLabaPersen = json.optDouble("marginLabaPersen", 0.0),
                totalGalon = json.optInt("totalGalon", 0),
                activeCustomers = json.optInt("activeCustomers", 0),
                totalPiutang = json.optDouble("totalPiutang", 0.0),
                overduePiutangOver30d = json.optDouble("overduePiutangOver30d", 0.0),
                omzetGrowthPercent = json.optDouble("omzetGrowthPercent", 0.0),
                galonGrowthPercent = json.optDouble("galonGrowthPercent", 0.0),
                labaGrowthPercent = json.optDouble("labaGrowthPercent", 0.0),
                modelName = json.optString("modelName", AiBusinessInsight.DEFAULT_MODEL_NAME),
                timestamp = if (tsMillis > 0L) Timestamp(Date(tsMillis)) else null
            )
            insight to json.optBoolean("pendingCloudSync", false)
        }.onFailure { err ->
            Log.w(TAG, "Failed reading local AI insight cache", err)
        }.getOrNull()
    }

    fun clearAll() {
        runCatching {
            prefs.edit().clear().commit()
        }
    }

    companion object {
        private const val TAG = "AiInsightLocalCache"
        private const val PREFS_NAME = "toya_ai_insight_cache"
        private const val KEY_PREFIX = "latest_insight_"
        private const val DEFAULT_SCOPE = "local_owner"
    }
}
