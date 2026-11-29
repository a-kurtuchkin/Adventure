package com.myapp.adventure.ui.editor

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myapp.adventure.R
import com.myapp.adventure.data.theme.QuestThemeConfig
import com.myapp.adventure.data.theme.QuestThemePreset
import com.myapp.adventure.data.theme.QuestThemePresets
import com.myapp.adventure.data.theme.ReaderColors
import com.myapp.adventure.data.theme.ReaderTypography
import com.myapp.adventure.data.theme.toContrastSummary
import com.myapp.adventure.ui.AppSection
import com.myapp.adventure.ui.GlobalMenuButton
import com.myapp.adventure.ui.theme.ThemeContrastBadge
import com.myapp.adventure.ui.theme.ThemeContrastDialog
import com.myapp.adventure.utils.FontManager

private enum class ColorToken(@StringRes val labelRes: Int) {
    BACKGROUND(R.string.theme_color_background),
    TEXT(R.string.theme_color_text),
    MUTED(R.string.theme_color_muted),
    ACCENT(R.string.theme_color_accent),
    CHOICE_BACKGROUND(R.string.theme_color_choice_background),
    CHOICE_TEXT(R.string.theme_color_choice_text),
    CHOICE_BORDER(R.string.theme_color_choice_border),
    HUD_BACKGROUND(R.string.theme_color_hud_background),
    HUD_TEXT(R.string.theme_color_hud_text),
    DIVIDER(R.string.theme_color_divider),
    SELECTION(R.string.theme_color_selection),
    WARNING(R.string.theme_color_warning),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeEditorScreen(
    onBack: () -> Unit,
    onPreview: () -> Unit,
    onNavigateGlobal: (AppSection) -> Unit,
    canOpenReader: Boolean,
    modifier: Modifier = Modifier,
    viewModel: ThemeEditorViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var darkTab by rememberSaveable { mutableStateOf(false) }
    var presetMenu by remember { mutableStateOf(false) }
    var fontMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var contrastDialog by remember { mutableStateOf(false) }
    val theme = state.theme
    val contrastSummary = remember(theme) { theme?.toContrastSummary() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ThemeEditorEvent.Saved -> {
                    if (event.preview) onPreview()
                    else Toast.makeText(context, R.string.theme_saved, Toast.LENGTH_SHORT).show()
                }
                ThemeEditorEvent.Deleted ->
                    Toast.makeText(context, R.string.theme_deleted, Toast.LENGTH_SHORT).show()
                is ThemeEditorEvent.Message ->
                    Toast.makeText(context, event.text, Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.theme_editor_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
            )
            GlobalMenuButton(
                current = AppSection.Editor,
                canOpenReader = canOpenReader,
                onNavigate = onNavigateGlobal,
            )
        }

        if (state.isLoading) {
            Text(
                text = stringResource(R.string.theme_loading),
                modifier = Modifier.padding(vertical = 24.dp),
            )
            return@Column
        }
        if (state.error != null || theme == null) {
            Text(
                text = state.error ?: stringResource(R.string.theme_error),
                modifier = Modifier.padding(vertical = 24.dp),
            )
            return@Column
        }

        OutlinedTextField(
            value = theme.displayName,
            onValueChange = { value ->
                viewModel.updateTheme { it.copy(displayName = value) }
            },
            label = { Text(stringResource(R.string.theme_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                OutlinedButton(onClick = { presetMenu = true }) {
                    Text(stringResource(R.string.theme_preset))
                }
                DropdownMenu(
                    expanded = presetMenu,
                    onDismissRequest = { presetMenu = false },
                ) {
                    QuestThemePresets.all.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.name) },
                            onClick = {
                                presetMenu = false
                                viewModel.applyPreset(preset)
                            },
                        )
                    }
                }
            }
            Text(
                text = theme.typography.fontFamilyId,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !darkTab,
                onClick = { darkTab = false },
                label = { Text(stringResource(R.string.theme_light)) },
            )
            FilterChip(
                selected = darkTab,
                onClick = { darkTab = true },
                label = { Text(stringResource(R.string.theme_dark)) },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.theme_contrast_title),
                style = MaterialTheme.typography.bodySmall,
            )
            if (contrastSummary != null) {
                ThemeContrastBadge(
                    summary = contrastSummary,
                    onClick = { contrastDialog = true },
                )
            }
        }

        val colors = if (darkTab) theme.dark else theme.light
        ColorToken.entries.forEach { token ->
            ColorField(
                label = stringResource(token.labelRes),
                value = colors.color(token),
                onColorChange = { color ->
                    viewModel.updateTheme { current ->
                        val updated = colors.color(token, color)
                        if (darkTab) {
                            current.copy(dark = updated)
                        } else {
                            current.copy(light = updated)
                        }
                    }
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.theme_font))
            Box {
                TextButton(onClick = { fontMenu = true }) {
                    Text(theme.typography.fontFamilyId)
                }
                DropdownMenu(
                    expanded = fontMenu,
                    onDismissRequest = { fontMenu = false },
                ) {
                    val fonts = remember(context) {
                        (FontManager.getAvailableFonts(context) + "serif")
                            .distinct()
                            .sorted()
                    }
                    fonts.forEach { font ->
                        DropdownMenuItem(
                            text = { Text(font) },
                            onClick = {
                                fontMenu = false
                                viewModel.updateTheme {
                                    it.copy(
                                        typography = it.typography.copy(
                                            fontFamilyId = font,
                                        )
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(
                R.string.theme_scale_fmt,
                theme.typography.baseScale,
            ),
            style = MaterialTheme.typography.bodySmall,
        )
        Slider(
            value = theme.typography.baseScale,
            onValueChange = { value ->
                viewModel.updateTheme {
                    it.copy(
                        typography = it.typography.copy(baseScale = value),
                    )
                }
            },
            valueRange = 0.8f..1.5f,
            steps = 6,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { viewModel.save(preview = false) },
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.theme_save))
            }
            OutlinedButton(
                onClick = { viewModel.save(preview = true) },
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.theme_preview))
            }
        }
        TextButton(
            onClick = { confirmDelete = true },
            enabled = !state.isSaving,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(
                text = stringResource(R.string.theme_delete),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.theme_delete_title)) },
            text = { Text(stringResource(R.string.theme_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteTheme()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.theme_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    if (contrastDialog && contrastSummary != null && theme != null) {
        ThemeContrastDialog(
            themeName = theme.displayName,
            summary = contrastSummary,
            onDismiss = { contrastDialog = false },
        )
    }
}

@Composable
private fun ColorField(
    label: String,
    value: Long,
    onColorChange: (Long) -> Unit,
) {
    var text by remember(value) { mutableStateOf(value.toHexColor()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = Color(value.toInt()),
                    shape = RoundedCornerShape(6.dp),
                ),
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = text,
            onValueChange = { newValue ->
                text = newValue
                parseHexColor(newValue)?.let(onColorChange)
            },
            singleLine = true,
            label = { Text(stringResource(R.string.theme_color_hex_hint)) },
            modifier = Modifier.weight(1.2f),
        )
    }
}

private fun ReaderColors.color(token: ColorToken): Long = when (token) {
    ColorToken.BACKGROUND -> background
    ColorToken.TEXT -> text
    ColorToken.MUTED -> muted
    ColorToken.ACCENT -> accent
    ColorToken.CHOICE_BACKGROUND -> choiceBackground
    ColorToken.CHOICE_TEXT -> choiceText
    ColorToken.CHOICE_BORDER -> choiceBorder
    ColorToken.HUD_BACKGROUND -> hudBackground
    ColorToken.HUD_TEXT -> hudText
    ColorToken.DIVIDER -> divider
    ColorToken.SELECTION -> selection
    ColorToken.WARNING -> warning
}

private fun ReaderColors.color(token: ColorToken, value: Long): ReaderColors = when (token) {
    ColorToken.BACKGROUND -> copy(background = value)
    ColorToken.TEXT -> copy(text = value)
    ColorToken.MUTED -> copy(muted = value)
    ColorToken.ACCENT -> copy(accent = value)
    ColorToken.CHOICE_BACKGROUND -> copy(choiceBackground = value)
    ColorToken.CHOICE_TEXT -> copy(choiceText = value)
    ColorToken.CHOICE_BORDER -> copy(choiceBorder = value)
    ColorToken.HUD_BACKGROUND -> copy(hudBackground = value)
    ColorToken.HUD_TEXT -> copy(hudText = value)
    ColorToken.DIVIDER -> copy(divider = value)
    ColorToken.SELECTION -> copy(selection = value)
    ColorToken.WARNING -> copy(warning = value)
}

private fun Long.toHexColor(): String = String.format("#%06X", this and 0xFFFFFF)

private fun parseHexColor(value: String): Long? {
    val normalized = value.trim().removePrefix("#")
    if (normalized.length != 6 && normalized.length != 8) return null
    return normalized.toLongOrNull(16)?.let { raw ->
        if (normalized.length == 6) 0xFF000000L or raw else raw
    }
}
