package com.myapp.adventure.ui.translation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.myapp.adventure.R
import com.myapp.adventure.localization.CatalogEntryStatus
import com.myapp.adventure.localization.PlaceholderValidator
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.localization.TranslationUnitContext
import com.myapp.adventure.localization.TranslationUnitKind

internal object TranslationUnitTestTags {
    const val REMOVE_ORPHAN = "translation_remove_orphan"
    const val CONFIRM_REMOVE_ORPHAN = "translation_confirm_remove_orphan"
}

@Composable
internal fun TranslationUnitBrowser(
    state: TranslationEditorUiState,
    isUpdating: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (TranslationUnitFilter) -> Unit,
    onNextUntranslated: () -> Unit,
    onSelectUnit: (String) -> Unit,
    onRemoveOrphan: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTargetChange: (String) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onUndo: () -> Unit = {},
    onJumpToScene: (String) -> Unit = {},
    onTranslate: (TranslationUnit) -> Unit = {},
    onHelp: () -> Unit = {},
    translateAvailable: Boolean = true,
    twoPane: Boolean = false,
    onTwoPaneChange: (Boolean) -> Unit = {},
) {
    var pendingRemoveOrphan by remember { mutableStateOf<String?>(null) }
    val session = state.session ?: return
    val selected = state.selectedUnit
    val twoPaneDescription = stringResource(R.string.translation_two_pane_content_desc)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        if (wide && twoPane) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.translation_two_pane),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = twoPane,
                        onCheckedChange = onTwoPaneChange,
                        modifier = Modifier.semantics {
                            contentDescription = twoPaneDescription
                        },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    TranslationSearchResults(
                        state = state,
                        isUpdating = isUpdating,
                        onQueryChange = onQueryChange,
                        onFilterChange = onFilterChange,
                        onNextUntranslated = onNextUntranslated,
                        onSelectUnit = onSelectUnit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 8.dp),
                    )
                    selected?.let { unit ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            TranslationUnitDetail(
                                unit = unit,
                                isUpdating = isUpdating,
                                canUndo = state.canUndo,
                                canRemoveOrphan = !isUpdating &&
                                    unit.status == CatalogEntryStatus.ORPHAN,
                                onTargetChange = onTargetChange,
                                onTranslate = onTranslate,
                                onHelp = onHelp,
                                translateAvailable = translateAvailable,
                                onRemoveOrphan = { pendingRemoveOrphan = unit.id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            )
                            TranslationUnitNavigation(
                                unit = unit,
                                isUpdating = isUpdating,
                                canUndo = state.canUndo,
                                onPrevious = onPrevious,
                                onNext = onNext,
                                onUndo = onUndo,
                                onJumpToScene = onJumpToScene,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (wide) {
                    item(key = "two-pane") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.translation_two_pane),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = twoPane,
                                onCheckedChange = onTwoPaneChange,
                                modifier = Modifier.semantics {
                                    contentDescription = twoPaneDescription
                                },
                            )
                        }
                    }
                }

                selected?.let { unit ->
                    item(key = "detail") {
                        TranslationUnitDetail(
                            unit = unit,
                            isUpdating = isUpdating,
                            canUndo = state.canUndo,
                            canRemoveOrphan = !isUpdating &&
                                unit.status == CatalogEntryStatus.ORPHAN,
                            onTargetChange = onTargetChange,
                            onTranslate = onTranslate,
                            onHelp = onHelp,
                            translateAvailable = translateAvailable,
                            onRemoveOrphan = { pendingRemoveOrphan = unit.id },
                            modifier = Modifier.fillMaxWidth(),
                            enableInternalScroll = false,
                        )
                    }
                    item(key = "navigation") {
                        TranslationUnitNavigation(
                            unit = unit,
                            isUpdating = isUpdating,
                            canUndo = state.canUndo,
                            onPrevious = onPrevious,
                            onNext = onNext,
                            onUndo = onUndo,
                            onJumpToScene = onJumpToScene,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "search") {
                    TranslationSearchControls(
                        state = state,
                        onQueryChange = onQueryChange,
                        onFilterChange = onFilterChange,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                item(key = "progress") {
                    TranslationSearchProgress(
                        state = state,
                        isUpdating = isUpdating,
                        onNextUntranslated = onNextUntranslated,
                    )
                }

                if (state.visibleUnits.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.translation_units_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    items(state.visibleUnits, key = { it.id }) { unit ->
                        TranslationUnitRow(
                            unit = unit,
                            selected = unit.id == selected?.id,
                            onClick = { onSelectUnit(unit.id) },
                        )
                    }
                }
            }
        }
    }


    pendingRemoveOrphan?.let { unitId ->
        AlertDialog(
            onDismissRequest = { pendingRemoveOrphan = null },
            title = { Text(stringResource(R.string.translation_orphan_remove_title)) },
            text = { Text(stringResource(R.string.translation_orphan_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoveOrphan = null
                        onRemoveOrphan(unitId)
                    },
                    modifier = Modifier.testTag(TranslationUnitTestTags.CONFIRM_REMOVE_ORPHAN),
                ) {
                    Text(stringResource(R.string.translation_orphan_remove_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveOrphan = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }
}

@Composable
private fun TranslationSearchResults(
    state: TranslationEditorUiState,
    isUpdating: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (TranslationUnitFilter) -> Unit,
    onNextUntranslated: () -> Unit,
    onSelectUnit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        TranslationSearchControls(
            state = state,
            onQueryChange = onQueryChange,
            onFilterChange = onFilterChange,
        )
        TranslationSearchProgress(
            state = state,
            isUpdating = isUpdating,
            onNextUntranslated = onNextUntranslated,
            modifier = Modifier.padding(top = 8.dp),
        )
        TranslationUnitList(
            units = state.visibleUnits,
            selectedId = state.selectedUnit?.id,
            onSelect = onSelectUnit,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TranslationSearchControls(
    state: TranslationEditorUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (TranslationUnitFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterExpanded by remember { mutableStateOf(false) }
    val searchDescription = stringResource(R.string.translation_search_content_desc)
    val filterDescription = stringResource(
        R.string.translation_filter_content_desc_fmt,
        filterLabel(state.filter),
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.translation_search_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = searchDescription },
        )
        OutlinedButton(
            onClick = { filterExpanded = true },
            modifier = Modifier
                .padding(start = 8.dp)
                .semantics { contentDescription = filterDescription },
        ) {
            Text(filterLabel(state.filter))
        }
        DropdownMenu(
            expanded = filterExpanded,
            onDismissRequest = { filterExpanded = false },
        ) {
            TranslationUnitFilter.entries.forEach { filter ->
                DropdownMenuItem(
                    text = { Text(filterLabel(filter)) },
                    onClick = {
                        filterExpanded = false
                        onFilterChange(filter)
                    },
                )
            }
        }
    }
}

@Composable
private fun TranslationSearchProgress(
    state: TranslationEditorUiState,
    isUpdating: Boolean,
    onNextUntranslated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val session = state.session ?: return
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.translation_editor_progress_fmt,
                session.progress.current,
                session.progress.total,
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onNextUntranslated,
            enabled = !isUpdating &&
                session.units.any {
                    it.status == CatalogEntryStatus.MISSING ||
                        it.status == CatalogEntryStatus.EMPTY
                },
        ) {
            Text(stringResource(R.string.translation_next_untranslated))
        }
    }
}

@Composable
private fun TranslationUnitList(
    units: List<TranslationUnit>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (units.isEmpty()) {
        Text(
            text = stringResource(R.string.translation_units_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 24.dp),
        )
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(units, key = { it.id }) { unit ->
                TranslationUnitRow(
                    unit = unit,
                    selected = unit.id == selectedId,
                    onClick = { onSelect(unit.id) },
                )
            }
        }
    }
}

@Composable
private fun TranslationUnitRow(
    unit: TranslationUnit,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Button,
            ),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = unit.sourceText ?: unit.id,
                maxLines = 2,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusLabel(unit.status),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (unit.isSourceIdentical) {
                    Text(
                        text = stringResource(R.string.translation_detail_source_identical),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TranslationUnitDetail(
    unit: TranslationUnit,
    isUpdating: Boolean,
    canUndo: Boolean,
    canRemoveOrphan: Boolean,
    onTargetChange: (String) -> Unit,
    onTranslate: (TranslationUnit) -> Unit,
    onHelp: () -> Unit,
    translateAvailable: Boolean,
    onRemoveOrphan: () -> Unit,
    modifier: Modifier = Modifier,
    enableInternalScroll: Boolean = true,
) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    fun copyToClipboard(text: String) {
        clipboard?.setPrimaryClip(ClipData.newPlainText(unit.id, text))
    }
    val targetText = unit.translationText.orEmpty()
    val editable = unit.status != CatalogEntryStatus.ORPHAN
    val placeholders = PlaceholderValidator.validate(
        unit.sourceText.orEmpty(),
        targetText,
    )
    val emptyError = editable && targetText.isBlank()
    val placeholderError = editable && targetText.isNotBlank() && !placeholders.isValid
    val placeholderNames = (placeholders.missing.keys + placeholders.extra.keys)
        .sorted()
        .joinToString()
    val copySourceDescription = stringResource(R.string.translation_copy_source)
    val copyTranslationDescription = stringResource(R.string.translation_copy_translation)
    val targetDescription = stringResource(R.string.translation_detail_translation)
    val helpDescription = stringResource(R.string.translation_help_title)
    val baseModifier = modifier
        .fillMaxWidth()
        .background(
            MaterialTheme.colorScheme.surfaceVariant,
            RoundedCornerShape(8.dp),
        )
    Column(
        modifier = if (enableInternalScroll) {
            baseModifier.verticalScroll(rememberScrollState()).padding(12.dp)
        } else {
            baseModifier.padding(12.dp)
        },
    ) {
        contextLabel(unit.context)?.let { context ->
            Text(
                text = context,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.translation_detail_source),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    copyToClipboard(unit.sourceText.orEmpty())
                },
                modifier = Modifier.semantics {
                    contentDescription = copySourceDescription
                },
            ) {
                Text(stringResource(R.string.translation_copy))
            }
        }
        Text(
            text = unit.sourceText.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.translation_detail_translation),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    copyToClipboard(targetText)
                },
                modifier = Modifier.semantics {
                    contentDescription = copyTranslationDescription
                },
            ) {
                Text(stringResource(R.string.translation_copy))
            }
        }
        OutlinedTextField(
            value = targetText,
            onValueChange = onTargetChange,
            readOnly = !editable || isUpdating,
            isError = emptyError || placeholderError,
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = targetDescription },
        )
        if (emptyError) {
            Text(
                text = stringResource(R.string.translation_validation_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (placeholderError) {
            Text(
                text = stringResource(
                    R.string.translation_placeholder_mismatch,
                    placeholderNames,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            OutlinedButton(
                onClick = { onTranslate(unit) },
                enabled = translateAvailable && !isUpdating && editable &&
                    unit.sourceText.orEmpty().isNotBlank(),
            ) {
                Text(stringResource(R.string.translation_translate))
            }
            TextButton(
                onClick = onHelp,
                modifier = Modifier.semantics {
                    contentDescription = helpDescription
                },
            ) {
                Text(stringResource(R.string.translation_help_button))
            }
        }
        if (!translateAvailable) {
            Text(
                text = stringResource(R.string.translation_translate_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.translation_fallback_preview),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = targetText.ifBlank { unit.sourceText.orEmpty() },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (unit.isSourceIdentical) {
            Text(
                text = stringResource(R.string.translation_detail_source_identical),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusLabel(unit.status),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (canRemoveOrphan) {
                TextButton(
                    onClick = onRemoveOrphan,
                    modifier = Modifier.testTag(TranslationUnitTestTags.REMOVE_ORPHAN),
                ) {
                    Text(stringResource(R.string.translation_orphan_remove_action))
                }
            }
        }
    }
}

@Composable
private fun TranslationUnitNavigation(
    unit: TranslationUnit,
    isUpdating: Boolean,
    canUndo: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onUndo: () -> Unit,
    onJumpToScene: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetSceneId = unit.context.sceneId ?: unit.context.deathSceneId
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onPrevious, enabled = !isUpdating) {
            Text(stringResource(R.string.translation_previous))
        }
        TextButton(onClick = onNext, enabled = !isUpdating) {
            Text(stringResource(R.string.translation_next))
        }
        TextButton(onClick = onUndo, enabled = !isUpdating && canUndo) {
            Text(stringResource(R.string.translation_undo))
        }
        if (targetSceneId != null) {
            TextButton(
                onClick = { onJumpToScene(targetSceneId) },
                enabled = !isUpdating,
            ) {
                Text(stringResource(R.string.translation_jump_to_scene))
            }
        }
    }
}

@Composable
private fun contextLabel(context: TranslationUnitContext): String? = when (context.kind) {
    TranslationUnitKind.CHAPTER ->
        context.chapterTitle?.let {
            stringResource(R.string.translation_context_chapter_fmt, it)
        }
    TranslationUnitKind.SCENE ->
        context.sceneId?.let {
            stringResource(R.string.translation_context_scene_fmt, it)
        }
    TranslationUnitKind.CHOICE ->
        context.choiceId?.let {
            stringResource(R.string.translation_context_choice_fmt, it)
        }
    TranslationUnitKind.DEATH ->
        context.deathSceneId?.let {
            stringResource(R.string.translation_context_death_fmt, it)
        }
    TranslationUnitKind.TAG ->
        context.tagName?.let {
            stringResource(R.string.translation_context_tag_fmt, it)
        }
    TranslationUnitKind.ADVENTURE,
    TranslationUnitKind.ORPHAN -> null
}

@Composable
private fun filterLabel(filter: TranslationUnitFilter): String = when (filter) {
    TranslationUnitFilter.ALL -> stringResource(R.string.translation_filter_all)
    TranslationUnitFilter.UNTRANSLATED ->
        stringResource(R.string.translation_filter_untranslated)
    TranslationUnitFilter.STALE -> stringResource(R.string.translation_filter_stale)
    TranslationUnitFilter.UNVERIFIED ->
        stringResource(R.string.translation_filter_unverified)
    TranslationUnitFilter.ORPHAN -> stringResource(R.string.translation_filter_orphan)
    TranslationUnitFilter.INVALID -> stringResource(R.string.translation_filter_invalid)
}

@Composable
private fun statusLabel(status: CatalogEntryStatus): String = when (status) {
    CatalogEntryStatus.CURRENT -> stringResource(R.string.translation_status_current)
    CatalogEntryStatus.EMPTY -> stringResource(R.string.translation_status_empty)
    CatalogEntryStatus.INVALID -> stringResource(R.string.translation_status_invalid)
    CatalogEntryStatus.MISSING -> stringResource(R.string.translation_status_missing)
    CatalogEntryStatus.ORPHAN -> stringResource(R.string.translation_status_orphan)
    CatalogEntryStatus.STALE -> stringResource(R.string.translation_status_stale)
    CatalogEntryStatus.UNVERIFIED -> stringResource(R.string.translation_status_unverified)
}
