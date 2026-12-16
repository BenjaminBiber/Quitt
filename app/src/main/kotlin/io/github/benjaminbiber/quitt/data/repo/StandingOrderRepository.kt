package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface StandingOrderRepository {
    fun observeAll(): Flow<List<StandingOrder>>

    fun observeForPerson(id: PersonId): Flow<List<StandingOrder>>

    suspend fun get(id: StandingOrderId): StandingOrder?

    suspend fun add(order: NewStandingOrder): StandingOrderId

    /**
     * Ändert Person, Betrag, Titel, Kategorie, Wiederholung und Modus. Schon gebuchte Termine bleiben,
     * Pause und Wassermarke ebenso: dafür gibt es [pause], [resume], [book] und [skip].
     */
    suspend fun update(order: StandingOrder)

    /** Die schon gebuchten Buchungen bleiben stehen. */
    suspend fun delete(id: StandingOrderId)

    suspend fun pause(id: StandingOrderId)

    /** processedUntil = gestern (nie zurück): Termine aus der Pause verfallen. */
    suspend fun resume(id: StandingOrderId, today: LocalDate)

    /** Buchung anlegen und processedUntil setzen, in einer Transaktion. null = Termin war schon erledigt. */
    suspend fun book(id: StandingOrderId, occurrence: LocalDate): EntryId?

    /** Setzt processedUntil auf [occurrence], nie zurück. */
    suspend fun skip(id: StandingOrderId, occurrence: LocalDate)
}
