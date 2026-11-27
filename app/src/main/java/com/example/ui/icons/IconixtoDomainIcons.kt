package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Ikon domain depot air minum, KPI, perawatan RO, dan utilitas POS bergaya murni
 * Iconixto Icons v2.4.1 (Linear 1.75dp membulat untuk default & Bulk 40%/100% untuk status aktif).
 */

// ---------------------------------------------------------------------------
// 1. KPI, Analitik & Pengaturan (Linear 1.75dp + Bulk)
// ---------------------------------------------------------------------------

val IconixtoIcons.Bulk.TrendingUp: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.TrendingUp") {
        bulkFill { roundedRect(3f, 3f, 21f, 21f, 5f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(6.6f, 15.2f)
            lineTo(10.4f, 11.4f)
            lineTo(13.2f, 13.6f)
            lineTo(17.4f, 9f)
            moveTo(14f, 9f)
            lineTo(17.4f, 9f)
            lineTo(17.4f, 12.4f)
        }
    }
}

val IconixtoIcons.Bulk.HourglassEmpty: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.HourglassEmpty") {
        bulkFill {
            moveTo(6.4f, 5.2f)
            lineTo(17.6f, 5.2f)
            curveTo(17.6f, 9.4f, 13.8f, 11.2f, 13f, 12f)
            curveTo(13.8f, 12.8f, 17.6f, 14.6f, 17.6f, 18.8f)
            lineTo(6.4f, 18.8f)
            curveTo(6.4f, 14.6f, 10.2f, 12.8f, 11f, 12f)
            curveTo(10.2f, 11.2f, 6.4f, 9.4f, 6.4f, 5.2f)
            close()
        }
        solidFill {
            roundedRect(4.5f, 3f, 19.5f, 5.4f, 1.2f)
            roundedRect(4.5f, 18.6f, 19.5f, 21f, 1.2f)
            moveTo(8.4f, 18.6f)
            quadTo(12f, 14.2f, 15.6f, 18.6f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.Analytics: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Analytics") {
        bulkFill { roundedRect(3f, 3.4f, 21f, 20.6f, 5f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(6.6f, 15f)
            lineTo(10f, 11.2f)
            lineTo(13.2f, 13.4f)
            lineTo(17f, 8.8f)
        }
        solidFill { circle(17.2f, 8.6f, 1.85f) }
    }
}

val IconixtoIcons.Linear.SpeedGauge: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.SpeedGauge") {
        linearStroke {
            moveTo(3.6f, 15.6f)
            arcTo(8.4f, 8.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 20.4f, y1 = 15.6f)
            quadTo(20.4f, 18.4f, 17.6f, 18.4f)
            lineTo(6.4f, 18.4f)
            quadTo(3.6f, 18.4f, 3.6f, 15.6f)
            close()
            moveTo(12f, 15.2f)
            lineTo(15.8f, 10.2f)
            circle(12f, 15.2f, 1.3f)
        }
    }
}

val IconixtoIcons.Bulk.SpeedGauge: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.SpeedGauge") {
        bulkFill {
            moveTo(3.2f, 15.6f)
            arcTo(8.8f, 8.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 20.8f, y1 = 15.6f)
            quadTo(20.8f, 18.8f, 17.8f, 18.8f)
            lineTo(6.2f, 18.8f)
            quadTo(3.2f, 18.8f, 3.2f, 15.6f)
            close()
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(12f, 15.4f)
            lineTo(16.2f, 9.8f)
        }
        solidFill { circle(12f, 15.4f, 2.1f) }
    }
}

val IconixtoIcons.Bulk.Print: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Print") {
        bulkFill { roundedRect(3f, 7.6f, 21f, 16.4f, 3.4f) }
        solidFill {
            roundedRect(6.8f, 3.2f, 17.2f, 7.6f, 1.8f)
            roundedRect(6.8f, 13.8f, 17.2f, 20.8f, 1.8f)
            circle(17.5f, 10.6f, 1.15f)
        }
    }
}

