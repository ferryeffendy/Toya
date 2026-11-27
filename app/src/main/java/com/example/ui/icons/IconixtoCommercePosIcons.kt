package com.example.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

// ============================================================================
// Iconixto v2.4.1 — POS, Commerce, Finance & Documents (Linear 1.75dp & Bulk)
// ============================================================================

val IconixtoIcons.Linear.PointOfSale: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PointOfSale") {
        linearStroke {
            roundedRect(4f, 9.5f, 20f, 19.8f, 3.2f)
            roundedRect(6.8f, 4.2f, 17.2f, 9.5f, 2f)
            moveTo(8f, 13.5f)
            lineTo(10f, 13.5f)
            moveTo(14f, 13.5f)
            lineTo(16f, 13.5f)
            moveTo(8f, 16.6f)
            lineTo(16f, 16.6f)
        }
    }
}

val IconixtoIcons.Bulk.PointOfSale: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.PointOfSale") {
        bulkFill { roundedRect(3.6f, 9.2f, 20.4f, 20.2f, 3.6f) }
        solidFill {
            roundedRect(6.5f, 3.8f, 17.5f, 9.6f, 2.2f)
            roundedRect(7.4f, 15.4f, 16.6f, 17.6f, 1.1f)
            circle(8.8f, 12.8f, 1.1f)
            circle(12f, 12.8f, 1.1f)
            circle(15.2f, 12.8f, 1.1f)
        }
    }
}

val IconixtoIcons.Linear.ShoppingCart: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ShoppingCart") {
        linearStroke {
            moveTo(3.5f, 5.2f)
            lineTo(5.6f, 5.2f)
            quadTo(6.6f, 5.2f, 6.9f, 6.2f)
            lineTo(8.5f, 14.3f)
            quadTo(8.8f, 15.6f, 10.2f, 15.6f)
            lineTo(17.5f, 15.6f)
            quadTo(18.8f, 15.6f, 19.2f, 14.3f)
            lineTo(20.4f, 8.8f)
            quadTo(20.6f, 7.8f, 19.6f, 7.8f)
            lineTo(7.3f, 7.8f)
            circle(10f, 19.2f, 1.3f)
            circle(17.2f, 19.2f, 1.3f)
        }
    }
}

val IconixtoIcons.Linear.AddShoppingCart: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.AddShoppingCart") {
        linearStroke {
            moveTo(3.5f, 5.2f)
            lineTo(5.5f, 5.2f)
            quadTo(6.5f, 5.2f, 6.8f, 6.2f)
            lineTo(8.4f, 14.4f)
            quadTo(8.7f, 15.6f, 10f, 15.6f)
            lineTo(17.5f, 15.6f)
            quadTo(18.7f, 15.6f, 19.1f, 14.4f)
            lineTo(20.3f, 9f)
            moveTo(13.8f, 4.5f)
            lineTo(13.8f, 10.5f)
            moveTo(10.8f, 7.5f)
            lineTo(16.8f, 7.5f)
            circle(10f, 19.2f, 1.3f)
            circle(17.2f, 19.2f, 1.3f)
        }
    }
}

val IconixtoIcons.Linear.Payments: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Payments") {
        linearStroke {
            roundedRect(3.5f, 6f, 20.5f, 18f, 3.2f)
            circle(12f, 12f, 2.7f)
            moveTo(7f, 12f)
            lineTo(7.1f, 12f)
            moveTo(16.9f, 12f)
            lineTo(17f, 12f)
        }
    }
}

val IconixtoIcons.Bulk.Payments: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Payments") {
        bulkFill { roundedRect(3.2f, 5.6f, 20.8f, 18.4f, 3.6f) }
        solidFill {
            circle(12f, 12f, 3.1f)
            circle(6.8f, 12f, 1.1f)
            circle(17.2f, 12f, 1.1f)
        }
    }
}

val IconixtoIcons.Linear.AccountBalanceWallet: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.AccountBalanceWallet") {
        linearStroke {
            roundedRect(3.5f, 6.2f, 20.5f, 19.4f, 3.5f)
            moveTo(6.2f, 6.2f)
            lineTo(7.4f, 4.4f)
            quadTo(8f, 3.6f, 9f, 3.6f)
            lineTo(16.2f, 3.6f)
            quadTo(17.4f, 3.6f, 17.6f, 4.8f)
            lineTo(17.8f, 6.2f)
            roundedRect(14.8f, 10.6f, 20.5f, 15f, 2.1f)
        }
        solidFill { circle(17.3f, 12.8f, 0.95f) }
    }
}

