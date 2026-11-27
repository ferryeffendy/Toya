package com.example

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.icons.*
import com.example.ui.navigation.ToyaNavIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies integrity of the custom Iconixto v2.4.1 Linear & Bulk vector registry
 * and navigation destination icon pairs across Owner and Staff roles.
 */
class IconixtoIconsUnitTest {

    private fun assertValidIconixtoVector(label: String, vector: ImageVector) {
        assertEquals("$label viewportWidth", IconixtoIcons.VIEWPORT_SIZE, vector.viewportWidth, 0.001f)
        assertEquals("$label viewportHeight", IconixtoIcons.VIEWPORT_SIZE, vector.viewportHeight, 0.001f)
        assertEquals("$label defaultWidth", IconixtoIcons.VIEWPORT_SIZE, vector.defaultWidth.value, 0.001f)
        assertEquals("$label defaultHeight", IconixtoIcons.VIEWPORT_SIZE, vector.defaultHeight.value, 0.001f)
        assertTrue("$label name should not be blank", vector.name.isNotBlank())
        assertTrue("$label should have at least one vector node", vector.root.size > 0)
    }

    @Test
    fun allLinearVectorsBuildWithValidViewportAndPaths() {
        val linearIcons: List<Pair<String, ImageVector>> = listOf(
            "AccountBalance" to IconixtoIcons.Linear.AccountBalance,
            "AccountBalanceWallet" to IconixtoIcons.Linear.AccountBalanceWallet,
            "Add" to IconixtoIcons.Linear.Add,
            "AddShoppingCart" to IconixtoIcons.Linear.AddShoppingCart,
            "Analytics" to IconixtoIcons.Linear.Analytics,
            "ArrowBack" to IconixtoIcons.Linear.ArrowBack,
            "ArrowForward" to IconixtoIcons.Linear.ArrowForward,
            "ArrowForwardIos" to IconixtoIcons.Linear.ArrowForwardIos,
            "Assessment" to IconixtoIcons.Linear.Assessment,
            "AutoAwesome" to IconixtoIcons.Linear.AutoAwesome,
            "AutoFixHigh" to IconixtoIcons.Linear.AutoFixHigh,
            "Badge" to IconixtoIcons.Linear.Badge,
            "Block" to IconixtoIcons.Linear.Block,
            "Bluetooth" to IconixtoIcons.Linear.Bluetooth,
            "BluetoothConnected" to IconixtoIcons.Linear.BluetoothConnected,
            "BookmarkAdded" to IconixtoIcons.Linear.BookmarkAdded,
            "Build" to IconixtoIcons.Linear.Build,
            "Calculate" to IconixtoIcons.Linear.Calculate,
            "CalendarMonth" to IconixtoIcons.Linear.CalendarMonth,
            "CalendarToday" to IconixtoIcons.Linear.CalendarToday,
            "Call" to IconixtoIcons.Linear.Call,
            "Check" to IconixtoIcons.Linear.Check,
            "CheckCircle" to IconixtoIcons.Linear.CheckCircle,
            "CleaningServices" to IconixtoIcons.Linear.CleaningServices,
            "Clear" to IconixtoIcons.Linear.Clear,
            "Close" to IconixtoIcons.Linear.Close,
            "CloudDone" to IconixtoIcons.Linear.CloudDone,
            "CloudDownload" to IconixtoIcons.Linear.CloudDownload,
            "CloudOff" to IconixtoIcons.Linear.CloudOff,
            "CloudQueue" to IconixtoIcons.Linear.CloudQueue,
            "CloudSync" to IconixtoIcons.Linear.CloudSync,
            "CloudUpload" to IconixtoIcons.Linear.CloudUpload,
            "CompareArrows" to IconixtoIcons.Linear.CompareArrows,
            "ContactPhone" to IconixtoIcons.Linear.ContactPhone,
            "ContentCopy" to IconixtoIcons.Linear.ContentCopy,
            "DarkMode" to IconixtoIcons.Linear.DarkMode,
            "DateRange" to IconixtoIcons.Linear.DateRange,
            "Delete" to IconixtoIcons.Linear.Delete,
            "DeleteForever" to IconixtoIcons.Linear.DeleteForever,
            "DeleteOutline" to IconixtoIcons.Linear.DeleteOutline,
            "Description" to IconixtoIcons.Linear.Description,
            "DoneAll" to IconixtoIcons.Linear.DoneAll,
            "Edit" to IconixtoIcons.Linear.Edit,
            "EmojiEvents" to IconixtoIcons.Linear.EmojiEvents,
            "ErrorOutline" to IconixtoIcons.Linear.ErrorOutline,
            "ExpandLess" to IconixtoIcons.Linear.ExpandLess,
            "ExpandMore" to IconixtoIcons.Linear.ExpandMore,
            "FactCheck" to IconixtoIcons.Linear.FactCheck,
            "FileOpen" to IconixtoIcons.Linear.FileOpen,
            "FileUpload" to IconixtoIcons.Linear.FileUpload,
            "HealthAndSafety" to IconixtoIcons.Linear.HealthAndSafety,
            "HelpOutline" to IconixtoIcons.Linear.HelpOutline,
            "History" to IconixtoIcons.Linear.History,
            "Home" to IconixtoIcons.Linear.Home,
            "HourglassEmpty" to IconixtoIcons.Linear.HourglassEmpty,
            "Image" to IconixtoIcons.Linear.Image,
            "Info" to IconixtoIcons.Linear.Info,
            "Inventory2" to IconixtoIcons.Linear.Inventory2,
            "KeyboardArrowDown" to IconixtoIcons.Linear.KeyboardArrowDown,
            "KeyboardArrowUp" to IconixtoIcons.Linear.KeyboardArrowUp,
            "LightMode" to IconixtoIcons.Linear.LightMode,
            "ListAlt" to IconixtoIcons.Linear.ListAlt,
            "LocalShipping" to IconixtoIcons.Linear.LocalShipping,
            "LocationOn" to IconixtoIcons.Linear.LocationOn,
            "Lock" to IconixtoIcons.Linear.Lock,
            "Logout" to IconixtoIcons.Linear.Logout,
            "MoreVert" to IconixtoIcons.Linear.MoreVert,
            "NotificationsActive" to IconixtoIcons.Linear.NotificationsActive,
            "Payments" to IconixtoIcons.Linear.Payments,
            "People" to IconixtoIcons.Linear.People,
            "PersonAdd" to IconixtoIcons.Linear.PersonAdd,
            "PersonOff" to IconixtoIcons.Linear.PersonOff,
            "Phone" to IconixtoIcons.Linear.Phone,
            "PhoneAndroid" to IconixtoIcons.Linear.PhoneAndroid,
            "PictureAsPdf" to IconixtoIcons.Linear.PictureAsPdf,
            "PlayArrow" to IconixtoIcons.Linear.PlayArrow,
            "PointOfSale" to IconixtoIcons.Linear.PointOfSale,
            "Print" to IconixtoIcons.Linear.Print,
            "Receipt" to IconixtoIcons.Linear.Receipt,
            "ReceiptLong" to IconixtoIcons.Linear.ReceiptLong,
            "Refresh" to IconixtoIcons.Linear.Refresh,
            "Remove" to IconixtoIcons.Linear.Remove,
            "RestartAlt" to IconixtoIcons.Linear.RestartAlt,
            "Restore" to IconixtoIcons.Linear.Restore,
            "Save" to IconixtoIcons.Linear.Save,
            "Schedule" to IconixtoIcons.Linear.Schedule,
            "Science" to IconixtoIcons.Linear.Science,
            "Search" to IconixtoIcons.Linear.Search,
            "Settings" to IconixtoIcons.Linear.Settings,
            "Share" to IconixtoIcons.Linear.Share,
            "Shield" to IconixtoIcons.Linear.Shield,
            "ShoppingCart" to IconixtoIcons.Linear.ShoppingCart,
            "Snooze" to IconixtoIcons.Linear.Snooze,
            "Sort" to IconixtoIcons.Linear.Sort,
            "Stop" to IconixtoIcons.Linear.Stop,
            "Storefront" to IconixtoIcons.Linear.Storefront,
            "SyncProblem" to IconixtoIcons.Linear.SyncProblem,
            "TableChart" to IconixtoIcons.Linear.TableChart,
            "TableView" to IconixtoIcons.Linear.TableView,
            "Timeline" to IconixtoIcons.Linear.Timeline,
            "Timer" to IconixtoIcons.Linear.Timer,
            "TrendingDown" to IconixtoIcons.Linear.TrendingDown,
            "TrendingUp" to IconixtoIcons.Linear.TrendingUp,
            "Tune" to IconixtoIcons.Linear.Tune,
            "UploadFile" to IconixtoIcons.Linear.UploadFile,
            "Verified" to IconixtoIcons.Linear.Verified,
            "Warning" to IconixtoIcons.Linear.Warning,
            "WarningAmber" to IconixtoIcons.Linear.WarningAmber,
            "WaterDrop" to IconixtoIcons.Linear.WaterDrop,
            "WorkspacePremium" to IconixtoIcons.Linear.WorkspacePremium
        )

        assertTrue("Expected at least 110 Linear icons", linearIcons.size >= 110)
        linearIcons.forEach { (label, vector) ->
            assertValidIconixtoVector("Linear.$label", vector)
        }
    }

