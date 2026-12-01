package com.example.ui.screens.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.Check
import com.example.ui.icons.ExpandLess
import com.example.ui.icons.ExpandMore
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Verified
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.HelpChecklistSummary
import com.example.viewmodel.ToyaScreen

@Composable
fun HelpOnboardingChecklistCard(
    isKaryawan: Boolean,
    summary: HelpChecklistSummary,
    onToggleStep: (String) -> Unit,
    onOpenTargetScreen: (ToyaScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember(summary.isAllCompleted) {
        mutableStateOf(!summary.isAllCompleted)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "help_checklist_progress"
    )

    val badgeContainerColor = if (summary.isAllCompleted) {
        toyaColors.successContainer
    } else {
        toyaColors.pastelBlueCard
    }
    val badgeContentColor = if (summary.isAllCompleted) {
        toyaColors.onSuccessContainer
    } else {
        MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("help_onboarding_checklist_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.sm))
                    .clickable(role = Role.Button) { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp)
                    .testTag("btn_toggle_checklist_collapse")
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isKaryawan) R.string.help_checklist_title_staff else R.string.help_checklist_title_owner
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = badgeContainerColor
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                if (summary.isAllCompleted) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Verified,
                                        contentDescription = null,
                                        tint = badgeContentColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (summary.isAllCompleted) {
                                        stringResource(R.string.help_checklist_ready_badge)
                                    } else {
                                        stringResource(
                                            R.string.help_checklist_progress_fmt,
                                            summary.completedCount,
                                            summary.totalCount
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeContentColor
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isExpanded) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                    contentDescription = stringResource(R.string.help_checklist_collapse_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ToyaIconSize.md)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (summary.isAllCompleted) toyaColors.success else MaterialTheme.colorScheme.primary,
                trackColor = toyaColors.surfaceContainerLow,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill))
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    summary.items.forEach { item ->
                        val stepTitle = stringResource(item.spec.titleRes)
                        val rowBg by animateColorAsState(
                            targetValue = if (item.isDone) {
                                toyaColors.surfaceContainerLow.copy(alpha = 0.72f)
                            } else {
                                toyaColors.pastelBlueCard.copy(alpha = 0.35f)
                            },
                            animationSpec = tween(180),
                            label = "checklist_row_bg_${item.spec.id}"
                        )
                        val rowBorderColor = if (item.isDone) {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                            color = rowBg,
                            border = BorderStroke(1.dp, rowBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("help_checklist_item_${item.spec.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(ToyaSize.touchTarget)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Checkbox) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleStep(item.spec.id)
                                        }
                                        .testTag("btn_toggle_step_${item.spec.id}")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (item.isDone) toyaColors.success else toyaColors.surfaceContainerLowest,
                                        border = BorderStroke(
                                            1.5.dp,
                                            if (item.isDone) toyaColors.success else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        if (item.isDone) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.Check,
                                                    contentDescription = stringResource(R.string.help_checklist_toggle_cd, stepTitle),
                                                    tint = toyaColors.onHero,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stepTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.isDone) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.isAutoCompleted) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.pill),
                                                color = toyaColors.successContainer
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.help_checklist_auto_tag),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = toyaColors.onSuccessContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                val target = item.spec.targetScreen
                                if (target != null && !item.isDone) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = { onOpenTargetScreen(target) },
                                        shape = RoundedCornerShape(ToyaRadius.pill),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = ToyaSize.touchTarget)
                                            .testTag("btn_checklist_go_${item.spec.id}")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.help_checklist_action_open),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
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
}
