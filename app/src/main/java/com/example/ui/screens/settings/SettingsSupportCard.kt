package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.Build
import com.example.ui.icons.ContentCopy
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.HelpOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Mail
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.DeveloperSupportFormatter
import com.example.util.SupportCategory

/**
 * Airy Support & Help Card:
 * Grouped circular-badge navigation rows for Pusat Bantuan (soft green) and Hubungi Pengembang
 * (soft azure), followed by tactile copy-email bar, quick-topic pills, and collapsible Mini-FAQ.
 */
@Composable
fun SettingsSupportCard(
    onOpenContactDeveloper: (SupportCategory) -> Unit,
    onCopyDeveloperEmail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenHelpCenter: (() -> Unit)? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    var expandedFaqIndex by remember { mutableIntStateOf(-1) }

    val faqItems = listOf(
        Pair(R.string.settings_support_faq_q1, R.string.settings_support_faq_a1),
        Pair(R.string.settings_support_faq_q2, R.string.settings_support_faq_a2),
        Pair(R.string.settings_support_faq_q3, R.string.settings_support_faq_a3)
    )

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = settingsCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_settings_support")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Pusat Bantuan Row (Soft Green Circular Medallion)
            if (onOpenHelpCenter != null) {
                SettingsMenuRow(
                    title = stringResource(R.string.settings_support_help_banner_title),
                    subtitle = "",
                    icon = IconixtoIcons.Linear.HelpOutline,
                    iconColor = toyaColors.success,
                    iconContainerColor = toyaColors.pastelGreenCard,
                    iconContentColor = toyaColors.success,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenHelpCenter()
                    },
                    modifier = Modifier.testTag("btn_open_help_center")
                )
                SettingsInsetDivider()
            }

            // 2. Hubungi Pengembang Row (Soft Blue Circular Medallion)
            SettingsMenuRow(
                title = stringResource(R.string.settings_contact_developer),
                subtitle = "",
                icon = IconixtoIcons.Linear.Mail,
                iconColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = toyaColors.pastelBlueCard,
                iconContentColor = MaterialTheme.colorScheme.primary,
                onClick = { onOpenContactDeveloper(SupportCategory.BUG) },
                modifier = Modifier.testTag("btn_contact_developer")
            )

            SettingsCardDivider()

            // 3. Tactile Copy-Email Bar, Quick Topic Pills & Mini-FAQ Accordion
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCopyDeveloperEmail(DeveloperSupportFormatter.DEVELOPER_EMAIL)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_copy_support_email")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Mail,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = DeveloperSupportFormatter.DEVELOPER_EMAIL,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.surfaceContainerLowest
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ContentCopy,
                                    contentDescription = stringResource(R.string.settings_support_email_copy_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.contact_dev_copy_tap_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Quick Topic Pills (Bug & Feature)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onOpenContactDeveloper(SupportCategory.BUG) },
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_support_quick_bug")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_support_quick_bug),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = { onOpenContactDeveloper(SupportCategory.FEATURE) },
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.pastelBlueCard,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_support_quick_feature")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_support_quick_feature),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Recessed Accordion Mini-FAQ
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.HelpOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ToyaIconSize.xs)
                            )
                            Text(
                                text = stringResource(R.string.settings_support_faq_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        faqItems.forEachIndexed { index, (questionRes, answerRes) ->
                            val isExpanded = expandedFaqIndex == index
                            val questionColor by animateColorAsState(
                                targetValue = if (isExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(durationMillis = 160),
                                label = "faq_q_color_$index"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                thickness = 0.85.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ToyaRadius.sm))
                                    .clickable(role = Role.Button) {
                                        expandedFaqIndex = if (isExpanded) -1 else index
                                    }
                                    .testTag("support_faq_item_$index")
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 28.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(questionRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = questionColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isExpanded) {
                                            IconixtoIcons.Linear.ExpandLess
                                        } else {
                                            IconixtoIcons.Linear.ExpandMore
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(ToyaIconSize.sm)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                                ) {
                                    Text(
                                        text = stringResource(answerRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
