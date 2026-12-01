package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// Iconixto v2.4.1 — Core Actions, Navigation & Controls (Linear 1.75dp & Bulk)
// ============================================================================

val IconixtoIcons.Linear.Home: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Home") {
        linearStroke {
            moveTo(3.5f, 10.6f)
            lineTo(10.6f, 4.4f)
            quadTo(12f, 3.2f, 13.4f, 4.4f)
            lineTo(20.5f, 10.6f)
            lineTo(20.5f, 18.2f)
            quadTo(20.5f, 20.5f, 18.2f, 20.5f)
            lineTo(5.8f, 20.5f)
            quadTo(3.5f, 20.5f, 3.5f, 18.2f)
            close()
        }
        linearStroke {
            moveTo(9.5f, 20.5f)
            lineTo(9.5f, 15.2f)
            quadTo(9.5f, 13.5f, 12f, 13.5f)
            quadTo(14.5f, 13.5f, 14.5f, 15.2f)
            lineTo(14.5f, 20.5f)
        }
    }
}

val IconixtoIcons.Bulk.Home: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Home") {
        bulkFill {
            moveTo(3.2f, 10.5f)
            lineTo(10.5f, 4.1f)
            quadTo(12f, 2.8f, 13.5f, 4.1f)
            lineTo(20.8f, 10.5f)
            lineTo(20.8f, 18.2f)
            quadTo(20.8f, 20.8f, 18.2f, 20.8f)
            lineTo(5.8f, 20.8f)
            quadTo(3.2f, 20.8f, 3.2f, 18.2f)
            close()
        }
        solidFill {
            moveTo(9.4f, 20.8f)
            lineTo(9.4f, 15.2f)
            quadTo(9.4f, 13.2f, 12f, 13.2f)
            quadTo(14.6f, 13.2f, 14.6f, 15.2f)
            lineTo(14.6f, 20.8f)
            close()
        }
    }
}

private fun PathBuilder.roundedGearPath(
    outerRadius: Float,
    innerRadius: Float,
    teeth: Int = 8
) {
    val cx = 12f
    val cy = 12f
    val stepDeg = 360f / teeth
    val halfStep = stepDeg * 0.5f

    fun polarX(angleDeg: Float, radius: Float): Float =
        cx + radius * cos(angleDeg * (PI / 180.0)).toFloat()

    fun polarY(angleDeg: Float, radius: Float): Float =
        cy + radius * sin(angleDeg * (PI / 180.0)).toFloat()

    for (i in 0 until teeth) {
        val centerDeg = -90f + i * stepDeg
        val valleyStartDeg = centerDeg - halfStep
        val valleyEndDeg = centerDeg + halfStep

        if (i == 0) {
            moveTo(polarX(valleyStartDeg, innerRadius), polarY(valleyStartDeg, innerRadius))
        }
        quadTo(
            polarX(centerDeg - halfStep * 0.78f, innerRadius - 0.12f),
            polarY(centerDeg - halfStep * 0.78f, innerRadius - 0.12f),
            polarX(centerDeg - halfStep * 0.60f, innerRadius),
            polarY(centerDeg - halfStep * 0.60f, innerRadius)
        )
        curveTo(
            polarX(centerDeg - halfStep * 0.45f, innerRadius),
            polarY(centerDeg - halfStep * 0.45f, innerRadius),
            polarX(centerDeg - halfStep * 0.42f, outerRadius),
            polarY(centerDeg - halfStep * 0.42f, outerRadius),
            polarX(centerDeg - halfStep * 0.25f, outerRadius),
            polarY(centerDeg - halfStep * 0.25f, outerRadius)
        )
        quadTo(
            polarX(centerDeg, outerRadius + 0.24f),
            polarY(centerDeg, outerRadius + 0.24f),
            polarX(centerDeg + halfStep * 0.25f, outerRadius),
            polarY(centerDeg + halfStep * 0.25f, outerRadius)
        )
        curveTo(
            polarX(centerDeg + halfStep * 0.42f, outerRadius),
            polarY(centerDeg + halfStep * 0.42f, outerRadius),
            polarX(centerDeg + halfStep * 0.45f, innerRadius),
            polarY(centerDeg + halfStep * 0.45f, innerRadius),
            polarX(centerDeg + halfStep * 0.60f, innerRadius),
            polarY(centerDeg + halfStep * 0.60f, innerRadius)
        )
        quadTo(
            polarX(centerDeg + halfStep * 0.78f, innerRadius - 0.12f),
            polarY(centerDeg + halfStep * 0.78f, innerRadius - 0.12f),
            polarX(valleyEndDeg, innerRadius),
            polarY(valleyEndDeg, innerRadius)
        )
    }
    close()
}

