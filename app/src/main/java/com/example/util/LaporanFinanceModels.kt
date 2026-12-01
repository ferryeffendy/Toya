package com.example.util

import com.example.data.entity.KasbonLog
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail

/**
 * Representasi pelunasan kasbon yang telah dipasangkan dengan nama pelanggan aktif/tercatat.
 */
data class KasbonLogDetail(
    val log: KasbonLog,
    val namaPelanggan: String
)

/**
 * Rincian pengeluaran berdasarkan kategori dalam suatu periode laporan.
 */
data class ExpenseCategorySummary(
    val kategori: String,
    val count: Int,
    val nominal: Double,
    val sharePercent: Double
)

/**
 * Rincian penjualan berdasarkan varian produk dalam suatu periode laporan.
 */
data class ProductSalesSummary(
    val namaProduk: String,
    val totalGalon: Int,
    val totalTransaksi: Int,
    val totalOmzet: Double,
    val sharePercent: Double
)

/**
 * Satu titik data tren keuangan (harian atau bulanan) untuk grafik Laporan Keuangan.
 */
data class FinancialTrendPoint(
    val bucketKey: String,
    val label: String,
    val fullDateLabel: String,
    val totalGalon: Int,
    val totalOmzet: Double,
    val kasMasuk: Double,
    val kasbonMasuk: Double,
    val bebanKeluar: Double,
    val labaBersih: Double
)

/**
 * Satu titik data harian pada Grafik Mini Tren 7 Hari di Dashboard Bento.
 */
data class DashboardSevenDayPoint(
    val dateKey: String,
    val dayShortLabel: String,
    val dateShortLabel: String,
    val kasMasuk: Double,
    val totalOmzet: Double,
    val totalGalon: Int,
    val orderCount: Int,
    val isToday: Boolean
)

/**
 * Agregasi tren penjualan 7 hari terakhir untuk kartu Beranda.
 * - [points], [totalKasMasuk7d], dan [totalGalon7d] mencakup jendela tampilan grafik H-6 s.d. Hari Ini.
 * - [deltaPercent] dan [previous7dKasMasuk] membandingkan 7 hari lengkap terakhir (H-7 s.d. Kemarin)
 *   terhadap 7 hari lengkap sebelumnya (H-14 s.d. H-8) agar indikator tren tidak turun semu di pagi hari
 *   saat transaksi hari berjalan masih belum selesai.
 */
data class DashboardSevenDayTrend(
    val points: List<DashboardSevenDayPoint> = emptyList(),
    val totalKasMasuk7d: Double = 0.0,
    val totalGalon7d: Int = 0,
    val previous7dKasMasuk: Double = 0.0,
    val deltaPercent: Double? = null
)

/**
 * Ringkasan kesehatan piutang (umur kasbon aktif) lintas seluruh pelanggan.
 */
data class KasbonAgingSummary(
    val totalActiveNotes: Int,
    val totalActiveReceivable: Double,
    val bucket0To7Count: Int,
    val bucket0To7Amount: Double,
    val bucket8To30Count: Int,
    val bucket8To30Amount: Double,
    val bucketOver30Count: Int,
    val bucketOver30Amount: Double
)

/**
 * Ringkasan proyeksi akhir bulan yang dihitung dengan rumus arus kas yang sama persis dengan Laporan & Dashboard.
 */
data class MonthlyProjectionSummary(
    val monthGalon: Int,
    val projectedGalon: Int,
    val monthKasMasuk: Double,
    val monthNetProfit: Double,
    val projectedProfit: Double
)

/**
 * Perbandingan kas masuk bulan berjalan dengan bulan sebelumnya menggunakan sumber data yang seragam.
 */
data class MonthlyComparisonSummary(
    val bulanIniKasMasuk: Double,
    val bulanLaluKasMasuk: Double
)

/**
 * Ringkasan metrik keuangan lengkap untuk suatu rentang waktu laporan.
 * Menjadi Single Source of Truth bagi DashboardScreen, LaporanScreen, Proyeksi, Ekspor PDF, dan Ekspor CSV.
 */
data class LaporanPeriodSummary(
    val startTime: Long,
    val endTime: Long,
    val filteredTx: List<TransaksiDetail>,
    val filteredExp: List<Pengeluaran>,
    val filteredKasbonLogs: List<KasbonLogDetail>,
    val totalGalon: Int,
    val totalOmzetPenjualan: Double,
    val penjualanTunaiLangsung: Double,
    val pelunasanKasbonPeriode: Double,
    val totalKasMasuk: Double,
    val piutangKasbonPeriode: Double,
    val totalKomisiKurir: Double,
    val totalPengeluaran: Double,
    val totalBebanKeluar: Double,
    val labaBersih: Double,
    val marginLabaPersen: Double,
    val lunasCount: Int,
    val dpCount: Int,
    val fullKasbonCount: Int,
    val collectionRatio: Float,
    val expenseRatioFraction: Float,
    val expenseRatioActualPercent: Double,
    val kasTunaiDariJual: Double,
    val kasTunaiDariKasbon: Double,
    val kasTransferDariJual: Double,
    val kasTransferDariKasbon: Double,
    val totalKasTunai: Double,
    val totalKasNonTunai: Double,
    val hasPeriodActivity: Boolean,
    val expenseCategories: List<ExpenseCategorySummary>,
    val productBreakdown: List<ProductSalesSummary>,
    val desaEntries: List<RankingRawEntry>,
    val kurirEntries: List<RankingRawEntry>,
    val trendPoints: List<FinancialTrendPoint>,
    val isMonthlyTrendGranularity: Boolean
)
