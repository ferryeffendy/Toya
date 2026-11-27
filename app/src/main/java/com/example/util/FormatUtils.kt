package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {

    private val idLocale = Locale("id", "ID")
    private val idSymbols = java.text.DecimalFormatSymbols(idLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val integerNumberFormatter = object : ThreadLocal<java.text.DecimalFormat>() {
        override fun initialValue(): java.text.DecimalFormat =
            java.text.DecimalFormat("#,##0", idSymbols)
    }

    private val singleDecimalFormatter = object : ThreadLocal<java.text.DecimalFormat>() {
        override fun initialValue(): java.text.DecimalFormat =
            java.text.DecimalFormat("#,##0.0", idSymbols)
    }

    private val dateUiFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy", idLocale)
    }

    private val dateTimeUiFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
    }

    private val dateTableFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd/MM/yyyy", idLocale)
    }

    private val dateTimeTableFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd/MM/yyyy HH:mm", idLocale)
    }

    private val timeOnlyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("HH:mm", idLocale)
    }

    private val shortDayMonthFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM", idLocale)
    }

    private val headerDayDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("EEE, dd MMM", idLocale)
    }

    /**
     * Compact day and date for the Dashboard header: e.g. "Rab, 25 Nov".
     */
    fun formatHeaderDate(timestamp: Long = System.currentTimeMillis()): String {
        val raw = requireNotNull(headerDayDateFormatter.get()).format(Date(timestamp))
        return raw.replace(".", "").trim()
    }

    /**
     * Standard Indonesian Rupiah currency format: "Rp 15.000" or "-Rp 15.000".
     * Guaranteed deterministic separator (dot for thousands, no decimals).
     */
    fun formatRupiah(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val isNegative = safeAmount < 0.0
        val absVal = kotlin.math.abs(safeAmount)
        val numStr = requireNotNull(integerNumberFormatter.get()).format(absVal)
        return if (isNegative) "-Rp $numStr" else "Rp $numStr"
    }

    /**
     * Compact Indonesian Rupiah format for narrow badges: e.g. "Rp 15rb", "Rp 1,2jt".
     */
    fun formatCompactRupiah(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val isNegative = safeAmount < 0.0
        val absVal = kotlin.math.abs(safeAmount)
        val prefix = if (isNegative) "-Rp " else "Rp "
        return when {
            absVal >= 1_000_000_000.0 -> {
                val v = absVal / 1_000_000_000.0
                val s = if (v % 1.0 < 0.05) String.format(idLocale, "%.0f", v) else String.format(idLocale, "%.1f", v)
                "${prefix}${s}M"
            }
            absVal >= 1_000_000.0 -> {
                val v = absVal / 1_000_000.0
                val s = if (v % 1.0 < 0.05) String.format(idLocale, "%.0f", v) else String.format(idLocale, "%.1f", v)
                "${prefix}${s}jt"
            }
            absVal >= 10_000.0 -> {
                val v = absVal / 1_000.0
                val s = if (v % 1.0 < 0.05) String.format(idLocale, "%.0f", v) else String.format(idLocale, "%.1f", v)
                "${prefix}${s}rb"
            }
            else -> formatRupiah(safeAmount)
        }
    }

    /**
     * Standard Indonesian number grouping: "1.250"
     */
    fun formatNumber(number: Number): String {
        val safeNumber: Number = when (number) {
            is Double -> if (number.isFinite()) number else 0.0
            is Float -> if (number.isFinite()) number else 0f
            else -> number
        }
        return requireNotNull(integerNumberFormatter.get()).format(safeNumber)
    }

    /**
     * Standard Indonesian percentage with comma decimal separator: "15,5%"
     */
    fun formatPercent(percent: Double, decimals: Int = 1): String {
        val safePercent = if (percent.isFinite()) percent else 0.0
        val formatted = when {
            decimals <= 0 -> requireNotNull(integerNumberFormatter.get()).format(safePercent)
            decimals == 1 -> requireNotNull(singleDecimalFormatter.get()).format(safePercent)
            else -> {
                val pattern = "#,##0." + "0".repeat(decimals)
                java.text.DecimalFormat(pattern, idSymbols).format(safePercent)
            }
        }
        return "$formatted%"
    }

    /**
     * Memformat label metode bayar untuk tampilan UI dalam Bahasa Indonesia.
     * Menjaga kompatibilitas data historis "Cash" agar tetap tampil sebagai "Tunai".
     */
    fun formatMetodeBayarLabel(metode: String?): String {
        val clean = metode?.trim().orEmpty()
        return when {
            clean.isBlank() || clean == "-" || clean.equals("Cash", ignoreCase = true) || clean.equals("Tunai", ignoreCase = true) -> "Tunai"
            clean.equals("Bayar Sebagian", ignoreCase = true) -> "Bayar Sebagian"
            else -> clean
        }
    }

    /**
     * Standard UI date: "13 Nov 2026"
     */
    fun formatDateUi(timestamp: Long): String {
        return requireNotNull(dateUiFormatter.get()).format(Date(timestamp))
    }

    /**
     * Standard UI date with time: "13 Nov 2026, 14:30"
     */
    fun formatDateTimeUi(timestamp: Long): String {
        return requireNotNull(dateTimeUiFormatter.get()).format(Date(timestamp))
    }

    /**
     * Standard Table / Receipt date: "13/11/2026"
     */
    fun formatDateTable(timestamp: Long): String {
        return requireNotNull(dateTableFormatter.get()).format(Date(timestamp))
    }

    /**
     * Standard Table / Receipt date with time: "13/11/2026 14:30"
     */
    fun formatDateTimeTable(timestamp: Long): String {
        return requireNotNull(dateTimeTableFormatter.get()).format(Date(timestamp))
    }

    fun formatDate(timestamp: Long): String {
        return formatDateTimeUi(timestamp)
    }

    fun formatDateTime(timestamp: Long): String {
        return formatDateTimeUi(timestamp)
    }

    fun formatDateShort(timestamp: Long): String {
        return formatDateTable(timestamp)
    }

    fun formatTimeOnly(timestamp: Long): String {
        return requireNotNull(timeOnlyFormatter.get()).format(Date(timestamp))
    }

    fun daysSince(timestamp: Long): Long {
        val diffMillis = System.currentTimeMillis() - timestamp
        return if (diffMillis <= 0) 0 else TimeUnit.MILLISECONDS.toDays(diffMillis)
    }

    fun formatPhoneForWhatsApp(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 6) return ""
        return when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    fun buildEmployeeWhatsAppMessage(
        customerName: String,
        sisaKasbon: Double,
        unpaidCount: Int,
        isKasbonReminder: Boolean,
        depotName: String? = null
    ): String {
        val cleanName = customerName.trim().ifBlank { "Bapak/Ibu" }
        val cleanDepot = depotName?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            if (raw.startsWith("depot", ignoreCase = true)) raw else "Depot $raw"
        } ?: "depot kami"
        return if (isKasbonReminder && sisaKasbon > 0.0) {
            val notaText = if (unpaidCount > 0) " ($unpaidCount nota)" else ""
            "Halo $cleanName, izin mengingatkan catatan kasbon galon di $cleanDepot masih ${formatRupiah(sisaKasbon)}$notaText ya. Terima kasih."
        } else {
            "Halo $cleanName, dari $cleanDepot. Galonnya mau diantar hari ini?"
        }
    }

    fun getStartOfDay(timestamp: Long = System.currentTimeMillis()): Long {
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return date.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun getEndOfDay(timestamp: Long = System.currentTimeMillis()): Long {
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    }

    fun getStartOfWeek(timestamp: Long = System.currentTimeMillis()): Long {
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val monday = date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        return monday.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun getStartOfMonth(timestamp: Long = System.currentTimeMillis()): Long {
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return date.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun getStartOfYear(timestamp: Long = System.currentTimeMillis()): Long {
        val zone = java.time.ZoneId.systemDefault()
        val date = java.time.Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return date.withDayOfYear(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun getDaysInCurrentMonth(): Int {
        val cal = Calendar.getInstance()
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun getCurrentDayOfMonth(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    /**
     * Prediksi jadwal order CRM berbasis Adaptive Weighted Moving Average (WMA) O(K log K):
     * - Mengkonsolidasikan transaksi hari yang sama (split order) menjadi total galon harian.
     * - Menerapkan WMA (bobot linear 1..k pada 6 observasi terbaru) untuk interval jeda DAN volume galon harian.
     * - Menjaga outlier jeda libur panjang dengan median upper-cap adaptif.
     * - Menyesuaikan tanggal prediksi berikutnya secara proporsional (terbatas 0.5x–2.0x) bila volume
     *   order terakhir menyimpang signifikan dari kebiasaan WMA pelanggan (>= 3 hari order).
     * - Menambahkan bonus konsistensi siklus (stability bonus) ke skor prioritas.
     */
    fun calculateCrmPredictionForCustomer(
        customerTransaksiList: List<com.example.data.entity.TransaksiDetail>,
        today: java.time.LocalDate = java.time.LocalDate.now(java.time.ZoneId.systemDefault()),
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault()
    ): CrmOrderPrediction {
        val dailyGallons = java.util.TreeMap<java.time.LocalDate, Int>()
        var lastOrderMillis: Long? = null
        for (detail in customerTransaksiList) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx) || tx.jumlah <= 0) continue
            if (lastOrderMillis == null || tx.tanggal > lastOrderMillis) {
                lastOrderMillis = tx.tanggal
            }
            val orderDate = java.time.Instant.ofEpochMilli(tx.tanggal)
                .atZone(zone)
                .toLocalDate()
            dailyGallons[orderDate] = (dailyGallons[orderDate] ?: 0) + tx.jumlah
        }

        if (dailyGallons.isEmpty()) {
            return CrmOrderPrediction(
                status = CrmOrderStatus.INSUFFICIENT_DATA,
                badgeText = "Belum ada jadwal",
                priorityScore = 0,
                avgGallonsPerOrder = null,
                lastOrderMillis = null,
                distinctOrderDays = 0,
                isReliableCycle = false
            )
        }

        val distinctDates = ArrayList<java.time.LocalDate>(dailyGallons.size)
        val dailyVolumes = ArrayList<Int>(dailyGallons.size)
        for ((date, qty) in dailyGallons) {
            distinctDates.add(date)
            dailyVolumes.add(qty)
        }

        // WMA volume galon harian pada maksimal 6 hari order terbaru (bobot linear 1..m)
        val volStartIdx = (dailyVolumes.size - 6).coerceAtLeast(0)
        var galonWeightedSum = 0.0
        var galonTotalWeight = 0.0
        for (i in volStartIdx until dailyVolumes.size) {
            val w = (i - volStartIdx + 1).toDouble()
            galonWeightedSum += dailyVolumes[i].toDouble() * w
            galonTotalWeight += w
        }
        val wmaGallonsExact = galonWeightedSum / galonTotalWeight.coerceAtLeast(1.0)
        val avgGallons = kotlin.math.round(wmaGallonsExact).toInt().coerceAtLeast(1)

        if (distinctDates.size < 2) {
            return CrmOrderPrediction(
                status = CrmOrderStatus.INSUFFICIENT_DATA,
                badgeText = "Belum ada jadwal",
                priorityScore = 0,
                avgGallonsPerOrder = avgGallons,
                lastOrderMillis = lastOrderMillis,
                distinctOrderDays = distinctDates.size,
                isReliableCycle = false
            )
        }

        val differences = ArrayList<Long>(distinctDates.size - 1)
        for (i in 0 until distinctDates.size - 1) {
            val diff = java.time.temporal.ChronoUnit.DAYS.between(distinctDates[i], distinctDates[i + 1])
            if (diff > 0) differences.add(diff)
        }

        if (differences.isEmpty()) {
            return CrmOrderPrediction(
                status = CrmOrderStatus.INSUFFICIENT_DATA,
                badgeText = "Belum ada jadwal",
                priorityScore = 0,
                avgGallonsPerOrder = avgGallons,
                lastOrderMillis = lastOrderMillis,
                distinctOrderDays = distinctDates.size,
                isReliableCycle = false
            )
        }

        // Ambil hingga 6 interval terbaru agar adaptif terhadap perubahan pola konsumsi terkini
        val recentIntervals = if (differences.size > 6) {
            differences.subList(differences.size - 6, differences.size)
        } else {
            differences
        }
        val guardedIntervals = if (recentIntervals.size >= 3) {
            val sorted = recentIntervals.sorted()
            val mid = sorted.size / 2
            val median = if (sorted.size % 2 == 1) {
                sorted[mid].toDouble()
            } else {
                (sorted[mid - 1] + sorted[mid]) / 2.0
            }
            val upperCap = (median * 2.5).coerceAtLeast(median + 7.0)
            recentIntervals.map { it.toDouble().coerceAtMost(upperCap) }
        } else {
            recentIntervals.map { it.toDouble() }
        }

        // Rata-rata berbobot WMA: interval terbaru memiliki bobot lebih besar (1, 2, ..., k)
        var weightedSum = 0.0
        var totalWeight = 0.0
        for (idx in guardedIntervals.indices) {
            val weight = (idx + 1).toDouble()
            weightedSum += guardedIntervals[idx] * weight
            totalWeight += weight
        }

        val baseIntervalExact = weightedSum / totalWeight.coerceAtLeast(1.0)
        val avgIntervalDays = kotlin.math.round(baseIntervalExact)
            .toInt()
            .coerceAtLeast(1)
        val lastOrderDate = distinctDates[distinctDates.size - 1]
        val lastOrderDayGallons = dailyVolumes[dailyVolumes.size - 1]

        // Penyesuaian proporsional berdasarkan volume order terakhir terhadap WMA galon (dibatasi 0.5x..2.0x)
        val effectiveNextCycleDays = if (distinctDates.size >= 3 && wmaGallonsExact > 0.0) {
            val volumeRatio = (lastOrderDayGallons.toDouble() / wmaGallonsExact).coerceIn(0.5, 2.0)
            if (kotlin.math.abs(volumeRatio - 1.0) >= 0.15) {
                kotlin.math.round(baseIntervalExact * volumeRatio).toInt().coerceAtLeast(1)
            } else {
                avgIntervalDays
            }
        } else {
            avgIntervalDays
        }

        val nextExpectedDate = lastOrderDate.plusDays(effectiveNextCycleDays.toLong())
        val daysUntilExpected = java.time.temporal.ChronoUnit.DAYS.between(today, nextExpectedDate).toInt()

        val nextExpectedMillis = nextExpectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val formattedDate = requireNotNull(shortDayMonthFormatter.get()).format(Date(nextExpectedMillis))

        val status = when {
            daysUntilExpected > 1 -> CrmOrderStatus.ACTIVE
            daysUntilExpected in 0..1 -> CrmOrderStatus.DUE_SOON
            else -> CrmOrderStatus.OVERDUE
        }

        val badgeText = when (status) {
            CrmOrderStatus.ACTIVE -> "Prediksi: $formattedDate"
            CrmOrderStatus.DUE_SOON -> if (daysUntilExpected <= 0) "Isi ulang hari ini" else "Besok isi ulang"
            CrmOrderStatus.OVERDUE -> "Lewat ${-daysUntilExpected} hari"
            CrmOrderStatus.INSUFFICIENT_DATA -> "Belum ada jadwal"
        }

        val daysSinceLast = java.time.temporal.ChronoUnit.DAYS.between(lastOrderDate, today)
            .toInt()
            .coerceAtLeast(0)
        val churnCycleCapDays = (maxOf(avgIntervalDays, effectiveNextCycleDays) * 3).coerceAtLeast(14)
        val isChurnRisk = status == CrmOrderStatus.OVERDUE &&
            (daysSinceLast > 30 || daysSinceLast > churnCycleCapDays)

        val isReliableCycle = distinctDates.size >= 3
        val urgencyScore = when (status) {
            CrmOrderStatus.OVERDUE -> {
                val ratio = (-daysUntilExpected).toDouble() / effectiveNextCycleDays.coerceAtLeast(1).toDouble()
                55 + kotlin.math.round(ratio * 35.0).toInt().coerceIn(5, 45)
            }
            CrmOrderStatus.DUE_SOON -> if (daysUntilExpected <= 0) 50 else 36
            CrmOrderStatus.ACTIVE -> (22 - daysUntilExpected).coerceIn(1, 22)
            CrmOrderStatus.INSUFFICIENT_DATA -> 0
        }
        val volumeBonus = (avgGallons * 3).coerceIn(3, 18)
        val reliabilityBonus = if (isReliableCycle) 8 else 0
        val stabilityBonus = if (guardedIntervals.size >= 2) {
            var devSum = 0.0
            for (interval in guardedIntervals) {
                devSum += kotlin.math.abs(interval - baseIntervalExact)
            }
            val cv = (devSum / guardedIntervals.size) / baseIntervalExact.coerceAtLeast(1.0)
            when {
                cv <= 0.20 -> 6
                cv <= 0.40 -> 3
                else -> 0
            }
        } else {
            0
        }
        val priorityScore = if (status == CrmOrderStatus.INSUFFICIENT_DATA) {
            0
        } else {
            urgencyScore + volumeBonus + reliabilityBonus + stabilityBonus
        }

        return CrmOrderPrediction(
            status = status,
            averageIntervalDays = avgIntervalDays,
            nextExpectedDateMillis = nextExpectedMillis,
            nextExpectedDateFormatted = formattedDate,
            daysUntilExpected = daysUntilExpected,
            badgeText = badgeText,
            priorityScore = priorityScore,
            avgGallonsPerOrder = avgGallons,
            lastOrderMillis = lastOrderMillis,
            distinctOrderDays = distinctDates.size,
            isReliableCycle = isReliableCycle,
            daysSinceLastOrder = daysSinceLast,
            isChurnRisk = isChurnRisk
        )
    }

    fun calculateCrmPrediction(
        customerId: Int,
        transaksiList: List<com.example.data.entity.TransaksiDetail>
    ): CrmOrderPrediction {
        val customerTxs = transaksiList.filter { it.transaksi.id_pelanggan == customerId }
        return calculateCrmPredictionForCustomer(customerTxs)
    }

    fun calculateEstimatedIntervalDays(
        customerId: Int,
        transaksiList: List<com.example.data.entity.TransaksiDetail>
    ): Int? {
        return calculateCrmPrediction(customerId, transaksiList).averageIntervalDays
    }

    fun calculateEmployeeInsightForCustomer(
        prediction: CrmOrderPrediction,
        customerTxs: List<com.example.data.entity.TransaksiDetail>
    ): EmployeeCustomerInsight {
        var validCount = 0
        var totalGalon = 0
        var maxTanggal: Long? = null
        for (detail in customerTxs) {
            val tx = detail.transaksi
            if (KaryawanScopeHelper.isDeletedTransaksi(tx) || tx.jumlah <= 0) continue
            validCount++
            totalGalon += tx.jumlah
            if (maxTanggal == null || tx.tanggal > maxTanggal) {
                maxTanggal = tx.tanggal
            }
        }
        val lastOrderMillis = prediction.lastOrderMillis ?: maxTanggal
        val daysSinceLastOrder = lastOrderMillis?.let { daysSince(it) }
        val avgGallons = prediction.avgGallonsPerOrder ?: if (validCount > 0) {
            kotlin.math.round(totalGalon.toDouble() / validCount.toDouble()).toInt().coerceAtLeast(1)
        } else {
            null
        }

        val bucket = when (prediction.status) {
            CrmOrderStatus.OVERDUE -> EmployeeScheduleBucket.TERLAMBAT
            CrmOrderStatus.DUE_SOON -> {
                if ((prediction.daysUntilExpected ?: 0) <= 0) {
                    EmployeeScheduleBucket.HARI_INI
                } else {
                    EmployeeScheduleBucket.BESOK
                }
            }
            CrmOrderStatus.ACTIVE -> EmployeeScheduleBucket.JADWAL_NANTI
            CrmOrderStatus.INSUFFICIENT_DATA -> EmployeeScheduleBucket.BELUM_TERPREDIKSI
        }

        val badgeLabel = when (bucket) {
            EmployeeScheduleBucket.TERLAMBAT -> {
                val overdueDays = -(prediction.daysUntilExpected ?: -1)
                "Lewat $overdueDays hari"
            }
            EmployeeScheduleBucket.HARI_INI -> "Jadwal Hari Ini"
            EmployeeScheduleBucket.BESOK -> "Jadwal Besok"
            EmployeeScheduleBucket.JADWAL_NANTI -> "Jadwal: ${prediction.nextExpectedDateFormatted ?: "-"}"
            EmployeeScheduleBucket.BELUM_TERPREDIKSI -> {
                if (validCount > 0) "Baru ${validCount}x order" else "Langganan Baru"
            }
        }

        return EmployeeCustomerInsight(
            daysSinceLastOrder = daysSinceLastOrder,
            lastOrderMillis = lastOrderMillis,
            avgGallonsPerOrder = avgGallons,
            scheduleBucket = bucket,
            badgeLabel = badgeLabel
        )
    }

    fun calculateEmployeeInsight(
        customerId: Int,
        prediction: CrmOrderPrediction,
        transaksiList: List<com.example.data.entity.TransaksiDetail>
    ): EmployeeCustomerInsight {
        val customerTxs = transaksiList.filter { it.transaksi.id_pelanggan == customerId }
        return calculateEmployeeInsightForCustomer(prediction, customerTxs)
    }
}

enum class CrmOrderStatus {
    ACTIVE,
    DUE_SOON,
    OVERDUE,
    INSUFFICIENT_DATA
}

enum class EmployeeScheduleBucket {
    TERLAMBAT,
    HARI_INI,
    BESOK,
    JADWAL_NANTI,
    BELUM_TERPREDIKSI
}

data class EmployeeCustomerInsight(
    val daysSinceLastOrder: Long? = null,
    val lastOrderMillis: Long? = null,
    val avgGallonsPerOrder: Int? = null,
    val scheduleBucket: EmployeeScheduleBucket = EmployeeScheduleBucket.BELUM_TERPREDIKSI,
    val badgeLabel: String = "Pelanggan Baru"
)

data class CrmOrderPrediction(
    val status: CrmOrderStatus,
    val averageIntervalDays: Int? = null,
    val nextExpectedDateMillis: Long? = null,
    val nextExpectedDateFormatted: String? = null,
    val daysUntilExpected: Int? = null,
    val badgeText: String = "Belum ada jadwal",
    val priorityScore: Int = 0,
    val avgGallonsPerOrder: Int? = null,
    val lastOrderMillis: Long? = null,
    val distinctOrderDays: Int = 0,
    val isReliableCycle: Boolean = false,
    val daysSinceLastOrder: Int? = null,
    val isChurnRisk: Boolean = false
)

