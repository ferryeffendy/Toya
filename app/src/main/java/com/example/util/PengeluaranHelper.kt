package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.entity.Pengeluaran
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ExpenseCategoryShare(
    val category: String,
    val totalAmount: Double,
    val percentage: Float,
    val itemCount: Int
)

data class ExpenseDateGroup(
    val dayKey: LocalDate,
    val label: String,
    val subtotal: Double,
    val items: List<Pengeluaran>
)

enum class ExpenseSortOrder {
    TERBARU,
    NOMINAL_TERTINGGI,
    NOMINAL_TERENDAH
}

data class ExpensePeriodComparison(
    val currentTotal: Double,
    val previousTotal: Double,
    val deltaPercent: Double
)

object PengeluaranHelper {

    const val CATEGORY_TUTUP_GALON = "Tutup Galon"

    val CANONICAL_CATEGORIES = listOf(
        "Listrik & Air",
        CATEGORY_TUTUP_GALON,
        "Tisu & Segel Galon",
        "Filter & Membran",
        "Bensin & Transport",
        "Perawatan",
        "Operasional"
    )

    fun normalizeCategory(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.equals("Listrik & Air", ignoreCase = true) ||
                trimmed.equals("Bahan Baku", ignoreCase = true) -> "Listrik & Air"
            trimmed.equals("Tutup Galon", ignoreCase = true) ||
                trimmed.equals("Tutup", ignoreCase = true) -> CATEGORY_TUTUP_GALON
            trimmed.equals("Filter & Membran", ignoreCase = true) -> "Filter & Membran"
            trimmed.equals("Tisu & Segel Galon", ignoreCase = true) ||
                trimmed.equals("Tutup & Tisu Galon", ignoreCase = true) -> "Tisu & Segel Galon"
            trimmed.equals("Bensin & Transport", ignoreCase = true) -> "Bensin & Transport"
            trimmed.equals("Perawatan", ignoreCase = true) -> "Perawatan"
            trimmed.equals("Operasional", ignoreCase = true) -> "Operasional"
            trimmed.isEmpty() -> "Operasional"
            else -> trimmed
        }
    }

    fun matchesCategoryFilter(itemCategory: String, selectedCategory: String): Boolean {
        if (selectedCategory.equals("Semua", ignoreCase = true)) return true
        return normalizeCategory(itemCategory).equals(normalizeCategory(selectedCategory), ignoreCase = true)
    }

    fun calculateCategoryCounts(items: List<Pengeluaran>): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        counts["Semua"] = items.size
        items.forEach { item ->
            val key = normalizeCategory(item.kategori)
            if (CANONICAL_CATEGORIES.any { it.equals(key, ignoreCase = true) }) {
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        return counts
    }

    fun calculateCategoryShares(items: List<Pengeluaran>): List<ExpenseCategoryShare> {
        if (items.isEmpty()) return emptyList()
        val totalAll = items.sumOf { it.nominal.coerceAtLeast(0.0) }
        return items
            .groupBy { normalizeCategory(it.kategori) }
            .map { (category, groupItems) ->
                val catTotal = groupItems.sumOf { it.nominal.coerceAtLeast(0.0) }
                val pct = if (totalAll > 0.0) {
                    ((catTotal / totalAll) * 100.0).toFloat()
                } else {
                    0f
                }
                ExpenseCategoryShare(
                    category = category,
                    totalAmount = catTotal,
                    percentage = pct,
                    itemCount = groupItems.size
                )
            }
            .sortedWith(
                compareByDescending<ExpenseCategoryShare> { it.totalAmount }
                    .thenByDescending { it.itemCount }
                    .thenBy { it.category }
            )
    }

    fun sortItems(items: List<Pengeluaran>, sortOrder: ExpenseSortOrder): List<Pengeluaran> {
        return when (sortOrder) {
            ExpenseSortOrder.TERBARU -> items.sortedByDescending { it.tanggal }
            ExpenseSortOrder.NOMINAL_TERTINGGI -> items.sortedWith(
                compareByDescending<Pengeluaran> { it.nominal }.thenByDescending { it.tanggal }
            )
            ExpenseSortOrder.NOMINAL_TERENDAH -> items.sortedWith(
                compareBy<Pengeluaran> { it.nominal }.thenByDescending { it.tanggal }
            )
        }
    }

    fun calculatePeriodComparison(
        currentTotal: Double,
        previousTotal: Double
    ): ExpensePeriodComparison? {
        if (previousTotal <= 0.0) return null
        val deltaPct = ((currentTotal - previousTotal) / previousTotal) * 100.0
        return ExpensePeriodComparison(
            currentTotal = currentTotal,
            previousTotal = previousTotal,
            deltaPercent = deltaPct
        )
    }

    fun groupByDate(
        items: List<Pengeluaran>,
        todayLabel: String,
        yesterdayLabel: String,
        formatOtherDate: (Long) -> String = { FormatUtils.formatDateUi(it) },
        zoneId: ZoneId = ZoneId.systemDefault(),
        todayDate: LocalDate = LocalDate.now(zoneId)
    ): List<ExpenseDateGroup> {
        if (items.isEmpty()) return emptyList()
        val yesterdayDate = todayDate.minusDays(1)
        val grouped = items.groupBy { item ->
            Instant.ofEpochMilli(item.tanggal).atZone(zoneId).toLocalDate()
        }
        return grouped.entries
            .sortedByDescending { it.key }
            .map { (dayKey, dayItems) ->
                val sortedItems = dayItems.sortedByDescending { it.tanggal }
                val label = when (dayKey) {
                    todayDate -> todayLabel
                    yesterdayDate -> yesterdayLabel
                    else -> formatOtherDate(sortedItems.first().tanggal)
                }
                ExpenseDateGroup(
                    dayKey = dayKey,
                    label = label,
                    subtotal = sortedItems.sumOf { it.nominal },
                    items = sortedItems
                )
            }
    }
}

object PengeluaranThousandsFormatter {

    fun sanitizeDigitInput(raw: String, maxDigits: Int = 12): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        val stripped = digits.trimStart('0')
        val normalized = if (stripped.isEmpty()) "0" else stripped
        return normalized.take(maxDigits)
    }

    fun formatDigitsWithDots(digits: String): String {
        if (digits.isEmpty()) return ""
        val len = digits.length
        if (len <= 3) return digits
        val sb = StringBuilder(len + (len - 1) / 3)
        for (i in 0 until len) {
            if (i > 0 && (len - i) % 3 == 0) {
                sb.append('.')
            }
            sb.append(digits[i])
        }
        return sb.toString()
    }

    fun originalToTransformedOffset(digits: String, offset: Int): Int {
        val safeOffset = offset.coerceIn(0, digits.length)
        if (digits.isEmpty() || safeOffset == 0) return 0
        val len = digits.length
        var transformedIndex = 0
        for (i in 0 until len) {
            if (i == safeOffset) return transformedIndex
            if (i > 0 && (len - i) % 3 == 0) {
                transformedIndex++
            }
            transformedIndex++
        }
        return transformedIndex
    }

    fun transformedToOriginalOffset(formattedText: String, offset: Int): Int {
        val safeOffset = offset.coerceIn(0, formattedText.length)
        var digitCount = 0
        for (i in 0 until safeOffset) {
            if (formattedText[i].isDigit()) {
                digitCount++
            }
        }
        return digitCount
    }
}

class RupiahThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val formatted = PengeluaranThousandsFormatter.formatDigitsWithDots(original)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return PengeluaranThousandsFormatter.originalToTransformedOffset(original, offset)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return PengeluaranThousandsFormatter.transformedToOriginalOffset(formatted, offset)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
