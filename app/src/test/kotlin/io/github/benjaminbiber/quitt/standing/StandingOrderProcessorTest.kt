package io.github.benjaminbiber.quitt.standing

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class StandingOrderProcessorTest {
    private lateinit var db: QuittDatabase
    private lateinit var data: StandingOrderTestData
    private var tom = PersonId(0)

    private val today = Fixtures.today

    @Before
    fun setUp() = runTest {
        db = inMemoryDatabase()
        data = StandingOrderTestData(db, Fixtures.clock)
        tom = data.tom()
    }

    @After
    fun tearDown() = db.close()

    private fun at(clock: Clock) = StandingOrderTestData(db, clock)

    private suspend fun bookedDates(person: PersonId = tom) =
        data.entries.observeForPerson(person).first().map { it.date }.sorted()

    @Test
    fun `drei verpasste Termine werden einzeln mit ihrem eigenen Datum gebucht`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 10, 15))

        val pending = data.processor.run()

        assertThat(pending).isEmpty()
        assertThat(bookedDates()).containsExactly(
            LocalDate.of(2026, 10, 15),
            LocalDate.of(2026, 11, 15),
            LocalDate.of(2026, 12, 15),
        ).inOrder()
        val booked = data.entries.observeForPerson(tom).first()
        assertThat(booked.map { it.occurrenceDate }).containsExactlyElementsIn(booked.map { it.date })
        assertThat(booked.map { it.standingOrderId }.toSet()).containsExactly(id)
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(LocalDate.of(2026, 12, 15))
    }

    @Test
    fun `ein zweiter Lauf am selben Tag bucht nichts mehr`() = runTest {
        data.addFuel(tom, LocalDate.of(2026, 10, 15))

        data.processor.run()
        data.processor.run()

        assertThat(bookedDates()).hasSize(3)
    }

    @Test
    fun `zwei gleichzeitige Läufe buchen nichts doppelt`() = runTest {
        repeat(5) { index -> data.addFuel(tom, LocalDate.of(2026, 1, 1 + index), frequency = Frequency.WEEKLY) }
        // Zwei Processor-Instanzen: die Sperre im Processor greift nicht, nur die Datenbank schützt.
        val first = at(Fixtures.clock).processor
        val second = at(Fixtures.clock).processor

        listOf(first, second).map { async(Dispatchers.IO) { it.run() } }.awaitAll()

        val booked = data.entries.observeForPerson(tom).first()
        val keys = booked.map { it.standingOrderId to it.occurrenceDate }
        assertThat(keys).containsNoDuplicates()
        // 1.1. bis 16.12.2026 wöchentlich: je Auftrag 50 Termine.
        assertThat(booked).hasSize(5 * 50)
    }

    @Test
    fun `der Fehler eines Auftrags hält die anderen nicht auf`() = runTest {
        val broken = data.addFuel(tom, LocalDate.of(2026, 12, 1), title = "Kaputt")
        val fine = data.addFuel(tom, LocalDate.of(2026, 12, 1))
        val failing = object : StandingOrderRepository by data.orders {
            override suspend fun book(id: StandingOrderId, occurrence: LocalDate): EntryId? {
                check(id != broken) { "Testfehler" }
                return data.orders.book(id, occurrence)
            }
        }

        StandingOrderProcessor(failing, data.persons, Fixtures.clock).run()

        assertThat(data.orders.get(broken)?.processedUntil).isNull()
        assertThat(data.orders.get(fine)?.processedUntil).isEqualTo(LocalDate.of(2026, 12, 1))
    }

    @Test
    fun `pausierte Aufträge buchen nichts`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 10, 15))
        data.orders.pause(id)

        data.processor.run()

        assertThat(bookedDates()).isEmpty()
        assertThat(data.orders.get(id)?.processedUntil).isNull()
    }

    @Test
    fun `beendete Aufträge buchen nichts mehr`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 9, 1), end = RecurrenceEnd.On(LocalDate.of(2026, 10, 31)))
        data.processor.run()
        assertThat(bookedDates()).containsExactly(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 1)).inOrder()

        at(Clock.offset(Fixtures.clock, java.time.Duration.ofDays(100))).processor.run()

        assertThat(bookedDates()).hasSize(2)
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(LocalDate.of(2026, 10, 1))
    }

    @Test
    fun `der letzte von drei Terminen wird gebucht, danach keiner mehr`() = runTest {
        data.addFuel(tom, LocalDate.of(2026, 10, 16), end = RecurrenceEnd.After(3))

        data.processor.run()
        at(Clock.offset(Fixtures.clock, java.time.Duration.ofDays(60))).processor.run()

        assertThat(bookedDates()).containsExactly(
            LocalDate.of(2026, 10, 16),
            LocalDate.of(2026, 11, 16),
            today,
        ).inOrder()
    }

    @Test
    fun `ein Ende am heutigen Tag bucht den heutigen Termin`() = runTest {
        data.addFuel(tom, LocalDate.of(2026, 12, 2), frequency = Frequency.WEEKLY, end = RecurrenceEnd.On(today))

        data.processor.run()

        assertThat(bookedDates()).containsExactly(
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 9),
            today,
        ).inOrder()
    }

    @Test
    fun `künftige Termine werden noch nicht gebucht`() = runTest {
        val id = data.addFuel(tom, today.plusDays(1))

        data.processor.run()

        assertThat(bookedDates()).isEmpty()
        assertThat(data.orders.get(id)?.processedUntil).isNull()
    }

    @Test
    fun `im Schaltjahr fällt der 29 Februar auf den letzten Februartag`() = runTest {
        val leapDay = LocalDate.of(2024, 2, 29)
        data.addFuel(tom, leapDay, frequency = Frequency.YEARLY)
        val clock = Clock.fixed(LocalDate.of(2028, 2, 29).atTime(9, 0).atZone(Fixtures.zone).toInstant(), Fixtures.zone)

        at(clock).processor.run()

        assertThat(bookedDates()).containsExactly(
            leapDay,
            LocalDate.of(2025, 2, 28),
            LocalDate.of(2026, 2, 28),
            LocalDate.of(2027, 2, 28),
            LocalDate.of(2028, 2, 29),
        ).inOrder()
    }

    @Test
    fun `in der Nacht der Zeitumstellung zählt der Tag der eigenen Zeitzone`() = runTest {
        // 28.3.2027, 3:30 Uhr Sommerzeit = 1:30 Uhr UTC: in Berlin schon Sonntag.
        val sunday = LocalDate.of(2027, 3, 28)
        data.addFuel(tom, sunday, frequency = Frequency.WEEKLY)
        val instant = ZonedDateTime.of(sunday.atTime(3, 30), Fixtures.zone).toInstant()

        at(Clock.fixed(instant, ZoneId.of("UTC")).withZone(Fixtures.zone)).processor.run()
        assertThat(bookedDates()).containsExactly(sunday)

        // Eine Stunde später ist immer noch derselbe Tag: nichts Neues.
        at(Clock.fixed(instant.plusSeconds(3600), Fixtures.zone)).processor.run()
        assertThat(bookedDates()).containsExactly(sunday)
    }

    @Test
    fun `der Modus ASK bucht nie von selbst und liefert den ältesten offenen Termin`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK)

        val pending = data.processor.run()
        data.processor.run()

        assertThat(bookedDates()).isEmpty()
        assertThat(data.orders.get(id)?.processedUntil).isNull()
        val only = pending.single()
        assertThat(only.order.id).isEqualTo(id)
        assertThat(only.person.name).isEqualTo("Tom Kern")
        assertThat(only.date).isEqualTo(LocalDate.of(2026, 10, 15))
        assertThat(only.moreWaiting).isEqualTo(2)
    }

    @Test
    fun `nach Buchen oder Überspringen rückt der offene Termin weiter`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK)

        data.orders.book(id, LocalDate.of(2026, 10, 15))
        data.orders.skip(id, LocalDate.of(2026, 11, 15))

        val only = data.processor.run().single()
        assertThat(only.date).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(only.moreWaiting).isEqualTo(0)
        assertThat(bookedDates()).containsExactly(LocalDate.of(2026, 10, 15))
    }

    @Test
    fun `pausierte ASK-Aufträge fragen nicht`() = runTest {
        val id = data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK)
        data.orders.pause(id)

        assertThat(data.processor.run()).isEmpty()
        assertThat(data.processor.observePending().first()).isEmpty()
    }

    @Test
    fun `observePending zeigt dieselben offenen Termine wie run`() = runTest {
        data.addFuel(tom, LocalDate.of(2026, 10, 15), mode = BookingMode.ASK)
        data.addFuel(tom, LocalDate.of(2026, 10, 15), title = "Garage")

        val fromRun = data.processor.run()

        assertThat(data.processor.observePending().first()).isEqualTo(fromRun)
    }

    @Test
    fun `observePending rechnet um Mitternacht neu`() = runTest {
        val clock = MutableClock(LocalDateTime.of(2026, 12, 16, 23, 59, 59))
        val late = at(clock)
        late.addFuel(tom, LocalDate.of(2026, 12, 17), mode = BookingMode.ASK)

        late.processor.observePending().test {
            assertThat(awaitItem()).isEmpty()
            clock.now = LocalDateTime.of(2026, 12, 17, 0, 0, 1)

            assertThat(awaitItem().single().date).isEqualTo(LocalDate.of(2026, 12, 17))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
