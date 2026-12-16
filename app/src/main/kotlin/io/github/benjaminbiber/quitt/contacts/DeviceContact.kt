package io.github.benjaminbiber.quitt.contacts

/** Kontakt aus dem Adressbuch des Geräts. */
data class DeviceContact(val lookupKey: String, val name: String, val photoUri: String?, val phone: String?)