val IconixtoIcons.Linear.Palette: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Palette") {
        linearStroke {
            moveTo(12f, 3.4f)
            curveTo(17.3f, 3.4f, 20.6f, 7f, 20.6f, 11.6f)
            curveTo(20.6f, 14.7f, 18.4f, 15.8f, 16.3f, 15.8f)
            curveTo(14.7f, 15.8f, 14.2f, 17f, 14.9f, 18.1f)
            curveTo(15.6f, 19.3f, 14.2f, 20.6f, 12f, 20.6f)
            curveTo(7.1f, 20.6f, 3.4f, 16.9f, 3.4f, 12f)
            curveTo(3.4f, 7.1f, 7.1f, 3.4f, 12f, 3.4f)
            close()
        }
        solidFill {
            circle(8.2f, 11.6f, 1.25f)
            circle(11.6f, 7.6f, 1.25f)
            circle(15.8f, 9.8f, 1.25f)
        }
    }
}

val IconixtoIcons.Bulk.Palette: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Palette") {
        bulkFill {
            moveTo(12f, 3f)
            curveTo(17.6f, 3f, 21f, 6.8f, 21f, 11.6f)
            curveTo(21f, 14.9f, 18.6f, 16f, 16.4f, 16f)
            curveTo(14.7f, 16f, 14.2f, 17.2f, 15f, 18.4f)
            curveTo(15.7f, 19.7f, 14.3f, 21f, 12f, 21f)
            curveTo(6.9f, 21f, 3f, 17.1f, 3f, 12f)
            curveTo(3f, 6.9f, 6.9f, 3f, 12f, 3f)
            close()
        }
        solidFill {
            circle(8.2f, 11.6f, 1.7f)
            circle(11.6f, 7.4f, 1.7f)
            circle(16.2f, 9.8f, 1.7f)
        }
    }
}

val IconixtoIcons.Linear.FolderDownload: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FolderDownload") {
        linearStroke {
            moveTo(3.4f, 7f)
            quadTo(3.4f, 4.4f, 6.2f, 4.4f)
            lineTo(9.8f, 4.4f)
            lineTo(11.8f, 6.8f)
            lineTo(17.8f, 6.8f)
            quadTo(20.6f, 6.8f, 20.6f, 9.6f)
            lineTo(20.6f, 17.2f)
            quadTo(20.6f, 19.8f, 17.8f, 19.8f)
            lineTo(6.2f, 19.8f)
            quadTo(3.4f, 19.8f, 3.4f, 17.2f)
            close()
            moveTo(12f, 10.4f)
            lineTo(12f, 16.2f)
            moveTo(9.6f, 14f)
            lineTo(12f, 16.5f)
            lineTo(14.4f, 14f)
        }
    }
}

val IconixtoIcons.Bulk.FolderDownload: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.FolderDownload") {
        bulkFill {
            moveTo(3f, 6.8f)
            quadTo(3f, 4f, 6f, 4f)
            lineTo(9.8f, 4f)
            lineTo(12f, 6.6f)
            lineTo(18f, 6.6f)
            quadTo(21f, 6.6f, 21f, 9.6f)
            lineTo(21f, 17.4f)
            quadTo(21f, 20.4f, 18f, 20.4f)
            lineTo(6f, 20.4f)
            quadTo(3f, 20.4f, 3f, 17.4f)
            close()
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(12f, 10.2f)
            lineTo(12f, 16.8f)
            moveTo(9.4f, 14.3f)
            lineTo(12f, 17f)
            lineTo(14.6f, 14.3f)
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Domain Galon, Produk, Keuangan & Toren (Linear 1.75dp + Bulk)
// ---------------------------------------------------------------------------

val IconixtoIcons.Linear.WaterGallon: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterGallon") {
        linearStroke {
            roundedRect(9f, 2.8f, 15f, 5.4f, 1.2f)
            moveTo(9.6f, 5.4f)
            lineTo(14.4f, 5.4f)
            lineTo(14.4f, 6.8f)
            curveTo(18.2f, 7.8f, 19.4f, 10f, 19.4f, 12.2f)
            lineTo(19.4f, 18.2f)
            curveTo(19.4f, 20.4f, 17.8f, 21.4f, 15.2f, 21.4f)
            lineTo(8.8f, 21.4f)
            curveTo(6.2f, 21.4f, 4.6f, 20.4f, 4.6f, 18.2f)
            lineTo(4.6f, 12.2f)
            curveTo(4.6f, 10f, 5.8f, 7.8f, 9.6f, 6.8f)
            close()
            moveTo(6.8f, 15f)
            curveTo(9.6f, 13.4f, 13.8f, 16.4f, 17.2f, 14.6f)
        }
    }
}

