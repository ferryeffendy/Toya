package com.example.ui.icons

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.math.abs

enum class IconixtoCategory {
    WATER_DEPOT,
    NAVIGATION_ACTIONS,
    COMMERCE_POS,
    CLOUD_DEVICE,
    STATUS_USER,
    TIME_ANALYTICS
}

@Immutable
data class IconixtoCatalogEntry(
    val id: String,
    val category: IconixtoCategory,
    val linear: ImageVector,
    val bulk: ImageVector? = null
) {
    val hasBulkVariant: Boolean get() = bulk != null && bulk != linear
}

@Immutable
data class IconixtoVectorAudit(
    val viewportWidth: Float,
    val viewportHeight: Float,
    val opticalScale: Float,
    val pathCount: Int,
    val strokeWidths: List<Float>,
    val allCapsRound: Boolean,
    val allJoinsRound: Boolean,
    val hasTranslucentBulkLayer: Boolean,
    val hasSolidAccentLayer: Boolean,
    val isStandardLinearStroke: Boolean
)

/**
 * Mengaudit secara langsung struktur node [ImageVector] (viewport, skala optik,
 * ketebalan garis 1.75dp, ujung membulat, dan lapisan opasitas Bulk).
 */
fun inspectIconixtoVector(vector: ImageVector): IconixtoVectorAudit {
    val strokeWidths = mutableListOf<Float>()
    var pathCount = 0
    var allCapsRound = true
    var allJoinsRound = true
    var hasTranslucentBulk = false
    var hasSolidAccent = false
    var detectedScale = 1f

    fun walkGroup(group: VectorGroup) {
        if (abs(group.scaleX - 1f) > 0.001f) {
            detectedScale = group.scaleX
        }
        for (i in 0 until group.size) {
            when (val node = group[i]) {
                is VectorGroup -> walkGroup(node)
                is VectorPath -> {
                    pathCount++
                    if (node.stroke != null && node.strokeLineWidth > 0f) {
                        strokeWidths.add(node.strokeLineWidth)
                        if (node.strokeLineCap != StrokeCap.Round) allCapsRound = false
                        if (node.strokeLineJoin != StrokeJoin.Round) allJoinsRound = false
                    }
                    if (node.fill != null) {
                        if (node.fillAlpha in 0.20f..0.65f) {
                            hasTranslucentBulk = true
                        } else if (node.fillAlpha >= 0.90f) {
                            hasSolidAccent = true
                        }
                    }
                }
            }
        }
    }

    walkGroup(vector.root)

    val distinctStrokes = strokeWidths
        .map { ((it * 100f).toInt()) / 100f }
        .distinct()
        .sorted()

    val strokesConform = if (distinctStrokes.isNotEmpty()) {
        distinctStrokes.all { abs(it - IconixtoIcons.LINEAR_STROKE_WIDTH) <= 0.16f } &&
            allCapsRound &&
            allJoinsRound
    } else {
        pathCount > 0 && hasSolidAccent && !hasTranslucentBulk
    }

    val isStandardLinear = strokesConform &&
        abs(vector.viewportWidth - IconixtoIcons.VIEWPORT_SIZE) < 0.01f &&
        abs(vector.viewportHeight - IconixtoIcons.VIEWPORT_SIZE) < 0.01f

    return IconixtoVectorAudit(
        viewportWidth = vector.viewportWidth,
        viewportHeight = vector.viewportHeight,
        opticalScale = detectedScale,
        pathCount = pathCount,
        strokeWidths = distinctStrokes,
        allCapsRound = allCapsRound,
        allJoinsRound = allJoinsRound,
        hasTranslucentBulkLayer = hasTranslucentBulk,
        hasSolidAccentLayer = hasSolidAccent || (strokeWidths.isNotEmpty() && hasTranslucentBulk),
        isStandardLinearStroke = isStandardLinear
    )
}

/**
 * Registri lengkap seluruh ikon UI Iconixto v2.4.1 pada TOYA POS (Linear 1.75dp & Bulk 40%/100%)
 * untuk layar diagnostik visual dan validasi konsistensi otomatis.
 */
object IconixtoCatalog {

