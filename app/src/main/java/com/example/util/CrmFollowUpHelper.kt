package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Konteks tindak lanjut WhatsApp CRM agar nada dan isi pesan otomatis menyesuaikan kondisi pelanggan.
 */
enum class CrmFollowUpContext {
    JATUH_TEMPO,
    TERLAMBAT,
    BERISIKO_CHURN,
    PASIF,
    UMUM
}

/**
 * Filter status pelanggan pada tab Jadwal CRM.
 */
enum class CrmJadwalFilter {
    SEMUA,
    TERLAMBAT,
    HARI_INI_BESOK,
    BELUM_DIHUBUNGI
}

/**
 * Mode pengurutan daftar pelanggan pada tab Jadwal CRM.
 */
enum class CrmJadwalSort {
    PRIORITAS,
    TERLAMBAT_LAMA
}

/**
 * Segmen pelanggan pasif agar pelanggan lama yang berhenti pesan (berisiko churn)
 * tidak tercampur dengan prospek baru yang belum pernah memesan.
 */
enum class CrmPasifSegment {
    SEMUA,
    BERISIKO_CHURN,
    PERNAH_RUTIN,
    BELUM_PERNAH_ORDER
}

/**
 * Kriteria pengurutan daftar pelanggan pasif pada tab Pasif CRM.
 */
enum class CrmPasifSort {
    TERLAMA_PASIF,
    GALON_TERBANYAK,
    NAMA_AZ
}

/**
 * Filter rentang waktu untuk analisis ranking loyalitas pelanggan.
 */
enum class CrmRankingPeriod {
    SEMUA,
    BULAN_INI,
    TIGA_PULUH_HARI
}

/**
 * Kriteria pengurutan peringkat pelanggan pada tab Ranking.
 */
enum class CrmRankingSort {
    GALON,
    OMZET
}

/**
 * Segmen loyalitas pelanggan berdasarkan frekuensi, volume galon, dan keteraturan siklus order.
 */
enum class CrmLoyaltyTier {
    VIP,
    RUTIN,
    REGULER
}

/**
 * Arah tren volume pembelian pelanggan (30 hari terakhir vs 30 hari sebelumnya).
 */
enum class CrmOrderTrend {
    UP,
    STABLE,
    DOWN
}

/**
 * Filter segmen loyalitas pada tab Ranking.
 */
enum class CrmRankingSegmentFilter {
    SEMUA,
    VIP,
    RUTIN
}

/**
 * Ringkasan target tindak lanjut harian pada tab Jadwal CRM.
 */
data class CrmJadwalDailySummary(
    val totalJadwalCount: Int,
    val contactedCount: Int,
    val uncontactedCount: Int,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val estimatedPotentialGallons: Int
)

/**
 * Ringkasan metrik loyalitas agregat pada tab Ranking CRM.
 */
data class CrmRankingSummary(
    val totalCustomers: Int,
    val totalGalon: Int,
    val totalOmzet: Double,
    val vipCount: Int,
    val rutinCount: Int,
    val top3SharePercent: Int,
    val top3OmzetSharePercent: Int = 0
)

/**
 * Entri teragregasi pelanggan pasif beserta histori pesanan dan prediksi siklusnya.
 */
data class PasifPelangganEntry(
    val pelanggan: Pelanggan,
    val daysPassive: Long,
    val lastOrderMillis: Long?,
    val totalOrder: Int,
    val totalGalon: Int,
    val prediction: CrmOrderPrediction
) {
    val isChurnRisk: Boolean
        get() = prediction.isChurnRisk || (totalOrder >= 2 && daysPassive > 30L)
}

/**
 * Entri peringkat loyalitas pelanggan untuk periode dan kriteria urut terpilih.
 */
data class RankingPelangganEntry(
    val rank: Int,
    val pelanggan: Pelanggan,
    val totalGalon: Int,
    val totalOrder: Int,
    val totalOmzet: Double,
    val averageIntervalDays: Int?,
    val loyaltyTier: CrmLoyaltyTier = CrmLoyaltyTier.REGULER,
    val orderTrend: CrmOrderTrend = CrmOrderTrend.STABLE,
    val recent30dGalon: Int = 0,
    val previous30dGalon: Int = 0
)

