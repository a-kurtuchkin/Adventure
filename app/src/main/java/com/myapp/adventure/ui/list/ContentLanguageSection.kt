package com.myapp.adventure.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myapp.adventure.R
import com.myapp.adventure.localization.ContentLanguageOption
import com.myapp.adventure.localization.ContentLanguageOptionKind
import com.myapp.adventure.localization.ContentLanguageOptionStatus
import com.myapp.adventure.localization.ContentLanguageOptions
import com.myapp.adventure.localization.ContentLanguageSelection
import com.myapp.adventure.localization.LocalizationLocale
import java.util.Locale

internal object ContentLanguageTestTags {
    const val PICKER = "content_language_picker"
}

@Composable
internal fun ContentLanguageSection(
    options: ContentLanguageOptions,
    isUpdating: Boolean,
    onSelect: (ContentLanguageSelection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = options.options.firstOrNull { it.selection == options.selection }
        ?: options.options.firstOrNull()
        ?: return
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.details_content_language_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Box(modifier = Modifier.padding(top = 4.dp)) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = !isUpdating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ContentLanguageTestTags.PICKER),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = optionTitle(selected, options),
                        textAlign = TextAlign.Start,
                    )
                    optionStatus(selected)?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor(selected),
                        )
                    }
                }
                Text(stringResource(R.string.details_dropdown_symbol))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.options.forEach { option ->
                    val optionEnabled = !isUpdating &&
                        (option.kind != ContentLanguageOptionKind.SAME_AS_APP ||
                            options.sameAsAppAvailable)
                    DropdownMenuItem(
                        enabled = optionEnabled,
                        text = {
                            Column {
                                Text(optionTitle(option, options))
                                optionStatus(option)?.let { status ->
                                    Text(
                                        text = status,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor(option),
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            RadioButton(
                                selected = option.selection == options.selection,
                                onClick = null,
                                enabled = optionEnabled,
                            )
                        },
                        onClick = {
                            expanded = false
                            if (option.selection != options.selection) {
                                onSelect(option.selection)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun optionTitle(
    option: ContentLanguageOption,
    options: ContentLanguageOptions,
): String {
    val displayLocale = LocalLocale.current.platformLocale
    val appLabel = languageLabel(options.appLocale, displayLocale)
    return when (option.kind) {
        ContentLanguageOptionKind.DEFAULT -> defaultOptionTitle(option, options, displayLocale)
        ContentLanguageOptionKind.SAME_AS_APP ->
            stringResource(R.string.details_language_same_as_app_fmt, appLabel)
        ContentLanguageOptionKind.ORIGINAL -> {
            val sourceLabel = options.sourceLocale?.let {
                languageLabel(it, displayLocale)
            }
            if (sourceLabel == null) {
                stringResource(R.string.details_language_original_unknown)
            } else {
                stringResource(R.string.details_language_original_fmt, sourceLabel)
            }
        }
        ContentLanguageOptionKind.CATALOG ->
            languageLabel(option.localeTag, displayLocale)
    }
}

@Composable
private fun defaultOptionTitle(
    option: ContentLanguageOption,
    options: ContentLanguageOptions,
    displayLocale: Locale,
): String {
    val appLabel = languageLabel(options.appLocale, displayLocale)
    val sourceLabel = options.sourceLocale?.let { languageLabel(it, displayLocale) }
    val requestedLabel = when (val global = options.globalSelection) {
        ContentLanguageSelection.SameAsApp, ContentLanguageSelection.Default ->
            stringResource(R.string.details_language_same_as_app_fmt, appLabel)
        ContentLanguageSelection.Original ->
            if (sourceLabel == null) {
                stringResource(R.string.details_language_original_unknown)
            } else {
                stringResource(R.string.details_language_original_fmt, sourceLabel)
            }
        is ContentLanguageSelection.Locale -> languageLabel(global.tag, displayLocale)
    }
    val resolvedLabel = option.localeTag?.let { languageLabel(it, displayLocale) }
    return stringResource(
        R.string.details_language_default_fmt,
        resolvedLabel ?: requestedLabel,
    )
}

@Composable
private fun optionStatus(option: ContentLanguageOption): String? =
    when (option.status) {
        ContentLanguageOptionStatus.INVALID ->
            stringResource(R.string.details_language_invalid)
        ContentLanguageOptionStatus.UNSUPPORTED ->
            stringResource(R.string.details_language_unsupported)
        ContentLanguageOptionStatus.MISSING ->
            stringResource(R.string.details_language_missing)
        ContentLanguageOptionStatus.AVAILABLE,
        ContentLanguageOptionStatus.INCOMPLETE -> stringResource(
            R.string.details_language_progress_fmt,
            option.current,
            option.total,
        )
        ContentLanguageOptionStatus.SOURCE -> null
    }

@Composable
private fun statusColor(option: ContentLanguageOption) =
    when (option.status) {
        ContentLanguageOptionStatus.INVALID,
        ContentLanguageOptionStatus.UNSUPPORTED,
        ContentLanguageOptionStatus.MISSING -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

private fun languageLabel(tag: String?, displayLocale: Locale): String =
    tag?.let { LocalizationLocale.displayName(it, displayLocale) ?: it } ?: ""