val IconixtoIcons.Bulk.WaterGallon: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterGallon") {
        bulkFill {
            moveTo(9.4f, 5.4f)
            lineTo(14.6f, 5.4f)
            lineTo(14.6f, 6.8f)
            curveTo(18.4f, 7.7f, 19.8f, 10f, 19.8f, 12.2f)
            lineTo(19.8f, 18.2f)
            curveTo(19.8f, 20.6f, 18f, 21.6f, 15.4f, 21.6f)
            lineTo(8.6f, 21.6f)
            curveTo(6f, 21.6f, 4.2f, 20.6f, 4.2f, 18.2f)
            lineTo(4.2f, 12.2f)
            curveTo(4.2f, 10f, 5.6f, 7.7f, 9.4f, 6.8f)
            close()
        }
        solidFill { roundedRect(8.6f, 2.4f, 15.4f, 5.4f, 1.4f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(6.4f, 15f)
            curveTo(9.6f, 13.3f, 13.8f, 16.5f, 17.6f, 14.6f)
        }
    }
}

val IconixtoIcons.Linear.WaterGallonRo: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterGallonRo") {
        linearStroke {
            roundedRect(9f, 2.8f, 15f, 5.4f, 1.2f)
            moveTo(9.6f, 5.4f)
            lineTo(14.4f, 5.4f)
            lineTo(14.4f, 6.8f)
            curveTo(18.2f, 7.8f, 19.4f, 10f, 19.4f, 12.2f)
            lineTo(19.4f, 18.2f)
            curveTo(19.4f, 20.4f, 17.8f, 21.4f, 15.2f, 21.4f)
            lineTo(8.8f, 21.4f)
            curveTo(6.2f, 21.4f, 4.6f, 20.4f, 4.6f, 18.2f)
            lineTo(4.6f, 12.2f)
            curveTo(4.6f, 10f, 5.8f, 7.8f, 9.6f, 6.8f)
            close()
            moveTo(6.8f, 14.4f)
            curveTo(9.6f, 12.8f, 13.8f, 15.8f, 17.2f, 14f)
            moveTo(8.8f, 18.2f)
            lineTo(15.2f, 18.2f)
        }
        solidFill { circle(8.8f, 10.6f, 1.05f) }
    }
}

val IconixtoIcons.Bulk.WaterGallonRo: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterGallonRo") {
        bulkFill {
            moveTo(9.4f, 5.4f)
            lineTo(14.6f, 5.4f)
            lineTo(14.6f, 6.8f)
            curveTo(18.4f, 7.7f, 19.8f, 10f, 19.8f, 12.2f)
            lineTo(19.8f, 18.2f)
            curveTo(19.8f, 20.6f, 18f, 21.6f, 15.4f, 21.6f)
            lineTo(8.6f, 21.6f)
            curveTo(6f, 21.6f, 4.2f, 20.6f, 4.2f, 18.2f)
            lineTo(4.2f, 12.2f)
            curveTo(4.2f, 10f, 5.6f, 7.7f, 9.4f, 6.8f)
            close()
        }
        solidFill {
            roundedRect(8.6f, 2.4f, 15.4f, 5.4f, 1.4f)
            circle(8.8f, 10.6f, 1.25f)
            roundedRect(8.2f, 17.8f, 15.8f, 19.4f, 0.8f)
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(6.4f, 14.6f)
            curveTo(9.6f, 13f, 13.8f, 16f, 17.6f, 14.2f)
        }
    }
}

val IconixtoIcons.Linear.WaterGallonNew: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterGallonNew") {
        linearStroke {
            roundedRect(8f, 3.2f, 13.6f, 5.8f, 1.1f)
            moveTo(8.4f, 5.8f)
            lineTo(13.2f, 5.8f)
            lineTo(13.2f, 7.2f)
            curveTo(16.6f, 8.1f, 17.6f, 10.2f, 17.6f, 12.4f)
            lineTo(17.6f, 18.2f)
            curveTo(17.6f, 20.2f, 16.2f, 21.2f, 13.6f, 21.2f)
            lineTo(7.8f, 21.2f)
            curveTo(5.2f, 21.2f, 3.8f, 20.2f, 3.8f, 18.2f)
            lineTo(3.8f, 12.4f)
            curveTo(3.8f, 10.2f, 4.8f, 8.1f, 8.4f, 7.2f)
            close()
            moveTo(5.8f, 15.2f)
            curveTo(8.8f, 13.6f, 12.4f, 16.4f, 15.6f, 14.8f)
            moveTo(18.6f, 4f)
            lineTo(18.6f, 8.4f)
            moveTo(16.4f, 6.2f)
            lineTo(20.8f, 6.2f)
        }
    }
}