val IconixtoIcons.Bulk.AccountBalanceWallet: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.AccountBalanceWallet") {
        bulkFill { roundedRect(3.2f, 5.8f, 20.5f, 19.8f, 3.8f) }
        solidFill {
            roundedRect(14.5f, 10.2f, 21f, 15.4f, 2.5f)
            roundedRect(7f, 3.4f, 17.2f, 5.8f, 1.5f)
        }
    }
}

val IconixtoIcons.Linear.AccountBalance: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.AccountBalance") {
        linearStroke {
            moveTo(3.8f, 8.8f)
            lineTo(11.1f, 4.3f)
            quadTo(12f, 3.8f, 12.9f, 4.3f)
            lineTo(20.2f, 8.8f)
            close()
            moveTo(3.8f, 19.5f)
            lineTo(20.2f, 19.5f)
            moveTo(6.5f, 11.5f)
            lineTo(6.5f, 16.8f)
            moveTo(12f, 11.5f)
            lineTo(12f, 16.8f)
            moveTo(17.5f, 11.5f)
            lineTo(17.5f, 16.8f)
        }
    }
}

val IconixtoIcons.Linear.ReceiptLong: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ReceiptLong", autoMirror = true) {
        linearStroke {
            moveTo(5.5f, 6.4f)
            quadTo(5.5f, 3.8f, 8.1f, 3.8f)
            lineTo(15.9f, 3.8f)
            quadTo(18.5f, 3.8f, 18.5f, 6.4f)
            lineTo(18.5f, 19.6f)
            lineTo(16f, 18f)
            lineTo(14f, 19.6f)
            lineTo(12f, 18f)
            lineTo(10f, 19.6f)
            lineTo(8f, 18f)
            lineTo(5.5f, 19.6f)
            close()
            moveTo(9f, 8.8f)
            lineTo(15f, 8.8f)
            moveTo(9f, 12.4f)
            lineTo(15f, 12.4f)
            moveTo(9f, 15.6f)
            lineTo(12.5f, 15.6f)
        }
    }
}

val IconixtoIcons.Bulk.ReceiptLong: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.ReceiptLong", autoMirror = true) {
        bulkFill {
            moveTo(5.2f, 6.2f)
            quadTo(5.2f, 3.4f, 8f, 3.4f)
            lineTo(16f, 3.4f)
            quadTo(18.8f, 3.4f, 18.8f, 6.2f)
            lineTo(18.8f, 20f)
            lineTo(16.2f, 18.2f)
            lineTo(14f, 20f)
            lineTo(12f, 18.2f)
            lineTo(10f, 20f)
            lineTo(7.8f, 18.2f)
            lineTo(5.2f, 20f)
            close()
        }
        linearStroke {
            moveTo(8.8f, 8.8f)
            lineTo(15.2f, 8.8f)
            moveTo(8.8f, 12.5f)
            lineTo(15.2f, 12.5f)
            moveTo(8.8f, 15.8f)
            lineTo(12.6f, 15.8f)
        }
    }
}

val IconixtoIcons.Linear.Receipt: ImageVector get() = IconixtoIcons.Linear.ReceiptLong

val IconixtoIcons.Linear.Storefront: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Storefront") {
        linearStroke {
            moveTo(4.2f, 9.8f)
            lineTo(5.6f, 5.2f)
            quadTo(6f, 4f, 7.3f, 4f)
            lineTo(16.7f, 4f)
            quadTo(18f, 4f, 18.4f, 5.2f)
            lineTo(19.8f, 9.8f)
            quadTo(19.8f, 12f, 17.5f, 12f)
            quadTo(15.7f, 12f, 14.8f, 10.6f)
            quadTo(13.8f, 12f, 12f, 12f)
            quadTo(10.2f, 12f, 9.2f, 10.6f)
            quadTo(8.3f, 12f, 6.5f, 12f)
            quadTo(4.2f, 12f, 4.2f, 9.8f)
            moveTo(5.5f, 12.2f)
            lineTo(5.5f, 18f)
            quadTo(5.5f, 20f, 7.5f, 20f)
            lineTo(16.5f, 20f)
            quadTo(18.5f, 20f, 18.5f, 18f)
            lineTo(18.5f, 12.2f)
            moveTo(10f, 20f)
            lineTo(10f, 15.5f)
            quadTo(10f, 14.5f, 11f, 14.5f)
            lineTo(13f, 14.5f)
            quadTo(14f, 14.5f, 14f, 15.5f)
            lineTo(14f, 20f)
        }
    }
}

