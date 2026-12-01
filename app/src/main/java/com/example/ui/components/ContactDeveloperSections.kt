package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.example.util.DeveloperSupportFormatter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.Build
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.ClipboardNote
import com.example.ui.icons.Close
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.HelpOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Image as IconixtoImage
import com.example.ui.icons.Info
import com.example.ui.icons.PhoneAndroid
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.SupportCategory
import com.example.util.SupportImpact

/**
 * Grid 2x2 kartu kategori dukungan bergaya Soft Organic Air agar tetap lega
 * dan bebas teks terpotong pada layar sempit 360dp dengan skala font 1.3x.
 */
@Composable
internal fun SupportCategoryGrid(
    selectedCategory: SupportCategory,
    onSelectCategory: (SupportCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf(SupportCategory.BUG, SupportCategory.FEATURE),
        listOf(SupportCategory.HELP, SupportCategory.OTHER)
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { category ->
                    SupportCategoryTile(
                        category = category,
                        isSelected = selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportCategoryTile(
    category: SupportCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val icon: ImageVector = when (category) {
        SupportCategory.BUG -> IconixtoIcons.Linear.Build
        SupportCategory.FEATURE -> IconixtoIcons.Linear.AutoAwesome
        SupportCategory.HELP -> IconixtoIcons.Linear.HelpOutline
        SupportCategory.OTHER -> IconixtoIcons.Linear.ClipboardNote
    }
    val accentColor: Color = when (category) {
        SupportCategory.BUG -> MaterialTheme.colorScheme.error
        SupportCategory.FEATURE -> MaterialTheme.colorScheme.primary
        SupportCategory.HELP -> toyaColors.success
        SupportCategory.OTHER -> toyaColors.warning
    }
    val activeBg: Color = when (category) {
        SupportCategory.BUG -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        SupportCategory.FEATURE -> toyaColors.pastelBlueCard
        SupportCategory.HELP -> toyaColors.pastelGreenCard
        SupportCategory.OTHER -> toyaColors.warningContainer.copy(alpha = 0.72f)
    }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) activeBg else toyaColors.surfaceContainerLow,
        animationSpec = tween(durationMillis = 180),
        label = "support_cat_bg_${category.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        animationSpec = tween(durationMillis = 180),
        label = "support_cat_border_${category.name}"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.md),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 76.dp)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
            .testTag("support_cat_${category.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                if (isSelected) {
                    Icon(
                        imageVector = IconixtoIcons.Bulk.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(ToyaIconSize.sm)
                    )
                }
            }
            Text(
                text = stringResource(category.labelRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(category.shortDescRes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Pemilih tingkat dampak operasional khusus kategori Kendala / Bug.
 */
@Composable
internal fun BugImpactSelector(
    selectedImpact: SupportImpact,
    onSelectImpact: (SupportImpact) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.contact_dev_impact_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(ToyaRadius.md),
            color = toyaColors.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SupportImpact.entries.forEach { impact ->
                    val isSelected = selectedImpact == impact
                    val activeContainer = when (impact) {
                        SupportImpact.NORMAL -> MaterialTheme.colorScheme.primary
                        SupportImpact.HIGH -> toyaColors.warning
                        SupportImpact.URGENT -> MaterialTheme.colorScheme.error
                    }
                    val activeContent = when (impact) {
                        SupportImpact.NORMAL -> MaterialTheme.colorScheme.onPrimary
                        SupportImpact.HIGH -> MaterialTheme.colorScheme.onPrimary
                        SupportImpact.URGENT -> MaterialTheme.colorScheme.onError
                    }
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) activeContainer else Color.Transparent,
                        animationSpec = tween(durationMillis = 160),
                        label = "impact_bg_${impact.name}"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 160),
                        label = "impact_fg_${impact.name}"
                    )

                    Surface(
                        onClick = { onSelectImpact(impact) },
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        color = bgColor,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                            .testTag("support_impact_${impact.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(impact.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu lampiran screenshot tanpa izin penyimpanan (Android Photo Picker).
 */
@Composable
internal fun ScreenshotAttachmentCard(
    screenshotUri: Uri?,
    screenshotName: String,
    thumbnail: Bitmap?,
    onPickScreenshot: () -> Unit,
    onRemoveScreenshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (screenshotUri != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_contact_screenshot")
    ) {
        if (screenshotUri == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.pastelBlueCard,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.IconixtoImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_dev_screenshot_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.contact_dev_screenshot_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onPickScreenshot,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = toyaColors.onPastelCard
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_pick_screenshot")
                ) {
                    Text(
                        text = stringResource(R.string.contact_dev_screenshot_pick_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(56.dp)
                ) {
                    if (thumbnail != null) {
                        Image(
                            bitmap = thumbnail.asImageBitmap(),
                            contentDescription = stringResource(R.string.contact_dev_screenshot_preview_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(ToyaRadius.sm))
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.IconixtoImage,
                                contentDescription = stringResource(R.string.contact_dev_screenshot_preview_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.xl)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = screenshotName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.contact_dev_screenshot_attached_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = toyaColors.success,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(
                    onClick = onRemoveScreenshot,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_remove_screenshot")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.contact_dev_screenshot_remove_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ToyaIconSize.sm)
                    )
                }
            }
        }
    }
}

/**
 * Kartu sakelar opt-in Info Aplikasi & Perangkat dilengkapi pratinjau email utuh yang dapat dilipat.
 */
@Composable
internal fun DiagnosticAndPreviewCard(
    includeDiagnostics: Boolean,
    onToggleDiagnostics: (Boolean) -> Unit,
    showEmailPreview: Boolean,
    onToggleEmailPreview: () -> Unit,
    previewSubject: String,
    previewBody: String,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_contact_diagnostics")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_dev_diag_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.contact_dev_diag_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = includeDiagnostics,
                    onCheckedChange = onToggleDiagnostics,
                    modifier = Modifier.testTag("switch_contact_diagnostics")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            TextButton(
                onClick = onToggleEmailPreview,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_toggle_email_preview")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            if (showEmailPreview) {
                                R.string.contact_dev_diag_preview_hide
                            } else {
                                R.string.contact_dev_diag_preview_show
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showEmailPreview) {
                            IconixtoIcons.Linear.ExpandLess
                        } else {
                            IconixtoIcons.Linear.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ToyaIconSize.sm)
                    )
                }
            }

            AnimatedVisibility(
                visible = showEmailPreview,
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = toyaColors.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .testTag("box_email_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.contact_dev_preview_subject_label, previewSubject),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = previewBody,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog cadangan ketika perangkat tidak memiliki aplikasi email terpasang;
 * seluruh format pesan sudah otomatis disalin ke clipboard.
 */
@Composable
internal fun NoEmailAppFallbackDialog(
    subject: String,
    body: String,
    hasScreenshot: Boolean,
    onCopyEmailOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = IconixtoIcons.Linear.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(ToyaIconSize.featured)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.contact_dev_fallback_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.contact_dev_fallback_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasScreenshot) {
                    Text(
                        text = stringResource(R.string.contact_dev_fallback_screenshot_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.toyaColors.warning,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    DeveloperSupportFormatter.launchGmailWeb(context, subject, body)
                    onDismiss()
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_fallback_open_gmail_web")
            ) {
                Text(stringResource(R.string.contact_dev_fallback_browser_btn), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onCopyEmailOnly,
                    modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
                ) {
                    Text(stringResource(R.string.contact_dev_fallback_copy_email_btn))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    )
}
