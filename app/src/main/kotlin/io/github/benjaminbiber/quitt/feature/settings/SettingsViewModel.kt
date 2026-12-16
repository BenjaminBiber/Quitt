package io.github.benjaminbiber.quitt.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.lock.AppLockController
import io.github.benjaminbiber.quitt.lock.AuthResult
import io.github.benjaminbiber.quitt.lock.BiometricAuthenticator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val lock: AppLockController,
    private val authenticator: BiometricAuthenticator,
) : ViewModel() {
    private val availability = MutableStateFlow(authenticator.availability())

    /** `null`, bis die Einstellungen geladen sind. */
    val state: StateFlow<SettingsState?> = combine(settings.settings, availability, ::SettingsState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    /** Die Gerätesperre kann sich ändern, während die App im Hintergrund ist. */
    fun refreshAvailability() {
        availability.value = authenticator.availability()
    }

    fun selectTheme(theme: ThemeMode) {
        viewModelScope.launch { settings.update { it.copy(theme = theme) } }
    }

    fun selectNumberPad(numberPad: NumberPad) {
        viewModelScope.launch { settings.update { it.copy(numberPad = numberPad) } }
    }

    /**
     * Schaltet die Sperre nur ein, wenn [authenticate] gelingt: Wer sich nicht anmelden kann, sperrt sich sonst aus.
     * Läuft im Aufrufer, weil die Abfrage an dessen Activity hängt.
     */
    suspend fun enableLock(authenticate: suspend () -> AuthResult): AuthResult {
        val result = authenticate()
        if (result == AuthResult.Success) lock.enable()
        refreshAvailability()
        return result
    }

    fun disableLock() {
        viewModelScope.launch { lock.disable() }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