val IconixtoIcons.Bulk.WaterGallonNew: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterGallonNew") {
        bulkFill {
            moveTo(8.4f, 5.8f)
            lineTo(13.2f, 5.8f)
            lineTo(13.2f, 7.2f)
            curveTo(16.8f, 8.1f, 18f, 10.2f, 18f, 12.4f)
            lineTo(18f, 18.2f)
            curveTo(18f, 20.4f, 16.4f, 21.4f, 13.8f, 21.4f)
            lineTo(7.8f, 21.4f)
            curveTo(5.2f, 21.4f, 3.6f, 20.4f, 3.6f, 18.2f)
            lineTo(3.6f, 12.4f)
            curveTo(3.6f, 10.2f, 4.8f, 8.1f, 8.4f, 7.2f)
            close()
        }
        solidFill { roundedRect(7.6f, 2.8f, 14f, 5.8f, 1.3f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(5.8f, 15.2f)
            curveTo(8.8f, 13.6f, 12.6f, 16.5f, 16f, 14.8f)
            moveTo(18.6f, 3.8f)
            lineTo(18.6f, 8.4f)
            moveTo(16.3f, 6.1f)
            lineTo(20.9f, 6.1f)
        }
    }
}

val IconixtoIcons.Linear.WaterBottle: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterBottle") {
        linearStroke {
            roundedRect(9.2f, 2.8f, 14.8f, 5.4f, 1.1f)
            moveTo(9.8f, 5.4f)
            lineTo(14.2f, 5.4f)
            lineTo(14.2f, 7f)
            curveTo(16.4f, 8.2f, 17f, 9.8f, 17f, 12f)
            lineTo(17f, 19f)
            curveTo(17f, 20.4f, 15.8f, 21.2f, 14.2f, 21.2f)
            lineTo(9.8f, 21.2f)
            curveTo(8.2f, 21.2f, 7f, 20.4f, 7f, 19f)
            lineTo(7f, 12f)
            curveTo(7f, 9.8f, 7.6f, 8.2f, 9.8f, 7f)
            close()
            moveTo(7.4f, 12.8f)
            lineTo(16.6f, 12.8f)
            moveTo(7.4f, 16.8f)
            lineTo(16.6f, 16.8f)
        }
    }
}

val IconixtoIcons.Bulk.WaterBottle: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterBottle") {
        bulkFill {
            moveTo(9.6f, 5.4f)
            lineTo(14.4f, 5.4f)
            lineTo(14.4f, 7f)
            curveTo(16.6f, 8.2f, 17.2f, 9.8f, 17.2f, 12f)
            lineTo(17.2f, 19.2f)
            curveTo(17.2f, 20.7f, 15.9f, 21.4f, 14.2f, 21.4f)
            lineTo(9.8f, 21.4f)
            curveTo(8.1f, 21.4f, 6.8f, 20.7f, 6.8f, 19.2f)
            lineTo(6.8f, 12f)
            curveTo(6.8f, 9.8f, 7.4f, 8.2f, 9.6f, 7f)
            close()
        }
        solidFill {
            roundedRect(9.1f, 2.6f, 14.9f, 5.4f, 1.3f)
            roundedRect(6.8f, 12.4f, 17.2f, 17.4f, 1.4f)
        }
    }
}

val IconixtoIcons.Linear.BottleCapSeal: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.BottleCapSeal") {
        linearStroke {
            moveTo(4.8f, 13.4f)
            lineTo(4.8f, 7.6f)
            curveTo(4.8f, 4.9f, 7f, 3.8f, 12f, 3.8f)
            curveTo(17f, 3.8f, 19.2f, 4.9f, 19.2f, 7.6f)
            lineTo(19.2f, 13.4f)
            close()
            moveTo(8.6f, 7.2f)
            lineTo(8.6f, 10.6f)
            moveTo(12f, 7.2f)
            lineTo(12f, 10.6f)
            moveTo(15.4f, 7.2f)
            lineTo(15.4f, 10.6f)
            roundedRect(3.8f, 15.8f, 20.2f, 20f, 2.1f)
        }
    }
}

