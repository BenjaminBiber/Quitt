package io.github.benjaminbiber.quitt.ui.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * false, wenn Animationen im System abgeschaltet sind (Entwickleroptionen oder Bedienungshilfen
 * „Animationen entfernen“). Bausteine zeigen dann sofort den Endzustand.
 */
@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}
