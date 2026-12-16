package io.github.benjaminbiber.quitt.data.repo

import androidx.room.withTransaction
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.db.EntryEntity
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomStandingOrderRepository(private val database: QuittDatabase, private val clock: Clock) :
    StandingOrderRepository {
    private val dao = database.standingOrderDao()
    private val entryDao = database.entryDao()

    override fun observeAll(): Flow<List<StandingOrder>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override fun observeForPerson(id: PersonId): Flow<List<StandingOrder>> =
        dao.observeForPerson(id.value).map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: StandingOrderId): StandingOrder? = dao.getById(id.value)?.toModel()

    override suspend fun add(order: NewStandingOrder): StandingOrderId =
        StandingOrderId(dao.insert(order.toEntity(clock.instant())))

    override suspend fun update(order: StandingOrder) {
        val recurrence = order.recurrence
        dao.updateDefinition(
            id = order.id.value,
            personId = order.personId.value,
            amountCents = order.amount.cents,
            title = order.title,
            category = order.category,
            frequency = recurrence.frequency,
            interval = recurrence.interval,
            startEpochDay = recurrence.start.toEpochDay(),
            endKind = recurrence.end.kind,
            endEpochDay = recurrence.end.epochDay,
            endCount = recurrence.end.count,
            mode = order.mode,
        )
    }

    override suspend fun delete(id: StandingOrderId) = dao.deleteById(id.value)

    override suspend fun pause(id: StandingOrderId) = dao.pause(id.value)

    override suspend fun resume(id: StandingOrderId, today: LocalDate) =
        dao.resume(id.value, today.minusDays(1).toEpochDay())

    override suspend fun book(id: StandingOrderId, occurrence: LocalDate): EntryId? =
        database.withTransaction { bookInTransaction(id.value, occurrence) }

    private suspend fun bookInTransaction(id: Long, occurrence: LocalDate): EntryId? {
        val order = dao.getById(id) ?: return null
        val day = occurrence.toEpochDay()
        val processedUntil = order.processedUntilEpochDay
        if (order.paused || (processedUntil != null && day <= processedUntil)) return null
        val entryId = entryDao.insertOrIgnore(
            EntryEntity(
                personId = order.personId,
                kind = EntryKind.EXPENSE,
                amountCents = order.amountCents,
                title = order.title,
                category = order.category,
                dateEpochDay = day,
                splitGroupId = null,
                splitTotalCents = null,
                splitPartyCount = null,
                standingOrderId = order.id,
                occurrenceEpochDay = day,
                createdAt = clock.millis(),
            ),
        )
        dao.advanceProcessedUntil(id, day)
        return if (entryId == -1L) null else EntryId(entryId)
    }

    override suspend fun skip(id: StandingOrderId, occurrence: LocalDate) =
        dao.advanceProcessedUntil(id.value, occurrence.toEpochDay())
}
