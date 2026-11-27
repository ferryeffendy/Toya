package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

// ============================================================================
// Iconixto v2.4.1 — Status, Security, People, Water & Maintenance (Linear/Bulk)
// ============================================================================

val IconixtoIcons.Linear.Check: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Check") {
        linearStroke {
            moveTo(5.2f, 12.6f)
            lineTo(9.8f, 17.2f)
            lineTo(18.8f, 7.4f)
        }
    }
}

val IconixtoIcons.Linear.CheckCircle: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CheckCircle") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(8.5f, 12.2f)
            lineTo(10.9f, 14.6f)
            lineTo(15.6f, 9.6f)
        }
    }
}

val IconixtoIcons.Bulk.CheckCircle: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CheckCircle") {
        bulkFill { circle(12f, 12f, 8.8f) }
        linearStroke {
            moveTo(8.4f, 12.2f)
            lineTo(10.9f, 14.7f)
            lineTo(15.8f, 9.5f)
        }
    }
}

val IconixtoIcons.Linear.DoneAll: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.DoneAll") {
        linearStroke {
            moveTo(3.5f, 12.6f)
            lineTo(7.4f, 16.5f)
            lineTo(14.8f, 8.2f)
            moveTo(11f, 16.5f)
            lineTo(12.2f, 16.5f)
            lineTo(20.4f, 8.2f)
        }
    }
}

val IconixtoIcons.Linear.FactCheck: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FactCheck") {
        linearStroke {
            roundedRect(3.6f, 4.8f, 20.4f, 19.2f, 3.2f)
            moveTo(7f, 9.6f)
            lineTo(11.4f, 9.6f)
            moveTo(7f, 13.6f)
            lineTo(10.5f, 13.6f)
            moveTo(13.2f, 12.6f)
            lineTo(14.8f, 14.2f)
            lineTo(17.8f, 10.6f)
        }
    }
}

val IconixtoIcons.Bulk.FactCheck: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.FactCheck") {
        bulkFill { roundedRect(3.2f, 4.4f, 20.8f, 19.6f, 3.6f) }
        linearStroke {
            moveTo(7f, 9.8f)
            lineTo(11f, 9.8f)
            moveTo(7f, 14f)
            lineTo(10.2f, 14f)
            moveTo(13.2f, 12.4f)
            lineTo(14.8f, 14.1f)
            lineTo(17.9f, 10.4f)
        }
    }
}

val IconixtoIcons.Linear.BookmarkAdded: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.BookmarkAdded") {
        linearStroke {
            moveTo(6.4f, 6.2f)
            quadTo(6.4f, 4f, 8.6f, 4f)
            lineTo(15.4f, 4f)
            quadTo(17.6f, 4f, 17.6f, 6.2f)
            lineTo(17.6f, 19.8f)
            lineTo(12f, 16.4f)
            lineTo(6.4f, 19.8f)
            close()
            moveTo(9.6f, 10.4f)
            lineTo(11.3f, 12.1f)
            lineTo(14.6f, 8.8f)
        }
    }
}

val IconixtoIcons.Linear.Verified: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Verified") {
        linearStroke {
            moveTo(12f, 3.6f)
            lineTo(14.6f, 5.1f)
            lineTo(17.5f, 5.6f)
            lineTo(18.4f, 8.5f)
            lineTo(20.4f, 11f)
            lineTo(19.6f, 13.8f)
            lineTo(18.4f, 16.6f)
            lineTo(15.6f, 17.8f)
            lineTo(13.2f, 20.2f)
            lineTo(10.8f, 20.2f)
            lineTo(8.4f, 17.8f)
            lineTo(5.6f, 16.6f)
            lineTo(4.4f, 13.8f)
            lineTo(3.6f, 11f)
            lineTo(5.6f, 8.5f)
            lineTo(6.5f, 5.6f)
            lineTo(9.4f, 5.1f)
            close()
            moveTo(9.2f, 12.1f)
            lineTo(11.1f, 14f)
            lineTo(15f, 9.8f)
        }
    }
}

val IconixtoIcons.Bulk.Verified: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Verified") {
        bulkFill { circle(12f, 12f, 8.8f) }
        linearStroke {
            moveTo(8.8f, 12.1f)
            lineTo(11f, 14.3f)
            lineTo(15.4f, 9.7f)
        }
    }
}