val IconixtoIcons.Linear.Settings: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Settings") {
        linearStroke(strokeWidth = IconixtoIcons.LINEAR_STROKE_WIDTH) {
            roundedGearPath(outerRadius = 8.6f, innerRadius = 6.2f, teeth = 8)
            circle(12f, 12f, 3.0f)
        }
    }
}

val IconixtoIcons.Bulk.Settings: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Settings") {
        bulkFill { roundedGearPath(outerRadius = 8.9f, innerRadius = 6.4f, teeth = 8) }
        solidFill { circle(12f, 12f, 3.25f) }
    }
}

val IconixtoIcons.Linear.Add: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Add") {
        linearStroke {
            moveTo(12f, 5.2f)
            lineTo(12f, 18.8f)
            moveTo(5.2f, 12f)
            lineTo(18.8f, 12f)
        }
    }
}

val IconixtoIcons.Linear.Remove: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Remove") {
        linearStroke {
            moveTo(5.5f, 12f)
            lineTo(18.5f, 12f)
        }
    }
}

val IconixtoIcons.Linear.Close: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Close") {
        linearStroke {
            moveTo(6.5f, 6.5f)
            lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f)
            lineTo(6.5f, 17.5f)
        }
    }
}

val IconixtoIcons.Linear.Clear: ImageVector get() = IconixtoIcons.Linear.Close

val IconixtoIcons.Linear.Edit: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Edit") {
        linearStroke {
            moveTo(13.8f, 5.4f)
            lineTo(18.6f, 10.2f)
            moveTo(4.5f, 19.5f)
            lineTo(5.3f, 15.4f)
            quadTo(5.5f, 14.5f, 6.2f, 13.8f)
            lineTo(14.8f, 5.2f)
            quadTo(16.2f, 3.8f, 17.8f, 5.2f)
            lineTo(18.8f, 6.2f)
            quadTo(20.2f, 7.8f, 18.8f, 9.2f)
            lineTo(10.2f, 17.8f)
            quadTo(9.5f, 18.5f, 8.6f, 18.7f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.Edit: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Edit") {
        bulkFill {
            moveTo(4.3f, 19.7f)
            lineTo(5.2f, 15.2f)
            quadTo(5.4f, 14.3f, 6.1f, 13.6f)
            lineTo(14.8f, 4.9f)
            quadTo(16.3f, 3.5f, 17.9f, 5f)
            lineTo(19f, 6.1f)
            quadTo(20.5f, 7.7f, 19.1f, 9.2f)
            lineTo(10.4f, 17.9f)
            quadTo(9.7f, 18.6f, 8.8f, 18.8f)
            close()
        }
        linearStroke {
            moveTo(13.4f, 6.3f)
            lineTo(17.7f, 10.6f)
            moveTo(13.5f, 19.5f)
            lineTo(20f, 19.5f)
        }
    }
}

val IconixtoIcons.Linear.Delete: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Delete") {
        linearStroke {
            moveTo(4.5f, 6.8f)
            lineTo(19.5f, 6.8f)
            moveTo(9.2f, 6.8f)
            lineTo(9.7f, 4.7f)
            quadTo(10f, 3.8f, 11f, 3.8f)
            lineTo(13f, 3.8f)
            quadTo(14f, 3.8f, 14.3f, 4.7f)
            lineTo(14.8f, 6.8f)
            moveTo(6.4f, 6.8f)
            lineTo(7.3f, 18.2f)
            quadTo(7.5f, 20.2f, 9.5f, 20.2f)
            lineTo(14.5f, 20.2f)
            quadTo(16.5f, 20.2f, 16.7f, 18.2f)
            lineTo(17.6f, 6.8f)
            moveTo(10.3f, 11.2f)
            lineTo(10.3f, 16.2f)
            moveTo(13.7f, 11.2f)
            lineTo(13.7f, 16.2f)
        }
    }
}

