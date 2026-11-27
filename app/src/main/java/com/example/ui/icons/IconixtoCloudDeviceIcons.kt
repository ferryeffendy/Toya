package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder

// ============================================================================
// Iconixto v2.4.1 — Cloud Sync, Devices, Connectivity & Theme (Linear & Bulk)
// ============================================================================

private fun PathBuilder.cloudSilhouette() {
    moveTo(7.2f, 17.8f)
    curveTo(4.6f, 17.8f, 3.2f, 16f, 3.4f, 13.7f)
    curveTo(3.6f, 11.7f, 5.1f, 10.4f, 7f, 10.3f)
    curveTo(7.7f, 6.8f, 10.7f, 4.8f, 13.9f, 5.4f)
    curveTo(16.4f, 5.9f, 18.1f, 7.8f, 18.4f, 10.2f)
    curveTo(20.1f, 10.6f, 21f, 12.1f, 20.8f, 14f)
    curveTo(20.6f, 16.2f, 19f, 17.8f, 16.8f, 17.8f)
    close()
}

val IconixtoIcons.Linear.CloudDone: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudDone") {
        linearStroke {
            cloudSilhouette()
            moveTo(9.4f, 13f)
            lineTo(11.3f, 14.9f)
            lineTo(15f, 11.2f)
        }
    }
}

val IconixtoIcons.Bulk.CloudDone: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CloudDone") {
        bulkFill { cloudSilhouette() }
        linearStroke {
            moveTo(9.2f, 12.8f)
            lineTo(11.2f, 14.8f)
            lineTo(15.2f, 10.8f)
        }
    }
}

val IconixtoIcons.Linear.CloudUpload: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudUpload") {
        linearStroke {
            moveTo(6.8f, 17.4f)
            curveTo(4.4f, 17.4f, 3.2f, 15.6f, 3.4f, 13.4f)
            curveTo(3.6f, 11.4f, 5.1f, 10.2f, 7f, 10.1f)
            curveTo(7.7f, 6.6f, 10.7f, 4.8f, 13.9f, 5.3f)
            curveTo(16.4f, 5.8f, 18.1f, 7.6f, 18.4f, 10f)
            curveTo(20.1f, 10.4f, 21f, 12f, 20.8f, 13.8f)
            curveTo(20.6f, 15.8f, 19.2f, 17.4f, 17.2f, 17.4f)
            moveTo(12f, 19.2f)
            lineTo(12f, 11.8f)
            moveTo(9.4f, 14.2f)
            lineTo(12f, 11.6f)
            lineTo(14.6f, 14.2f)
        }
    }
}

val IconixtoIcons.Bulk.CloudUpload: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CloudUpload") {
        bulkFill { cloudSilhouette() }
        linearStroke {
            moveTo(12f, 19.4f)
            lineTo(12f, 11.4f)
            moveTo(9.3f, 14f)
            lineTo(12f, 11.2f)
            lineTo(14.7f, 14f)
        }
    }
}

val IconixtoIcons.Linear.CloudDownload: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudDownload") {
        linearStroke {
            moveTo(6.8f, 17.4f)
            curveTo(4.4f, 17.4f, 3.2f, 15.6f, 3.4f, 13.4f)
            curveTo(3.6f, 11.4f, 5.1f, 10.2f, 7f, 10.1f)
            curveTo(7.7f, 6.6f, 10.7f, 4.8f, 13.9f, 5.3f)
            curveTo(16.4f, 5.8f, 18.1f, 7.6f, 18.4f, 10f)
            curveTo(20.1f, 10.4f, 21f, 12f, 20.8f, 13.8f)
            curveTo(20.6f, 15.8f, 19.2f, 17.4f, 17.2f, 17.4f)
            moveTo(12f, 11.6f)
            lineTo(12f, 19.2f)
            moveTo(9.4f, 16.8f)
            lineTo(12f, 19.4f)
            lineTo(14.6f, 16.8f)
        }
    }
}

val IconixtoIcons.Linear.CloudSync: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudSync") {
        linearStroke {
            moveTo(18.6f, 9.6f)
            arcTo(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 5.8f, y1 = 8.4f)
            moveTo(5.4f, 14.4f)
            arcTo(7.1f, 7.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.2f, y1 = 15.6f)
            moveTo(16f, 9.6f)
            lineTo(18.8f, 9.6f)
            lineTo(18.8f, 6.8f)
            moveTo(8f, 14.4f)
            lineTo(5.2f, 14.4f)
            lineTo(5.2f, 17.2f)
        }
    }
}

val IconixtoIcons.Bulk.CloudSync: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CloudSync") {
        bulkFill { circle(12f, 12f, 7.2f) }
        linearStroke {
            moveTo(17.8f, 10f)
            arcTo(6.1f, 6.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6.6f, y1 = 9f)
            moveTo(6.2f, 14f)
            arcTo(6.1f, 6.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 17.4f, y1 = 15f)
            moveTo(15.6f, 10f)
            lineTo(18f, 10f)
            lineTo(18f, 7.6f)
            moveTo(8.4f, 14f)
            lineTo(6f, 14f)
            lineTo(6f, 16.4f)
        }
    }
}