val IconixtoIcons.Linear.WarningAmber: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WarningAmber") {
        linearStroke {
            moveTo(10.4f, 5.2f)
            quadTo(12f, 2.8f, 13.6f, 5.2f)
            lineTo(20.2f, 16.8f)
            quadTo(21.4f, 19.2f, 18.6f, 19.2f)
            lineTo(5.4f, 19.2f)
            quadTo(2.6f, 19.2f, 3.8f, 16.8f)
            close()
            moveTo(12f, 9.6f)
            lineTo(12f, 13.4f)
        }
        solidFill { circle(12f, 16.2f, 0.95f) }
    }
}

val IconixtoIcons.Bulk.WarningAmber: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WarningAmber") {
        bulkFill {
            moveTo(10.3f, 4.9f)
            quadTo(12f, 2.4f, 13.7f, 4.9f)
            lineTo(20.5f, 16.9f)
            quadTo(21.7f, 19.5f, 18.8f, 19.5f)
            lineTo(5.2f, 19.5f)
            quadTo(2.3f, 19.5f, 3.5f, 16.9f)
            close()
        }
        linearStroke {
            moveTo(12f, 9.2f)
            lineTo(12f, 13.4f)
        }
        solidFill { circle(12f, 16.3f, 1.05f) }
    }
}

val IconixtoIcons.Linear.Warning: ImageVector get() = IconixtoIcons.Linear.WarningAmber

val IconixtoIcons.Linear.ErrorOutline: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ErrorOutline") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(12f, 8.2f)
            lineTo(12f, 12.8f)
        }
        solidFill { circle(12f, 15.8f, 1f) }
    }
}

val IconixtoIcons.Linear.Info: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Info") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(12f, 11.4f)
            lineTo(12f, 16f)
        }
        solidFill { circle(12f, 8.4f, 1f) }
    }
}

val IconixtoIcons.Linear.HelpOutline: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.HelpOutline") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(9.8f, 9.6f)
            quadTo(10f, 7.6f, 12.1f, 7.6f)
            quadTo(14.4f, 7.6f, 14.3f, 9.6f)
            quadTo(14.2f, 10.9f, 12.8f, 11.6f)
            quadTo(12f, 12f, 12f, 13.2f)
        }
        solidFill { circle(12f, 16.1f, 1f) }
    }
}

val IconixtoIcons.Linear.Block: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Block") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(6.2f, 6.2f)
            lineTo(17.8f, 17.8f)
        }
    }
}

val IconixtoIcons.Bulk.Block: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Block") {
        bulkFill { circle(12f, 12f, 8.8f) }
        linearStroke {
            moveTo(6.4f, 6.4f)
            lineTo(17.6f, 17.6f)
        }
    }
}

val IconixtoIcons.Linear.Lock: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Lock") {
        linearStroke {
            roundedRect(5f, 10.4f, 19f, 20f, 3.2f)
            moveTo(8.2f, 10.4f)
            lineTo(8.2f, 8f)
            arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15.8f, y1 = 8f)
            lineTo(15.8f, 10.4f)
        }
        solidFill { circle(12f, 15.2f, 1.15f) }
    }
}

val IconixtoIcons.Linear.Shield: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Shield") {
        linearStroke {
            moveTo(12f, 3.6f)
            lineTo(18.6f, 6.2f)
            quadTo(19.4f, 6.6f, 19.4f, 7.6f)
            lineTo(19.4f, 11.8f)
            curveTo(19.4f, 16.4f, 16.2f, 19.2f, 12f, 20.5f)
            curveTo(7.8f, 19.2f, 4.6f, 16.4f, 4.6f, 11.8f)
            lineTo(4.6f, 7.6f)
            quadTo(4.6f, 6.6f, 5.4f, 6.2f)
            close()
        }
    }
}

