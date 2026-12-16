package io.github.benjaminbiber.quitt.standing

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.MainActivity
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.BookingMode
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.ui.navigation.DEEP_LINK_STANDING_ORDERS
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class StandingOrderNotificationTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private lateinit var db: QuittDatabase
    private lateinit var data: StandingOrderTestData
    private lateinit var notifier: StandingOrderNotifier
    private lateinit var handler: StandingOrderActionHandler
    private var tom = PersonId(0)

    private val oct15 = LocalDate.of(2026, 10, 15)
    private val nov15 = LocalDate.of(2026, 11, 15)

    // Das Zahlformat trennt Betrag und Euro-Zeichen mit einem geschützten Leerzeichen.
    private val nbsp = ' '

    @Before
    fun setUp() = runTest {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        db = inMemoryDatabase()
        data = StandingOrderTestData(db, Fixtures.clock)
        notifier = StandingOrderNotifier(app)
        handler = StandingOrderActionHandler(data.orders, data.processor, notifier)
        tom = data.tom()
    }

    @After
    fun tearDown() = db.close()

    private fun shown(): List<Notification> =
        manager.activeNotifications.filter { it.tag == StandingOrderNotifier.TAG }.map { it.notification }

    private fun shownFor(id: StandingOrderId): Notification? = manager.activeNotifications
        .firstOrNull { it.tag == StandingOrderNotifier.TAG && it.id == StandingOrderNotifier.notificationId(id) }
        ?.notification

    /** Drückt den Knopf so, wie das System es täte: Intent aus der Benachrichtigung lesen und beantworten. */
    private suspend fun press(notification: Notification, label: String) {
        val action = notification.actions.single { it.title == label }
        val intent = shadowOf(action.actionIntent).savedIntent
        assertThat(intent.component?.className).isEqualTo(StandingOrderActionReceiver::class.java.name)
        val answer = StandingOrderActionReceiver.answerOf(intent)!!
        handler.answer(answer.id, answer.occurrence, answer.book)
    }

    private suspend fun askOrder(start: LocalDate = oct15, cents: Long = 15_00) =
        data.addFuel(tom, start, mode = BookingMode.ASK, cents = cents)

    @Test
    fun `je offenem Termin eine Benachrichtigung mit Buchen und Überspringen`() = runTest {
        val id = askOrder(start = LocalDate.of(2026, 12, 15))

        notifier.show(data.processor.run())

        val notification = shownFor(id)!!
        val extras = notification.extras
        assertThat(extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Sprit zur Arbeit fällig")
        assertThat(extras.getString(Notification.EXTRA_TEXT)).isEqualTo("Tom Kern schuldet dir 15,00$nbsp€. Buchen?")
        assertThat(notification.actions.map { it.title.toString() }).containsExactly("Buchen", "Überspringen").inOrder()
        assertThat(notification.channelId).isEqualTo(StandingOrderNotifier.CHANNEL_ID)
        assertThat(manager.getNotificationChannel(StandingOrderNotifier.CHANNEL_ID).name).isEqualTo("Daueraufträge")
    }

    @Test
    fun `auf dem Sperrbildschirm erscheint eine Fassung ohne Namen und Betrag`() = runTest {
        val id = askOrder()

        notifier.show(data.processor.run())

        val notification = shownFor(id)!!
        assertThat(notification.visibility).isEqualTo(NotificationCompat.VISIBILITY_PRIVATE)
        val public = notification.publicVersion.extras
        val publicText = "${public.getString(Notification.EXTRA_TITLE)} ${public.getString(Notification.EXTRA_TEXT)}"
        assertThat(publicText).isEqualTo("Dauerauftrag fällig Öffne Quitt, um zu buchen oder zu überspringen.")
        assertThat(publicText).doesNotContain("Tom")
        assertThat(publicText).doesNotContain("15,00")
    }

    @Test
    fun `Antippen öffnet die Daueraufträge`() = runTest {
        val id = askOrder()

        notifier.show(data.processor.run())

        val intent = shadowOf(shownFor(id)!!.contentIntent).savedIntent
        assertThat(intent.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(intent.dataString).isEqualTo(DEEP_LINK_STANDING_ORDERS)
    }

    @Test
    fun `schulde ich etwas, sagt der Text es andersherum`() = runTest {
        val id = askOrder(cents = -15_00)

        notifier.show(data.processor.run())

        assertThat(shownFor(id)!!.extras.getString(Notification.EXTRA_TEXT))
            .isEqualTo("Du schuldest Tom Kern 15,00$nbsp€. Buchen?")
    }

    @Test
    fun `automatisch gebuchte Termine melden sich nicht`() = runTest {
        data.addFuel(tom, oct15)

        notifier.show(data.processor.run())

        assertThat(shown()).isEmpty()
        assertThat(data.entries.observeForPerson(tom).first()).hasSize(3)
    }

    @Test
    fun `Buchen bucht genau diesen Termin und nimmt die Benachrichtigung weg`() = runTest {
        val id = askOrder(start = LocalDate.of(2026, 12, 15))
        val other = askOrder(start = LocalDate.of(2026, 12, 15))
        notifier.show(data.processor.run())

        press(shownFor(id)!!, "Buchen")

        val booked = data.entries.observeForPerson(tom).first().single()
        assertThat(booked.standingOrderId).isEqualTo(id)
        assertThat(booked.date).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(shownFor(id)).isNull()
        // Der andere Auftrag wartet weiter auf seine Antwort.
        assertThat(shownFor(other)).isNotNull()
        assertThat(data.orders.get(other)?.processedUntil).isNull()
    }

    @Test
    fun `Überspringen bucht nichts und nimmt die Benachrichtigung weg`() = runTest {
        val id = askOrder(start = LocalDate.of(2026, 12, 15))
        notifier.show(data.processor.run())

        press(shownFor(id)!!, "Überspringen")

        assertThat(data.entries.observeForPerson(tom).first()).isEmpty()
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(LocalDate.of(2026, 12, 15))
        assertThat(shown()).isEmpty()
    }

    @Test
    fun `warten weitere Termine, fragt die nächste Benachrichtigung nach dem nächsten`() = runTest {
        val id = askOrder()
        notifier.show(data.processor.run())
        val first = shownFor(id)!!

        press(first, "Buchen")
        val second = shownFor(id)!!
        press(second, "Überspringen")

        val booked = data.entries.observeForPerson(tom).first()
        assertThat(booked.map { it.date }).containsExactly(oct15)
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(nov15)
        val third = StandingOrderActionReceiver.answerOf(shadowOf(shownFor(id)!!.actions[0].actionIntent).savedIntent)
        assertThat(third?.occurrence).isEqualTo(LocalDate.of(2026, 12, 15))
    }

    @Test
    fun `kommt dieselbe Antwort zweimal an, zählt sie nur einmal`() = runTest {
        val id = askOrder()
        notifier.show(data.processor.run())
        // Kopien, weil FLAG_UPDATE_CURRENT die Extras beim nächsten Termin auf den neuen Stand bringt.
        val actions = shownFor(id)!!.actions.map { Intent(shadowOf(it.actionIntent).savedIntent) }
        val (book, skip) = actions.map { StandingOrderActionReceiver.answerOf(it)!! }

        handler.answer(book.id, book.occurrence, book.book)
        handler.answer(book.id, book.occurrence, book.book)
        handler.answer(skip.id, skip.occurrence, skip.book)

        assertThat(data.entries.observeForPerson(tom).first().map { it.date }).containsExactly(oct15)
        assertThat(data.orders.get(id)?.processedUntil).isEqualTo(oct15)
        // Die Benachrichtigung fragt inzwischen nach dem nächsten Termin.
        val next = shownFor(id)!!.actions.map {
            StandingOrderActionReceiver.answerOf(shadowOf(it.actionIntent).savedIntent)
        }
        assertThat(next.map { it?.occurrence }).containsExactly(nov15, nov15)
    }

    @Test
    fun `Buchen und Überspringen eines Auftrags haben verschiedene PendingIntents`() = runTest {
        val first = askOrder()
        val second = askOrder()
        notifier.show(data.processor.run())

        val intents = listOf(first, second).flatMap { id -> shownFor(id)!!.actions.map { it.actionIntent } }

        assertThat(intents.map { shadowOf(it).requestCode }).containsNoDuplicates()
        assertThat(intents.map { shadowOf(it).flags and android.app.PendingIntent.FLAG_IMMUTABLE }.toSet())
            .containsExactly(android.app.PendingIntent.FLAG_IMMUTABLE)
    }

    @Test
    fun `beantwortet die App den Termin, verschwindet die Benachrichtigung beim nächsten Lauf`() = runTest {
        val id = askOrder(start = LocalDate.of(2026, 12, 15))
        notifier.show(data.processor.run())

        data.orders.skip(id, LocalDate.of(2026, 12, 15))
        notifier.show(data.processor.run())

        assertThat(shown()).isEmpty()
    }

    @Test
    fun `ohne Benachrichtigungs-Berechtigung stürzt nichts ab und es bleibt still`() = runTest {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val id = askOrder()

        notifier.show(data.processor.run())
        handler.answer(id, oct15, book = true)

        assertThat(shown()).isEmpty()
        assertThat(data.entries.observeForPerson(tom).first().map { it.date }).containsExactly(oct15)
        // In der App bleiben die offenen Termine sichtbar.
        assertThat(data.processor.observePending().first().single().date).isEqualTo(nov15)
    }

    @Test
    fun `sind Benachrichtigungen abgeschaltet, bleibt es still`() = runTest {
        shadowOf(manager).setNotificationsEnabled(false)
        askOrder()

        notifier.show(data.processor.run())

        assertThat(shown()).isEmpty()
    }

    @Test
    fun `fremde oder unvollständige Intents werden ignoriert`() {
        val valid = StandingOrderActionReceiver.intent(app, StandingOrderId(7), oct15, book = false)

        assertThat(StandingOrderActionReceiver.answerOf(valid))
            .isEqualTo(StandingOrderActionReceiver.Answer(StandingOrderId(7), oct15, book = false))
        assertThat(StandingOrderActionReceiver.answerOf(android.content.Intent(valid).setAction("anders"))).isNull()
        assertThat(
            StandingOrderActionReceiver.answerOf(
                android.content.Intent(valid).apply {
                    removeExtra(StandingOrderActionReceiver.EXTRA_OCCURRENCE_EPOCH_DAY)
                },
            ),
        ).isNull()
        assertThat(
            StandingOrderActionReceiver.answerOf(
                android.content.Intent(valid).apply { removeExtra(StandingOrderActionReceiver.EXTRA_ORDER_ID) },
            ),
        ).isNull()
    }
}
