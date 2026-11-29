package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.icons.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.SearchMatcher

/**
 * Membangun [AnnotatedString] dengan sorotan warna tema pada bagian [text] yang cocok dengan [query].
 */
fun buildHighlightedSearchAnnotatedString(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightForeground: Color
): AnnotatedString {
    if (text.isEmpty() || query.isBlank()) {
        return AnnotatedString(text)
    }
    val ranges = SearchMatcher.findHighlightRanges(text, query)
    if (ranges.isEmpty()) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        for (range in ranges) {
            val start = range.first.coerceIn(0, text.length)
            val end = (range.last + 1).coerceIn(start, text.length)
            if (start < end) {
                addStyle(
                    style = SpanStyle(
                        background = highlightBackground,
                        color = highlightForeground,
                        fontWeight = FontWeight.Bold
                    ),
                    start = start,
                    end = end
                )
            }
        }
    }
}

/**
 * Menampilkan teks yang otomatis menyorot bagian kata/angka yang cocok dengan [query].
 */
@Composable
fun HighlightedSearchText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    highlightBackground: Color = MaterialTheme.colorScheme.primaryContainer,
    highlightForeground: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val annotated = remember(text, query, highlightBackground, highlightForeground) {
        buildHighlightedSearchAnnotatedString(
            text = text,
            query = query,
            highlightBackground = highlightBackground,
            highlightForeground = highlightForeground
        )
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow
    )
}

/**
 * Bilah pencarian standar TOYA dengan target sentuh 48dp, aksi IME Search, dan lencana jumlah hasil opsional.
 */
@Composable
fun ToyaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    resultCount: Int? = null
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val leadingIconTint by animateColorAsState(
        targetValue = if (isFocused || query.isNotEmpty()) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "search_leading_icon_tint"
    )
    val badgeBgColor by animateColorAsState(
        targetValue = if ((resultCount ?: 0) > 0) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        animationSpec = tween(durationMillis = 160),
        label = "search_badge_bg"
    )
    val badgeFgColor by animateColorAsState(
        targetValue = if ((resultCount ?: 0) > 0) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        },
        animationSpec = tween(durationMillis = 160),
        label = "search_badge_fg"
    )
    val badgeBorderColor by animateColorAsState(
        targetValue = if ((resultCount ?: 0) > 0) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "search_badge_border"
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        interactionSource = interactionSource,
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = IconixtoIcons.Linear.Search,
                contentDescription = null,
                tint = leadingIconTint,
                modifier = Modifier.size(19.dp)
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    if (resultCount != null) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.chip),
                            color = badgeBgColor,
                            border = BorderStroke(1.dp, badgeBorderColor)
                        ) {
                            Text(
                                text = "$resultCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = badgeFgColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                        modifier = Modifier.sizeIn(
                            minWidth = ToyaSize.touchTarget,
                            minHeight = ToyaSize.touchTarget
                        )
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Clear,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        ),
        singleLine = true,
        shape = RoundedCornerShape(ToyaRadius.pill),
        colors = ToyaFieldDefaults.softOutlinedColors(
            focusedContainerColor = MaterialTheme.toyaColors.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.toyaColors.softInputSurface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
