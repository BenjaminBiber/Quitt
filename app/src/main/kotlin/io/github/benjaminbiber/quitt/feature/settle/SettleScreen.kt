package io.github.benjaminbiber.quitt.feature.settle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/**
 * Seite „Quitt machen“: Rückzahlung eingeben, danach zurück zur Person oder „Quitt!“. Beides ist dieselbe
 * Route, deshalb führt „Zurück“ von „Quitt!“ nie wieder in die Eingabe. [personId] liest das ViewModel.
 */
@Composable
fun SettleScreen(navigator: QuittNavigator, @Suppress("UNUSED_PARAMETER") personId: PersonId) {
    val viewModel: SettleViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state is SettleState.Closed) navigator.back()
    }
    SettleContent(
        state = state,
        actions = SettleActions(
            back = navigator::back,
            selectPartial = viewModel::selectPartial,
            press = viewModel::press,
            type = viewModel::type,
            toggleMethod = viewModel::toggleMethod,
            selectDate = viewModel::selectDate,
            toggleOther = viewModel::toggleOther,
            typeOther = viewModel::typeOther,
            book = viewModel::book,
        ),
    )
}
