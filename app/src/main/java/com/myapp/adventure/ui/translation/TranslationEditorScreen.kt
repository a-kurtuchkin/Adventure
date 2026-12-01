package com.myapp.adventure.ui.translation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myapp.adventure.R
import com.myapp.adventure.localization.LocalizationLocale
import com.myapp.adventure.localization.ProcessTextHelper
import com.myapp.adventure.localization.TranslationUnit
import com.myapp.adventure.localization.XliffExporter
import com.myapp.adventure.ui.GlobalMenuButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationEditorScreen(
    onBack: () -> Unit,
    onJumpToScene: (String) -> Unit = {},
    onFreezeConfirmed: () -> Boolean,
    viewModel: TranslationEditorViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val platformLocale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val translateAvailable = remember { ProcessTextHelper.isAvailable(context) }
    var showSourceDialog by rememberSaveable { mutableStateOf(false) }
    var showFreezeDialog by rememberSaveable { mutableStateOf(false) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showLeaveDialog by rememberSaveable { mutableStateOf(false) }
    var showHelpDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguagesSheet by rememberSaveable { mutableStateOf(false) }
    var showReplaceDialog by rememberSaveable { mutableStateOf(false) }
    var pendingJumpSceneId by rememberSaveable { mutableStateOf<String?>(null) }
    var translateUnitId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTranslation by rememberSaveable { mutableStateOf<String?>(null) }
    var twoPane by rememberSaveable { mutableStateOf(false) }
    var tagInput by rememberSaveable { mutableStateOf("") }
    var tagError by rememberSaveable { mutableStateOf(false) }

    val translateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val text = ProcessTextHelper.extractResult(result.resultCode, result.data)
            ?: return@rememberLauncherForActivityResult
        val unit = state.session?.units?.firstOrNull { it.id == translateUnitId }
            ?: return@rememberLauncherForActivityResult
        if (unit.translationText.isNullOrBlank()) {
            viewModel.updateUnitText(text)
        } else if (text != unit.translationText) {
            pendingTranslation = text
            showReplaceDialog = true
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/xliff+xml"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = viewModel.exportXliff(context, uri)
            Toast.makeText(
                context,
                resources.getString(result.messageRes()),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.previewImport(uri)
    }

    fun requestTranslation(unit: TranslationUnit) {
        if (!translateAvailable || unit.sourceText.isNullOrBlank()) return
        translateUnitId = unit.id
        runCatching {
            translateLauncher.launch(ProcessTextHelper.buildIntent(unit.sourceText))
        }
    }

    fun openSourceDialog() {
        tagInput = platformLocale.toLanguageTag()
        tagError = false
        showSourceDialog = true
    }

    fun openAddDialog() {
        tagInput = ""
        tagError = false
        showAddDialog = true
    }

    fun performPendingLeave() {
        val sceneId = pendingJumpSceneId
        pendingJumpSceneId = null
        if (sceneId == null) onBack() else onJumpToScene(sceneId)
    }

    fun requestLeave(sceneId: String? = null) {
        if (state.isUpdating) return
        if (!state.isDirty) {
            if (sceneId == null) onBack() else onJumpToScene(sceneId)
            return
        }
        pendingJumpSceneId = sceneId
        showLeaveDialog = true
    }

    BackHandler {
        requestLeave()
    }

    Scaffold(
        topBar = {
            TranslationEditorTopBar(
                onBack = { requestLeave() },
                exportEnabled = state.session != null && !state.isUpdating,
                importEnabled = state.session != null && !state.isUpdating,
                onLanguages = { showLanguagesSheet = true },
                onExport = {
                    val session = state.session
                    if (session != null) {
                        scope.launch {
                            if (viewModel.flushEdits()) {
                                exportLauncher.launch(XliffExporter.fileName(session))
                            }
                        }
                    }
                },
                onImport = {
                    importLauncher.launch(
                        arrayOf(
                            "application/xliff+xml",
                            "application/xml",
                            "text/xml",
                        ),
                    )
                },
                onHelp = { showHelpDialog = true },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                state.error != null -> TranslationEditorSetup {
                    Text(
                        text = stringResource(R.string.translation_editor_error),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(
                        onClick = viewModel::load,
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text(stringResource(R.string.translation_editor_retry))
                    }
                }
                state.sourceRequired -> TranslationEditorSetup {
                    Text(
                        text = stringResource(R.string.translation_editor_source_required),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = ::openSourceDialog,
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(stringResource(R.string.translation_editor_choose_source))
                    }
                }
                !state.idsFrozen -> TranslationEditorSetup {
                    Text(
                        text = stringResource(R.string.translation_editor_freeze_required),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = { showFreezeDialog = true },
                        enabled = !state.isUpdating,
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(stringResource(R.string.translation_editor_freeze_action))
                    }
                }
                state.targets.isEmpty() || state.selectedTarget == null ->
                    TranslationEditorSetup {
                        Text(
                            text = stringResource(R.string.translation_editor_no_targets),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(
                            onClick = { showLanguagesSheet = true },
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(stringResource(R.string.translation_languages))
                        }
                    }
                state.session != null -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        state.message?.let { message ->
                            Text(
                                text = messageText(message),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                ),
                            )
                        }
                        TranslationUnitBrowser(
                            state = state,
                            isUpdating = state.isUpdating,
                            onQueryChange = viewModel::setQuery,
                            onFilterChange = viewModel::setFilter,
                            onNextUntranslated = viewModel::nextUntranslated,
                            onSelectUnit = viewModel::selectUnit,
                            onRemoveOrphan = viewModel::removeOrphan,
                            onTargetChange = viewModel::updateUnitText,
                            onPrevious = viewModel::previousUnit,
                            onNext = viewModel::nextUnit,
                            onUndo = viewModel::undoUnitText,
                            onJumpToScene = { sceneId -> requestLeave(sceneId) },
                            onTranslate = ::requestTranslation,
                            onHelp = { showHelpDialog = true },
                            translateAvailable = translateAvailable,
                            twoPane = twoPane,
                            onTwoPaneChange = { twoPane = it },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                else -> TranslationEditorSetup {
                    Text(
                        text = stringResource(R.string.translation_editor_no_targets),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }

    if (showLanguagesSheet) {
        ModalBottomSheet(onDismissRequest = { showLanguagesSheet = false }) {
            TranslationLanguagesSheet(
                state = state,
                isUpdating = state.isUpdating,
                onSelectTarget = viewModel::selectTarget,
                onAddLanguage = ::openAddDialog,
                onRemoveLanguage = { showRemoveDialog = true },
                onFreeze = { showFreezeDialog = true },
                onChooseSource = ::openSourceDialog,
                onDismiss = { showLanguagesSheet = false },
            )
        }
    }

    if (showSourceDialog) {
        TagDialog(
            title = stringResource(R.string.translation_editor_source_dialog_title),
            hint = stringResource(R.string.translation_editor_source_hint),
            value = tagInput,
            error = tagError,
            onValueChange = {
                tagInput = it
                tagError = false
            },
            onDismiss = { showSourceDialog = false },
            onConfirm = {
                if (LocalizationLocale.canonicalize(tagInput) == null) {
                    tagError = true
                } else {
                    showSourceDialog = false
                    viewModel.setSource(tagInput)
                }
            },
        )
    }

    if (showFreezeDialog) {
        AlertDialog(
            onDismissRequest = { showFreezeDialog = false },
            title = { Text(stringResource(R.string.translation_editor_freeze_title)) },
            text = { Text(stringResource(R.string.translation_editor_freeze_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFreezeDialog = false
                        if (onFreezeConfirmed()) {
                            viewModel.load()
                        }
                    },
                ) {
                    Text(stringResource(R.string.translation_editor_freeze_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFreezeDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    if (showAddDialog) {
        TagDialog(
            title = stringResource(R.string.translation_editor_add_dialog_title),
            hint = stringResource(R.string.translation_editor_add_hint),
            value = tagInput,
            error = tagError,
            onValueChange = {
                tagInput = it
                tagError = false
            },
            onDismiss = { showAddDialog = false },
            onConfirm = {
                if (LocalizationLocale.canonicalize(tagInput) == null) {
                    tagError = true
                } else {
                    showAddDialog = false
                    viewModel.addTarget(tagInput)
                }
            },
        )
    }

    val selected = state.selectedTarget
    if (showRemoveDialog && selected != null) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = {
                Text(
                    stringResource(
                        R.string.translation_editor_remove_title_fmt,
                        displayLanguage(selected),
                    ),
                )
            },
            text = { Text(stringResource(R.string.translation_editor_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveDialog = false
                        viewModel.removeTarget(selected)
                    },
                ) {
                    Text(stringResource(R.string.translation_editor_remove_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    state.pendingImport?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(R.string.translation_import_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.translation_import_message))
                    Text(
                        text = stringResource(
                            R.string.translation_import_counts_fmt,
                            pending.preview.counts.additions,
                            pending.preview.counts.changes,
                            pending.preview.counts.stale,
                            pending.preview.counts.empty,
                            pending.preview.counts.orphan,
                            pending.preview.counts.unchanged,
                        ),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    state.message?.let { message ->
                        Text(
                            text = messageText(message),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::applyImport,
                    enabled = !state.isUpdating,
                ) {
                    Text(stringResource(R.string.translation_import_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::cancelImport,
                    enabled = !state.isUpdating,
                ) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(stringResource(R.string.translation_help_title)) },
            text = { Text(stringResource(R.string.translation_help_message)) },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = {
                showReplaceDialog = false
                pendingTranslation = null
                translateUnitId = null
            },
            title = { Text(stringResource(R.string.translation_replace_title)) },
            text = { Text(stringResource(R.string.translation_replace_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingTranslation?.let(viewModel::updateUnitText)
                        pendingTranslation = null
                        translateUnitId = null
                        showReplaceDialog = false
                    },
                ) {
                    Text(stringResource(R.string.translation_replace_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showReplaceDialog = false
                        pendingTranslation = null
                        translateUnitId = null
                    },
                ) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = {
                showLeaveDialog = false
                pendingJumpSceneId = null
            },
            title = { Text(stringResource(R.string.translation_back_title)) },
            text = { Text(stringResource(R.string.translation_back_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        scope.launch {
                            if (viewModel.flushEdits()) {
                                performPendingLeave()
                            } else {
                                pendingJumpSceneId = null
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.translation_back_save))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showLeaveDialog = false
                            pendingJumpSceneId = null
                        },
                    ) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                    TextButton(
                        onClick = {
                            showLeaveDialog = false
                            viewModel.discardEdits()
                            performPendingLeave()
                        },
                    ) {
                        Text(stringResource(R.string.translation_back_discard))
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranslationEditorTopBar(
    onBack: () -> Unit,
    exportEnabled: Boolean,
    importEnabled: Boolean,
    onLanguages: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onHelp: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val backDescription = stringResource(R.string.action_back)
    TopAppBar(
        navigationIcon = {
            TextButton(
                onClick = onBack,
                modifier = Modifier.semantics {
                    contentDescription = backDescription
                },
            ) {
                Text("←")
            }
        },
        title = {
            Text(
                text = stringResource(R.string.translation_editor_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            Box {
                TextButton(onClick = { menuExpanded = true }) {
                    Text(stringResource(R.string.editor_actions))
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.translation_languages)) },
                        onClick = {
                            menuExpanded = false
                            onLanguages()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.translation_export)) },
                        enabled = exportEnabled,
                        onClick = {
                            menuExpanded = false
                            onExport()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.translation_import)) },
                        enabled = importEnabled,
                        onClick = {
                            menuExpanded = false
                            onImport()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.translation_help_title)) },
                        onClick = {
                            menuExpanded = false
                            onHelp()
                        },
                    )
                }
            }
            GlobalMenuButton()
        },
    )
}

@Composable
private fun TranslationEditorSetup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        content = content,
    )
}

@Composable
internal fun TranslationLanguagesSheet(
    state: TranslationEditorUiState,
    isUpdating: Boolean,
    onSelectTarget: (String) -> Unit,
    onAddLanguage: () -> Unit,
    onRemoveLanguage: () -> Unit,
    onFreeze: () -> Unit,
    onChooseSource: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.translation_languages),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        val source = state.sourceLocale
        if (source == null) {
            Text(
                text = stringResource(R.string.translation_editor_source_required),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Button(
                onClick = onChooseSource,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.translation_editor_choose_source))
            }
        } else {
            Text(
                text = stringResource(
                    R.string.translation_editor_source_fmt,
                    displayLanguage(source),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (state.idsFrozen) {
                Text(
                    text = stringResource(R.string.translation_editor_frozen),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.translation_editor_freeze_required),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Button(
                    onClick = onFreeze,
                    enabled = !isUpdating,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.translation_editor_freeze_action))
                }
            }

            Text(
                text = stringResource(R.string.translation_editor_target_label),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 20.dp),
            )
            if (state.targets.isEmpty()) {
                Text(
                    text = stringResource(R.string.translation_editor_no_targets),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                TargetSelector(
                    targets = state.targets,
                    selected = state.selectedTarget,
                    enabled = !isUpdating,
                    onSelect = onSelectTarget,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onAddLanguage,
                    enabled = state.idsFrozen && !isUpdating,
                ) {
                    Text(stringResource(R.string.translation_editor_add_language))
                }
                if (state.selectedTarget != null) {
                    TextButton(
                        onClick = onRemoveLanguage,
                        enabled = !isUpdating,
                    ) {
                        Text(stringResource(R.string.translation_editor_remove_language))
                    }
                }
            }
        }

        state.message?.let { message ->
            Text(
                text = messageText(message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.dialog_done))
        }
    }
}

@Composable
private fun TagDialog(
    title: String,
    hint: String,
    value: String,
    error: Boolean,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(hint) },
                    isError = error,
                    singleLine = true,
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.translation_editor_invalid_tag),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}

@Composable
private fun TargetSelector(
    targets: List<String>,
    selected: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (selected == null) {
                        stringResource(R.string.translation_editor_no_targets)
                    } else {
                        displayLanguage(selected)
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.details_dropdown_symbol))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                targets.forEach { target ->
                    DropdownMenuItem(
                        text = { Text(displayLanguage(target)) },
                        onClick = {
                            expanded = false
                            if (target != selected) onSelect(target)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun messageText(message: TranslationEditorMessage): String = when (message) {
    TranslationEditorMessage.INVALID_TAG ->
        stringResource(R.string.translation_editor_invalid_tag)
    TranslationEditorMessage.TARGET_EXISTS ->
        stringResource(R.string.translation_editor_target_exists)
    TranslationEditorMessage.TARGET_EQUALS_SOURCE ->
        stringResource(R.string.translation_editor_target_same_as_source)
    TranslationEditorMessage.FREEZE_REQUIRED ->
        stringResource(R.string.translation_editor_freeze_required)
    TranslationEditorMessage.STORAGE_FAILED ->
        stringResource(R.string.translation_editor_storage_failed)
    TranslationEditorMessage.CATALOG_CONFLICT ->
        stringResource(R.string.translation_catalog_conflict)
    TranslationEditorMessage.IMPORT_FAILED ->
        stringResource(R.string.translation_import_invalid)
}

private fun TranslationExportResult.messageRes(): Int = when (this) {
    TranslationExportResult.WRITTEN -> R.string.translation_export_written
    TranslationExportResult.INVALID_XML -> R.string.translation_export_invalid
    TranslationExportResult.STORAGE_ERROR -> R.string.translation_export_failed
    TranslationExportResult.SAVE_FAILED -> R.string.translation_export_save_failed
}

@Composable
private fun displayLanguage(tag: String): String =
    LocalizationLocale.displayName(tag, LocalLocale.current.platformLocale) ?: tag
