package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

// ============================================================================
// Iconixto v2.4.1 — Calendar, Time, Playback & Analytics (Linear 1.75dp & Bulk)
// ============================================================================

val IconixtoIcons.Linear.CalendarToday: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CalendarToday") {
        linearStroke {
            roundedRect(3.8f, 5.4f, 20.2f, 19.8f, 3.2f)
            moveTo(8.2f, 3.6f)
            lineTo(8.2f, 6.8f)
            moveTo(15.8f, 3.6f)
            lineTo(15.8f, 6.8f)
            moveTo(3.8f, 10.2f)
            lineTo(20.2f, 10.2f)
        }
    }
}

val IconixtoIcons.Linear.Event: ImageVector get() = IconixtoIcons.Linear.CalendarToday

val IconixtoIcons.Linear.CalendarMonth: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CalendarMonth") {
        linearStroke {
            roundedRect(3.8f, 5.4f, 20.2f, 19.8f, 3.2f)
            moveTo(8.2f, 3.6f)
            lineTo(8.2f, 6.8f)
            moveTo(15.8f, 3.6f)
            lineTo(15.8f, 6.8f)
            moveTo(3.8f, 10.2f)
            lineTo(20.2f, 10.2f)
        }
        solidFill {
            circle(8.4f, 13.6f, 0.95f)
            circle(12f, 13.6f, 0.95f)
            circle(15.6f, 13.6f, 0.95f)
            circle(8.4f, 16.8f, 0.95f)
            circle(12f, 16.8f, 0.95f)
        }
    }
}

val IconixtoIcons.Linear.DateRange: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.DateRange") {
        linearStroke {
            roundedRect(3.8f, 5.4f, 20.2f, 19.8f, 3.2f)
            moveTo(8.2f, 3.6f)
            lineTo(8.2f, 6.8f)
            moveTo(15.8f, 3.6f)
            lineTo(15.8f, 6.8f)
            moveTo(3.8f, 10.2f)
            lineTo(20.2f, 10.2f)
            moveTo(8.2f, 14.8f)
            lineTo(15.8f, 14.8f)
        }
    }
}

val IconixtoIcons.Linear.Schedule: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Schedule") {
        linearStroke {
            circle(12f, 12f, 8.4f)
            moveTo(12f, 7.6f)
            lineTo(12f, 12.2f)
            lineTo(15.2f, 14.2f)
        }
    }
}

val IconixtoIcons.Bulk.Schedule: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Schedule") {
        bulkFill { circle(12f, 12f, 8.8f) }
        linearStroke {
            moveTo(12f, 7.4f)
            lineTo(12f, 12.2f)
            lineTo(15.4f, 14.3f)
        }
    }
}

val IconixtoIcons.Linear.History: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.History") {
        linearStroke {
            moveTo(5.2f, 9f)
            arcTo(7.6f, 7.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 5.4f, y1 = 15.8f)
            moveTo(4.5f, 5.6f)
            lineTo(5f, 9.2f)
            lineTo(8.6f, 8.8f)
            moveTo(12f, 8.2f)
            lineTo(12f, 12.2f)
            lineTo(14.8f, 14f)
        }
    }
}

val IconixtoIcons.Linear.Timer: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Timer") {
        linearStroke {
            moveTo(9.4f, 3.6f)
            lineTo(14.6f, 3.6f)
            circle(12f, 13.2f, 7.2f)
            moveTo(12f, 9.8f)
            lineTo(12f, 13.4f)
            lineTo(14.6f, 14.8f)
            moveTo(17.5f, 7.5f)
            lineTo(19f, 6f)
        }
    }
}

val IconixtoIcons.Linear.HourglassEmpty: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.HourglassEmpty") {
        linearStroke {
            moveTo(6.2f, 4f)
            lineTo(17.8f, 4f)
            moveTo(6.2f, 20f)
            lineTo(17.8f, 20f)
            moveTo(7.6f, 4f)
            curveTo(7.6f, 8.6f, 10.6f, 11.2f, 12f, 12f)
            curveTo(10.6f, 12.8f, 7.6f, 15.4f, 7.6f, 20f)
            moveTo(16.4f, 4f)
            curveTo(16.4f, 8.6f, 13.4f, 11.2f, 12f, 12f)
            curveTo(13.4f, 12.8f, 16.4f, 15.4f, 16.4f, 20f)
        }
    }
}