val IconixtoIcons.Bulk.BottleCapSeal: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.BottleCapSeal") {
        bulkFill {
            moveTo(4.4f, 13.4f)
            lineTo(4.4f, 7.4f)
            curveTo(4.4f, 4.6f, 6.8f, 3.4f, 12f, 3.4f)
            curveTo(17.2f, 3.4f, 19.6f, 4.6f, 19.6f, 7.4f)
            lineTo(19.6f, 13.4f)
            close()
        }
        solidFill {
            roundedRect(7.6f, 6.5f, 9.2f, 11.4f, 0.8f)
            roundedRect(11.2f, 6.5f, 12.8f, 11.4f, 0.8f)
            roundedRect(14.8f, 6.5f, 16.4f, 11.4f, 0.8f)
            roundedRect(3.4f, 15.2f, 20.6f, 20.4f, 2.5f)
        }
    }
}

val IconixtoIcons.Linear.ExpenseFlow: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ExpenseFlow") {
        linearStroke {
            roundedRect(3.4f, 5.4f, 20.6f, 17.8f, 3.4f)
            moveTo(8.6f, 14.4f)
            lineTo(15f, 8.2f)
            moveTo(11f, 8.2f)
            lineTo(15.2f, 8.2f)
            lineTo(15.2f, 12.4f)
            moveTo(4.8f, 20.6f)
            curveTo(8.6f, 19.2f, 12.6f, 21.6f, 16.8f, 20.2f)
            quadTo(18.2f, 19.8f, 19.4f, 20.4f)
        }
    }
}

val IconixtoIcons.Bulk.ExpenseFlow: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.ExpenseFlow") {
        bulkFill { roundedRect(3f, 5.4f, 21f, 18.2f, 4.2f) }
        solidFill { roundedRect(5.6f, 3f, 15.8f, 5.4f, 1.3f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(8.4f, 14.4f)
            lineTo(15f, 8.2f)
            moveTo(11f, 8.2f)
            lineTo(15.2f, 8.2f)
            lineTo(15.2f, 12.4f)
            moveTo(4.6f, 20.6f)
            curveTo(8.6f, 19.3f, 12.6f, 21.5f, 16.8f, 20.2f)
            quadTo(18.2f, 19.8f, 19.4f, 20.4f)
        }
    }
}

val IconixtoIcons.Linear.WaterTank: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterTank") {
        linearStroke {
            roundedRect(8.6f, 2.8f, 15.4f, 5.4f, 1.1f)
            roundedRect(4.8f, 5.4f, 19.2f, 19.4f, 3.4f)
            moveTo(6.8f, 13.6f)
            curveTo(9.6f, 12f, 13.8f, 15f, 17.2f, 13.2f)
            moveTo(7.4f, 19.4f)
            lineTo(6.4f, 21.4f)
            moveTo(16.6f, 19.4f)
            lineTo(17.6f, 21.4f)
        }
    }
}

val IconixtoIcons.Bulk.WaterTank: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterTank") {
        bulkFill { roundedRect(4.4f, 5.2f, 19.6f, 19.8f, 3.8f) }
        solidFill {
            roundedRect(8.4f, 2.6f, 15.6f, 5.2f, 1.3f)
            roundedRect(6.2f, 12.6f, 17.8f, 18.2f, 2.2f)
        }
        linearStroke(strokeWidth = 1.8f) {
            moveTo(7.4f, 19.8f)
            lineTo(6.4f, 21.6f)
            moveTo(16.6f, 19.8f)
            lineTo(17.6f, 21.6f)
        }
    }
}

val IconixtoIcons.Linear.WaterTankFlush: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterTankFlush") {
        linearStroke {
            roundedRect(7.2f, 2.8f, 13.4f, 5.4f, 1.1f)
            roundedRect(4f, 5.4f, 16.4f, 16.8f, 3f)
            moveTo(6f, 11.8f)
            curveTo(8.6f, 10.4f, 11.8f, 13.2f, 14.4f, 11.6f)
            moveTo(16.4f, 13.4f)
            lineTo(18.6f, 13.4f)
            quadTo(20f, 13.4f, 20f, 15f)
            lineTo(20f, 19.8f)
            moveTo(18f, 17.8f)
            lineTo(20f, 20.1f)
            lineTo(22f, 17.8f)
        }
    }
}

