package dev.betterdsget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.betterdsget.R
import dev.betterdsget.data.TitleTag
import dev.betterdsget.ui.icons.AppIcons
import dev.betterdsget.ui.theme.LocalExtendedColors

/** Substring match; a case-sensitive tag needs the exact capitalisation. */
fun TitleTag.matches(title: String): Boolean =
    text.isNotBlank() && title.contains(text, ignoreCase = !caseSensitive)

/** The configured tags present in [title], in configuration order. */
fun List<TitleTag>.matching(title: String): List<TitleTag> = filter { it.matches(title) }

/** True when the title carries every selected tag (the quick filter joins tags with AND). */
fun Collection<TitleTag>.allMatch(title: String): Boolean = all { it.matches(title) }

/** Badge colours for a tag: an explicit palette slot or one picked from the text. */
@Composable
fun tagColors(tag: TitleTag): Pair<Color, Color> {
    val palette = tagPalette()
    val index = tag.colorIndex?.takeIf { it in palette.indices }
        ?: tag.text.hashCode().mod(palette.size)
    return palette[index]
}

/** Tonal pairs of the current theme, so badges stay legible in light and dark. */
@Composable
private fun tagPalette(): List<Pair<Color, Color>> = with(MaterialTheme.colorScheme) {
    val extended = LocalExtendedColors.current
    listOf(
        primaryContainer to onPrimaryContainer,
        secondaryContainer to onSecondaryContainer,
        tertiaryContainer to onTertiaryContainer,
        errorContainer to onErrorContainer,
        primaryFixed to onPrimaryFixed,
        secondaryFixed to onSecondaryFixed,
        tertiaryFixed to onTertiaryFixed,
        extended.successContainer to extended.onSuccessContainer,
        extended.warningContainer to extended.onWarningContainer,
    )
}

/** One coloured pill; tapping it calls [onClick] when given. */
@Composable
fun TagBadge(
    tag: TitleTag,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val (container, content) = tagColors(tag)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = CircleShape,
            color = container,
            contentColor = content,
        ) {
            TagLabel(tag.text)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = container,
            contentColor = content,
        ) {
            TagLabel(tag.text)
        }
    }
}

/** Every tag present on a title, wrapped onto as many lines as needed. */
@Composable
fun TagBadges(tags: List<TitleTag>, modifier: Modifier = Modifier) {
    if (tags.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.forEach { TagBadge(it) }
    }
}

@Composable
private fun TagLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** Creates or edits one title tag: text, case sensitivity and badge colour. */
@Composable
fun TitleTagDialog(
    initial: TitleTag?,
    existing: List<TitleTag>,
    onDismiss: () -> Unit,
    onSave: (TitleTag) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var text by remember { mutableStateOf(initial?.text.orEmpty()) }
    var caseSensitive by remember { mutableStateOf(initial?.caseSensitive ?: false) }
    var colorIndex by remember { mutableStateOf(initial?.colorIndex) }
    val trimmed = text.trim()
    val duplicate = trimmed.isNotEmpty() && existing.any { it != initial && it.text == trimmed }
    val palette = tagPalette()
    val autoIndex = trimmed.hashCode().mod(palette.size)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.title_tag_add else R.string.title_tag_edit,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.title_tag_text),
                    placeholder = stringResource(R.string.title_tag_text_hint),
                )
                if (duplicate) {
                    Text(
                        text = stringResource(R.string.title_tag_duplicate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.title_tag_case_sensitive),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.title_tag_case_sensitive_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                }
                Text(
                    text = stringResource(R.string.title_tag_color),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val (autoContainer, autoContent) = palette[autoIndex]
                    FilterChip(
                        selected = colorIndex == null,
                        onClick = { colorIndex = null },
                        label = { Text(stringResource(R.string.title_tag_color_auto)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(autoContainer),
                            )
                        },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = autoContainer,
                            selectedLabelColor = autoContent,
                            selectedLeadingIconColor = autoContent,
                        ),
                    )
                    repeat(palette.size) { index ->
                        val (container, content) = palette[index]
                        val selected = colorIndex == index
                        val description = stringResource(R.string.title_tag_color_number, index + 1)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(container)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { colorIndex = index }
                                .semantics { contentDescription = description },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = content,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.title_tag_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(
                    onClick = { onSave(TitleTag(trimmed, caseSensitive, colorIndex)) },
                    enabled = trimmed.isNotEmpty() && !duplicate,
                ) {
                    Text(stringResource(R.string.settings_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
