package io.github.benjaminbiber.quitt.feature.picker

import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.data.model.PersonId

/** Eine Zeile im Picker: eine Person aus Quitt oder ein Kontakt, der erst beim Übernehmen zur Person wird. */
sealed interface PickerItem {
    val key: String
    val name: String
    val photoUri: String?
    val phone: String?

    data class Existing(
        val id: PersonId,
        override val name: String,
        override val photoUri: String?,
        override val phone: String?,
    ) : PickerItem {
        override val key: String get() = "person:${id.value}"
    }

    data class Contact(val contact: DeviceContact) : PickerItem {
        override val key: String get() = "contact:${contact.lookupKey}"
        override val name: String get() = contact.name
        override val photoUri: String? get() = contact.photoUri
        override val phone: String? get() = contact.phone
    }
}