    @Test
    fun allBulkVectorsBuildAndDifferFromLinearCounterparts() {
        val bulkPairs: List<Triple<String, ImageVector, ImageVector>> = listOf(
            Triple("AccountBalanceWallet", IconixtoIcons.Bulk.AccountBalanceWallet, IconixtoIcons.Linear.AccountBalanceWallet),
            Triple("Assessment", IconixtoIcons.Bulk.Assessment, IconixtoIcons.Linear.Assessment),
            Triple("Block", IconixtoIcons.Bulk.Block, IconixtoIcons.Linear.Block),
            Triple("BluetoothConnected", IconixtoIcons.Bulk.BluetoothConnected, IconixtoIcons.Linear.BluetoothConnected),
            Triple("Build", IconixtoIcons.Bulk.Build, IconixtoIcons.Linear.Build),
            Triple("CheckCircle", IconixtoIcons.Bulk.CheckCircle, IconixtoIcons.Linear.CheckCircle),
            Triple("CleaningServices", IconixtoIcons.Bulk.CleaningServices, IconixtoIcons.Linear.CleaningServices),
            Triple("CloudDone", IconixtoIcons.Bulk.CloudDone, IconixtoIcons.Linear.CloudDone),
            Triple("CloudOff", IconixtoIcons.Bulk.CloudOff, IconixtoIcons.Linear.CloudOff),
            Triple("CloudSync", IconixtoIcons.Bulk.CloudSync, IconixtoIcons.Linear.CloudSync),
            Triple("CloudUpload", IconixtoIcons.Bulk.CloudUpload, IconixtoIcons.Linear.CloudUpload),
            Triple("DarkMode", IconixtoIcons.Bulk.DarkMode, IconixtoIcons.Linear.DarkMode),
            Triple("Edit", IconixtoIcons.Bulk.Edit, IconixtoIcons.Linear.Edit),
            Triple("FactCheck", IconixtoIcons.Bulk.FactCheck, IconixtoIcons.Linear.FactCheck),
            Triple("HealthAndSafety", IconixtoIcons.Bulk.HealthAndSafety, IconixtoIcons.Linear.HealthAndSafety),
            Triple("Home", IconixtoIcons.Bulk.Home, IconixtoIcons.Linear.Home),
            Triple("Inventory2", IconixtoIcons.Bulk.Inventory2, IconixtoIcons.Linear.Inventory2),
            Triple("LightMode", IconixtoIcons.Bulk.LightMode, IconixtoIcons.Linear.LightMode),
            Triple("LocalShipping", IconixtoIcons.Bulk.LocalShipping, IconixtoIcons.Linear.LocalShipping),
            Triple("Payments", IconixtoIcons.Bulk.Payments, IconixtoIcons.Linear.Payments),
            Triple("People", IconixtoIcons.Bulk.People, IconixtoIcons.Linear.People),
            Triple("PhoneAndroid", IconixtoIcons.Bulk.PhoneAndroid, IconixtoIcons.Linear.PhoneAndroid),
            Triple("PointOfSale", IconixtoIcons.Bulk.PointOfSale, IconixtoIcons.Linear.PointOfSale),
            Triple("ReceiptLong", IconixtoIcons.Bulk.ReceiptLong, IconixtoIcons.Linear.ReceiptLong),
            Triple("Schedule", IconixtoIcons.Bulk.Schedule, IconixtoIcons.Linear.Schedule),
            Triple("Science", IconixtoIcons.Bulk.Science, IconixtoIcons.Linear.Science),
            Triple("Settings", IconixtoIcons.Bulk.Settings, IconixtoIcons.Linear.Settings),
            Triple("SyncProblem", IconixtoIcons.Bulk.SyncProblem, IconixtoIcons.Linear.SyncProblem),
            Triple("Verified", IconixtoIcons.Bulk.Verified, IconixtoIcons.Linear.Verified),
            Triple("WarningAmber", IconixtoIcons.Bulk.WarningAmber, IconixtoIcons.Linear.WarningAmber),
            Triple("WaterDrop", IconixtoIcons.Bulk.WaterDrop, IconixtoIcons.Linear.WaterDrop)
        )

        bulkPairs.forEach { (label, bulk, linear) ->
            assertValidIconixtoVector("Bulk.$label", bulk)
            assertNotEquals("Bulk.$label should differ from Linear.$label", linear, bulk)
            assertNotEquals("Bulk.$label name should differ from Linear.$label", linear.name, bulk.name)
        }
    }

