package io.github.benjaminbiber.quitt.standing

import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.QuittApplication
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Der echte Weg über die App mit Hilt: Broadcast an den Receiver, Antwort landet in der Datenbank. */
@RunWith(AndroidJUnit4::class)
class StandingOrderActionReceiverTest {
    private val app = ApplicationProvider.getApplicationContext<QuittApplication>()
    private val clock = Clock.systemDefaultZone()
    private val today = LocalDate.now(clock)
    private lateinit var db: QuittDatabase
    private lateinit var data: StandingOrderTestData
    private var tom = PersonId(0)

    @Before
    fun setUp() = runBlocking {
        // Zweiter Zugang zur selben Datei, die auch die App über Hilt benutzt.
        db = Room.databaseBuilder(app, QuittDatabase::class.java, QuittDatabase.FILE_NAME).build()
        data = StandingOrderTestData(db, clock)
        tom = data.tom()
    }

    @After
    fun tearDown() = db.close()

    private fun send(intent: android.content.Intent) {
        app.sendBroadcast(intent)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private suspend fun awaitEntries(count: Int): List<Entry> = withTimeout(10_000) {
        var current = data.entries.observeForPerson(tom).first()
        while (current.size < count) {
            delay(20)
            current = data.entries.observeForPerson(tom).first()
        }
        current
    }

    @Test
    fun `Buchen über den Broadcast bucht genau diesen Termin`() = runBlocking {
        val start = today.minusMonths(1)
        val id = data.addFuel(tom, start, mode = BookingMode.ASK)

        send(StandingOrderActionReceiver.intent(app, id, start, book = true))

        val booked = awaitEntries(1).single()
        assertThat(booked.standingOrderId).isEqualTo(id)
        assertThat(booked.date).isEqualTo(start)
    }

    @Test
    fun `Überspringen über den Broadcast setzt nur die Wassermarke`() = runBlocking {
        val start = today.minusMonths(1)
        val id = data.addFuel(tom, start, mode = BookingMode.ASK)

        send(StandingOrderActionReceiver.intent(app, id, start, book = false))

        withTimeout(10_000) {
            while (data.orders.get(id)?.processedUntil != start) delay(20)
        }
        assertThat(data.entries.observeForPerson(tom).first()).isEmpty()
    }

    @Test
    fun `ein unvollständiger Broadcast stürzt nicht ab`() {
        send(
            android.content.Intent(app, StandingOrderActionReceiver::class.java)
                .setAction(StandingOrderActionReceiver.ACTION_BOOK),
        )
    }
}