/**
 * Utilitas murni CRM TOYA untuk template pesan WhatsApp kontekstual,
 * pemisahan jadwal aktif vs pelanggan berisiko churn (>30 hari / >3x siklus),
 * validasi status sudah dihubungi dalam siklus berjalan, segmentasi pasif, dan analitik ranking loyalitas.
 */
object CrmFollowUpHelper {

    const val CONTACTED_VALID_WINDOW_MILLIS: Long = 86_400_000L
    const val MAX_ACTIVE_OVERDUE_DAYS: Int = 30
    const val MIN_CHURN_CYCLE_CAP_DAYS: Int = 14
    const val CHURN_CYCLE_MULTIPLIER: Int = 3

    /**
     * Mengevaluasi apakah pelanggan layak tampil di daftar Jadwal tindak lanjut aktif harian.
     * Pelanggan yang lewat jadwal terlalu lama (> 30 hari sejak pesanan terakhir atau > 3x siklus normal, min 14 hari)
     * otomatis dipisahkan ke tab Pasif (Berisiko Churn) agar daftar Jadwal tetap fokus.
     */
    fun isActiveJadwalCandidate(prediction: CrmOrderPrediction): Boolean {
        return when (prediction.status) {
            CrmOrderStatus.DUE_SOON -> true
            CrmOrderStatus.OVERDUE -> !isChurnRiskPrediction(prediction)
            CrmOrderStatus.ACTIVE, CrmOrderStatus.INSUFFICIENT_DATA -> false
        }
    }

    /**
     * Mengevaluasi apakah prediksi order pelanggan termasuk kategori Berisiko Churn
     * (pernah rutin memesan namun terlambat > 30 hari atau > 3x interval rata-rata, minimal 14 hari).
     */
    fun isChurnRiskPrediction(prediction: CrmOrderPrediction): Boolean {
        if (prediction.isChurnRisk) return true
        if (prediction.status != CrmOrderStatus.OVERDUE) return false
        val avgCycle = prediction.averageIntervalDays ?: return false
        val cycleCap = (avgCycle * CHURN_CYCLE_MULTIPLIER).coerceAtLeast(MIN_CHURN_CYCLE_CAP_DAYS)
        val daysSinceLast = prediction.daysSinceLastOrder
            ?: prediction.daysUntilExpected?.let { avgCycle + (-it).coerceAtLeast(0) }
            ?: return false
        return daysSinceLast > MAX_ACTIVE_OVERDUE_DAYS || daysSinceLast > cycleCap
    }

    /**
     * Menentukan konteks tindak lanjut otomatis berdasarkan status prediksi order pelanggan.
     */
    fun resolveFollowUpContext(
        prediction: CrmOrderPrediction,
        isPassiveTab: Boolean = false
    ): CrmFollowUpContext {
        if (isChurnRiskPrediction(prediction)) {
            return CrmFollowUpContext.BERISIKO_CHURN
        }
        if (isPassiveTab) {
            return if (prediction.distinctOrderDays >= 2 && prediction.averageIntervalDays != null) {
                CrmFollowUpContext.BERISIKO_CHURN
            } else {
                CrmFollowUpContext.PASIF
            }
        }
        return when (prediction.status) {
            CrmOrderStatus.OVERDUE -> CrmFollowUpContext.TERLAMBAT
            CrmOrderStatus.DUE_SOON -> CrmFollowUpContext.JATUH_TEMPO
            CrmOrderStatus.ACTIVE, CrmOrderStatus.INSUFFICIENT_DATA -> CrmFollowUpContext.UMUM
        }
    }

    /**
     * Mengevaluasi apakah pelanggan masih berstatus "Sudah Dihubungi" untuk siklus order saat ini.
     * Status otomatis kedaluwarsa setelah 24 jam atau langsung bersih jika ada transaksi baru setelah dihubungi.
     */
    fun isContactedInCurrentCycle(
        lastContactedMillis: Long?,
        lastOrderMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (lastContactedMillis == null || lastContactedMillis <= 0L) return false
        if (lastContactedMillis > nowMillis + 60_000L) return false
        val ageMillis = nowMillis - lastContactedMillis
        if (ageMillis > CONTACTED_VALID_WINDOW_MILLIS) return false
        if (lastOrderMillis != null && lastContactedMillis <= lastOrderMillis) return false
        return true
    }