    @Test
    fun navDestinationsUseUniformLinearIconsForOwnerAndStaff() {
        val ownerRail = ToyaNavIcons.railDestinations(isKaryawan = false)
        val staffRail = ToyaNavIcons.railDestinations(isKaryawan = true)
        val ownerBottom = ToyaNavIcons.bottomDestinations(isKaryawan = false)
        val staffBottom = ToyaNavIcons.bottomDestinations(isKaryawan = true)

        assertEquals(9, ownerRail.size)
        assertEquals(3, staffRail.size)
        assertEquals(
            listOf(
                com.example.viewmodel.ToyaScreen.DASHBOARD,
                com.example.viewmodel.ToyaScreen.PELANGGAN,
                com.example.viewmodel.ToyaScreen.TRANSAKSI,
                com.example.viewmodel.ToyaScreen.PENGELUARAN,
                com.example.viewmodel.ToyaScreen.LAPORAN
            ),
            ownerBottom.map { it.screen }
        )
        assertEquals(
            listOf(
                com.example.viewmodel.ToyaScreen.DASHBOARD,
                com.example.viewmodel.ToyaScreen.PELANGGAN,
                com.example.viewmodel.ToyaScreen.TRANSAKSI
            ),
            staffBottom.map { it.screen }
        )

        (ownerRail + staffRail + ownerBottom + staffBottom).forEach { dest ->
            assertValidIconixtoVector("${dest.screen}.selected", dest.selectedIcon)
            assertValidIconixtoVector("${dest.screen}.unselected", dest.unselectedIcon)
            assertEquals(
                "Destination ${dest.screen} must use uniform Iconixto Linear icon for navigation",
                dest.unselectedIcon,
                dest.selectedIcon
            )
            val audit = inspectIconixtoVector(dest.selectedIcon)
            assertTrue(
                "Destination ${dest.screen} navigation icon must conform to standard Linear stroke",
                audit.isStandardLinearStroke
            )
        }
    }