val IconixtoIcons.Linear.DeleteOutline: ImageVector get() = IconixtoIcons.Linear.Delete

val IconixtoIcons.Linear.DeleteForever: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.DeleteForever") {
        linearStroke {
            moveTo(4.5f, 6.8f)
            lineTo(19.5f, 6.8f)
            moveTo(9.2f, 6.8f)
            lineTo(9.7f, 4.7f)
            quadTo(10f, 3.8f, 11f, 3.8f)
            lineTo(13f, 3.8f)
            quadTo(14f, 3.8f, 14.3f, 4.7f)
            lineTo(14.8f, 6.8f)
            moveTo(6.4f, 6.8f)
            lineTo(7.3f, 18.2f)
            quadTo(7.5f, 20.2f, 9.5f, 20.2f)
            lineTo(14.5f, 20.2f)
            quadTo(16.5f, 20.2f, 16.7f, 18.2f)
            lineTo(17.6f, 6.8f)
            moveTo(9.8f, 11.3f)
            lineTo(14.2f, 15.7f)
            moveTo(14.2f, 11.3f)
            lineTo(9.8f, 15.7f)
        }
    }
}

val IconixtoIcons.Linear.Save: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Save") {
        linearStroke {
            moveTo(6.2f, 4f)
            lineTo(15.6f, 4f)
            quadTo(16.5f, 4f, 17.2f, 4.7f)
            lineTo(19.3f, 6.8f)
            quadTo(20f, 7.5f, 20f, 8.4f)
            lineTo(20f, 17.8f)
            quadTo(20f, 20f, 17.8f, 20f)
            lineTo(6.2f, 20f)
            quadTo(4f, 20f, 4f, 17.8f)
            lineTo(4f, 6.2f)
            quadTo(4f, 4f, 6.2f, 4f)
            close()
            moveTo(8f, 4f)
            lineTo(8f, 8.2f)
            quadTo(8f, 9f, 8.8f, 9f)
            lineTo(14.5f, 9f)
            quadTo(15.3f, 9f, 15.3f, 8.2f)
            lineTo(15.3f, 4f)
            moveTo(8f, 20f)
            lineTo(8f, 14.5f)
            quadTo(8f, 13.5f, 9f, 13.5f)
            lineTo(15f, 13.5f)
            quadTo(16f, 13.5f, 16f, 14.5f)
            lineTo(16f, 20f)
        }
    }
}

val IconixtoIcons.Linear.Search: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Search") {
        linearStroke {
            circle(11.2f, 11.2f, 6.8f)
        }
        linearStroke {
            moveTo(16.3f, 16.3f)
            lineTo(20.2f, 20.2f)
        }
    }
}

val IconixtoIcons.Linear.Tune: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Tune") {
        linearStroke {
            moveTo(4f, 7.5f)
            lineTo(8.5f, 7.5f)
            moveTo(13.5f, 7.5f)
            lineTo(20f, 7.5f)
            circle(11f, 7.5f, 2.3f)
            moveTo(4f, 16.5f)
            lineTo(10.5f, 16.5f)
            moveTo(15.5f, 16.5f)
            lineTo(20f, 16.5f)
            circle(13f, 16.5f, 2.3f)
        }
    }
}

val IconixtoIcons.Linear.Sort: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Sort", autoMirror = true) {
        linearStroke {
            moveTo(4.5f, 7f)
            lineTo(19.5f, 7f)
            moveTo(4.5f, 12f)
            lineTo(15f, 12f)
            moveTo(4.5f, 17f)
            lineTo(10.5f, 17f)
        }
    }
}

val IconixtoIcons.Linear.MoreVert: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.MoreVert") {
        solidFill {
            circle(12f, 6f, 1.55f)
            circle(12f, 12f, 1.55f)
            circle(12f, 18f, 1.55f)
        }
    }
}