val IconixtoIcons.Bulk.WaterTankFlush: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterTankFlush") {
        bulkFill { roundedRect(3.8f, 5.2f, 16.6f, 17f, 3.4f) }
        solidFill { roundedRect(7f, 2.6f, 13.6f, 5.2f, 1.2f) }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(5.8f, 12f)
            curveTo(8.6f, 10.6f, 11.8f, 13.4f, 14.8f, 11.8f)
            moveTo(16.6f, 13.4f)
            lineTo(18.8f, 13.4f)
            quadTo(20.2f, 13.4f, 20.2f, 15f)
            lineTo(20.2f, 19.8f)
            moveTo(18.1f, 17.8f)
            lineTo(20.2f, 20.2f)
            lineTo(22.2f, 17.8f)
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Kategori Pengeluaran & Komponen Mesin RO (Linear 1.75dp + Bulk)
// ---------------------------------------------------------------------------

val IconixtoIcons.Linear.ElectricityBolt: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ElectricityBolt") {
        linearStroke {
            moveTo(12f, 3.2f)
            lineTo(4.8f, 12.6f)
            lineTo(10f, 12.6f)
            lineTo(7.8f, 20.6f)
            lineTo(15f, 10.4f)
            lineTo(10.2f, 10.4f)
            close()
            moveTo(17.8f, 11.4f)
            curveTo(17.8f, 11.4f, 20.8f, 15.4f, 20.8f, 17.6f)
            curveTo(20.8f, 19.4f, 19.5f, 20.8f, 17.8f, 20.8f)
            curveTo(16.1f, 20.8f, 14.8f, 19.4f, 14.8f, 17.6f)
            curveTo(14.8f, 15.4f, 17.8f, 11.4f, 17.8f, 11.4f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.ElectricityBolt: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.ElectricityBolt") {
        bulkFill {
            moveTo(12f, 2.8f)
            lineTo(4.4f, 12.6f)
            lineTo(9.8f, 12.6f)
            lineTo(7.4f, 21f)
            lineTo(15.2f, 10.2f)
            lineTo(10.2f, 10.2f)
            close()
        }
        solidFill {
            moveTo(17.8f, 10.6f)
            curveTo(17.8f, 10.6f, 21.2f, 15.1f, 21.2f, 17.6f)
            curveTo(21.2f, 19.7f, 19.7f, 21.2f, 17.8f, 21.2f)
            curveTo(15.9f, 21.2f, 14.4f, 19.7f, 14.4f, 17.6f)
            curveTo(14.4f, 15.1f, 17.8f, 10.6f, 17.8f, 10.6f)
            close()
        }
    }
}

val IconixtoIcons.Linear.FilterCartridge: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FilterCartridge") {
        linearStroke {
            roundedRect(5.2f, 3.2f, 18.8f, 6.8f, 1.5f)
            roundedRect(6.6f, 6.8f, 17.4f, 20.8f, 3f)
            moveTo(9.2f, 10.8f)
            lineTo(14.8f, 10.8f)
            moveTo(9.2f, 14f)
            lineTo(14.8f, 14f)
            moveTo(9.2f, 17.2f)
            lineTo(14.8f, 17.2f)
        }
    }
}

val IconixtoIcons.Bulk.FilterCartridge: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.FilterCartridge") {
        bulkFill { roundedRect(6.2f, 6.8f, 17.8f, 21.2f, 3.4f) }
        solidFill {
            roundedRect(4.8f, 2.8f, 19.2f, 6.8f, 1.8f)
            roundedRect(8.6f, 10.2f, 15.4f, 12f, 0.9f)
            roundedRect(8.6f, 13.6f, 15.4f, 15.4f, 0.9f)
            roundedRect(8.6f, 17f, 15.4f, 18.8f, 0.9f)
        }
    }
}

val IconixtoIcons.Linear.FuelPump: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FuelPump") {
        linearStroke {
            roundedRect(4f, 3.8f, 15.2f, 20.4f, 2.6f)
            roundedRect(6.4f, 6.4f, 12.8f, 10.6f, 1.2f)
            moveTo(2.8f, 20.4f)
            lineTo(16.4f, 20.4f)
            moveTo(15.2f, 11f)
            curveTo(18.6f, 11f, 20.2f, 13.4f, 20.2f, 16.6f)
            curveTo(20.2f, 18.9f, 17.8f, 19.1f, 17.8f, 16.4f)
            lineTo(17.8f, 7.8f)
            lineTo(20.2f, 5.6f)
        }
    }
}

