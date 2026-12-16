package io.github.benjaminbiber.quitt.feature.remind

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Eigene Zahlungsdaten bearbeiten; sie bleiben in den Einstellungen auf dem Gerät. */
@HiltViewModel
class PaymentDetailsViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    /** `null`, bis die gespeicherten Daten geladen sind. */
    var form by mutableStateOf<PaymentForm?>(null)
        private set

    var saved by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch { form = PaymentForm.of(settings.settings.first().payment) }
    }

    /** Ändert den neuesten Stand: Automatisches Ausfüllen setzt mehrere Felder, bevor neu gezeichnet wird. */
    fun edit(change: (PaymentForm) -> PaymentForm) {
        form = form?.let(change)
    }

    /** Speichert gültige Angaben und meldet [saved], sonst zeigt das Formular die Fehler. */
    fun save() {
        val current = form ?: return
        val details = current.toDetails()
        if (details == null) {
            form = current.copy(showErrors = true)
            return
        }
        viewModelScope.launch {
            settings.update { it.copy(payment = details) }
            saved = true
        }
    }
}