val IconixtoIcons.Linear.Sync: ImageVector get() = IconixtoIcons.Linear.CloudSync

val IconixtoIcons.Linear.CloudOff: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudOff") {
        linearStroke {
            moveTo(6.8f, 17.6f)
            curveTo(4.5f, 17.6f, 3.2f, 15.8f, 3.4f, 13.6f)
            curveTo(3.6f, 11.7f, 5f, 10.4f, 6.9f, 10.3f)
            moveTo(9.8f, 6.2f)
            curveTo(11.1f, 5.2f, 12.6f, 5f, 14.1f, 5.4f)
            curveTo(16.5f, 6f, 18.1f, 7.8f, 18.4f, 10.2f)
            curveTo(20.1f, 10.6f, 21f, 12.1f, 20.8f, 14f)
            curveTo(20.7f, 15.2f, 20.1f, 16.3f, 19.2f, 17f)
            moveTo(6.8f, 17.6f)
            lineTo(15.2f, 17.6f)
            moveTo(4.5f, 4.5f)
            lineTo(19.5f, 19.5f)
        }
    }
}

val IconixtoIcons.Bulk.CloudOff: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.CloudOff") {
        bulkFill { cloudSilhouette() }
        linearStroke {
            moveTo(4.5f, 4.5f)
            lineTo(19.5f, 19.5f)
        }
    }
}

val IconixtoIcons.Linear.CloudQueue: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.CloudQueue") {
        linearStroke { cloudSilhouette() }
    }
}

val IconixtoIcons.Linear.SyncProblem: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.SyncProblem") {
        linearStroke {
            moveTo(18.6f, 9.5f)
            arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6.2f, y1 = 8f)
            moveTo(5.4f, 14.5f)
            arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 17.8f, y1 = 16f)
            moveTo(12f, 8.6f)
            lineTo(12f, 12.6f)
        }
        solidFill { circle(12f, 15.5f, 1.05f) }
    }
}

val IconixtoIcons.Bulk.SyncProblem: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.SyncProblem") {
        bulkFill { circle(12f, 12f, 8.4f) }
        linearStroke {
            moveTo(12f, 7.8f)
            lineTo(12f, 12.8f)
        }
        solidFill { circle(12f, 16f, 1.15f) }
    }
}

val IconixtoIcons.Linear.Bluetooth: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Bluetooth") {
        linearStroke {
            moveTo(6.8f, 7.8f)
            lineTo(16.8f, 16.2f)
            lineTo(12f, 20.2f)
            lineTo(12f, 3.8f)
            lineTo(16.8f, 7.8f)
            lineTo(6.8f, 16.2f)
        }
    }
}

val IconixtoIcons.Bulk.BluetoothConnected: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.BluetoothConnected") {
        bulkFill { roundedRect(3.6f, 3.2f, 20.4f, 20.8f, 5.2f) }
        linearStroke {
            moveTo(7.6f, 8.2f)
            lineTo(16.4f, 15.8f)
            lineTo(12f, 19.4f)
            lineTo(12f, 4.6f)
            lineTo(16.4f, 8.2f)
            lineTo(7.6f, 15.8f)
        }
        solidFill {
            circle(5.5f, 12f, 1.05f)
            circle(18.5f, 12f, 1.05f)
        }
    }
}

val IconixtoIcons.Linear.BluetoothConnected: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.BluetoothConnected") {
        linearStroke {
            moveTo(7.5f, 8.2f)
            lineTo(16.5f, 15.8f)
            lineTo(12f, 19.6f)
            lineTo(12f, 4.4f)
            lineTo(16.5f, 8.2f)
            lineTo(7.5f, 15.8f)
        }
        solidFill {
            circle(5f, 12f, 1.1f)
            circle(19f, 12f, 1.1f)
        }
    }
}

val IconixtoIcons.Linear.Print: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Print") {
        linearStroke {
            moveTo(7.5f, 8.5f)
            lineTo(7.5f, 5.6f)
            quadTo(7.5f, 4f, 9.1f, 4f)
            lineTo(14.9f, 4f)
            quadTo(16.5f, 4f, 16.5f, 5.6f)
            lineTo(16.5f, 8.5f)
            roundedRect(3.8f, 8.5f, 20.2f, 16f, 2.8f)
            moveTo(7.5f, 14f)
            lineTo(7.5f, 18.6f)
            quadTo(7.5f, 20f, 8.9f, 20f)
            lineTo(15.1f, 20f)
            quadTo(16.5f, 20f, 16.5f, 18.6f)
            lineTo(16.5f, 14f)
            moveTo(9.8f, 16.8f)
            lineTo(14.2f, 16.8f)
        }
        solidFill { circle(17f, 11.4f, 0.95f) }
    }
}

val IconixtoIcons.Linear.PhoneAndroid: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PhoneAndroid") {
        linearStroke {
            roundedRect(6.4f, 3.4f, 17.6f, 20.6f, 3f)
            moveTo(10.5f, 17.6f)
            lineTo(13.5f, 17.6f)
        }
    }
}

