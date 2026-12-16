package io.github.benjaminbiber.quitt.feature.remind

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route
import kotlinx.coroutines.launch

/** Seite „Erinnern“. Schuldet die Person nichts (mehr), geht es zurück; [personId] liest das ViewModel. */
@Composable
fun RemindScreen(navigator: QuittNavigator, personId: PersonId, viewModel: RemindViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state == RemindState.Gone) navigator.back()
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    val giroCode = rememberGiroCode((state as? RemindState.Loaded)?.giroCode)
    val share: () -> Unit = {
        if (!sharing) {
            sharing = true
            scope.launch {
                try {
                    viewModel.shareIntent(giroCode)?.let { context.startActivity(Intent.createChooser(it, null)) }
                } finally {
                    sharing = false
                }
            }
        }
    }
    RemindContent(
        state = state,
        tone = viewModel.tone,
        editedText = viewModel.editedText,
        attachGiroCode = viewModel.attachGiroCode,
        giroCode = giroCode,
        actions = RemindActions(
            back = navigator::back,
            selectTone = viewModel::selectTone,
            editText = viewModel::editText,
            resetText = viewModel::resetText,
            setAttached = viewModel::setAttached,
            editPayment = { navigator.open(Route.PaymentDetailsEditor) },
            share = share,
        ),
    )
}

/** Dunkle Quittentinte auf Weiß, in beiden Designs gleich, damit der Code immer scannbar ist. */
@Composable
internal fun rememberGiroCode(content: String?): Bitmap? {
    val ink = MaterialTheme.colorScheme.onPrimary.toArgb()
    return remember(content, ink) { content?.let { QrCode.bitmap(it, ink = ink, paper = Color.White.toArgb()) } }
}