val IconixtoIcons.Linear.People: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.People") {
        linearStroke {
            circle(9.4f, 8.4f, 3.1f)
            moveTo(4f, 19f)
            curveTo(4.3f, 15.6f, 6.6f, 14f, 9.4f, 14f)
            curveTo(12.2f, 14f, 14.5f, 15.6f, 14.8f, 19f)
            circle(16.4f, 9.2f, 2.3f)
            moveTo(16.6f, 14.4f)
            curveTo(18.6f, 14.6f, 20f, 16f, 20.2f, 18.6f)
        }
    }
}

val IconixtoIcons.Bulk.People: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.People") {
        bulkFill {
            circle(16.4f, 9.2f, 2.6f)
            moveTo(13.8f, 18.8f)
            curveTo(14.1f, 15.8f, 15.6f, 14.3f, 17.4f, 14.3f)
            curveTo(19.4f, 14.3f, 20.6f, 15.8f, 20.8f, 18.8f)
            close()
        }
        solidFill {
            circle(9.2f, 8.2f, 3.3f)
            moveTo(3.6f, 19.4f)
            curveTo(3.8f, 15.6f, 6.2f, 13.8f, 9.2f, 13.8f)
            curveTo(12.2f, 13.8f, 14.6f, 15.6f, 14.8f, 19.4f)
            close()
        }
    }
}

val IconixtoIcons.Linear.PersonAdd: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PersonAdd") {
        linearStroke {
            circle(9.5f, 8.4f, 3.2f)
            moveTo(4f, 19.2f)
            curveTo(4.3f, 15.6f, 6.6f, 14f, 9.5f, 14f)
            curveTo(12.4f, 14f, 14.7f, 15.6f, 15f, 19.2f)
            moveTo(17.8f, 8.6f)
            lineTo(17.8f, 13.8f)
            moveTo(15.2f, 11.2f)
            lineTo(20.4f, 11.2f)
        }
    }
}

val IconixtoIcons.Linear.PersonOff: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PersonOff") {
        linearStroke {
            circle(11.6f, 8.2f, 3.2f)
            moveTo(5.6f, 19.2f)
            curveTo(6f, 15.8f, 8.4f, 14.2f, 11.6f, 14.2f)
            curveTo(13.2f, 14.2f, 14.6f, 14.7f, 15.7f, 15.6f)
            moveTo(4.5f, 4.5f)
            lineTo(19.5f, 19.5f)
        }
    }
}

val IconixtoIcons.Linear.NotificationsActive: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.NotificationsActive") {
        linearStroke {
            moveTo(6.4f, 15.8f)
            lineTo(6.4f, 10.6f)
            arcTo(5.6f, 5.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.6f, y1 = 10.6f)
            lineTo(17.6f, 15.8f)
            lineTo(19.2f, 17.5f)
            lineTo(4.8f, 17.5f)
            close()
            moveTo(10.2f, 19.8f)
            quadTo(12f, 21f, 13.8f, 19.8f)
            moveTo(3.8f, 9.2f)
            quadTo(4.4f, 6.8f, 6.2f, 5.4f)
            moveTo(20.2f, 9.2f)
            quadTo(19.6f, 6.8f, 17.8f, 5.4f)
        }
    }
}

val IconixtoIcons.Linear.EmojiEvents: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.EmojiEvents") {
        linearStroke {
            moveTo(7.4f, 4.4f)
            lineTo(16.6f, 4.4f)
            lineTo(16.6f, 10.4f)
            arcTo(4.6f, 4.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 7.4f, y1 = 10.4f)
            close()
            moveTo(7.4f, 6.6f)
            lineTo(4.8f, 6.6f)
            quadTo(4.2f, 10.4f, 7.4f, 11.4f)
            moveTo(16.6f, 6.6f)
            lineTo(19.2f, 6.6f)
            quadTo(19.8f, 10.4f, 16.6f, 11.4f)
            moveTo(12f, 15f)
            lineTo(12f, 19.4f)
            moveTo(8.6f, 19.6f)
            lineTo(15.4f, 19.6f)
        }
    }
}

val IconixtoIcons.Linear.WorkspacePremium: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WorkspacePremium") {
        linearStroke {
            circle(12f, 9.4f, 5.2f)
            moveTo(9.2f, 13.8f)
            lineTo(7.8f, 20.2f)
            lineTo(12f, 18f)
            lineTo(16.2f, 20.2f)
            lineTo(14.8f, 13.8f)
        }
    }
}

