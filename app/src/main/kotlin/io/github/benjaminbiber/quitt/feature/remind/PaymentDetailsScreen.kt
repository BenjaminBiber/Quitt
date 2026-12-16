package io.github.benjaminbiber.quitt.feature.remind

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator

/** Seite „Zahlungsdaten“; nach dem Speichern geht es zurück. */
@Composable
fun PaymentDetailsScreen(navigator: QuittNavigator, viewModel: PaymentDetailsViewModel = hiltViewModel()) {
    LaunchedEffect(viewModel.saved) {
        if (viewModel.saved) navigator.back()
    }
    PaymentDetailsContent(
        form = viewModel.form,
        onEdit = viewModel::edit,
        onSave = viewModel::save,
        onBack = navigator::back,
    )
}
