package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.CloudDone
import com.example.ui.icons.CloudUpload
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaBorder
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { preset ->
            val isSelected = currentQty == preset
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    toyaColors.surfaceContainerLowest.copy(alpha = 0.88f)
                },
                animationSpec = tween(150),
                label = "preset_bg_$preset"
            )
            val fgColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(150),
                label = "preset_fg_$preset"
            )
            val strokeColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    borderColor.copy(alpha = 0.85f)
                },
                animationSpec = tween(150),
                label = "preset_border_$preset"
            )
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = bgColor,
                border = BorderStroke(
                    if (isSelected) 1.5.dp else ToyaBorder.thin,
                    strokeColor
                ),
                shadowElevation = ToyaElevation.none,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.pill))
                    .semantics { selected = isSelected }
                    .pressClickEffect(
                        pressedScale = 0.94f,
                        role = Role.RadioButton
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectQty(preset)
                    }
                    .testTag("$tagPrefix$preset")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$preset",
                        style = ToyaNumericTypography.transactionAmount.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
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
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
