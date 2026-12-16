package io.github.benjaminbiber.quitt.lock

import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/**
 * Entscheidet, wann die App gesperrt ist (FR-51). Lebt so lange wie der Prozess: Ein Kaltstart ist immer
 * gesperrt, das Drehen des Bildschirms nicht. Ob die Sperre überhaupt gilt, steht in `Settings.appLock`.
 */
@Singleton
class AppLockController @Inject constructor(
    private val time: ElapsedTime,
    private val settings: SettingsRepository,
    private val authenticator: BiometricAuthenticator,
) {
    private val _state = MutableStateFlow(LockState.Locked)
    val state: StateFlow<LockState> = _state.asStateFlow()

    private val _deviceLockMissing = MutableStateFlow(false)

    /** Die Sperre wurde abgeschaltet, weil das Gerät keine mehr hat; bis [noticeSeen] zu melden. */
    val deviceLockMissing: StateFlow<Boolean> = _deviceLockMissing.asStateFlow()

    private var backgroundSince: Long? = null

    fun onBackground() {
        backgroundSince = time.millis()
    }

    /** Kurze Ausflüge (Kontakt oder Datei wählen, Teilen) sperren nicht. */
    fun onForeground() {
        val since = backgroundSince ?: return
        backgroundSince = null
        if (time.millis() - since > GRACE_MILLIS) _state.value = LockState.Locked
    }

    /** Nur nach einer erfolgreichen Anmeldung aufrufen. */
    fun unlock() {
        _state.value = LockState.Unlocked
    }

    /** Wer gerade erfolgreich angemeldet ist, schaltet die Sperre ein, ohne sich gleich auszusperren. */
    suspend fun enable() {
        unlock()
        settings.update { it.copy(appLock = true) }
    }

    suspend fun disable() = settings.update { it.copy(appLock = false) }

    /** Ohne Gerätesperre käme niemand mehr in die App: dann die App-Sperre abschalten und es melden. */
    suspend fun releaseIfDeviceLockMissing() {
        if (authenticator.availability() != AuthAvailability.NoDeviceLock) return
        if (!settings.settings.first().appLock) return
        disable()
        _deviceLockMissing.value = true
    }

    fun noticeSeen() {
        _deviceLockMissing.value = false
    }

    companion object {
        const val GRACE_MILLIS = 60_000L
    }
}