    /**
     * Menormalkan nama depot untuk pesan WhatsApp (menambahkan prefiks "Depot" bila belum ada).
     */
    fun formatDepotBrandForWhatsApp(rawDepotName: String?): String {
        val trimmed = rawDepotName.orEmpty().trim()
        if (trimmed.isBlank()) return "Depot TOYA"
        return if (trimmed.startsWith("depot", ignoreCase = true)) {
            trimmed
        } else {
            "Depot $trimmed"
        }
    }

    /**
     * Menyusun pesan WhatsApp berbahasa Indonesia sesuai konteks jadwal jatuh tempo, terlambat aktif,
     * berisiko churn (pernah rutin), atau pasif baru, menyesuaikan nama depot air RO,
     * serta opsional menyisipkan pengingat kasbon secara santun apabila [sisaKasbon] > 0.
     */
    fun buildContextualWhatsAppMessage(
        customerName: String,
        prediction: CrmOrderPrediction,
        followUpContext: CrmFollowUpContext,
        passiveDays: Long? = null,
        depotName: String? = null,
        sisaKasbon: Double = 0.0
    ): String {
        val cleanName = customerName.trim().ifBlank { "Bapak/Ibu" }
        val depotBrand = if (depotName.isNullOrBlank()) "depot kami" else formatDepotBrandForWhatsApp(depotName)
        val waterLabel = "air RO segar"
        val avgGallons = prediction.avgGallonsPerOrder?.takeIf { it > 0 }
        val galonSuffix = if (avgGallons != null) " (biasanya $avgGallons galon)" else ""
        val kasbonSuffix = if (sisaKasbon > 0.0) {
            " Sekaligus izin menginformasikan dengan hormat, terdapat catatan tagihan kasbon sebesar ${FormatUtils.formatRupiah(sisaKasbon)}. Terima kasih atas kepercayaannya."
        } else {
            ""
        }

        val baseMessage = when (followUpContext) {
            CrmFollowUpContext.JATUH_TEMPO -> {
                val intervalPart = prediction.averageIntervalDays?.let {
                    " Menurut catatan kami, jadwal isi ulang biasanya tiap $it hari$galonSuffix."
                }.orEmpty()
                "Halo Bapak/Ibu $cleanName, salam hangat dari $depotBrand.$intervalPart Apakah hari ini ingin kami antarkan isi ulang galon $waterLabel? Silakan balas pesan ini agar kurir kami segera mengantar. Terima kasih."
            }
            CrmFollowUpContext.TERLAMBAT -> {
                val overdueDays = (-(prediction.daysUntilExpected ?: -1)).coerceAtLeast(1)
                "Halo Bapak/Ibu $cleanName, salam hangat dari $depotBrand. Jadwal isi ulang galon sudah lewat $overdueDays hari$galonSuffix dari siklus biasanya. Apabila persediaan air minum di tempat Bapak/Ibu sudah mulai habis, silakan kabari kami agar segera kami antarkan hari ini."
            }
            CrmFollowUpContext.BERISIKO_CHURN -> {
                val effectiveDays = passiveDays?.takeIf { it in 1L..998L }
                    ?: prediction.daysSinceLastOrder?.toLong()
                    ?: prediction.daysUntilExpected?.let { (prediction.averageIntervalDays ?: 0) + (-it).coerceAtLeast(1) }?.toLong()
                val cycleNote = prediction.averageIntervalDays?.let { " (biasanya rutin tiap $it hari$galonSuffix)" }.orEmpty()
                if (effectiveDays != null && effectiveDays > 0L) {
                    "Halo Bapak/Ibu $cleanName, semoga sehat selalu. Kami dari $depotBrand ingin menyapa karena sudah $effectiveDays hari belum isi ulang galon$cycleNote. Apabila persediaan $waterLabel di tempat Bapak/Ibu sudah mulai habis, silakan hubungi kami. Kami siap mengantar hari ini."
                } else {
                    "Halo Bapak/Ibu $cleanName, semoga sehat selalu. Kami dari $depotBrand ingin menyapa. Apabila persediaan $waterLabel di tempat Bapak/Ibu sudah mulai habis, silakan hubungi kami. Kami siap mengantar hari ini."
                }
            }
            CrmFollowUpContext.PASIF -> {
                val shortBrand = depotName?.trim()?.takeIf { it.isNotBlank() } ?: "depot kami"
                if (passiveDays != null && passiveDays < 999L) {
                    "Halo Bapak/Ibu $cleanName, semoga sehat selalu. Sudah $passiveDays hari belum pesan galon lagi di $shortBrand. Apabila membutuhkan isi ulang $waterLabel siap antar, silakan kabari kami. Terima kasih."
                } else {
                    "Halo Bapak/Ibu $cleanName, salam hangat dari $depotBrand. Apabila membutuhkan isi ulang $waterLabel siap antar ke lokasi, silakan kabari kami. Terima kasih."
                }
            }
            CrmFollowUpContext.UMUM -> {
                "Halo Bapak/Ibu $cleanName, salam hangat dari $depotBrand. Apakah ada yang bisa kami bantu untuk pengantaran galon hari ini?"
            }
        }
        return baseMessage + kasbonSuffix
    }