val IconixtoIcons.Linear.AutoAwesome: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.AutoAwesome") {
        linearStroke {
            moveTo(11f, 4f)
            quadTo(11.6f, 10.4f, 18f, 11f)
            quadTo(11.6f, 11.6f, 11f, 18f)
            quadTo(10.4f, 11.6f, 4f, 11f)
            quadTo(10.4f, 10.4f, 11f, 4f)
            close()
            moveTo(18f, 15.2f)
            lineTo(18f, 19.6f)
            moveTo(15.8f, 17.4f)
            lineTo(20.2f, 17.4f)
        }
    }
}

val IconixtoIcons.Linear.AutoFixHigh: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.AutoFixHigh") {
        linearStroke {
            moveTo(5f, 19f)
            lineTo(15.6f, 8.4f)
            moveTo(13.4f, 6.2f)
            lineTo(17.8f, 10.6f)
            moveTo(7.5f, 4.2f)
            lineTo(7.5f, 7.2f)
            moveTo(6f, 5.7f)
            lineTo(9f, 5.7f)
            moveTo(18.5f, 14.5f)
            lineTo(18.5f, 17.5f)
            moveTo(17f, 16f)
            lineTo(20f, 16f)
        }
    }
}

val IconixtoIcons.Linear.WaterDrop: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.WaterDrop") {
        linearStroke {
            moveTo(12f, 3.6f)
            curveTo(12f, 3.6f, 18.2f, 10.4f, 18.2f, 14.2f)
            arcTo(6.2f, 6.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 5.8f, y1 = 14.2f)
            curveTo(5.8f, 10.4f, 12f, 3.6f, 12f, 3.6f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.WaterDrop: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.WaterDrop") {
        bulkFill {
            moveTo(12f, 3.2f)
            curveTo(12f, 3.2f, 18.6f, 10.3f, 18.6f, 14.2f)
            arcTo(6.6f, 6.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 5.4f, y1 = 14.2f)
            curveTo(5.4f, 10.3f, 12f, 3.2f, 12f, 3.2f)
            close()
        }
        linearStroke {
            moveTo(9.2f, 14.2f)
            quadTo(9.2f, 16.8f, 11.8f, 17.2f)
        }
    }
}

val IconixtoIcons.Linear.Science: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Science") {
        linearStroke {
            moveTo(9f, 4f)
            lineTo(15f, 4f)
            moveTo(10.2f, 4f)
            lineTo(10.2f, 9.6f)
            lineTo(5.4f, 17.4f)
            quadTo(4.4f, 19.6f, 6.8f, 19.6f)
            lineTo(17.2f, 19.6f)
            quadTo(19.6f, 19.6f, 18.6f, 17.4f)
            lineTo(13.8f, 9.6f)
            lineTo(13.8f, 4f)
            moveTo(7.8f, 14.8f)
            quadTo(12f, 13.6f, 16.2f, 14.8f)
        }
    }
}

val IconixtoIcons.Bulk.Science: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Science") {
        bulkFill {
            moveTo(10f, 4f)
            lineTo(14f, 4f)
            lineTo(14f, 9.6f)
            lineTo(18.8f, 17.4f)
            quadTo(19.8f, 20f, 17.2f, 20f)
            lineTo(6.8f, 20f)
            quadTo(4.2f, 20f, 5.2f, 17.4f)
            lineTo(10f, 9.6f)
            close()
        }
        solidFill {
            moveTo(6.6f, 15.4f)
            quadTo(12f, 14f, 17.4f, 15.4f)
            lineTo(18.6f, 17.6f)
            quadTo(19.3f, 19.6f, 17.2f, 19.6f)
            lineTo(6.8f, 19.6f)
            quadTo(4.7f, 19.6f, 5.4f, 17.6f)
            close()
        }
        linearStroke {
            moveTo(8.8f, 4f)
            lineTo(15.2f, 4f)
        }
    }
}

