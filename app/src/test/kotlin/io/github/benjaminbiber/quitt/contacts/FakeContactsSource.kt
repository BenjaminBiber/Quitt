package io.github.benjaminbiber.quitt.contacts

import android.net.Uri

/** Adressbuch zum Anfassen: [contacts] veränderbar, [permission] an- und abschaltbar. */
class FakeContactsSource(
    var contacts: List<DeviceContact> = emptyList(),
    var permission: Boolean = true,
    var picked: DeviceContact? = null,
) : ContactsSource {
    override fun hasPermission(): Boolean = permission

    override suspend fun all(): List<DeviceContact> = if (permission) contacts else emptyList()

    override suspend fun byLookupKeys(keys: Collection<String>): Map<String, DeviceContact> =
        all().filter { it.lookupKey in keys }.associateBy { it.lookupKey }

    override suspend fun fromPickResult(uri: Uri): DeviceContact? = picked
}
