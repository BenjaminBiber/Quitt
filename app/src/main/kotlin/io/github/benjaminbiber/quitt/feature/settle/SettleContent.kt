package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import io.github.benjaminbiber.quitt.ui.components.PageScaffold

/** Zustandslose Seite „Quitt machen“ samt „Quitt!“, auch für Bilder und Tests. */
@Composable
fun SettleContent(state: SettleState, actions: SettleActions, modifier: Modifier = Modifier) {
    val input = when (state) {
        SettleState.Loading -> null
        is SettleState.Input -> state
        is SettleState.Closed -> state.last
        is SettleState.Settled -> state.last
    }
    var page by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var buttonCenter by remember { mutableStateOf<Offset?>(null) }
    var covered by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize().onGloballyPositioned { page = it }) {
        when {
            input == null -> PageScaffold(title = null, onBack = actions.back) {}
            // Ist die gelbe Fläche ganz da, gibt es die Eingabe nicht mehr, auch nicht für TalkBack.
            !covered -> SettleForm(
                input = input,
                actions = actions,
                onButtonPositioned = { button ->
                    buttonCenter = page?.takeIf { it.isAttached }?.localBoundingBoxOf(button)?.center
                },
            )
        }
        if (state is SettleState.Settled) {
            QuittCelebration(
                names = state.last.settledNames.joinToString(),
                balance = state.last.settledBalance,
                origin = buttonCenter,
                onCovered = { covered = true },
                onDone = actions.back,
            )
        }
    }
}
