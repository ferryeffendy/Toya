package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaBorder
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors

/**
 * 1-tap gallon quantity preset row with isolated quantity reading via lambda so
 * tapping presets or steppers does not force parent forms to recompose.
 */
@Composable
fun PosQuickQtyPresetRow(
    currentQtyProvider: () -> Int,
    onSelectQty: (Int) -> Unit,
    presets: List<Int> = listOf(1, 2, 4, 10, 20),
    tagPrefix: String = "preset_qty_",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val currentQty = currentQtyProvider()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.itemGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { preset ->
            val isSelected = currentQty == preset
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = if (isSelected) MaterialTheme.colorScheme.primary else toyaColors.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(
                    ToyaBorder.thin,
                    if (isSelected) MaterialTheme.colorScheme.primary else borderColor
                ),
                shadowElevation = ToyaElevation.none,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectQty(preset)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("$tagPrefix$preset")
            ) {
                androidx.compose.foundation.layout.Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$preset",
                        style = ToyaNumericTypography.transactionAmount.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Convenience overload accepting a direct Int quantity.
 */
@Composable
fun PosQuickQtyPresetRow(
    currentQty: Int,
    onSelectQty: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    PosQuickQtyPresetRow(
        currentQtyProvider = { currentQty },
        onSelectQty = onSelectQty,
        presets = remember { listOf(1, 2, 3, 5, 10) },
        tagPrefix = "pos_qty_preset_",
        modifier = modifier
    )
}

/**
 * Per-transaction sync indicator pill on history cards so cashiers can tell at a glance
 * which receipts are queued locally vs synced online.
 */
@Composable
fun TxSyncStatusBadge(
    isPendingSync: Boolean,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val bgColor = if (isPendingSync) toyaColors.warningContainer else toyaColors.successContainer
    val fgColor = if (isPendingSync) toyaColors.onWarningContainer else toyaColors.onSuccessContainer
    val icon = if (isPendingSync) IconixtoIcons.Linear.CloudUpload else IconixtoIcons.Linear.CloudDone
    val label = stringResource(if (isPendingSync) R.string.tx_sync_badge_pending else R.string.tx_sync_badge_synced)
    val cd = stringResource(if (isPendingSync) R.string.cd_sync_status_pending else R.string.cd_sync_status_synced)

    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = bgColor,
        modifier = modifier.testTag(if (isPendingSync) "tx_badge_sync_pending" else "tx_badge_sync_synced")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = fgColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
