package io.github.benjaminbiber.quitt.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** „Über Quitt“: Version, Quelltext, Lizenzen und das Versprechen ohne Internet. */
@Composable
internal fun AboutSection(version: String, actions: SettingsActions) {
    SectionLabel(stringResource(R.string.settings_about))
    SettingsRow(
        title = stringResource(R.string.settings_about_version),
        detail = version,
        modifier = actions.onVersion?.let { Modifier.clickable(onClick = it) } ?: Modifier,
    )
    LinkRow(title = stringResource(R.string.settings_about_source), onClick = actions.onSource)
    LinkRow(title = stringResource(R.string.settings_about_licenses), onClick = actions.onLicenses)
    Text(
        text = stringResource(R.string.settings_about_offline),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
    )
}
