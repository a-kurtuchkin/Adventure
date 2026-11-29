package com.myapp.adventure.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myapp.adventure.R
import com.myapp.adventure.data.theme.ContrastCheck
import com.myapp.adventure.data.theme.ContrastReport
import com.myapp.adventure.data.theme.ContrastRole
import com.myapp.adventure.data.theme.ThemeContrastSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeContrastBadge(
    summary: ThemeContrastSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                stringResource(
                    if (summary.passesAa) {
                        R.string.theme_contrast_badge_pass
                    } else {
                        R.string.theme_contrast_badge_fail
                    }
                )
            )
        },
        modifier = modifier,
    )
}

@Composable
internal fun ThemeContrastDialog(
    themeName: String,
    summary: ThemeContrastSummary,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_contrast_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = themeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (LocalHighContrast.current) {
                    Text(
                        text = stringResource(R.string.theme_contrast_hc_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                ContrastSection(stringResource(R.string.theme_contrast_light), summary.light)
                ContrastSection(stringResource(R.string.theme_contrast_dark), summary.dark)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

@Composable
private fun ContrastSection(label: String, report: ContrastReport) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
    report.checks.forEach { check ->
        ContrastRow(check)
    }
}

@Composable
private fun ContrastRow(check: ContrastCheck) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = roleLabel(check.role),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = stringResource(
                R.string.theme_contrast_ratio_fmt,
                check.ratio,
                stringResource(
                    if (check.passesAa) {
                        R.string.theme_contrast_pass
                    } else {
                        R.string.theme_contrast_fail
                    }
                ),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = if (check.passesAa) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            },
        )
    }
}

@Composable
private fun roleLabel(role: ContrastRole): String = stringResource(
    when (role) {
        ContrastRole.BODY -> R.string.theme_contrast_role_text
        ContrastRole.CHOICE -> R.string.theme_contrast_role_choice
        ContrastRole.HUD -> R.string.theme_contrast_role_hud
        ContrastRole.PRIMARY -> R.string.theme_contrast_role_primary
        ContrastRole.PRIMARY_CONTAINER -> R.string.theme_contrast_role_primary_container
        ContrastRole.SURFACE -> R.string.theme_contrast_role_surface
        ContrastRole.SURFACE_VARIANT -> R.string.theme_contrast_role_surface_variant
        ContrastRole.ERROR -> R.string.theme_contrast_role_error
        ContrastRole.ERROR_CONTAINER -> R.string.theme_contrast_role_error_container
    }
)