val IconixtoIcons.Bulk.FuelPump: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.FuelPump") {
        bulkFill { roundedRect(3.8f, 3.4f, 15.6f, 20.2f, 3f) }
        solidFill {
            roundedRect(6f, 5.8f, 13.4f, 10.8f, 1.6f)
            roundedRect(2.6f, 19f, 16.8f, 21.2f, 1.1f)
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(15.6f, 11f)
            curveTo(18.8f, 11f, 20.4f, 13.4f, 20.4f, 16.8f)
            curveTo(20.4f, 19.1f, 18f, 19.3f, 18f, 16.5f)
            lineTo(18f, 7.8f)
            lineTo(20.4f, 5.6f)
        }
    }
}

val IconixtoIcons.Linear.ClipboardNote: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ClipboardNote") {
        linearStroke {
            roundedRect(8.4f, 3f, 15.6f, 6f, 1.4f)
            moveTo(8.4f, 4.8f)
            lineTo(6.8f, 4.8f)
            quadTo(4.4f, 4.8f, 4.4f, 7.4f)
            lineTo(4.4f, 18.2f)
            quadTo(4.4f, 20.8f, 7f, 20.8f)
            lineTo(17f, 20.8f)
            quadTo(19.6f, 20.8f, 19.6f, 18.2f)
            lineTo(19.6f, 7.4f)
            quadTo(19.6f, 4.8f, 17.2f, 4.8f)
            lineTo(15.6f, 4.8f)
            moveTo(8.2f, 10.6f)
            lineTo(15.8f, 10.6f)
            moveTo(8.2f, 14f)
            lineTo(15.8f, 14f)
            moveTo(8.2f, 17.4f)
            lineTo(13.2f, 17.4f)
        }
    }
}

val IconixtoIcons.Bulk.ClipboardNote: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.ClipboardNote") {
        bulkFill { roundedRect(4f, 4.8f, 20f, 21.2f, 3.8f) }
        solidFill {
            roundedRect(8f, 2.6f, 16f, 6.2f, 1.8f)
            roundedRect(7.4f, 9.8f, 16.6f, 11.7f, 0.95f)
            roundedRect(7.4f, 13.4f, 16.6f, 15.3f, 0.95f)
            roundedRect(7.4f, 17f, 13.4f, 18.9f, 0.95f)
        }
    }
}

val IconixtoIcons.Linear.TdsMeter: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.TdsMeter") {
        linearStroke {
            roundedRect(7f, 3f, 17f, 16f, 2.8f)
            roundedRect(9.2f, 5.4f, 14.8f, 9f, 1f)
            moveTo(10.2f, 16f)
            lineTo(10.2f, 18.6f)
            moveTo(13.8f, 16f)
            lineTo(13.8f, 18.6f)
            moveTo(4.6f, 20.8f)
            curveTo(8.4f, 19.4f, 12.4f, 21.8f, 16.4f, 20.4f)
            quadTo(18.2f, 19.9f, 19.6f, 20.7f)
        }
        solidFill { circle(12f, 12.4f, 1.15f) }
    }
}

val IconixtoIcons.Bulk.TdsMeter: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.TdsMeter") {
        bulkFill { roundedRect(6.8f, 2.6f, 17.2f, 16.2f, 3.2f) }
        solidFill {
            roundedRect(8.6f, 5f, 15.4f, 9.4f, 1.4f)
            circle(12f, 12.5f, 1.5f)
        }
        linearStroke(strokeWidth = 1.85f) {
            moveTo(10.1f, 16.2f)
            lineTo(10.1f, 18.8f)
            moveTo(13.9f, 16.2f)
            lineTo(13.9f, 18.8f)
            moveTo(4.4f, 20.9f)
            curveTo(8.2f, 19.4f, 12.4f, 22f, 16.4f, 20.5f)
            quadTo(18.4f, 19.9f, 19.8f, 20.8f)
        }
    }
}

