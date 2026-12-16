package io.github.benjaminbiber.quitt.contacts

import android.net.Uri

/** Lesender Zugriff auf das Adressbuch. Alles außer [fromPickResult] braucht `READ_CONTACTS`. */
interface ContactsSource {
    fun hasPermission(): Boolean

    /** Alle Kontakte mit Namen, sortiert wie im Adressbuch; ohne Berechtigung leer. */
    suspend fun all(): List<DeviceContact>

    /** Kontakte zu den Lookup-Keys; fehlende kommen nicht vor. Ohne Berechtigung leer. */
    suspend fun byLookupKeys(keys: Collection<String>): Map<String, DeviceContact>

    /** Liest das Ergebnis der Systemauswahl einmalig, auch ohne Berechtigung. */
    suspend fun fromPickResult(uri: Uri): DeviceContact?
}