    @Test
    fun allDomainAndCategoryIconixtoVectorsBuildCleanly() {
        val domainBulkVectors: List<Pair<String, ImageVector>> = listOf(
            "TrendingUp" to IconixtoIcons.Bulk.TrendingUp,
            "HourglassEmpty" to IconixtoIcons.Bulk.HourglassEmpty,
            "Analytics" to IconixtoIcons.Bulk.Analytics,
            "SpeedGauge" to IconixtoIcons.Bulk.SpeedGauge,
            "Print" to IconixtoIcons.Bulk.Print,
            "Palette" to IconixtoIcons.Bulk.Palette,
            "FolderDownload" to IconixtoIcons.Bulk.FolderDownload,
            "WaterGallon" to IconixtoIcons.Bulk.WaterGallon,
            "WaterGallonRo" to IconixtoIcons.Bulk.WaterGallonRo,
            "WaterGallonNew" to IconixtoIcons.Bulk.WaterGallonNew,
            "WaterBottle" to IconixtoIcons.Bulk.WaterBottle,
            "BottleCapSeal" to IconixtoIcons.Bulk.BottleCapSeal,
            "ExpenseFlow" to IconixtoIcons.Bulk.ExpenseFlow,
            "WaterTank" to IconixtoIcons.Bulk.WaterTank,
            "WaterTankFlush" to IconixtoIcons.Bulk.WaterTankFlush,
            "ElectricityBolt" to IconixtoIcons.Bulk.ElectricityBolt,
            "FilterCartridge" to IconixtoIcons.Bulk.FilterCartridge,
            "FuelPump" to IconixtoIcons.Bulk.FuelPump,
            "ClipboardNote" to IconixtoIcons.Bulk.ClipboardNote,
            "TdsMeter" to IconixtoIcons.Bulk.TdsMeter,
            "MembraneHousing" to IconixtoIcons.Bulk.MembraneHousing,
            "UvLamp" to IconixtoIcons.Bulk.UvLamp,
            "WaterPump" to IconixtoIcons.Bulk.WaterPump
        )

        domainBulkVectors.forEach { (label, vector) ->
            assertValidIconixtoVector("Bulk.$label", vector)
        }

        val domainLinearBulkPairs = listOf(
            Triple("TrendingUp", IconixtoIcons.Bulk.TrendingUp, IconixtoIcons.Linear.TrendingUp),
            Triple("HourglassEmpty", IconixtoIcons.Bulk.HourglassEmpty, IconixtoIcons.Linear.HourglassEmpty),
            Triple("Analytics", IconixtoIcons.Bulk.Analytics, IconixtoIcons.Linear.Analytics),
            Triple("SpeedGauge", IconixtoIcons.Bulk.SpeedGauge, IconixtoIcons.Linear.SpeedGauge),
            Triple("Print", IconixtoIcons.Bulk.Print, IconixtoIcons.Linear.Print),
            Triple("Palette", IconixtoIcons.Bulk.Palette, IconixtoIcons.Linear.Palette),
            Triple("FolderDownload", IconixtoIcons.Bulk.FolderDownload, IconixtoIcons.Linear.FolderDownload),
            Triple("WaterGallon", IconixtoIcons.Bulk.WaterGallon, IconixtoIcons.Linear.WaterGallon),
            Triple("WaterGallonRo", IconixtoIcons.Bulk.WaterGallonRo, IconixtoIcons.Linear.WaterGallonRo),
            Triple("WaterGallonNew", IconixtoIcons.Bulk.WaterGallonNew, IconixtoIcons.Linear.WaterGallonNew),
            Triple("WaterBottle", IconixtoIcons.Bulk.WaterBottle, IconixtoIcons.Linear.WaterBottle),
            Triple("BottleCapSeal", IconixtoIcons.Bulk.BottleCapSeal, IconixtoIcons.Linear.BottleCapSeal),
            Triple("ExpenseFlow", IconixtoIcons.Bulk.ExpenseFlow, IconixtoIcons.Linear.ExpenseFlow),
            Triple("WaterTank", IconixtoIcons.Bulk.WaterTank, IconixtoIcons.Linear.WaterTank),
            Triple("WaterTankFlush", IconixtoIcons.Bulk.WaterTankFlush, IconixtoIcons.Linear.WaterTankFlush),
            Triple("ElectricityBolt", IconixtoIcons.Bulk.ElectricityBolt, IconixtoIcons.Linear.ElectricityBolt),
            Triple("FilterCartridge", IconixtoIcons.Bulk.FilterCartridge, IconixtoIcons.Linear.FilterCartridge),
            Triple("FuelPump", IconixtoIcons.Bulk.FuelPump, IconixtoIcons.Linear.FuelPump),
            Triple("ClipboardNote", IconixtoIcons.Bulk.ClipboardNote, IconixtoIcons.Linear.ClipboardNote),
            Triple("TdsMeter", IconixtoIcons.Bulk.TdsMeter, IconixtoIcons.Linear.TdsMeter),
            Triple("MembraneHousing", IconixtoIcons.Bulk.MembraneHousing, IconixtoIcons.Linear.MembraneHousing),
            Triple("UvLamp", IconixtoIcons.Bulk.UvLamp, IconixtoIcons.Linear.UvLamp),
            Triple("WaterPump", IconixtoIcons.Bulk.WaterPump, IconixtoIcons.Linear.WaterPump)
        )

        domainLinearBulkPairs.forEach { (label, bulk, linear) ->
            assertValidIconixtoVector("Linear.$label", linear)
            assertNotEquals("Bulk.$label should differ from Linear.$label", linear, bulk)
            assertNotEquals("Bulk.$label name should differ from Linear.$label", linear.name, bulk.name)
        }
    }

