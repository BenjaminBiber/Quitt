package io.github.benjaminbiber.quitt.feature.picker

import io.github.benjaminbiber.quitt.contacts.DeviceContact
import io.github.benjaminbiber.quitt.data.model.PersonId

/** Erfundene Personen für Tests und Bilder des Pickers. */
object PickerSamples {
    private val lena = PickerItem.Existing(PersonId(1), "Lena Maurer", null, "0151 2345678")
    private val jonas = PickerItem.Existing(PersonId(2), "Jonas Seidl", null, null)
    private val tom = PickerItem.Existing(PersonId(3), "Tom Kern", null, null)
    private val anna = PickerItem.Contact(DeviceContact("anna", "Anna Vogt", null, "0160 7654321"))
    private val zoe = PickerItem.Contact(DeviceContact("zoe", "Zoë Brückner", null, null))

    val state = PersonPickerUiState(
        recent = listOf(lena, jonas),
        items = listOf(tom, anna, zoe),
        selected = listOf(lena, anna),
    )

    val empty = PersonPickerUiState(items = listOf(tom))
}