val IconixtoIcons.Linear.LocalShipping: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.LocalShipping") {
        linearStroke {
            moveTo(3.5f, 16.5f)
            lineTo(3.5f, 7.8f)
            quadTo(3.5f, 5.5f, 5.8f, 5.5f)
            lineTo(13.5f, 5.5f)
            quadTo(15f, 5.5f, 15f, 7f)
            lineTo(15f, 16.5f)
            moveTo(15f, 9f)
            lineTo(18.2f, 9f)
            quadTo(19.2f, 9f, 19.7f, 10f)
            lineTo(20.6f, 12.2f)
            quadTo(20.8f, 12.7f, 20.8f, 13.3f)
            lineTo(20.8f, 16.5f)
            lineTo(19.4f, 16.5f)
            moveTo(9.8f, 16.5f)
            lineTo(14.6f, 16.5f)
            circle(7.6f, 17.2f, 2.1f)
            circle(17f, 17.2f, 2.1f)
        }
    }
}

val IconixtoIcons.Bulk.LocalShipping: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.LocalShipping") {
        bulkFill {
            roundedRect(3.2f, 5.2f, 15.2f, 16.8f, 2.6f)
            moveTo(15.2f, 8.8f)
            lineTo(18.4f, 8.8f)
            quadTo(19.5f, 8.8f, 20f, 9.9f)
            lineTo(20.8f, 12.3f)
            lineTo(20.8f, 16.8f)
            lineTo(15.2f, 16.8f)
            close()
        }
        solidFill {
            circle(7.6f, 17.4f, 2.3f)
            circle(17f, 17.4f, 2.3f)
        }
    }
}

val IconixtoIcons.Linear.Inventory2: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Inventory2") {
        linearStroke {
            roundedRect(3.6f, 4.2f, 20.4f, 8.8f, 2f)
            moveTo(5.2f, 8.8f)
            lineTo(5.2f, 17.4f)
            quadTo(5.2f, 19.8f, 7.6f, 19.8f)
            lineTo(16.4f, 19.8f)
            quadTo(18.8f, 19.8f, 18.8f, 17.4f)
            lineTo(18.8f, 8.8f)
            moveTo(9.8f, 13f)
            lineTo(14.2f, 13f)
        }
    }
}

val IconixtoIcons.Bulk.Inventory2: ImageVector by lazy {
    iconixtoVector("Iconixto.Bulk.Inventory2") {
        bulkFill { roundedRect(4.8f, 8.6f, 19.2f, 20.2f, 2.8f) }
        solidFill {
            roundedRect(3.2f, 3.8f, 20.8f, 8.8f, 2.2f)
            roundedRect(9.2f, 12.4f, 14.8f, 14.3f, 0.95f)
        }
    }
}

val IconixtoIcons.Linear.Calculate: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Calculate") {
        linearStroke {
            roundedRect(4.8f, 3.6f, 19.2f, 20.4f, 3.2f)
            roundedRect(7.6f, 6.4f, 16.4f, 10.2f, 1.4f)
        }
        solidFill {
            circle(8.6f, 13.4f, 1f)
            circle(12f, 13.4f, 1f)
            circle(15.4f, 13.4f, 1f)
            circle(8.6f, 16.8f, 1f)
            circle(12f, 16.8f, 1f)
            circle(15.4f, 16.8f, 1f)
        }
    }
}

val IconixtoIcons.Linear.Description: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Description") {
        linearStroke {
            moveTo(7.4f, 3.8f)
            lineTo(13.8f, 3.8f)
            lineTo(18.6f, 8.6f)
            lineTo(18.6f, 17.6f)
            quadTo(18.6f, 20.2f, 16f, 20.2f)
            lineTo(8f, 20.2f)
            quadTo(5.4f, 20.2f, 5.4f, 17.6f)
            lineTo(5.4f, 6.4f)
            quadTo(5.4f, 3.8f, 7.4f, 3.8f)
            close()
            moveTo(13.6f, 3.8f)
            lineTo(13.6f, 8.6f)
            lineTo(18.6f, 8.6f)
            moveTo(8.8f, 13f)
            lineTo(15.2f, 13f)
            moveTo(8.8f, 16.4f)
            lineTo(13.4f, 16.4f)
        }
    }
}

val IconixtoIcons.Linear.ListAlt: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.ListAlt") {
        linearStroke {
            roundedRect(4.2f, 4.2f, 19.8f, 19.8f, 3.4f)
            moveTo(10.6f, 8.8f)
            lineTo(16.4f, 8.8f)
            moveTo(10.6f, 12.2f)
            lineTo(16.4f, 12.2f)
            moveTo(10.6f, 15.6f)
            lineTo(15f, 15.6f)
        }
        solidFill {
            circle(7.8f, 8.8f, 0.95f)
            circle(7.8f, 12.2f, 0.95f)
            circle(7.8f, 15.6f, 0.95f)
        }
    }
}