    @Test
    fun diagnosticCatalogCoversAllIconsWithUniqueIdsAndValidAudits() {
        val entries = IconixtoCatalog.allEntries
        assertTrue("Expected at least 125 icons in diagnostic catalog", entries.size >= 125)

        val uniqueIds = entries.map { it.id }.toSet()
        assertEquals("Catalog entries must have unique IDs", entries.size, uniqueIds.size)

        val pairedCount = entries.count { it.hasBulkVariant }
        assertTrue("Expected at least 50 Linear+Bulk paired icons", pairedCount >= 50)

        entries.forEach { entry ->
            val linearAudit = inspectIconixtoVector(entry.linear)
            assertEquals("${entry.id} viewportWidth", 24f, linearAudit.viewportWidth, 0.01f)
            assertEquals("${entry.id} viewportHeight", 24f, linearAudit.viewportHeight, 0.01f)
            assertEquals("${entry.id} opticalScale", IconixtoIcons.OPTICAL_SCALE, linearAudit.opticalScale, 0.01f)
            assertTrue("${entry.id} linear should have paths", linearAudit.pathCount > 0)
            assertTrue("${entry.id} linear stroke caps must be Round", linearAudit.allCapsRound)
            assertTrue("${entry.id} linear stroke joins must be Round", linearAudit.allJoinsRound)
            assertTrue(
                "${entry.id} linear stroke widths ${linearAudit.strokeWidths} should conform to 1.75dp standard",
                linearAudit.isStandardLinearStroke
            )

            entry.bulk?.let { bulkVector ->
                val bulkAudit = inspectIconixtoVector(bulkVector)
                assertEquals("${entry.id}.Bulk viewportWidth", 24f, bulkAudit.viewportWidth, 0.01f)
                assertTrue("${entry.id}.Bulk should have paths", bulkAudit.pathCount > 0)
            }
        }
    }
}
