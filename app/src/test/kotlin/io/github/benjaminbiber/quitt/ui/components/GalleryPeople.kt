package io.github.benjaminbiber.quitt.ui.components

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Instant
import java.time.LocalDate

/** Erfundene Personen für Bilder und Tests. */
internal object GalleryPeople {
    fun person(id: Long, name: String) = Person(
        id = PersonId(id),
        name = name,
        contactLookupKey = null,
        photoUri = null,
        phone = null,
        archived = false,
        createdAt = Instant.EPOCH,
    )

    fun balances(today: LocalDate): List<PersonBalance> = listOf(
        PersonBalance(person(1, "Lena Maurer"), Money.of(96, 40), 4, "Handyvertrag", today.minusDays(1)),
        PersonBalance(person(2, "Jonas Seidl"), Money.of(91, 30), 2, "Netflix", LocalDate.of(2026, 12, 1)),
        PersonBalance(person(3, "Tom Kern"), Money.of(-39, 50), 1, "Konzertkarte", LocalDate.of(2026, 11, 28)),
        PersonBalance(person(4, "Anna Weber"), Money.ZERO, 6, "Pizza", LocalDate.of(2026, 12, 12)),
    )
}