    /**
     * Membuka WhatsApp dengan pesan kontekstual (fallback ke Dialer jika aplikasi WA tidak tersedia)
     * sekaligus memicu callback [onMarkContacted] untuk mencatat status hubungi lokal.
     */
    fun launchWhatsAppFollowUp(
        context: Context,
        pelanggan: Pelanggan,
        message: String,
        onMarkContacted: (() -> Unit)? = null
    ) {
        if (pelanggan.no_hp.isBlank()) return
        val formattedPhone = PelangganAuditHelper.normalizePhoneDigits(pelanggan.no_hp)
        val waUri = Uri.parse(
            "https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(message)}"
        )
        val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedWa = runCatching { context.startActivity(waIntent) }.isSuccess
        if (launchedWa) {
            onMarkContacted?.invoke()
            return
        }
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${pelanggan.no_hp}")).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedDial = runCatching { context.startActivity(dialIntent) }.isSuccess
        if (launchedDial) {
            onMarkContacted?.invoke()
        } else {
            Toast.makeText(
                context,
                context.getString(com.example.R.string.msg_no_wa_or_dialer_app),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Menghitung ringkasan target tindak lanjut harian pada tab Jadwal CRM
     * termasuk progres dihubungi dan total estimasi potensi galon.
     */
    fun buildJadwalDailySummary(
        jadwalUiModels: List<com.example.viewmodel.PelangganUiModel>,
        contactedTimestamps: Map<Int, Long>,
        kurirIdFilter: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): CrmJadwalDailySummary {
        val scoped = if (kurirIdFilter == null) {
            jadwalUiModels
        } else {
            jadwalUiModels.filter { it.pelanggan.id_kurir_langganan == kurirIdFilter }
        }
        var contacted = 0
        var overdue = 0
        var dueSoon = 0
        var potentialGallons = 0

        for (model in scoped) {
            val pred = model.crmPrediction
            val isContacted = isContactedInCurrentCycle(
                lastContactedMillis = contactedTimestamps[model.pelanggan.id],
                lastOrderMillis = pred.lastOrderMillis,
                nowMillis = nowMillis
            )
            if (isContacted) contacted++
            if (pred.status == CrmOrderStatus.OVERDUE) overdue++
            if (pred.status == CrmOrderStatus.DUE_SOON) dueSoon++
            potentialGallons += (pred.avgGallonsPerOrder ?: 1).coerceAtLeast(1)
        }

        val total = scoped.size
        return CrmJadwalDailySummary(
            totalJadwalCount = total,
            contactedCount = contacted,
            uncontactedCount = (total - contacted).coerceAtLeast(0),
            overdueCount = overdue,
            dueSoonCount = dueSoon,
            estimatedPotentialGallons = potentialGallons
        )
    }

    /**
     * Menyaring dan mengurutkan daftar pelanggan pada tab Jadwal berdasarkan status tindak lanjut,
     * filter kurir langganan (opsional), dan mode urut.
     */
    fun filterAndSortJadwal(
        jadwalUiModels: List<com.example.viewmodel.PelangganUiModel>,
        filter: CrmJadwalFilter,
        sort: CrmJadwalSort,
        contactedTimestamps: Map<Int, Long>,
        nowMillis: Long = System.currentTimeMillis(),
        kurirIdFilter: Int? = null
    ): List<com.example.viewmodel.PelangganUiModel> {
        val filtered = jadwalUiModels.filter { model ->
            val matchesKurir = kurirIdFilter == null || model.pelanggan.id_kurir_langganan == kurirIdFilter
            if (!matchesKurir) return@filter false
            when (filter) {
                CrmJadwalFilter.SEMUA -> true
                CrmJadwalFilter.TERLAMBAT -> model.crmPrediction.status == CrmOrderStatus.OVERDUE
                CrmJadwalFilter.HARI_INI_BESOK -> model.crmPrediction.status == CrmOrderStatus.DUE_SOON
                CrmJadwalFilter.BELUM_DIHUBUNGI -> !isContactedInCurrentCycle(
                    lastContactedMillis = contactedTimestamps[model.pelanggan.id],
                    lastOrderMillis = model.crmPrediction.lastOrderMillis,
                    nowMillis = nowMillis
                )
            }
        }

        return when (sort) {
            CrmJadwalSort.PRIORITAS -> filtered.sortedWith(
                compareByDescending<com.example.viewmodel.PelangganUiModel> { it.crmPrediction.priorityScore }
                    .thenBy { it.crmPrediction.daysUntilExpected ?: Int.MAX_VALUE }
                    .thenBy { it.pelanggan.nama.lowercase() }
            )
            CrmJadwalSort.TERLAMBAT_LAMA -> filtered.sortedWith(
                compareBy<com.example.viewmodel.PelangganUiModel> { it.crmPrediction.daysUntilExpected ?: Int.MAX_VALUE }
                    .thenByDescending { it.crmPrediction.priorityScore }
                    .thenBy { it.pelanggan.nama.lowercase() }
            )
        }
    }

    /**
     * Menghitung jumlah hari pasif sejak transaksi terakhir pelanggan (atau 999 hari jika belum pernah memesan).
     */
    fun calculatePassiveDays(
        lastOrderMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (lastOrderMillis == null) return 999L
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val lastDate = Instant.ofEpochMilli(lastOrderMillis).atZone(zoneId).toLocalDate()
        return ChronoUnit.DAYS.between(lastDate, today).coerceAtLeast(0L)
    }

    /**
     * Menyusun daftar pelanggan pasif yang mendukung pemisahan segmen (Semua, Berisiko Churn, Pernah Rutin,
     * Belum Pernah Order), filter kurir langganan [kurirIdFilter], serta pengurutan [sort].
     */
    fun buildPassiveCustomerEntries(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        minDays: Long,
        segment: CrmPasifSegment = CrmPasifSegment.SEMUA,
        sort: CrmPasifSort = CrmPasifSort.TERLAMA_PASIF,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        kurirIdFilter: Int? = null
    ): List<PasifPelangganEntry> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val txByCust = HashMap<Int, MutableList<TransaksiDetail>>()
        for (detail in transaksiList) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx) || tx.jumlah <= 0) continue
            val cid = tx.id_pelanggan ?: continue
            txByCust.getOrPut(cid) { ArrayList() }.add(detail)
        }

