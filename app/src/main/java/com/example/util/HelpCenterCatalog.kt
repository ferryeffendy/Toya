package com.example.util

import com.example.R
import com.example.ui.icons.Assessment
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.BluetoothConnected
import com.example.ui.icons.CloudDone
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Inventory2
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.Payments
import com.example.ui.icons.People
import com.example.ui.icons.PointOfSale
import com.example.ui.icons.Print
import com.example.ui.icons.Storefront
import com.example.ui.icons.TdsMeter
import com.example.ui.icons.WaterDrop
import com.example.viewmodel.ToyaScreen

/**
 * Katalog konten terpusat dan mesin evaluasi progres panduan pengguna baru TOYA POS.
 * Bersih dari dependensi UI/Context sehingga dapat diuji deterministik lewat JVM unit test.
 */
object HelpCenterCatalog {

    const val STEP_OWNER_PROFILE = "owner_profile"
    const val STEP_OWNER_PRODUK = "owner_produk"
    const val STEP_OWNER_PELANGGAN = "owner_pelanggan"
    const val STEP_OWNER_TRANSAKSI = "owner_transaksi"
    const val STEP_OWNER_KURIR = "owner_kurir"
    const val STEP_OWNER_PERAWATAN = "owner_perawatan"

    const val STEP_STAFF_TOUR = "staff_tour"
    const val STEP_STAFF_PELANGGAN = "staff_pelanggan"
    const val STEP_STAFF_TRANSAKSI = "staff_transaksi"
    const val STEP_STAFF_PRINTER = "staff_printer"

    private val ownerChecklistSpecs = listOf(
        HelpChecklistStepSpec(STEP_OWNER_PROFILE, R.string.help_step_profile_title, R.string.help_step_profile_desc, IconixtoIcons.Linear.Storefront, ToyaScreen.SETTINGS, true),
        HelpChecklistStepSpec(STEP_OWNER_PRODUK, R.string.help_step_produk_title, R.string.help_step_produk_desc, IconixtoIcons.Linear.Inventory2, ToyaScreen.PRODUK, true),
        HelpChecklistStepSpec(STEP_OWNER_PELANGGAN, R.string.help_step_pelanggan_title, R.string.help_step_pelanggan_desc, IconixtoIcons.Linear.People, ToyaScreen.PELANGGAN, false),
        HelpChecklistStepSpec(STEP_OWNER_TRANSAKSI, R.string.help_step_transaksi_title, R.string.help_step_transaksi_desc, IconixtoIcons.Linear.PointOfSale, ToyaScreen.TRANSAKSI, false),
        HelpChecklistStepSpec(STEP_OWNER_KURIR, R.string.help_step_kurir_title, R.string.help_step_kurir_desc, IconixtoIcons.Linear.LocalShipping, ToyaScreen.KURIR, true),
        HelpChecklistStepSpec(STEP_OWNER_PERAWATAN, R.string.help_step_perawatan_title, R.string.help_step_perawatan_desc, IconixtoIcons.Linear.TdsMeter, ToyaScreen.PERAWATAN, true)
    )

    private val staffChecklistSpecs = listOf(
        HelpChecklistStepSpec(STEP_STAFF_TOUR, R.string.help_staff_step_tour_title, R.string.help_staff_step_tour_desc, IconixtoIcons.Linear.AutoAwesome, null, false),
        HelpChecklistStepSpec(STEP_STAFF_PELANGGAN, R.string.help_staff_step_pelanggan_title, R.string.help_staff_step_pelanggan_desc, IconixtoIcons.Linear.People, ToyaScreen.PELANGGAN, false),
        HelpChecklistStepSpec(STEP_STAFF_TRANSAKSI, R.string.help_staff_step_transaksi_title, R.string.help_staff_step_transaksi_desc, IconixtoIcons.Linear.PointOfSale, ToyaScreen.TRANSAKSI, false),
        HelpChecklistStepSpec(STEP_STAFF_PRINTER, R.string.help_staff_step_printer_title, R.string.help_staff_step_printer_desc, IconixtoIcons.Linear.Print, null, false)
    )