val IconixtoIcons.Linear.PictureAsPdf: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.PictureAsPdf") {
        linearStroke {
            moveTo(7.2f, 3.8f)
            lineTo(14f, 3.8f)
            lineTo(18.8f, 8.6f)
            lineTo(18.8f, 17.6f)
            quadTo(18.8f, 20.2f, 16.2f, 20.2f)
            lineTo(7.8f, 20.2f)
            quadTo(5.2f, 20.2f, 5.2f, 17.6f)
            lineTo(5.2f, 6.4f)
            quadTo(5.2f, 3.8f, 7.2f, 3.8f)
            close()
            moveTo(13.8f, 3.8f)
            lineTo(13.8f, 8.6f)
            lineTo(18.8f, 8.6f)
            moveTo(8.5f, 16.2f)
            quadTo(11f, 11.2f, 12.5f, 14.5f)
            quadTo(13.8f, 16.5f, 15.5f, 14.2f)
        }
    }
}

val IconixtoIcons.Linear.TableChart: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.TableChart") {
        linearStroke {
            roundedRect(4f, 4.4f, 20f, 19.6f, 3.2f)
            moveTo(4f, 9.6f)
            lineTo(20f, 9.6f)
            moveTo(9.8f, 9.6f)
            lineTo(9.8f, 19.6f)
            moveTo(14.8f, 9.6f)
            lineTo(14.8f, 19.6f)
        }
    }
}

val IconixtoIcons.Linear.TableView: ImageVector get() = IconixtoIcons.Linear.TableChart

val IconixtoIcons.Linear.FileOpen: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FileOpen") {
        linearStroke {
            moveTo(3.8f, 7.2f)
            quadTo(3.8f, 4.8f, 6.2f, 4.8f)
            lineTo(9.8f, 4.8f)
            lineTo(11.6f, 7.2f)
            lineTo(17.8f, 7.2f)
            quadTo(20.2f, 7.2f, 20.2f, 9.6f)
            lineTo(20.2f, 16.8f)
            quadTo(20.2f, 19.2f, 17.8f, 19.2f)
            lineTo(6.2f, 19.2f)
            quadTo(3.8f, 19.2f, 3.8f, 16.8f)
            close()
            moveTo(12f, 11.2f)
            lineTo(15.6f, 11.2f)
            lineTo(15.6f, 14.8f)
            moveTo(15.4f, 11.4f)
            lineTo(11f, 15.8f)
        }
    }
}

val IconixtoIcons.Linear.FileUpload: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.FileUpload") {
        linearStroke {
            moveTo(12f, 15.2f)
            lineTo(12f, 5.2f)
            moveTo(8.4f, 8.6f)
            lineTo(12f, 5f)
            lineTo(15.6f, 8.6f)
            moveTo(4.8f, 15.2f)
            lineTo(4.8f, 17.2f)
            quadTo(4.8f, 19.6f, 7.2f, 19.6f)
            lineTo(16.8f, 19.6f)
            quadTo(19.2f, 19.6f, 19.2f, 17.2f)
            lineTo(19.2f, 15.2f)
        }
    }
}

val IconixtoIcons.Linear.UploadFile: ImageVector get() = IconixtoIcons.Linear.FileUpload

val IconixtoIcons.Linear.Image: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Image") {
        linearStroke {
            roundedRect(4f, 4.4f, 20f, 19.6f, 3.4f)
            circle(9f, 9.4f, 1.5f)
            moveTo(5.2f, 17.2f)
            lineTo(9.4f, 13.2f)
            quadTo(10.6f, 12.2f, 11.8f, 13.2f)
            lineTo(14.2f, 15.4f)
            lineTo(16f, 13.6f)
            quadTo(17f, 12.6f, 18f, 13.6f)
            lineTo(19.6f, 15.4f)
        }
    }
}

val IconixtoIcons.Linear.Badge: ImageVector by lazy {
    iconixtoVector("Iconixto.Linear.Badge") {
        linearStroke {
            roundedRect(3.6f, 6.2f, 20.4f, 18.8f, 3.2f)
            moveTo(9.5f, 6.2f)
            lineTo(9.5f, 4.6f)
            quadTo(9.5f, 3.6f, 10.5f, 3.6f)
            lineTo(13.5f, 3.6f)
            quadTo(14.5f, 3.6f, 14.5f, 4.6f)
            lineTo(14.5f, 6.2f)
            circle(8.6f, 11.4f, 1.6f)
            moveTo(6.6f, 15.6f)
            quadTo(8.6f, 13.8f, 10.6f, 15.6f)
            moveTo(13.2f, 11.2f)
            lineTo(17.4f, 11.2f)
            moveTo(13.2f, 14.6f)
            lineTo(16.4f, 14.6f)
        }
    }
}
