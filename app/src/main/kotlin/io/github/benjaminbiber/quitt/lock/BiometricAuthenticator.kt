package io.github.benjaminbiber.quitt.lock

import androidx.fragment.app.FragmentActivity

/** Anmeldung mit Fingerabdruck, Gesicht oder Geräte-PIN. */
interface BiometricAuthenticator {
    fun availability(): AuthAvailability

    /** Zeigt die Abfrage des Systems. [activity] muss im Vordergrund sein. */
    suspend fun authenticate(activity: FragmentActivity, title: String): AuthResult
}