val IconixtoIcons.Linear.MembraneHousing: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.MembraneHousing") {
        linearStroke {
            roundedRect(4.8f, 6.4f, 19.2f, 17.6f, 3.2f)
            moveTo(2.6f, 12f)
            lineTo(4.8f, 12f)
            moveTo(19.2f, 9.6f)
            lineTo(21.4f, 9.6f)
            moveTo(19.2f, 14.4f)
            lineTo(21.4f, 14.4f)
            moveTo(8.8f, 9.2f)
            lineTo(8.8f, 14.8f)
            moveTo(12f, 9.2f)
            lineTo(12f, 14.8f)
            moveTo(15.2f, 9.2f)
            lineTo(15.2f, 14.8f)
        }
    }
}

val IconixtoIcons.Bulk.MembraneHousing: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.MembraneHousing") {
        bulkFill { roundedRect(4.4f, 6f, 19.6f, 18f, 3.8f) }
        solidFill {
            roundedRect(7.5f, 8.6f, 9.3f, 15.4f, 0.9f)
            roundedRect(11.1f, 8.6f, 12.9f, 15.4f, 0.9f)
            roundedRect(14.7f, 8.6f, 16.5f, 15.4f, 0.9f)
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(2.4f, 12f)
            lineTo(4.4f, 12f)
            moveTo(19.6f, 9.6f)
            lineTo(21.6f, 9.6f)
            moveTo(19.6f, 14.4f)
            lineTo(21.6f, 14.4f)
        }
    }
}

val IconixtoIcons.Linear.UvLamp: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.UvLamp") {
        linearStroke {
            roundedRect(8.8f, 3.4f, 15.2f, 20.6f, 2.6f)
            moveTo(12f, 8f)
            lineTo(12f, 16f)
            moveTo(3.4f, 8.2f)
            lineTo(6f, 9.4f)
            moveTo(2.8f, 12f)
            lineTo(5.8f, 12f)
            moveTo(3.4f, 15.8f)
            lineTo(6f, 14.6f)
            moveTo(20.6f, 8.2f)
            lineTo(18f, 9.4f)
            moveTo(21.2f, 12f)
            lineTo(18.2f, 12f)
            moveTo(20.6f, 15.8f)
            lineTo(18f, 14.6f)
        }
    }
}

val IconixtoIcons.Bulk.UvLamp: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.UvLamp") {
        bulkFill { roundedRect(8.6f, 3.2f, 15.4f, 20.8f, 2.8f) }
        solidFill { roundedRect(10.8f, 7.6f, 13.2f, 16.4f, 1.2f) }
        linearStroke(strokeWidth = 1.85f) {
            moveTo(3.4f, 8.2f)
            lineTo(6.2f, 9.4f)
            moveTo(2.8f, 12f)
            lineTo(6f, 12f)
            moveTo(3.4f, 15.8f)
            lineTo(6.2f, 14.6f)
            moveTo(20.6f, 8.2f)
            lineTo(17.8f, 9.4f)
            moveTo(21.2f, 12f)
            lineTo(18f, 12f)
            moveTo(20.6f, 15.8f)
            lineTo(17.8f, 14.6f)
        }
    }
}

val IconixtoIcons.Linear.WaterPump: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterPump") {
        linearStroke {
            circle(10.6f, 13.4f, 6.2f)
            circle(10.6f, 13.4f, 2.2f)
            roundedRect(16.8f, 9.8f, 20.8f, 17f, 1.4f)
            moveTo(10.6f, 7.2f)
            lineTo(10.6f, 3.8f)
            moveTo(8f, 3.8f)
            lineTo(13.2f, 3.8f)
            moveTo(5.6f, 20.4f)
            lineTo(18.4f, 20.4f)
        }
    }
}

val IconixtoIcons.Bulk.WaterPump: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterPump") {
        bulkFill { circle(10.6f, 13.4f, 6.6f) }
        solidFill {
            roundedRect(16.6f, 9.4f, 21.2f, 17.4f, 1.8f)
            circle(10.6f, 13.4f, 2.5f)
            roundedRect(5.2f, 19.6f, 18.8f, 21.6f, 1f)
        }
        linearStroke(strokeWidth = 1.9f) {
            moveTo(10.6f, 6.8f)
            lineTo(10.6f, 3.6f)
            moveTo(8f, 3.6f)
            lineTo(13.2f, 3.6f)
        }
    }
}
