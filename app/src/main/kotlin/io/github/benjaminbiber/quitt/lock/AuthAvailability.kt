package io.github.benjaminbiber.quitt.lock

enum class AuthAvailability {
    Available,

    /** Das Gerät hat weder PIN noch Muster noch Passwort. */
    NoDeviceLock,

    /** Es gibt eine Gerätesperre, sie lässt sich gerade nur nicht abfragen. */
    TemporarilyUnavailable,
}
