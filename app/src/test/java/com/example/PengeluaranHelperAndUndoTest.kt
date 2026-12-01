package com.example

import android.content.Context
import androidx.compose.ui.text.AnnotatedString
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Pengeluaran
import com.example.data.repository.ToyaRepository
import com.example.util.PengeluaranHelper
import com.example.util.PengeluaranThousandsFormatter
import com.example.util.RupiahThousandsVisualTransformation
import com.example.util.SyncCollections
import com.example.util.SyncOperations
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PengeluaranHelperAndUndoTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: ToyaRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ToyaRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `thousand separator formatting and offset mapping preserve invariants`() {
        assertEquals("", PengeluaranThousandsFormatter.formatDigitsWithDots(""))
        assertEquals("500", PengeluaranThousandsFormatter.formatDigitsWithDots("500"))
        assertEquals("1.500", PengeluaranThousandsFormatter.formatDigitsWithDots("1500"))
        assertEquals("150.000", PengeluaranThousandsFormatter.formatDigitsWithDots("150000"))
        assertEquals("1.250.000", PengeluaranThousandsFormatter.formatDigitsWithDots("1250000"))

        assertEquals("150000", PengeluaranThousandsFormatter.sanitizeDigitInput("150.000"))
        assertEquals("500", PengeluaranThousandsFormatter.sanitizeDigitInput("00500"))
        assertEquals("0", PengeluaranThousandsFormatter.sanitizeDigitInput("000"))
        assertEquals("", PengeluaranThousandsFormatter.sanitizeDigitInput("abc"))

        val transformation = RupiahThousandsVisualTransformation()
        val samples = listOf("", "5", "50", "500", "1500", "12500", "150000", "1250000", "999999999")
        samples.forEach { digits ->
            val result = transformation.filter(AnnotatedString(digits))
            val formatted = result.text.text
            val mapping = result.offsetMapping

            var prevTransformed = 0
            for (k in 0..digits.length) {
                val t = mapping.originalToTransformed(k)
                assertTrue("t=$t out of bounds for '$digits'", t in 0..formatted.length)
                assertTrue("non-monotonic originalToTransformed for '$digits'", t >= prevTransformed)
                prevTransformed = t

                val back = mapping.transformedToOriginal(t)
                assertEquals("round-trip mismatch at k=$k for '$digits'", k, back)
            }

            var prevOrig = 0
            for (t in 0..formatted.length) {
                val k = mapping.transformedToOriginal(t)
                assertTrue("k=$k out of bounds for '$formatted'", k in 0..digits.length)
                assertTrue("non-monotonic transformedToOriginal for '$formatted'", k >= prevOrig)
                prevOrig = k
            }
        }
    }

    @Test
    fun `category normalization and share calculation sort descending and sum to 100 percent`() {
        assertEquals("Listrik & Air", PengeluaranHelper.normalizeCategory("Bahan Baku"))
        assertEquals("Tisu & Segel Galon", PengeluaranHelper.normalizeCategory("Tutup & Tisu Galon"))
        assertEquals("Tutup Galon", PengeluaranHelper.normalizeCategory("Tutup Galon"))
        assertEquals("Tutup Galon", PengeluaranHelper.normalizeCategory("tutup"))
        assertTrue(PengeluaranHelper.CANONICAL_CATEGORIES.contains("Tutup Galon"))

        val items = listOf(
            Pengeluaran(id = 1, tanggal = 1000L, nama_item = "Token", kategori = "Listrik & Air", nominal = 100_000.0),
            Pengeluaran(id = 2, tanggal = 2000L, nama_item = "Segel", kategori = "Tutup & Tisu Galon", nominal = 50_000.0),
            Pengeluaran(id = 3, tanggal = 3000L, nama_item = "Bensin", kategori = "Bensin & Transport", nominal = 50_000.0)
        )

        val shares = PengeluaranHelper.calculateCategoryShares(items)
        assertEquals(3, shares.size)
        assertEquals("Listrik & Air", shares[0].category)
        assertEquals(100_000.0, shares[0].totalAmount, 0.01)
        assertEquals(50f, shares[0].percentage, 0.01f)
        assertEquals(100f, shares.sumOf { it.percentage.toDouble() }.toFloat(), 0.01f)

        val sortedHigh = PengeluaranHelper.sortItems(items, com.example.util.ExpenseSortOrder.NOMINAL_TERTINGGI)
        assertEquals(listOf(1, 3, 2), sortedHigh.map { it.id })
        val sortedLow = PengeluaranHelper.sortItems(items, com.example.util.ExpenseSortOrder.NOMINAL_TERENDAH)
        assertEquals(listOf(3, 2, 1), sortedLow.map { it.id })

        val delta = PengeluaranHelper.calculatePeriodComparison(currentTotal = 75_000.0, previousTotal = 100_000.0)
        assertNotNull(delta)
        assertEquals(-25.0, delta!!.deltaPercent, 0.01)
    }

    @Test
    fun `groupByDate groups into today yesterday and earlier dates with subtotals`() {
        val zone = ZoneId.of("Asia/Jakarta")
        val today = LocalDate.of(2026, 11, 21)
        val todayMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val todayEarlierMillis = today.atTime(8, 30).atZone(zone).toInstant().toEpochMilli()
        val yesterdayMillis = today.minusDays(1).atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        val olderMillis = today.minusDays(4).atTime(9, 15).atZone(zone).toInstant().toEpochMilli()

        val items = listOf(
            Pengeluaran(id = 1, tanggal = yesterdayMillis, nama_item = "Bensin", kategori = "Bensin & Transport", nominal = 25_000.0),
            Pengeluaran(id = 2, tanggal = todayEarlierMillis, nama_item = "Tisu", kategori = "Tisu & Segel Galon", nominal = 35_000.0),
            Pengeluaran(id = 3, tanggal = olderMillis, nama_item = "Filter", kategori = "Filter & Membran", nominal = 45_000.0),
            Pengeluaran(id = 4, tanggal = todayMillis, nama_item = "Listrik", kategori = "Listrik & Air", nominal = 100_000.0)
        )

        val groups = PengeluaranHelper.groupByDate(
            items = items,
            todayLabel = "Hari Ini",
            yesterdayLabel = "Kemarin",
            formatOtherDate = { "17 Nov 2026" },
            zoneId = zone,
            todayDate = today
        )

        assertEquals(3, groups.size)
        assertEquals("Hari Ini", groups[0].label)
        assertEquals(135_000.0, groups[0].subtotal, 0.01)
        assertEquals(listOf(4, 2), groups[0].items.map { it.id })

        assertEquals("Kemarin", groups[1].label)
        assertEquals(25_000.0, groups[1].subtotal, 0.01)

        assertEquals("17 Nov 2026", groups[2].label)
        assertEquals(45_000.0, groups[2].subtotal, 0.01)
    }

    @Test
    fun `restorePengeluaran restores deleted expense and replaces pending delete with upsert`() = runBlocking {
        val original = Pengeluaran(
            tanggal = 1_700_000_000_000L,
            nama_item = "Token Listrik Pompa",
            kategori = "Listrik & Air",
            nominal = 150_000.0,
            syncId = "exp_undo_test_1"
        )
        val insertedId = repository.insertPengeluaran(original)
        val saved = db.pengeluaranDao().getBySyncId(original.syncId)
        assertNotNull(saved)
        assertEquals(insertedId.toInt(), saved!!.id)

        repository.deletePengeluaran(saved)
        assertTrue(db.pengeluaranDao().getAllOnce().isEmpty())
        val pendingAfterDelete = db.pendingSyncDao().getByKey(SyncCollections.PENGELUARAN, original.syncId)
        assertNotNull(pendingAfterDelete)
        assertEquals(SyncOperations.DELETE, pendingAfterDelete!!.operation)

        repository.restorePengeluaran(saved)
        val restored = db.pengeluaranDao().getBySyncId(original.syncId)
        assertNotNull(restored)
        assertEquals("Token Listrik Pompa", restored!!.nama_item)
        assertEquals(150_000.0, restored.nominal, 0.01)

        val pendingAfterRestore = db.pendingSyncDao().getByKey(SyncCollections.PENGELUARAN, original.syncId)
        assertNotNull(pendingAfterRestore)
        assertEquals(SyncOperations.UPSERT, pendingAfterRestore!!.operation)
        assertTrue(pendingAfterRestore.updatedAt > pendingAfterDelete.updatedAt)
    }
}
