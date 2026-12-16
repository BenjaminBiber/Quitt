package io.github.benjaminbiber.quitt.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.PageScaffold

/** Lizenztexte aus `res/raw/licenses.txt`, je Absatz eine Zeile der Liste. */
@Composable
internal fun LicensesPage(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val resources = LocalResources.current
    val paragraphs = remember(resources) {
        licenseParagraphs(resources.openRawResource(R.raw.licenses).bufferedReader().use { it.readText() })
    }
    PageScaffold(title = stringResource(R.string.settings_about_licenses), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(paragraphs) { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Die Texte sind auf 80 Zeichen umbrochen; auf dem Handy bricht der Bildschirm um. */
internal fun licenseParagraphs(text: String): List<String> = text
    .split(Regex("""\r?\n\s*\r?\n"""))
    .map { paragraph -> paragraph.lines().joinToString(" ") { it.trim() }.trim() }
    .filter { it.isNotEmpty() }