val IconixtoIcons.Bulk.PhoneAndroid: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.PhoneAndroid") {
        bulkFill { roundedRect(6f, 3f, 18f, 21f, 3.4f) }
        solidFill {
            roundedRect(9.5f, 16.8f, 14.5f, 18.6f, 0.9f)
            roundedRect(8.4f, 5.6f, 15.6f, 14.4f, 1.4f)
        }
    }
}

val IconixtoIcons.Linear.Call: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Call") {
        linearStroke {
            moveTo(6.8f, 4.4f)
            quadTo(8f, 3.8f, 9f, 5f)
            lineTo(10.4f, 7f)
            quadTo(11f, 8f, 10.2f, 9f)
            lineTo(9.1f, 10.2f)
            quadTo(10.3f, 12.9f, 13.8f, 14.9f)
            lineTo(15f, 13.8f)
            quadTo(16f, 13f, 17f, 13.6f)
            lineTo(19f, 15f)
            quadTo(20.2f, 16f, 19.6f, 17.2f)
            lineTo(18.8f, 18.7f)
            quadTo(17.9f, 20.2f, 16f, 20f)
            curveTo(10.1f, 19.4f, 4.6f, 13.9f, 4f, 8f)
            quadTo(3.8f, 6.1f, 5.3f, 5.2f)
            close()
        }
    }
}

val IconixtoIcons.Linear.Phone: ImageVector get() = IconixtoIcons.Linear.Call

val IconixtoIcons.Linear.ContactPhone: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ContactPhone") {
        linearStroke {
            roundedRect(3.4f, 5f, 20.6f, 19f, 3.2f)
            circle(8.8f, 10.6f, 2f)
            moveTo(6.2f, 15.6f)
            quadTo(8.8f, 13.4f, 11.4f, 15.6f)
            moveTo(14.5f, 9.6f)
            quadTo(17.4f, 11.2f, 17.4f, 14.6f)
            moveTo(14.2f, 12.2f)
            quadTo(15.6f, 13f, 15.6f, 14.6f)
        }
    }
}

val IconixtoIcons.Linear.LightMode: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.LightMode") {
        linearStroke {
            circle(12f, 12f, 4.1f)
            moveTo(12f, 3.4f)
            lineTo(12f, 5.2f)
            moveTo(12f, 18.8f)
            lineTo(12f, 20.6f)
            moveTo(3.4f, 12f)
            lineTo(5.2f, 12f)
            moveTo(18.8f, 12f)
            lineTo(20.6f, 12f)
            moveTo(5.9f, 5.9f)
            lineTo(7.2f, 7.2f)
            moveTo(16.8f, 16.8f)
            lineTo(18.1f, 18.1f)
            moveTo(18.1f, 5.9f)
            lineTo(16.8f, 7.2f)
            moveTo(7.2f, 16.8f)
            lineTo(5.9f, 18.1f)
        }
    }
}

val IconixtoIcons.Bulk.LightMode: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.LightMode") {
        bulkFill { circle(12f, 12f, 6.2f) }
        solidFill { circle(12f, 12f, 4f) }
        linearStroke {
            moveTo(12f, 3.2f)
            lineTo(12f, 4.8f)
            moveTo(12f, 19.2f)
            lineTo(12f, 20.8f)
            moveTo(3.2f, 12f)
            lineTo(4.8f, 12f)
            moveTo(19.2f, 12f)
            lineTo(20.8f, 12f)
            moveTo(5.8f, 5.8f)
            lineTo(6.9f, 6.9f)
            moveTo(17.1f, 17.1f)
            lineTo(18.2f, 18.2f)
            moveTo(18.2f, 5.8f)
            lineTo(17.1f, 6.9f)
            moveTo(6.9f, 17.1f)
            lineTo(5.8f, 18.2f)
        }
    }
}

val IconixtoIcons.Linear.DarkMode: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.DarkMode") {
        linearStroke {
            moveTo(19.5f, 14.2f)
            arcTo(7.6f, 7.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 9.8f, y1 = 4.5f)
            arcTo(6.1f, 6.1f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 19.5f, y1 = 14.2f)
            close()
        }
    }
}

val IconixtoIcons.Bulk.DarkMode: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.DarkMode") {
        bulkFill {
            moveTo(19.8f, 14.2f)
            arcTo(7.9f, 7.9f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 9.8f, y1 = 4.2f)
            arcTo(6.2f, 6.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 19.8f, y1 = 14.2f)
            close()
        }
        solidFill {
            circle(16.6f, 6.6f, 1.25f)
            circle(19.2f, 9.6f, 0.85f)
        }
    }
}

val IconixtoIcons.Linear.LocationOn: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.LocationOn") {
        linearStroke {
            moveTo(12f, 20.4f)
            curveTo(12f, 20.4f, 18.2f, 15.2f, 18.2f, 10.2f)
            arcTo(6.2f, 6.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 5.8f, y1 = 10.2f)
            curveTo(5.8f, 15.2f, 12f, 20.4f, 12f, 20.4f)
            close()
            circle(12f, 10.2f, 2.3f)
        }
    }
}
