package io.github.benjaminbiber.quitt.feature.settings

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.benjaminbiber.quitt.demo.DemoDataLoader
import kotlinx.coroutines.launch

private const val TAPS = 5

/** Zählt das Antippen der Version und lädt beim fünften Mal die Beispieldaten; ohne [loader] `null`. */
@Composable
internal fun rememberDemoDataTrigger(loader: DemoDataLoader?): (() -> Unit)? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var taps by remember { mutableIntStateOf(0) }
    if (loader == null) return null
    return {
        taps++
        if (taps == TAPS) {
            taps = 0
            scope.launch { Toast.makeText(context, loader.load(), Toast.LENGTH_SHORT).show() }
        }
    }
}