val IconixtoIcons.Linear.HealthAndSafety: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.HealthAndSafety") {
        linearStroke {
            moveTo(12f, 3.6f)
            lineTo(18.6f, 6.2f)
            quadTo(19.4f, 6.6f, 19.4f, 7.6f)
            lineTo(19.4f, 11.8f)
            curveTo(19.4f, 16.4f, 16.2f, 19.2f, 12f, 20.5f)
            curveTo(7.8f, 19.2f, 4.6f, 16.4f, 4.6f, 11.8f)
            lineTo(4.6f, 7.6f)
            quadTo(4.6f, 6.6f, 5.4f, 6.2f)
            close()
            moveTo(12f, 9f)
            lineTo(12f, 14.6f)
            moveTo(9.2f, 11.8f)
            lineTo(14.8f, 11.8f)
        }
    }
}

val IconixtoIcons.Bulk.HealthAndSafety: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.HealthAndSafety") {
        bulkFill {
            moveTo(12f, 3.2f)
            lineTo(18.8f, 6f)
            quadTo(19.8f, 6.4f, 19.8f, 7.6f)
            lineTo(19.8f, 11.8f)
            curveTo(19.8f, 16.6f, 16.4f, 19.5f, 12f, 20.8f)
            curveTo(7.6f, 19.5f, 4.2f, 16.6f, 4.2f, 11.8f)
            lineTo(4.2f, 7.6f)
            quadTo(4.2f, 6.4f, 5.2f, 6f)
            close()
        }
        linearStroke {
            moveTo(12f, 8.8f)
            lineTo(12f, 14.8f)
            moveTo(9f, 11.8f)
            lineTo(15f, 11.8f)
        }
    }
}

val IconixtoIcons.Linear.CleaningServices: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CleaningServices") {
        linearStroke {
            moveTo(12f, 3.8f)
            lineTo(12f, 10.6f)
            moveTo(6.2f, 13.4f)
            quadTo(6.2f, 10.8f, 8.8f, 10.8f)
            lineTo(15.2f, 10.8f)
            quadTo(17.8f, 10.8f, 17.8f, 13.4f)
            lineTo(19f, 19.8f)
            lineTo(5f, 19.8f)
            close()
            moveTo(9.5f, 16.4f)
            lineTo(9.2f, 19.8f)
            moveTo(14.5f, 16.4f)
            lineTo(14.8f, 19.8f)
        }
    }
}

val IconixtoIcons.Bulk.CleaningServices: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CleaningServices") {
        bulkFill {
            moveTo(6f, 13.2f)
            quadTo(6f, 10.6f, 8.8f, 10.6f)
            lineTo(15.2f, 10.6f)
            quadTo(18f, 10.6f, 18f, 13.2f)
            lineTo(19.2f, 20f)
            lineTo(4.8f, 20f)
            close()
        }
        linearStroke {
            moveTo(12f, 3.8f)
            lineTo(12f, 10.6f)
            moveTo(9.4f, 16.2f)
            lineTo(9.1f, 19.8f)
            moveTo(14.6f, 16.2f)
            lineTo(14.9f, 19.8f)
        }
    }
}

val IconixtoIcons.Linear.Build: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Build") {
        linearStroke {
            moveTo(14.8f, 6.2f)
            arcTo(4.4f, 4.4f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 10.8f, y1 = 11.4f)
            lineTo(5.4f, 16.8f)
            quadTo(4.2f, 18f, 5.4f, 19.2f)
            quadTo(6.6f, 20.4f, 7.8f, 19.2f)
            lineTo(13.2f, 13.8f)
            arcTo(4.4f, 4.4f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.4f, y1 = 9.8f)
            lineTo(15.6f, 11f)
            lineTo(13.6f, 9f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.Build: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Build") {
        bulkFill {
            moveTo(15f, 5.8f)
            arcTo(4.7f, 4.7f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 10.6f, y1 = 11.2f)
            lineTo(5f, 16.8f)
            quadTo(3.6f, 18.2f, 5f, 19.6f)
            quadTo(6.4f, 21f, 7.8f, 19.6f)
            lineTo(13.4f, 14f)
            arcTo(4.7f, 4.7f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.8f, y1 = 9.6f)
            lineTo(15.8f, 11f)
            lineTo(13.6f, 8.8f)
            close()
        }
        solidFill { circle(6.8f, 17.8f, 1.3f) }
    }
}
