package com.example.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.viewmodel.ToyaScreen

enum class HelpCategory(@param:StringRes val labelRes: Int) {
    ALL(R.string.help_cat_all),
    KASIR(R.string.help_cat_kasir),
    KASBON(R.string.help_cat_kasbon),
    KURIR(R.string.help_cat_kurir),
    MESIN_RO(R.string.help_cat_mesin_ro),
    PRINTER_SYNC(R.string.help_cat_printer_sync)
}

@Immutable
data class HelpChecklistStepSpec(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val icon: ImageVector,
    val targetScreen: ToyaScreen?,
    val ownerOnly: Boolean = false
)

@Immutable
data class HelpChecklistItemState(
    val spec: HelpChecklistStepSpec,
    val isAutoCompleted: Boolean,
    val isManuallyCompleted: Boolean
) {
    val isDone: Boolean get() = isAutoCompleted || isManuallyCompleted
}

@Immutable
data class HelpChecklistSummary(
    val items: List<HelpChecklistItemState>,
    val completedCount: Int,
    val totalCount: Int
) {
    val progressFraction: Float
        get() = if (totalCount <= 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val isAllCompleted: Boolean
        get() = totalCount > 0 && completedCount >= totalCount
}

@Immutable
data class HelpPlaybookStep(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int
)

@Immutable
data class HelpPlaybook(
    val id: String,
    val category: HelpCategory,
    @param:StringRes val titleRes: Int,
    @param:StringRes val summaryRes: Int,
    @param:StringRes val durationRes: Int,
    @param:StringRes val proTipRes: Int,
    val icon: ImageVector,
    val steps: List<HelpPlaybookStep>,
    val targetScreen: ToyaScreen? = null,
    val ownerOnly: Boolean = false,
    val searchKeywords: List<String> = emptyList()
)

@Immutable
data class HelpGlossaryItem(
    val id: String,
    @param:StringRes val termRes: Int,
    @param:StringRes val tagRes: Int,
    @param:StringRes val descRes: Int,
    val icon: ImageVector
)

@Immutable
data class HelpFaqItem(
    val id: String,
    val category: HelpCategory,
    @param:StringRes val questionRes: Int,
    @param:StringRes val answerRes: Int,
    val ownerOnly: Boolean = false,
    val searchKeywords: List<String> = emptyList()
)

@Immutable
data class HelpTourSlide(
    val id: String,
    @param:StringRes val badgeRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val bulletResList: List<Int>,
    val icon: ImageVector,
    val ownerOnly: Boolean = false
)

@Immutable
data class HelpLiveProgressSignals(
    val hasConfiguredDepotName: Boolean = false,
    val produkCount: Int = 0,
    val pelangganCount: Int = 0,
    val transaksiCount: Int = 0,
    val kurirCount: Int = 0,
    val hasPerawatanOrTdsActivity: Boolean = false,
    val hasCustomPrinter: Boolean = false,
    val hasCompletedTour: Boolean = false
)