val IconixtoIcons.Linear.Snooze: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Snooze") {
        linearStroke {
            circle(12f, 12.8f, 7.4f)
            moveTo(4.6f, 6.2f)
            lineTo(7.4f, 4f)
            moveTo(19.4f, 6.2f)
            lineTo(16.6f, 4f)
            moveTo(9.6f, 10.6f)
            lineTo(14.4f, 10.6f)
            lineTo(9.6f, 15.2f)
            lineTo(14.4f, 15.2f)
        }
    }
}

val IconixtoIcons.Linear.PlayArrow: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PlayArrow") {
        linearStroke {
            moveTo(7.8f, 6.4f)
            quadTo(7.8f, 4.6f, 9.4f, 5.5f)
            lineTo(17.8f, 10.6f)
            quadTo(19.4f, 11.6f, 17.8f, 12.8f)
            lineTo(9.4f, 18.2f)
            quadTo(7.8f, 19.2f, 7.8f, 17.4f)
            close()
        }
    }
}

val IconixtoIcons.Linear.Stop: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Stop") {
        linearStroke {
            roundedRect(6.2f, 6.2f, 17.8f, 17.8f, 3.2f)
        }
    }
}

val IconixtoIcons.Linear.TrendingUp: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.TrendingUp", autoMirror = true) {
        linearStroke {
            moveTo(4.2f, 16.8f)
            lineTo(9.6f, 11.4f)
            lineTo(13.2f, 14.8f)
            lineTo(19.6f, 7.8f)
            moveTo(14.8f, 7.8f)
            lineTo(19.6f, 7.8f)
            lineTo(19.6f, 12.6f)
        }
    }
}

val IconixtoIcons.Linear.TrendingDown: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.TrendingDown", autoMirror = true) {
        linearStroke {
            moveTo(4.2f, 7.8f)
            lineTo(9.6f, 13.2f)
            lineTo(13.2f, 9.8f)
            lineTo(19.6f, 16.8f)
            moveTo(14.8f, 16.8f)
            lineTo(19.6f, 16.8f)
            lineTo(19.6f, 12f)
        }
    }
}

val IconixtoIcons.Linear.Analytics: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Analytics") {
        linearStroke {
            roundedRect(3.8f, 3.8f, 20.2f, 20.2f, 3.6f)
            moveTo(8.2f, 16.4f)
            lineTo(8.2f, 12.4f)
            moveTo(12f, 16.4f)
            lineTo(12f, 8.2f)
            moveTo(15.8f, 16.4f)
            lineTo(15.8f, 10.6f)
        }
    }
}

val IconixtoIcons.Linear.Assessment: ImageVector get() = IconixtoIcons.Linear.Analytics

val IconixtoIcons.Bulk.Assessment: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Assessment") {
        bulkFill { roundedRect(3.4f, 3.4f, 20.6f, 20.6f, 4f) }
        linearStroke {
            moveTo(8.2f, 16.4f)
            lineTo(8.2f, 12.2f)
            moveTo(12f, 16.4f)
            lineTo(12f, 7.8f)
            moveTo(15.8f, 16.4f)
            lineTo(15.8f, 10.4f)
        }
    }
}

val IconixtoIcons.Linear.Timeline: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Timeline") {
        linearStroke {
            moveTo(5.6f, 16f)
            lineTo(9.4f, 10.6f)
            lineTo(14.2f, 14f)
            lineTo(18.6f, 8.2f)
            circle(5f, 16.6f, 1.5f)
            circle(9.8f, 9.8f, 1.5f)
            circle(14.5f, 14.5f, 1.5f)
            circle(19f, 7.6f, 1.5f)
        }
    }
}
