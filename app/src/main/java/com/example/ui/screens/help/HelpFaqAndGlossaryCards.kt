package com.example.ui.screens.help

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.ArrowForwardIos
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
import com.example.util.HelpFaqItem
import com.example.util.HelpGlossaryItem

@Composable
fun HelpGlossaryInlineGrid(
    items: List<HelpGlossaryItem>,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Card(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("help_glossary_item_${item.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        color = toyaColors.pastelBlueCard,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(item.termRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.surfaceContainerLow
                            ) {
                                Text(
                                    text = stringResource(item.tagRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(item.descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HelpFaqAccordionCard(
    faqs: List<HelpFaqItem>,
    expandedFaqId: String?,
    onToggleFaq: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("help_faq_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            faqs.forEachIndexed { index, faq ->
                val isExpanded = faq.id == expandedFaqId
                val questionColor by animateColorAsState(
                    targetValue = if (isExpanded) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = tween(160),
                    label = "help_faq_q_${faq.id}"
                )

                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .clickable(role = Role.Button) { onToggleFaq(faq.id) }
                        .testTag("help_faq_item_${faq.id}")
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(faq.questionRes),
                            style = MaterialTheme.typography.bodyMedium,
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
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.sm),
                            color = toyaColors.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Text(
                                text = stringResource(faq.answerRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpSupportFooterCard(
    onContactDeveloperClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.pastelBlueCard,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("help_support_footer_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.help_footer_need_more_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onContactDeveloperClick,
                shape = RoundedCornerShape(ToyaRadius.pill),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_help_contact_developer")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Mail,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.help_footer_contact_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
