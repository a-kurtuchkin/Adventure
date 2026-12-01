package com.myapp.adventure.ui.list

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myapp.adventure.R
import com.myapp.adventure.localization.ContentLanguageOptionStatus
import com.myapp.adventure.localization.LocalizationLocale
import com.myapp.adventure.ui.AppSection
import com.myapp.adventure.ui.GlobalMenuButton
import com.myapp.adventure.ui.theme.AdventureTheme
import java.util.Locale

@Composable
fun AdventureListScreen(
    onNavigateGlobal: (AppSection) -> Unit,
    canOpenReader: Boolean,
    onOpenAdventure: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdventureListViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var enteredScreen by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (enteredScreen) {
            viewModel.refresh()
        } else {
            enteredScreen = true
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.onImportFile(it) } }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AdventureListEvent.ShowToast ->
                    Toast.makeText(
                        context,
                        event.message,
                        if (event.longDuration) Toast.LENGTH_LONG else Toast.LENGTH_SHORT,
                    ).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
            )
            GlobalMenuButton(
                current = AppSection.Library,
                canOpenReader = canOpenReader,
                onNavigate = onNavigateGlobal,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }

        if (state.isLoading && state.items.isEmpty()) {
            Text(
                text = stringResource(R.string.library_loading),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(
                    items = state.items,
                    key = { it.uri.toString() },
                ) { item ->
                    AdventureRow(
                        item = item,
                        onClick = { onOpenAdventure(item.uri) },
                    )
                }
                item(key = "__load__") {
                    LoadNewRow(onClick = {
                        importLauncher.launch(arrayOf("application/json"))
                    })
                }
            }
        }
    }
}

@Composable
private fun AdventureRow(item: AdventureListItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text(
            text = item.displayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (item.adventure.author.isNotBlank()) {
            Text(
                text = stringResource(
                    R.string.library_author_by_fmt,
                    item.adventure.author,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AdventureLanguageBadges(
            item = item,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            text = item.displayDescription,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
internal fun AdventureLanguageBadges(
    item: AdventureListItem,
    modifier: Modifier = Modifier,
) {
    val displayLocale = LocalLocale.current.platformLocale
    val sourceLabel = item.sourceLocale?.let {
        LocalizationLocale.displayName(it, displayLocale)
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LanguageBadge(
            text = item.sourceLocale?.uppercase(Locale.ROOT)
                ?: stringResource(R.string.library_language_unknown),
            description = sourceLabel?.let {
                stringResource(R.string.library_language_source_fmt, it)
            } ?: stringResource(R.string.library_language_unknown),
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        val target = item.contentLanguageTag
        if (target != null && target != item.sourceLocale) {
            val code = target.uppercase(Locale.ROOT)
            val statusText = when (item.catalogStatus) {
                ContentLanguageOptionStatus.AVAILABLE,
                ContentLanguageOptionStatus.INCOMPLETE ->
                    stringResource(
                        R.string.library_language_translation_fmt,
                        code,
                        item.translatedCount,
                        item.totalCount,
                    )
                ContentLanguageOptionStatus.MISSING ->
                    stringResource(
                        R.string.library_language_status_fmt,
                        code,
                        stringResource(R.string.library_language_catalog_missing),
                    )
                ContentLanguageOptionStatus.INVALID ->
                    stringResource(
                        R.string.library_language_status_fmt,
                        code,
                        stringResource(R.string.library_language_catalog_invalid),
                    )
                ContentLanguageOptionStatus.UNSUPPORTED ->
                    stringResource(
                        R.string.library_language_status_fmt,
                        code,
                        stringResource(R.string.library_language_catalog_unsupported),
                    )
                ContentLanguageOptionStatus.SOURCE -> null
            }
            if (statusText != null) {
                val color = when (item.catalogStatus) {
                    ContentLanguageOptionStatus.AVAILABLE ->
                        AdventureTheme.extendedColors.statusSuccess
                    ContentLanguageOptionStatus.INCOMPLETE ->
                        AdventureTheme.extendedColors.statusWarning
                    else -> MaterialTheme.colorScheme.error
                }
                LanguageBadge(
                    text = statusText,
                    description = statusText,
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    content = color,
                )
            }
        }
    }
}

@Composable
private fun LanguageBadge(
    text: String,
    description: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .semantics { contentDescription = description },
        )
    }
}

@Composable
private fun LoadNewRow(onClick: () -> Unit) {
    Text(
        text = stringResource(R.string.item_load_adventure_title),
        style = MaterialTheme.typography.bodyLarge,
        color = AdventureTheme.extendedColors.statusWarning,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
    )
}