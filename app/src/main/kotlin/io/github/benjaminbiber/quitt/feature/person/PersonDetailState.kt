package io.github.benjaminbiber.quitt.feature.person

import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import java.time.LocalDate

/** Was die Seite „Person“ zeigt. */
sealed interface PersonDetailState {
    data object Loading : PersonDetailState

    /** Die Person gibt es nicht (mehr): zurück zur vorigen Seite. */
    data object Gone : PersonDetailState

    data class Loaded(
        val person: PersonBalance,
        val standingOrders: List<StandingOrder>,
        val months: List<MonthGroup>,
        val today: LocalDate,
    ) : PersonDetailState {
        val showSettle: Boolean get() = !person.balance.isZero
        val showRemind: Boolean get() = person.balance.isPositive
    }
}