    val allEntries: List<IconixtoCatalogEntry> by lazy {
        listOf(
            // --- Water Depot & RO Domain ---
            IconixtoCatalogEntry("WaterGallon", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterGallon, IconixtoIcons.Bulk.WaterGallon),
            IconixtoCatalogEntry("WaterGallonRo", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterGallonRo, IconixtoIcons.Bulk.WaterGallonRo),
            IconixtoCatalogEntry("WaterGallonNew", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterGallonNew, IconixtoIcons.Bulk.WaterGallonNew),
            IconixtoCatalogEntry("WaterBottle", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterBottle, IconixtoIcons.Bulk.WaterBottle),
            IconixtoCatalogEntry("BottleCapSeal", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.BottleCapSeal, IconixtoIcons.Bulk.BottleCapSeal),
            IconixtoCatalogEntry("WaterDrop", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterDrop, IconixtoIcons.Bulk.WaterDrop),
            IconixtoCatalogEntry("WaterTank", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterTank, IconixtoIcons.Bulk.WaterTank),
            IconixtoCatalogEntry("WaterTankFlush", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterTankFlush, IconixtoIcons.Bulk.WaterTankFlush),
            IconixtoCatalogEntry("FilterCartridge", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.FilterCartridge, IconixtoIcons.Bulk.FilterCartridge),
            IconixtoCatalogEntry("MembraneHousing", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.MembraneHousing, IconixtoIcons.Bulk.MembraneHousing),
            IconixtoCatalogEntry("TdsMeter", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.TdsMeter, IconixtoIcons.Bulk.TdsMeter),
            IconixtoCatalogEntry("UvLamp", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.UvLamp, IconixtoIcons.Bulk.UvLamp),
            IconixtoCatalogEntry("WaterPump", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.WaterPump, IconixtoIcons.Bulk.WaterPump),
            IconixtoCatalogEntry("ElectricityBolt", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.ElectricityBolt, IconixtoIcons.Bulk.ElectricityBolt),
            IconixtoCatalogEntry("FuelPump", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.FuelPump, IconixtoIcons.Bulk.FuelPump),
            IconixtoCatalogEntry("ClipboardNote", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.ClipboardNote, IconixtoIcons.Bulk.ClipboardNote),
            IconixtoCatalogEntry("ExpenseFlow", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.ExpenseFlow, IconixtoIcons.Bulk.ExpenseFlow),
            IconixtoCatalogEntry("SpeedGauge", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.SpeedGauge, IconixtoIcons.Bulk.SpeedGauge),
            IconixtoCatalogEntry("Science", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.Science, IconixtoIcons.Bulk.Science),
            IconixtoCatalogEntry("CleaningServices", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.CleaningServices, IconixtoIcons.Bulk.CleaningServices),
            IconixtoCatalogEntry("Build", IconixtoCategory.WATER_DEPOT, IconixtoIcons.Linear.Build, IconixtoIcons.Bulk.Build),

            // --- Navigation & Actions ---
            IconixtoCatalogEntry("Home", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Home, IconixtoIcons.Bulk.Home),
            IconixtoCatalogEntry("Settings", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Settings, IconixtoIcons.Bulk.Settings),
            IconixtoCatalogEntry("Palette", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Palette, IconixtoIcons.Bulk.Palette),
            IconixtoCatalogEntry("Edit", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Edit, IconixtoIcons.Bulk.Edit),
            IconixtoCatalogEntry("Add", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Add),
            IconixtoCatalogEntry("Remove", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Remove),
            IconixtoCatalogEntry("Close", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Close),
            IconixtoCatalogEntry("Clear", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Clear),
            IconixtoCatalogEntry("Check", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Check),
            IconixtoCatalogEntry("Search", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Search),
            IconixtoCatalogEntry("Delete", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Delete),
            IconixtoCatalogEntry("DeleteOutline", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.DeleteOutline),
            IconixtoCatalogEntry("DeleteForever", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.DeleteForever),
            IconixtoCatalogEntry("Save", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Save),
            IconixtoCatalogEntry("Share", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Share),
            IconixtoCatalogEntry("ContentCopy", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ContentCopy),
            IconixtoCatalogEntry("Refresh", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Refresh),
            IconixtoCatalogEntry("RestartAlt", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.RestartAlt),
            IconixtoCatalogEntry("Restore", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Restore),
            IconixtoCatalogEntry("Logout", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Logout),
            IconixtoCatalogEntry("Tune", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Tune),
            IconixtoCatalogEntry("Sort", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Sort),
            IconixtoCatalogEntry("MoreVert", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.MoreVert),
            IconixtoCatalogEntry("PlayArrow", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.PlayArrow),
            IconixtoCatalogEntry("Stop", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Stop),
            IconixtoCatalogEntry("ArrowBack", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ArrowBack),
            IconixtoCatalogEntry("ArrowForward", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ArrowForward),
            IconixtoCatalogEntry("ArrowForwardIos", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ArrowForwardIos),
            IconixtoCatalogEntry("ExpandMore", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ExpandMore),
            IconixtoCatalogEntry("ExpandLess", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.ExpandLess),
            IconixtoCatalogEntry("KeyboardArrowDown", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.KeyboardArrowDown),
            IconixtoCatalogEntry("KeyboardArrowUp", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.KeyboardArrowUp),
            IconixtoCatalogEntry("CompareArrows", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.CompareArrows),
            IconixtoCatalogEntry("Mail", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Mail, IconixtoIcons.Bulk.Mail),
            IconixtoCatalogEntry("Send", IconixtoCategory.NAVIGATION_ACTIONS, IconixtoIcons.Linear.Send),

            // --- Commerce & POS ---
            IconixtoCatalogEntry("PointOfSale", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.PointOfSale, IconixtoIcons.Bulk.PointOfSale),
            IconixtoCatalogEntry("Payments", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Payments, IconixtoIcons.Bulk.Payments),
            IconixtoCatalogEntry("AccountBalanceWallet", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.AccountBalanceWallet, IconixtoIcons.Bulk.AccountBalanceWallet),
            IconixtoCatalogEntry("ReceiptLong", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.ReceiptLong, IconixtoIcons.Bulk.ReceiptLong),
            IconixtoCatalogEntry("LocalShipping", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.LocalShipping, IconixtoIcons.Bulk.LocalShipping),
            IconixtoCatalogEntry("Inventory2", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Inventory2, IconixtoIcons.Bulk.Inventory2),
            IconixtoCatalogEntry("Print", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Print, IconixtoIcons.Bulk.Print),
            IconixtoCatalogEntry("FolderDownload", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.FolderDownload, IconixtoIcons.Bulk.FolderDownload),
            IconixtoCatalogEntry("ShoppingCart", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.ShoppingCart),
            IconixtoCatalogEntry("AddShoppingCart", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.AddShoppingCart),
            IconixtoCatalogEntry("AccountBalance", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.AccountBalance),
            IconixtoCatalogEntry("Receipt", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Receipt),
            IconixtoCatalogEntry("Storefront", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Storefront),
            IconixtoCatalogEntry("Calculate", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Calculate),
            IconixtoCatalogEntry("Description", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Description),
            IconixtoCatalogEntry("ListAlt", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.ListAlt),
            IconixtoCatalogEntry("PictureAsPdf", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.PictureAsPdf),
            IconixtoCatalogEntry("TableChart", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.TableChart),
            IconixtoCatalogEntry("TableView", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.TableView),
            IconixtoCatalogEntry("FileOpen", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.FileOpen),
            IconixtoCatalogEntry("FileUpload", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.FileUpload),
            IconixtoCatalogEntry("UploadFile", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.UploadFile),
            IconixtoCatalogEntry("Image", IconixtoCategory.COMMERCE_POS, IconixtoIcons.Linear.Image),

            // --- Cloud & Device ---
            IconixtoCatalogEntry("CloudDone", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudDone, IconixtoIcons.Bulk.CloudDone),
            IconixtoCatalogEntry("CloudUpload", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudUpload, IconixtoIcons.Bulk.CloudUpload),
            IconixtoCatalogEntry("CloudSync", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudSync, IconixtoIcons.Bulk.CloudSync),
            IconixtoCatalogEntry("CloudOff", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudOff, IconixtoIcons.Bulk.CloudOff),
            IconixtoCatalogEntry("SyncProblem", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.SyncProblem, IconixtoIcons.Bulk.SyncProblem),
            IconixtoCatalogEntry("BluetoothConnected", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.BluetoothConnected, IconixtoIcons.Bulk.BluetoothConnected),
            IconixtoCatalogEntry("PhoneAndroid", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.PhoneAndroid, IconixtoIcons.Bulk.PhoneAndroid),
            IconixtoCatalogEntry("LightMode", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.LightMode, IconixtoIcons.Bulk.LightMode),
            IconixtoCatalogEntry("DarkMode", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.DarkMode, IconixtoIcons.Bulk.DarkMode),
            IconixtoCatalogEntry("CloudDownload", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudDownload),
            IconixtoCatalogEntry("CloudQueue", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.CloudQueue),
            IconixtoCatalogEntry("Bluetooth", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.Bluetooth),
            IconixtoCatalogEntry("Phone", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.Phone),
            IconixtoCatalogEntry("Call", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.Call),
            IconixtoCatalogEntry("ContactPhone", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.ContactPhone),
            IconixtoCatalogEntry("LocationOn", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.LocationOn),
            IconixtoCatalogEntry("Badge", IconixtoCategory.CLOUD_DEVICE, IconixtoIcons.Linear.Badge),

            // --- Status & Users ---
            IconixtoCatalogEntry("CheckCircle", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.CheckCircle, IconixtoIcons.Bulk.CheckCircle),
            IconixtoCatalogEntry("FactCheck", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.FactCheck, IconixtoIcons.Bulk.FactCheck),
            IconixtoCatalogEntry("Verified", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Verified, IconixtoIcons.Bulk.Verified),
            IconixtoCatalogEntry("WarningAmber", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.WarningAmber, IconixtoIcons.Bulk.WarningAmber),
            IconixtoCatalogEntry("Block", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Block, IconixtoIcons.Bulk.Block),
            IconixtoCatalogEntry("People", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.People, IconixtoIcons.Bulk.People),
            IconixtoCatalogEntry("HealthAndSafety", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.HealthAndSafety, IconixtoIcons.Bulk.HealthAndSafety),
            IconixtoCatalogEntry("DoneAll", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.DoneAll),
            IconixtoCatalogEntry("BookmarkAdded", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.BookmarkAdded),
            IconixtoCatalogEntry("Warning", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Warning),
            IconixtoCatalogEntry("ErrorOutline", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.ErrorOutline),
            IconixtoCatalogEntry("Info", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Info),
            IconixtoCatalogEntry("HelpOutline", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.HelpOutline),
            IconixtoCatalogEntry("Lock", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Lock),
            IconixtoCatalogEntry("Shield", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.Shield),
            IconixtoCatalogEntry("PersonAdd", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.PersonAdd),
            IconixtoCatalogEntry("PersonOff", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.PersonOff),
            IconixtoCatalogEntry("NotificationsActive", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.NotificationsActive),
            IconixtoCatalogEntry("EmojiEvents", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.EmojiEvents),
            IconixtoCatalogEntry("WorkspacePremium", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.WorkspacePremium),
            IconixtoCatalogEntry("AutoAwesome", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.AutoAwesome),
            IconixtoCatalogEntry("AutoFixHigh", IconixtoCategory.STATUS_USER, IconixtoIcons.Linear.AutoFixHigh),

            // --- Time & Analytics ---
            IconixtoCatalogEntry("Assessment", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Assessment, IconixtoIcons.Bulk.Assessment),
            IconixtoCatalogEntry("Analytics", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Analytics, IconixtoIcons.Bulk.Analytics),
            IconixtoCatalogEntry("TrendingUp", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.TrendingUp, IconixtoIcons.Bulk.TrendingUp),
            IconixtoCatalogEntry("Schedule", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Schedule, IconixtoIcons.Bulk.Schedule),
            IconixtoCatalogEntry("HourglassEmpty", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.HourglassEmpty, IconixtoIcons.Bulk.HourglassEmpty),
            IconixtoCatalogEntry("TrendingDown", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.TrendingDown),
            IconixtoCatalogEntry("Timeline", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Timeline),
            IconixtoCatalogEntry("CalendarMonth", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.CalendarMonth),
            IconixtoCatalogEntry("CalendarToday", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.CalendarToday),
            IconixtoCatalogEntry("DateRange", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.DateRange),
            IconixtoCatalogEntry("History", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.History),
            IconixtoCatalogEntry("Timer", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Timer),
            IconixtoCatalogEntry("Snooze", IconixtoCategory.TIME_ANALYTICS, IconixtoIcons.Linear.Snooze)
        )
    }
}