val IconixtoIcons.Linear.ContentCopy: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ContentCopy") {
        linearStroke {
            roundedRect(8.2f, 8.2f, 19.8f, 19.8f, 3f)
        }
        linearStroke {
            moveTo(15.8f, 8.2f)
            lineTo(15.8f, 6.8f)
            quadTo(15.8f, 4.2f, 13.2f, 4.2f)
            lineTo(6.8f, 4.2f)
            quadTo(4.2f, 4.2f, 4.2f, 6.8f)
            lineTo(4.2f, 13.2f)
            quadTo(4.2f, 15.8f, 6.8f, 15.8f)
            lineTo(8.2f, 15.8f)
        }
    }
}

val IconixtoIcons.Linear.Share: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Share") {
        linearStroke {
            circle(17.5f, 6f, 2.5f)
            circle(6.5f, 12f, 2.5f)
            circle(17.5f, 18f, 2.5f)
            moveTo(8.8f, 10.8f)
            lineTo(15.2f, 7.2f)
            moveTo(8.8f, 13.2f)
            lineTo(15.2f, 16.8f)
        }
    }
}

val IconixtoIcons.Linear.Refresh: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Refresh") {
        linearStroke {
            moveTo(19.3f, 9.2f)
            arcTo(7.6f, 7.6f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 5.4f, y1 = 8.4f)
            moveTo(4.7f, 14.8f)
            arcTo(7.6f, 7.6f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.6f, y1 = 15.6f)
            moveTo(16.6f, 9.2f)
            lineTo(19.6f, 9.2f)
            lineTo(19.6f, 6.2f)
            moveTo(7.4f, 14.8f)
            lineTo(4.4f, 14.8f)
            lineTo(4.4f, 17.8f)
        }
    }
}

val IconixtoIcons.Linear.RestartAlt: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.RestartAlt") {
        linearStroke {
            moveTo(5.6f, 8.6f)
            arcTo(7.4f, 7.4f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 5.2f, y1 = 14.8f)
            moveTo(4.6f, 5.4f)
            lineTo(5.4f, 8.8f)
            lineTo(8.8f, 8f)
        }
    }
}

val IconixtoIcons.Linear.Restore: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Restore") {
        linearStroke {
            moveTo(5.2f, 9.2f)
            arcTo(7.4f, 7.4f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 5.8f, y1 = 16.2f)
            moveTo(4.6f, 5.8f)
            lineTo(5f, 9.3f)
            lineTo(8.5f, 8.8f)
            moveTo(12f, 8.5f)
            lineTo(12f, 12.2f)
            lineTo(14.8f, 13.8f)
        }
    }
}

val IconixtoIcons.Linear.ArrowBack: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ArrowBack", autoMirror = true) {
        linearStroke {
            moveTo(19f, 12f)
            lineTo(5.5f, 12f)
            moveTo(10.8f, 6.8f)
            lineTo(5.5f, 12f)
            lineTo(10.8f, 17.2f)
        }
    }
}

val IconixtoIcons.Linear.ArrowForward: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ArrowForward", autoMirror = true) {
        linearStroke {
            moveTo(5f, 12f)
            lineTo(18.5f, 12f)
            moveTo(13.2f, 6.8f)
            lineTo(18.5f, 12f)
            lineTo(13.2f, 17.2f)
        }
    }
}

val IconixtoIcons.Linear.ArrowForwardIos: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ArrowForwardIos", autoMirror = true) {
        linearStroke {
            moveTo(9.2f, 6.2f)
            lineTo(15f, 12f)
            lineTo(9.2f, 17.8f)
        }
    }
}

val IconixtoIcons.Linear.ExpandMore: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ExpandMore") {
        linearStroke {
            moveTo(6.2f, 9.2f)
            lineTo(12f, 15f)
            lineTo(17.8f, 9.2f)
        }
    }
}

val IconixtoIcons.Linear.KeyboardArrowDown: ImageVector get() = IconixtoIcons.Linear.ExpandMore

val IconixtoIcons.Linear.ExpandLess: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ExpandLess") {
        linearStroke {
            moveTo(6.2f, 14.8f)
            lineTo(12f, 9f)
            lineTo(17.8f, 14.8f)
        }
    }
}