        val comparator: Comparator<PasifPelangganEntry> = when (sort) {
            CrmPasifSort.TERLAMA_PASIF -> compareBy<PasifPelangganEntry> { it.lastOrderMillis == null }
                .thenByDescending { it.daysPassive }
                .thenByDescending { it.totalGalon }
                .thenBy { it.pelanggan.nama.lowercase() }
            CrmPasifSort.GALON_TERBANYAK -> compareByDescending<PasifPelangganEntry> { it.totalGalon }
                .thenByDescending { it.totalOrder }
                .thenBy { it.pelanggan.nama.lowercase() }
            CrmPasifSort.NAMA_AZ -> compareBy<PasifPelangganEntry> { it.pelanggan.nama.lowercase() }
                .thenByDescending { it.daysPassive }
        }

        return pelangganList
            .asSequence()
            .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
            .filter { kurirIdFilter == null || it.id_kurir_langganan == kurirIdFilter }
            .mapNotNull { cust ->
                val custTxs = txByCust[cust.id].orEmpty()
                var lastOrderMillis: Long? = null
                var totalGalon = 0
                for (detail in custTxs) {
                    val tx = detail.transaksi
                    totalGalon += tx.jumlah
                    if (lastOrderMillis == null || tx.tanggal > lastOrderMillis) {
                        lastOrderMillis = tx.tanggal
                    }
                }
                val hasOrderedBefore = lastOrderMillis != null
                when (segment) {
                    CrmPasifSegment.PERNAH_RUTIN -> if (!hasOrderedBefore) return@mapNotNull null
                    CrmPasifSegment.BELUM_PERNAH_ORDER -> if (hasOrderedBefore) return@mapNotNull null
                    CrmPasifSegment.BERISIKO_CHURN -> if (!hasOrderedBefore) return@mapNotNull null
                    CrmPasifSegment.SEMUA -> Unit
                }

                val daysPassive = calculatePassiveDays(
                    lastOrderMillis = lastOrderMillis,
                    nowMillis = nowMillis,
                    zoneId = zoneId
                )
                // Short-circuit sebelum kalkulasi prediksi WMA penuh bila tidak memenuhi ambang hari pasif
                if (segment != CrmPasifSegment.BERISIKO_CHURN && daysPassive < minDays) {
                    return@mapNotNull null
                }

                val prediction = FormatUtils.calculateCrmPredictionForCustomer(
                    customerTransaksiList = custTxs,
                    today = today,
                    zone = zoneId
                )
                val isChurn = isChurnRiskPrediction(prediction) || (custTxs.size >= 2 && daysPassive > MAX_ACTIVE_OVERDUE_DAYS)

                // Untuk segmen BERISIKO_CHURN, pelanggan yang sudah terdeteksi churn risk (mis. lewat >3x siklus, >=14 hari)
                // tetap masuk meskipun filter hari di bar atas disetel ke nilai default.
                if (segment == CrmPasifSegment.BERISIKO_CHURN && !isChurn) {
                    return@mapNotNull null
                }

                PasifPelangganEntry(
                    pelanggan = cust,
                    daysPassive = daysPassive,
                    lastOrderMillis = lastOrderMillis,
                    totalOrder = custTxs.size,
                    totalGalon = totalGalon,
                    prediction = prediction
                )
            }
            .sortedWith(comparator)
            .toList()
    }

    /**
     * Menentukan segmen loyalitas pelanggan (VIP, RUTIN, REGULER) berdasarkan riwayat order dan siklus.
     */
    fun classifyLoyaltyTier(
        totalOrderAllTime: Int,
        totalGalonAllTime: Int,
        prediction: CrmOrderPrediction
    ): CrmLoyaltyTier {
        val avgGalon = prediction.avgGallonsPerOrder ?: if (totalOrderAllTime > 0) {
            (totalGalonAllTime / totalOrderAllTime).coerceAtLeast(1)
        } else 0

        val isVip = (totalOrderAllTime >= 5 && totalGalonAllTime >= 20) ||
            (totalOrderAllTime >= 3 && avgGalon >= 4 && totalGalonAllTime >= 15) ||
            totalGalonAllTime >= 30
        if (isVip) return CrmLoyaltyTier.VIP

        val isRutin = totalOrderAllTime >= 2 && prediction.averageIntervalDays != null
        if (isRutin) return CrmLoyaltyTier.RUTIN

        return CrmLoyaltyTier.REGULER
    }

    /**
     * Mengevaluasi arah tren pembelian pelanggan berdasarkan perbandingan volume galon 30 hari terakhir
     * terhadap 30 hari sebelumnya (serta kondisi keterlambatan/churn).
     */
    fun evaluateOrderTrend(
        recent30dGalon: Int,
        previous30dGalon: Int,
        prediction: CrmOrderPrediction
    ): CrmOrderTrend {
        if (isChurnRiskPrediction(prediction)) {
            return CrmOrderTrend.DOWN
        }
        return when {
            previous30dGalon == 0 && recent30dGalon >= 4 -> CrmOrderTrend.UP
            previous30dGalon > 0 && recent30dGalon == 0 -> CrmOrderTrend.DOWN
            previous30dGalon > 0 && recent30dGalon >= kotlin.math.ceil(previous30dGalon * 1.25).toInt() &&
                (recent30dGalon - previous30dGalon) >= 2 -> CrmOrderTrend.UP
            previous30dGalon > 0 && recent30dGalon <= kotlin.math.floor(previous30dGalon * 0.75).toInt() &&
                (previous30dGalon - recent30dGalon) >= 2 -> CrmOrderTrend.DOWN
            else -> CrmOrderTrend.STABLE
        }
    }

    /**
     * Menyusun peringkat loyalitas pelanggan berdasarkan rentang waktu [period], kriteria [sort],
     * opsional filter segmen loyalitas [segmentFilter], dan opsional filter kurir [kurirIdFilter].
     */
    fun buildRankedCustomerEntries(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        period: CrmRankingPeriod = CrmRankingPeriod.SEMUA,
        sort: CrmRankingSort = CrmRankingSort.GALON,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        segmentFilter: CrmRankingSegmentFilter = CrmRankingSegmentFilter.SEMUA,
        kurirIdFilter: Int? = null
    ): List<RankingPelangganEntry> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val periodStartMillis = when (period) {
            CrmRankingPeriod.SEMUA -> 0L
            CrmRankingPeriod.BULAN_INI -> today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            CrmRankingPeriod.TIGA_PULUH_HARI -> today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
        val recent30StartMillis = today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prev30StartMillis = today.minusDays(59).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val allTxByCust = HashMap<Int, MutableList<TransaksiDetail>>()
        val periodTxByCust = HashMap<Int, MutableList<TransaksiDetail>>()
        val recent30GalonByCust = HashMap<Int, Int>()
        val prev30GalonByCust = HashMap<Int, Int>()

        for (detail in transaksiList) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx) || tx.jumlah <= 0) continue
            val cid = tx.id_pelanggan ?: continue
            allTxByCust.getOrPut(cid) { ArrayList() }.add(detail)
            if (tx.tanggal >= periodStartMillis) {
                periodTxByCust.getOrPut(cid) { ArrayList() }.add(detail)
            }
            if (tx.tanggal >= recent30StartMillis) {
                recent30GalonByCust[cid] = (recent30GalonByCust[cid] ?: 0) + tx.jumlah
            } else if (tx.tanggal >= prev30StartMillis) {
                prev30GalonByCust[cid] = (prev30GalonByCust[cid] ?: 0) + tx.jumlah
            }
        }

        val raw = pelangganList
            .asSequence()
            .filter {
                !KaryawanScopeHelper.isSoftDeletedPelanggan(it) &&
                    (kurirIdFilter == null || it.id_kurir_langganan == kurirIdFilter)
            }
            .mapNotNull { cust ->
                val allCustTxs = allTxByCust[cust.id].orEmpty()
                val periodTxs = periodTxByCust[cust.id].orEmpty()
                if (period != CrmRankingPeriod.SEMUA && periodTxs.isEmpty()) {
                    return@mapNotNull null
                }
                var totalGalon = 0
                var totalOmzet = 0.0
                for (detail in periodTxs) {
                    val tx = detail.transaksi
                    totalGalon += tx.jumlah
                    if (tx.total_harga.isFinite()) totalOmzet += tx.total_harga
                }
                val allTimeGalon = if (period == CrmRankingPeriod.SEMUA) {
                    totalGalon
                } else {
                    var sum = 0
                    for (detail in allCustTxs) {
                        sum += detail.transaksi.jumlah
                    }
                    sum
                }
                val prediction = FormatUtils.calculateCrmPredictionForCustomer(
                    customerTransaksiList = allCustTxs,
                    today = today,
                    zone = zoneId
                )
                val loyaltyTier = classifyLoyaltyTier(
                    totalOrderAllTime = allCustTxs.size,
                    totalGalonAllTime = allTimeGalon,
                    prediction = prediction
                )
                when (segmentFilter) {
                    CrmRankingSegmentFilter.SEMUA -> Unit
                    CrmRankingSegmentFilter.VIP -> if (loyaltyTier != CrmLoyaltyTier.VIP) return@mapNotNull null
                    CrmRankingSegmentFilter.RUTIN -> if (loyaltyTier != CrmLoyaltyTier.RUTIN) return@mapNotNull null
                }
                val recent30 = recent30GalonByCust[cust.id] ?: 0
                val prev30 = prev30GalonByCust[cust.id] ?: 0
                val trend = evaluateOrderTrend(
                    recent30dGalon = recent30,
                    previous30dGalon = prev30,
                    prediction = prediction
                )
                RankingPelangganEntry(
                    rank = 0,
                    pelanggan = cust,
                    totalGalon = totalGalon,
                    totalOrder = periodTxs.size,
                    totalOmzet = totalOmzet,
                    averageIntervalDays = prediction.averageIntervalDays,
                    loyaltyTier = loyaltyTier,
                    orderTrend = trend,
                    recent30dGalon = recent30,
                    previous30dGalon = prev30
                )
            }
            .sortedWith(
                when (sort) {
                    CrmRankingSort.GALON -> compareByDescending<RankingPelangganEntry> { it.totalGalon }
                        .thenByDescending { it.totalOmzet }
                        .thenBy { it.pelanggan.nama.lowercase() }
                    CrmRankingSort.OMZET -> compareByDescending<RankingPelangganEntry> { it.totalOmzet }
                        .thenByDescending { it.totalGalon }
                        .thenBy { it.pelanggan.nama.lowercase() }
                }
            )
            .toList()

        return raw.mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }

    /**
     * Menghitung ringkasan analitik loyalitas dari daftar peringkat untuk ditampilkan pada banner tab Ranking.
     */
    fun buildRankingSummary(
        entries: List<RankingPelangganEntry>,
        sort: CrmRankingSort = CrmRankingSort.GALON
    ): CrmRankingSummary {
        if (entries.isEmpty()) {
            return CrmRankingSummary(
                totalCustomers = 0,
                totalGalon = 0,
                totalOmzet = 0.0,
                vipCount = 0,
                rutinCount = 0,
                top3SharePercent = 0,
                top3OmzetSharePercent = 0
            )
        }
        var totalGalon = 0
        var totalOmzet = 0.0
        var top3Galon = 0
        var top3Omzet = 0.0
        var vipCount = 0
        var rutinCount = 0
        for (i in entries.indices) {
            val e = entries[i]
            totalGalon += e.totalGalon
            val validOmzet = if (e.totalOmzet.isFinite()) e.totalOmzet else 0.0
            totalOmzet += validOmzet
            if (i < 3) {
                top3Galon += e.totalGalon
                top3Omzet += validOmzet
            }
            when (e.loyaltyTier) {
                CrmLoyaltyTier.VIP -> vipCount++
                CrmLoyaltyTier.RUTIN -> rutinCount++
                CrmLoyaltyTier.REGULER -> Unit
            }
        }
        val top3GalonShare = if (totalGalon > 0) {
            kotlin.math.round((top3Galon.toDouble() / totalGalon.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val top3OmzetShare = if (totalOmzet > 0.0) {
            kotlin.math.round((top3Omzet / totalOmzet) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val activeTop3Share = when (sort) {
            CrmRankingSort.GALON -> top3GalonShare
            CrmRankingSort.OMZET -> if (top3OmzetShare > 0) top3OmzetShare else top3GalonShare
        }

        return CrmRankingSummary(
            totalCustomers = entries.size,
            totalGalon = totalGalon,
            totalOmzet = totalOmzet,
            vipCount = vipCount,
            rutinCount = rutinCount,
            top3SharePercent = activeTop3Share,
            top3OmzetSharePercent = top3OmzetShare
        )
    }
}