    val allPlaybooks: List<HelpPlaybook> = listOf(
        HelpPlaybook(
            id = "pb_kasir",
            category = HelpCategory.KASIR,
            titleRes = R.string.help_pb_kasir_title,
            summaryRes = R.string.help_pb_kasir_summary,
            durationRes = R.string.help_pb_kasir_duration,
            proTipRes = R.string.help_pb_kasir_tip,
            icon = IconixtoIcons.Linear.PointOfSale,
            targetScreen = ToyaScreen.TRANSAKSI,
            ownerOnly = false,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_kasir_s1_t, R.string.help_pb_kasir_s1_d),
                HelpPlaybookStep(R.string.help_pb_kasir_s2_t, R.string.help_pb_kasir_s2_d),
                HelpPlaybookStep(R.string.help_pb_kasir_s3_t, R.string.help_pb_kasir_s3_d),
                HelpPlaybookStep(R.string.help_pb_kasir_s4_t, R.string.help_pb_kasir_s4_d)
            ),
            searchKeywords = listOf("kasir", "jual", "nota", "struk", "galon", "tunai", "qris", "transfer")
        ),
        HelpPlaybook(
            id = "pb_kasbon",
            category = HelpCategory.KASBON,
            titleRes = R.string.help_pb_kasbon_title,
            summaryRes = R.string.help_pb_kasbon_summary,
            durationRes = R.string.help_pb_kasbon_duration,
            proTipRes = R.string.help_pb_kasbon_tip,
            icon = IconixtoIcons.Linear.Payments,
            targetScreen = ToyaScreen.PELANGGAN,
            ownerOnly = false,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_kasbon_s1_t, R.string.help_pb_kasbon_s1_d),
                HelpPlaybookStep(R.string.help_pb_kasbon_s2_t, R.string.help_pb_kasbon_s2_d),
                HelpPlaybookStep(R.string.help_pb_kasbon_s3_t, R.string.help_pb_kasbon_s3_d),
                HelpPlaybookStep(R.string.help_pb_kasbon_s4_t, R.string.help_pb_kasbon_s4_d)
            ),
            searchKeywords = listOf("kasbon", "hutang", "piutang", "cicil", "cicilan", "fifo", "lunas")
        ),
        HelpPlaybook(
            id = "pb_crm",
            category = HelpCategory.KASBON,
            titleRes = R.string.help_pb_crm_title,
            summaryRes = R.string.help_pb_crm_summary,
            durationRes = R.string.help_pb_crm_duration,
            proTipRes = R.string.help_pb_crm_tip,
            icon = IconixtoIcons.Linear.People,
            targetScreen = ToyaScreen.PELANGGAN,
            ownerOnly = false,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_crm_s1_t, R.string.help_pb_crm_s1_d),
                HelpPlaybookStep(R.string.help_pb_crm_s2_t, R.string.help_pb_crm_s2_d),
                HelpPlaybookStep(R.string.help_pb_crm_s3_t, R.string.help_pb_crm_s3_d)
            ),
            searchKeywords = listOf("crm", "jadwal", "isi ulang", "follow up", "whatsapp", "wa", "langganan")
        ),
        HelpPlaybook(
            id = "pb_ro",
            category = HelpCategory.MESIN_RO,
            titleRes = R.string.help_pb_ro_title,
            summaryRes = R.string.help_pb_ro_summary,
            durationRes = R.string.help_pb_ro_duration,
            proTipRes = R.string.help_pb_ro_tip,
            icon = IconixtoIcons.Linear.TdsMeter,
            targetScreen = ToyaScreen.PERAWATAN,
            ownerOnly = true,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_ro_s1_t, R.string.help_pb_ro_s1_d),
                HelpPlaybookStep(R.string.help_pb_ro_s2_t, R.string.help_pb_ro_s2_d),
                HelpPlaybookStep(R.string.help_pb_ro_s3_t, R.string.help_pb_ro_s3_d),
                HelpPlaybookStep(R.string.help_pb_ro_s4_t, R.string.help_pb_ro_s4_d)
            ),
            searchKeywords = listOf("ro", "tds", "ppm", "membran", "cip", "filter", "uv", "sedimen", "karbon")
        ),
        HelpPlaybook(
            id = "pb_kurir",
            category = HelpCategory.KURIR,
            titleRes = R.string.help_pb_kurir_title,
            summaryRes = R.string.help_pb_kurir_summary,
            durationRes = R.string.help_pb_kurir_duration,
            proTipRes = R.string.help_pb_kurir_tip,
            icon = IconixtoIcons.Linear.LocalShipping,
            targetScreen = ToyaScreen.KURIR,
            ownerOnly = true,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_kurir_s1_t, R.string.help_pb_kurir_s1_d),
                HelpPlaybookStep(R.string.help_pb_kurir_s2_t, R.string.help_pb_kurir_s2_d),
                HelpPlaybookStep(R.string.help_pb_kurir_s3_t, R.string.help_pb_kurir_s3_d),
                HelpPlaybookStep(R.string.help_pb_kurir_s4_t, R.string.help_pb_kurir_s4_d)
            ),
            searchKeywords = listOf("kurir", "staf", "karyawan", "komisi", "setoran", "email", "hp", "blokir")
        ),
        HelpPlaybook(
            id = "pb_printer_sync",
            category = HelpCategory.PRINTER_SYNC,
            titleRes = R.string.help_pb_printer_title,
            summaryRes = R.string.help_pb_printer_summary,
            durationRes = R.string.help_pb_printer_duration,
            proTipRes = R.string.help_pb_printer_tip,
            icon = IconixtoIcons.Linear.BluetoothConnected,
            targetScreen = ToyaScreen.SETTINGS,
            ownerOnly = true,
            steps = listOf(
                HelpPlaybookStep(R.string.help_pb_printer_s1_t, R.string.help_pb_printer_s1_d),
                HelpPlaybookStep(R.string.help_pb_printer_s2_t, R.string.help_pb_printer_s2_d),
                HelpPlaybookStep(R.string.help_pb_printer_s3_t, R.string.help_pb_printer_s3_d)
            ),
            searchKeywords = listOf("printer", "thermal", "bluetooth", "58mm", "80mm", "offline", "cloud", "sync")
        )
    )

    val allGlossaryItems: List<HelpGlossaryItem> = listOf(
        HelpGlossaryItem("gl_tds", R.string.help_glossary_tds_term, R.string.help_glossary_tds_tag, R.string.help_glossary_tds_desc, IconixtoIcons.Linear.TdsMeter),
        HelpGlossaryItem("gl_cip", R.string.help_glossary_cip_term, R.string.help_glossary_cip_tag, R.string.help_glossary_cip_desc, IconixtoIcons.Linear.WaterDrop),
        HelpGlossaryItem("gl_fifo", R.string.help_glossary_fifo_term, R.string.help_glossary_fifo_tag, R.string.help_glossary_fifo_desc, IconixtoIcons.Linear.Payments),
        HelpGlossaryItem("gl_laba", R.string.help_glossary_laba_term, R.string.help_glossary_laba_tag, R.string.help_glossary_laba_desc, IconixtoIcons.Linear.Assessment),
        HelpGlossaryItem("gl_setoran", R.string.help_glossary_setoran_term, R.string.help_glossary_setoran_tag, R.string.help_glossary_setoran_desc, IconixtoIcons.Linear.LocalShipping),
        HelpGlossaryItem("gl_sync", R.string.help_glossary_sync_term, R.string.help_glossary_sync_tag, R.string.help_glossary_sync_desc, IconixtoIcons.Linear.CloudDone)
    )

    val allFaqItems: List<HelpFaqItem> = listOf(
        HelpFaqItem("faq_1", HelpCategory.KASIR, R.string.help_faq_1_q, R.string.help_faq_1_a, ownerOnly = true, searchKeywords = listOf("laba", "omzet", "penjualan", "kas", "berbeda", "selisih")),
        HelpFaqItem("faq_2", HelpCategory.PRINTER_SYNC, R.string.help_faq_2_q, R.string.help_faq_2_a, ownerOnly = false, searchKeywords = listOf("offline", "internet", "sinyal", "wifi", "mati", "sync")),
        HelpFaqItem("faq_3", HelpCategory.KASIR, R.string.help_faq_3_q, R.string.help_faq_3_a, ownerOnly = false, searchKeywords = listOf("edit", "koreksi", "salah", "hapus", "batal", "nota", "riwayat")),
        HelpFaqItem("faq_4", HelpCategory.PRINTER_SYNC, R.string.help_faq_4_q, R.string.help_faq_4_a, ownerOnly = false, searchKeywords = listOf("printer", "bluetooth", "thermal", "struk", "pair", "tidak muncul")),
        HelpFaqItem("faq_5", HelpCategory.KURIR, R.string.help_faq_5_q, R.string.help_faq_5_a, ownerOnly = false, searchKeywords = listOf("kurir", "staf", "hp", "email", "google", "login", "gabung")),
        HelpFaqItem("faq_6", HelpCategory.MESIN_RO, R.string.help_faq_6_q, R.string.help_faq_6_a, ownerOnly = true, searchKeywords = listOf("cip", "membran", "ro", "tds", "cuci", "ganti", "filter")),
        HelpFaqItem("faq_7", HelpCategory.KASIR, R.string.help_faq_7_q, R.string.help_faq_7_a, ownerOnly = true, searchKeywords = listOf("laporan", "excel", "xlsx", "pdf", "ekspor", "bagikan")),
        HelpFaqItem("faq_8", HelpCategory.PRINTER_SYNC, R.string.help_faq_8_q, R.string.help_faq_8_a, ownerOnly = true, searchKeywords = listOf("offline", "google", "pindah", "backup", "cloud", "hilang"))
    )

    val allTourSlides: List<HelpTourSlide> = listOf(
        HelpTourSlide("tour_1", R.string.help_tour_s1_badge, R.string.help_tour_s1_title, R.string.help_tour_s1_desc, listOf(R.string.help_tour_s1_b1, R.string.help_tour_s1_b2, R.string.help_tour_s1_b3), IconixtoIcons.Linear.PointOfSale, false),
        HelpTourSlide("tour_2", R.string.help_tour_s2_badge, R.string.help_tour_s2_title, R.string.help_tour_s2_desc, listOf(R.string.help_tour_s2_b1, R.string.help_tour_s2_b2, R.string.help_tour_s2_b3), IconixtoIcons.Linear.Payments, false),
        HelpTourSlide("tour_3", R.string.help_tour_s3_badge, R.string.help_tour_s3_title, R.string.help_tour_s3_desc, listOf(R.string.help_tour_s3_b1, R.string.help_tour_s3_b2, R.string.help_tour_s3_b3), IconixtoIcons.Linear.TdsMeter, true),
        HelpTourSlide("tour_4", R.string.help_tour_s4_badge, R.string.help_tour_s4_title, R.string.help_tour_s4_desc, listOf(R.string.help_tour_s4_b1, R.string.help_tour_s4_b2, R.string.help_tour_s4_b3), IconixtoIcons.Linear.Assessment, true),
        HelpTourSlide("tour_5", R.string.help_tour_s5_badge, R.string.help_tour_s5_title, R.string.help_tour_s5_desc, listOf(R.string.help_tour_s5_b1, R.string.help_tour_s5_b2, R.string.help_tour_s5_b3), IconixtoIcons.Linear.CloudDone, false)
    )

    fun tourSlidesForRole(isKaryawan: Boolean): List<HelpTourSlide> =
        allTourSlides.filter { !isKaryawan || !it.ownerOnly }

    fun categoriesForRole(isKaryawan: Boolean): List<HelpCategory> =
        if (isKaryawan) {
            listOf(HelpCategory.ALL, HelpCategory.KASIR, HelpCategory.KASBON, HelpCategory.KURIR, HelpCategory.PRINTER_SYNC)
        } else {
            HelpCategory.entries
        }

    fun evaluateChecklist(
        isKaryawan: Boolean,
        signals: HelpLiveProgressSignals,
        manualCompletedSteps: Set<String>
    ): HelpChecklistSummary {
        val specs = if (isKaryawan) staffChecklistSpecs else ownerChecklistSpecs
        val items = specs.map { spec ->
            val autoDone = when (spec.id) {
                STEP_OWNER_PROFILE -> signals.hasConfiguredDepotName
                STEP_OWNER_PRODUK -> signals.produkCount > 0
                STEP_OWNER_PELANGGAN -> signals.pelangganCount > 0
                STEP_OWNER_TRANSAKSI -> signals.transaksiCount > 0
                STEP_OWNER_KURIR -> signals.kurirCount > 0
                STEP_OWNER_PERAWATAN -> signals.hasPerawatanOrTdsActivity
                STEP_STAFF_TOUR -> signals.hasCompletedTour
                STEP_STAFF_PELANGGAN -> signals.pelangganCount > 0
                STEP_STAFF_TRANSAKSI -> signals.transaksiCount > 0
                STEP_STAFF_PRINTER -> signals.hasCustomPrinter
                else -> false
            }
            HelpChecklistItemState(
                spec = spec,
                isAutoCompleted = autoDone,
                isManuallyCompleted = spec.id in manualCompletedSteps
            )
        }
        return HelpChecklistSummary(
            items = items,
            completedCount = items.count { it.isDone },
            totalCount = items.size
        )
    }

    fun filterPlaybooks(
        isKaryawan: Boolean,
        category: HelpCategory,
        query: String,
        textResolver: (Int) -> String
    ): List<HelpPlaybook> {
        val q = query.trim().lowercase()
        return allPlaybooks.filter { pb ->
            if (isKaryawan && pb.ownerOnly) return@filter false
            if (category != HelpCategory.ALL && pb.category != category) return@filter false
            if (q.isEmpty()) return@filter true
            textResolver(pb.titleRes).lowercase().contains(q) ||
                textResolver(pb.summaryRes).lowercase().contains(q) ||
                textResolver(pb.proTipRes).lowercase().contains(q) ||
                pb.searchKeywords.any { it.contains(q) } ||
                pb.steps.any {
                    textResolver(it.titleRes).lowercase().contains(q) ||
                        textResolver(it.descRes).lowercase().contains(q)
                }
        }
    }

    fun filterFaqs(
        isKaryawan: Boolean,
        category: HelpCategory,
        query: String,
        textResolver: (Int) -> String
    ): List<HelpFaqItem> {
        val q = query.trim().lowercase()
        return allFaqItems.filter { faq ->
            if (isKaryawan && faq.ownerOnly) return@filter false
            if (category != HelpCategory.ALL && faq.category != category) return@filter false
            if (q.isEmpty()) return@filter true
            textResolver(faq.questionRes).lowercase().contains(q) ||
                textResolver(faq.answerRes).lowercase().contains(q) ||
                faq.searchKeywords.any { it.contains(q) }
        }
    }

    fun filterGlossary(
        query: String,
        textResolver: (Int) -> String
    ): List<HelpGlossaryItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allGlossaryItems
        return allGlossaryItems.filter { item ->
            textResolver(item.termRes).lowercase().contains(q) ||
                textResolver(item.tagRes).lowercase().contains(q) ||
                textResolver(item.descRes).lowercase().contains(q)
        }
    }
}
