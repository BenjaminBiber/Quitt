package io.github.benjaminbiber.quitt.feature.entry

import io.github.benjaminbiber.quitt.data.model.PersonId

/** Wer an einer Ausgabe beteiligt ist: ich oder eine der gewählten Personen. */
sealed interface Party {
    data object Me : Party

    data class Other(val id: PersonId) : Party
}
