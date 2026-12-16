package io.github.benjaminbiber.quitt.feature.remind

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import kotlinx.coroutines.launch

/** Holt eine kopierte IBAN ins Feld. Liest die Zwischenablage nur beim Antippen; [onPaste] bekommt den ganzen Text. */
@Composable
internal fun PasteButton(onPaste: (String) -> Unit) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    IconButton(
        onClick = {
            scope.launch {
                val clip = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }
                onPaste(clip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty())
            }
        },
    ) {
        Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.remind_payment_iban_paste))
    }
}