val IconixtoIcons.Linear.KeyboardArrowUp: ImageVector get() = IconixtoIcons.Linear.ExpandLess

val IconixtoIcons.Linear.CompareArrows: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CompareArrows") {
        linearStroke {
            moveTo(5f, 8.5f)
            lineTo(19f, 8.5f)
            moveTo(15.5f, 5.2f)
            lineTo(19f, 8.5f)
            lineTo(15.5f, 11.8f)
            moveTo(19f, 15.5f)
            lineTo(5f, 15.5f)
            moveTo(8.5f, 12.2f)
            lineTo(5f, 15.5f)
            lineTo(8.5f, 18.8f)
        }
    }
}

val IconixtoIcons.Linear.Logout: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Logout", autoMirror = true) {
        linearStroke {
            moveTo(13.2f, 4.2f)
            lineTo(7.4f, 4.2f)
            quadTo(4.5f, 4.2f, 4.5f, 7.1f)
            lineTo(4.5f, 16.9f)
            quadTo(4.5f, 19.8f, 7.4f, 19.8f)
            lineTo(13.2f, 19.8f)
            moveTo(10.5f, 12f)
            lineTo(19.5f, 12f)
            moveTo(16.2f, 8.5f)
            lineTo(19.5f, 12f)
            lineTo(16.2f, 15.5f)
        }
    }
}

val IconixtoIcons.Linear.Mail: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Mail") {
        linearStroke {
            moveTo(5.8f, 5.2f)
            lineTo(18.2f, 5.2f)
            quadTo(20.6f, 5.2f, 20.6f, 7.6f)
            lineTo(20.6f, 16.4f)
            quadTo(20.6f, 18.8f, 18.2f, 18.8f)
            lineTo(5.8f, 18.8f)
            quadTo(3.4f, 18.8f, 3.4f, 16.4f)
            lineTo(3.4f, 7.6f)
            quadTo(3.4f, 5.2f, 5.8f, 5.2f)
            close()
        }
        linearStroke {
            moveTo(4.6f, 7.2f)
            lineTo(10.8f, 12.1f)
            quadTo(12f, 13.0f, 13.2f, 12.1f)
            lineTo(19.4f, 7.2f)
        }
    }
}

val IconixtoIcons.Bulk.Mail: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Mail") {
        bulkFill {
            moveTo(5.8f, 5.0f)
            lineTo(18.2f, 5.0f)
            quadTo(20.8f, 5.0f, 20.8f, 7.6f)
            lineTo(20.8f, 16.4f)
            quadTo(20.8f, 19.0f, 18.2f, 19.0f)
            lineTo(5.8f, 19.0f)
            quadTo(3.2f, 19.0f, 3.2f, 16.4f)
            lineTo(3.2f, 7.6f)
            quadTo(3.2f, 5.0f, 5.8f, 5.0f)
            close()
        }
        solidFill {
            moveTo(5.6f, 6.8f)
            lineTo(18.4f, 6.8f)
            quadTo(19.1f, 6.8f, 19.3f, 7.4f)
            lineTo(13.1f, 12.3f)
            quadTo(12f, 13.1f, 10.9f, 12.3f)
            lineTo(4.7f, 7.4f)
            quadTo(4.9f, 6.8f, 5.6f, 6.8f)
            close()
        }
    }
}

val IconixtoIcons.Linear.Send: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Send", autoMirror = true) {
        linearStroke {
            moveTo(4.2f, 5.0f)
            lineTo(20.0f, 11.4f)
            quadTo(20.9f, 11.8f, 20.9f, 12.0f)
            quadTo(20.9f, 12.2f, 20.0f, 12.6f)
            lineTo(4.2f, 19.0f)
            quadTo(3.5f, 19.3f, 3.8f, 18.4f)
            lineTo(6.1f, 12.0f)
            lineTo(3.8f, 5.6f)
            quadTo(3.5f, 4.7f, 4.2f, 5.0f)
            close()
        }
        linearStroke {
            moveTo(6.2f, 12.0f)
            lineTo(13.0f, 12.0f)
        }
    }
}
