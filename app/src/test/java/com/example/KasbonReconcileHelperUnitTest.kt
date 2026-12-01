package com.example

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pelanggan
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.util.KasbonReconcileHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KasbonReconcileHelperUnitTest {

    private fun makeTxDetail(
        id: Int,
        pelanggan: Pelanggan,
        totalHarga: Double,
        status: String,
        uangMuka: Long = 0L,
        sisaKasbon: Long = 0L,
        tanggal: Long = 1_000L,
        tanggalBayar: Long? = null,
        isDeleted: Boolean = false
    ): TransaksiDetail {
        return TransaksiDetail(
            transaksi = Transaksi(
                id = id,
                tanggal = tanggal,
                id_pelanggan = pelanggan.id,
                id_kurir = null,
                id_produk = null,
                jumlah = 2,
                harga_satuan = totalHarga / 2.0,
                total_harga = totalHarga,
                total_komisi = 0.0,
                metode_bayar = if (uangMuka > 0L) "Bayar Sebagian" else "Cash",
                status = status,
                uangMuka = uangMuka,
                sisaKasbon = sisaKasbon,
                tanggalBayar = tanggalBayar,
                isDeleted = isDeleted
            ),
            pelanggan = pelanggan,
            kurir = null,
            produk = null
        )
    }

    @Test
    fun detectDiscrepancies_returnsEmptyWhenCustomerKasbonMatchesUnpaidNotes() {
        val pelanggan = Pelanggan(id = 1, nama = "Pak Budi", sisa_kasbon = 12_000.0)
        val tx = makeTxDetail(
            id = 10,
            pelanggan = pelanggan,
            totalHarga = 18_000.0,
            status = "Kasbon",
            uangMuka = 6_000L,
            sisaKasbon = 12_000L
        )

        val result = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(pelanggan),
            transaksiList = listOf(tx),
            kasbonLogs = emptyList()
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun detectDiscrepancies_flagsWhenUnpaidNotesExceedRecordedBalance() {
        val pelanggan = Pelanggan(id = 2, nama = "Ibu Ani", sisa_kasbon = 6_000.0)
        val tx = makeTxDetail(
            id = 11,
            pelanggan = pelanggan,
            totalHarga = 18_000.0,
            status = "Kasbon"
        )

        val result = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(pelanggan),
            transaksiList = listOf(tx),
            kasbonLogs = emptyList()
        )
        assertEquals(1, result.size)
        assertEquals(2, result.first().pelangganId)
        assertEquals(6_000.0, result.first().saldoTercatat, 0.001)
        assertEquals(18_000.0, result.first().totalNotaBelumLunas, 0.001)
        assertEquals(12_000.0, result.first().selisih, 0.001)
    }

    @Test
    fun detectDiscrepancies_flagsOverstatedRecordedBalanceWhenSettledHistoryExists() {
        val pelanggan = Pelanggan(id = 3, nama = "Warung Maju", sisa_kasbon = 20_000.0)
        val log = KasbonLog(
            id = 1,
            id_pelanggan = 3,
            jumlah_bayar = 10_000.0,
            sisa_kasbon_sebelum = 30_000.0,
            sisa_kasbon_sesudah = 20_000.0
        )

        val result = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(pelanggan),
            transaksiList = emptyList(),
            kasbonLogs = listOf(log)
        )
        assertEquals(1, result.size)
        assertEquals(20_000.0, result.first().selisih, 0.001)
    }

    @Test
    fun detectDiscrepancies_ignoresSoftDeletedTransactionsAndCoercesNegativeKasbon() {
        val pelanggan = Pelanggan(id = 4, nama = "Pak Dedi", sisa_kasbon = -5_000.0)
        val deletedTx = makeTxDetail(
            id = 12,
            pelanggan = pelanggan,
            totalHarga = 12_000.0,
            status = "Kasbon",
            isDeleted = true
        )

        val result = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(pelanggan),
            transaksiList = listOf(deletedTx),
            kasbonLogs = emptyList()
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun detectDiscrepancies_skipsSoftDeletedCustomers() {
        val deletedByFlag = Pelanggan(
            id = 5,
            nama = "Toko Lama",
            sisa_kasbon = 50_000.0,
            isDeleted = true
        )
        val deletedByTag = Pelanggan(
            id = 6,
            nama = "Warung Tutup",
            alamat = "[DIHAPUS:Budi] Jl. Kenanga",
            sisa_kasbon = 30_000.0
        )
        val tx = makeTxDetail(id = 13, pelanggan = deletedByFlag, totalHarga = 10_000.0, status = "Kasbon")

        val result = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(deletedByFlag, deletedByTag),
            transaksiList = listOf(tx),
            kasbonLogs = listOf(
                KasbonLog(
                    id = 2,
                    id_pelanggan = 6,
                    jumlah_bayar = 5_000.0,
                    sisa_kasbon_sebelum = 35_000.0,
                    sisa_kasbon_sesudah = 30_000.0
                )
            )
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun detectDiscrepancies_ignoresZeroOrNonFiniteKasbonLogsAndFlagsNonFiniteBalanceSafely() {
        val openingBalanceCustomer = Pelanggan(id = 7, nama = "Pak Eko", sisa_kasbon = 25_000.0)
        val bogusLogs = listOf(
            KasbonLog(id = 10, id_pelanggan = 7, jumlah_bayar = 0.0, sisa_kasbon_sebelum = 25_000.0, sisa_kasbon_sesudah = 25_000.0),
            KasbonLog(id = 11, id_pelanggan = 7, jumlah_bayar = Double.NaN, sisa_kasbon_sebelum = 25_000.0, sisa_kasbon_sesudah = 25_000.0)
        )
        // Opening balance without settled history or valid positive logs should NOT be flagged
        val openingResult = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(openingBalanceCustomer),
            transaksiList = emptyList(),
            kasbonLogs = bogusLogs
        )
        assertTrue(openingResult.isEmpty())

        // Non-finite sisa_kasbon must be flagged and keep finite selisih
        val corruptedCustomer = Pelanggan(id = 8, nama = "Bu Tini", sisa_kasbon = Double.NaN)
        val corruptedResult = KasbonReconcileHelper.detectDiscrepancies(
            pelangganList = listOf(corruptedCustomer),
            transaksiList = emptyList(),
            kasbonLogs = emptyList()
        )
        assertEquals(1, corruptedResult.size)
        assertTrue(corruptedResult.first().saldoTercatat.isFinite())
        assertTrue(corruptedResult.first().selisih.isFinite())
        assertEquals(0.0, corruptedResult.first().selisih, 0.001)
    }

    @Test
    fun computeDerivedCustomerKasbon_mergesTwoOfflineKasbonTransactions() {
        // Device A and Device B both recorded kasbon while offline:
        // pelanggan.sisa_kasbon LWW only reflects Device A (12k), while Room has both tx_A (12k) + tx_B (6k).
        val pelanggan = Pelanggan(id = 20, nama = "Pak Hendra", sisa_kasbon = 12_000.0)
        val txA = makeTxDetail(
            id = 101,
            pelanggan = pelanggan,
            totalHarga = 12_000.0,
            status = "Kasbon",
            sisaKasbon = 12_000L
        ).transaksi
        val txB = makeTxDetail(
            id = 102,
            pelanggan = pelanggan,
            totalHarga = 6_000.0,
            status = "Kasbon",
            sisaKasbon = 6_000L
        ).transaksi

        val derived = KasbonReconcileHelper.computeDerivedCustomerKasbon(
            pelanggan = pelanggan,
            allCustomerTransactions = listOf(txA, txB),
            customerLogs = emptyList()
        )
        assertEquals(18_000.0, derived ?: -1.0, 0.001)
    }

    @Test
    fun computeDerivedCustomerKasbon_clearsStaleBalanceWhenOnlyKasbonNoteIsSoftDeleted() {
        val pelanggan = Pelanggan(id = 21, nama = "Ibu Sari", sisa_kasbon = 6_000.0)
        val deletedKasbonTx = makeTxDetail(
            id = 103,
            pelanggan = pelanggan,
            totalHarga = 6_000.0,
            status = "Dihapus",
            sisaKasbon = 6_000L,
            isDeleted = true
        ).transaksi

        val derived = KasbonReconcileHelper.computeDerivedCustomerKasbon(
            pelanggan = pelanggan,
            allCustomerTransactions = listOf(deletedKasbonTx),
            customerLogs = emptyList()
        )
        assertEquals(0.0, derived ?: -1.0, 0.001)
    }

    @Test
    fun computeDerivedCustomerKasbon_preservesManualOpeningBalanceWithoutNotesOrLogs() {
        val pelanggan = Pelanggan(id = 22, nama = "Warung Berkah", sisa_kasbon = 25_000.0)

        val derived = KasbonReconcileHelper.computeDerivedCustomerKasbon(
            pelanggan = pelanggan,
            allCustomerTransactions = emptyList(),
            customerLogs = emptyList()
        )
        assertNull(derived)
    }

    @Test
    fun computeDerivedCustomerKasbon_repairsCorruptedNanAndNegativeBalances() {
        val nanCustomer = Pelanggan(id = 23, nama = "Pak Nan", sisa_kasbon = Double.NaN)
        val negCustomer = Pelanggan(id = 24, nama = "Pak Neg", sisa_kasbon = -3_000.0)
        val activeTx = makeTxDetail(
            id = 104,
            pelanggan = negCustomer,
            totalHarga = 10_000.0,
            status = "Kasbon",
            sisaKasbon = 10_000L
        ).transaksi

        val derivedNan = KasbonReconcileHelper.computeDerivedCustomerKasbon(
            pelanggan = nanCustomer,
            allCustomerTransactions = emptyList(),
            customerLogs = emptyList()
        )
        assertEquals(0.0, derivedNan ?: -1.0, 0.001)

        val derivedNeg = KasbonReconcileHelper.computeDerivedCustomerKasbon(
            pelanggan = negCustomer,
            allCustomerTransactions = listOf(activeTx),
            customerLogs = emptyList()
        )
        assertEquals(10_000.0, derivedNeg ?: -1.0, 0.001)
    }
}
