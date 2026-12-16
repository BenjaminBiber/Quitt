package io.github.benjaminbiber.quitt.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import kotlinx.coroutines.launch

/**
 * Zeigt entweder [content] oder den Sperrbildschirm. Gesperrt wird [content] gar nicht komponiert: Es gibt dann
 * nichts, was TalkBack, ein Screenshot oder ein Dialog verraten könnte. Scrollstände und Eingaben bleiben erhalten.
 *
 * Die Abfrage erscheint je Sperre einmal von selbst, nach einem Abbruch nur noch über „Entsperren“.
 */
@Composable
fun AppLockGate(
    locked: Boolean,
    authenticate: suspend () -> AuthResult,
    onUnlocked: () -> Unit,
    onNotUnlocked: () -> Unit,
    content: @Composable () -> Unit,
) {
    val stateHolder = rememberSaveableStateHolder()
    if (locked) {
        LockedContent(authenticate, onUnlocked, onNotUnlocked)
    } else {
        stateHolder.SaveableStateProvider("app", content)
    }
}

@Composable
private fun LockedContent(authenticate: suspend () -> AuthResult, onUnlocked: () -> Unit, onNotUnlocked: () -> Unit) {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var asked by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf(false) }

    suspend fun ask() {
        if (asking) return
        asking = true
        try {
            // Vor ON_RESUME verwirft das System die Abfrage ohne Antwort.
            lifecycle.withResumed { }
            val result = authenticate()
            asked = true
            error = (result as? AuthResult.Failed)?.message
            if (result == AuthResult.Success) onUnlocked() else onNotUnlocked()
        } finally {
            asking = false
        }
    }

    LaunchedEffect(Unit) { if (!asked) ask() }
    LockScreen(error = error, onUnlock = { scope.launch { ask() } })
}
