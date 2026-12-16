package io.github.benjaminbiber.quitt.lock

sealed interface AuthResult {
    data object Success : AuthResult

    /** Vom Nutzer oder vom System abgebrochen, keine Meldung nötig. */
    data object Cancelled : AuthResult

    /** [message] kommt fertig übersetzt vom System. */
    data class Failed(val message: String) : AuthResult
}
