package io.github.benjaminbiber.quitt

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.DatabaseModule
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.feature.picker.PICKER_SEARCH
import io.github.benjaminbiber.quitt.standing.MutableClock
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import io.github.benjaminbiber.quitt.time.TimeModule
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Einmal durch die ganze App, bedient wie mit dem Finger: echte Activity, echte Seiten und ViewModels, Datenbank im
 * Speicher, stellbare Uhr.
 */
@HiltAndroidTest
@UninstallModules(DatabaseModule::class, TimeModule::class)
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-420dpi")
class FullJourneyTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val time = MutableClock(Fixtures.today.atTime(LocalTime.of(10, 0)))

    @BindValue
    @JvmField
    val clock: Clock = time

    @BindValue
    @JvmField
    val database: QuittDatabase = inMemoryDatabase()

    @Inject lateinit var persons: PersonRepository

    @Inject lateinit var entries: EntryRepository

    @Inject lateinit var processor: StandingOrderProcessor

    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun setUp() {
        hilt.inject()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
        database.close()
    }

    private fun waitFor(what: String, condition: () -> Boolean) = compose.await(what, condition)

    private fun see(matcher: SemanticsMatcher) =
        waitFor(matcher.description) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun see(text: String) = see(hasText(text, substring = true))

    private fun tap(matcher: SemanticsMatcher, scroll: Boolean = false) {
        val target = matcher and hasClickAction()
        see(target)
        val node = compose.onAllNodes(target).onFirst()
        if (scroll) node.performScrollTo()
        node.performClick()
    }

    private fun tap(text: String, scroll: Boolean = false) = tap(hasText(text), scroll)

    private fun type(keys: String) = keys.forEach { key ->
        if (key == ',') tap(hasContentDescription("Komma")) else tap(key.toString())
    }

    private fun waitForBalance(expected: Money) = waitFor("Saldo ${expected.format()}") {
        runBlocking { persons.observeAll().first() }.singleOrNull()?.balance == expected
    }

    @Test
    fun `Anschaffung festhalten, später aufteilen, nach dem Löschen der Buchung wieder offen`() {
        val lena = runBlocking { persons.create("Lena Maurer") }
        tap("Anschaffungen")
        see("Auf wen du es aufteilst, entscheidest du später")
        tap("Anschaffung")
        type("129")
        tap("Wohnen")
        tap("Festhalten")
        see("noch nicht aufgeteilt")
        waitForBalance(Money.ZERO)

        tap("Aufteilen")
        see(Money.of(129).format().replace(",00", ""))
        tap("Person")
        tap("Lena Maurer")
        tap("1 Person übernehmen")
        see("nur Lena")
        tap("Aufteilen")
        waitForBalance(Money.of(129))
        see("alles aufgeteilt")
        tap("Aufgeteilt (1)")
        see("mit Lena")

        val booked = runBlocking { entries.observeForPerson(lena).first() }.single()
        assertThat(booked.title).isEqualTo("Wohnen")
        runBlocking { entries.delete(booked.id) }
        see("Noch aufzuteilen")
    }

    @Test
    fun `Positionen für den Raclette-Abend sammeln und die Summe gemeinsam aufteilen`() {
        val lena = runBlocking { persons.create("Lena Maurer") }
        tap("Anschaffungen")
        tap("Anschaffung")
        tap("Titel")
        compose.onNode(hasSetTextAction()).performTextInput("Raclette-Abend")
        tap("Festhalten")

        // Ohne Betrag geht es gleich auf die Seite der Anschaffung.
        see("Aufgeteilt wird am Ende die Summe")
        listOf("Käse" to "28,50", "Getränke" to "19,70").forEach { (title, amount) ->
            tap("Position")
            see("für „Raclette-Abend“")
            type(amount)
            tap("Titel")
            compose.onNode(hasSetTextAction()).performTextInput(title)
            tap("Hinzufügen")
            tap(title)
            see("Position ändern")
            tap(hasContentDescription("Zurück"))
        }
        see("2 Positionen")

        tap("Aufteilen")
        see("48,20")
        tap("Person")
        tap("Lena Maurer")
        tap("1 Person übernehmen")
        tap("nur Lena")
        tap("Mich mitrechnen")
        tap("Fertig")
        tap("Aufteilen")
        waitForBalance(Money.of(24, 10))
        see("Wer wie viel zahlt")
        see("Lena Maurer")
        assertThat(runBlocking { entries.observeForPerson(lena).first() }.single().title).isEqualTo("Raclette-Abend")
    }

    @Test
    fun `von der leeren App über Teilen und Dauerauftrag bis Quitt`() {
        // Person nur mit Namen anlegen, aus dem Editor heraus.
        see("Noch nichts angeschrieben")
        tap("Anschreiben")
        tap("Person")
        see(hasTestTag(PICKER_SEARCH))
        compose.onNode(hasTestTag(PICKER_SEARCH)).performTextInput("Lena Maurer")
        tap("„Lena Maurer“ als neue Person anlegen")
        tap("1 Person übernehmen")

        // 62,40 € zu zweit geteilt.
        type("62,40")
        tap("nur Lena")
        tap("Mich mitrechnen")
        tap("Fertig")
        see("geteilt durch 2, je ${Money.of(31, 20).format()}")
        tap("Anschreiben")
        waitForBalance(Money.of(31, 20))
        see("Unterm Strich bekommst du")

        // Dauerauftrag ab heute: Der erste Termin ist sofort gebucht.
        tap("Daueraufträge")
        tap("Dauerauftrag")
        tap("Person")
        tap("Lena Maurer")
        tap(hasText("Betrag"))
        type("12")
        tap("Fertig")
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("Handyvertrag")
        tap("Dauerauftrag anlegen")
        waitForBalance(Money.of(43, 20))
        see("Lena, jeden Monat am 16.")

        // Einen Monat später bucht der nächste Lauf genau einmal weiter.
        time.now = time.now.plusMonths(1)
        runBlocking {
            processor.run()
            processor.run()
        }
        waitForBalance(Money.of(55, 20))

        // Teilrückzahlung.
        tap("Übersicht")
        tap("Lena Maurer")
        see("bekommst du von Lena")
        tap("Quitt machen")
        tap("Ein Teil")
        type("20")
        tap("${Money.of(20).format()} buchen")
        waitForBalance(Money.of(35, 20))

        // Den Rest begleichen.
        tap("Quitt machen")
        see("Danach seid ihr quitt")
        tap("Quitt machen")
        see("Quitt!")
        tap("Schön")
        waitForBalance(Money.ZERO)

        // Zurück in der Übersicht ist alles ausgeglichen.
        see("Ihr seid quitt")
        tap(hasContentDescription("Zurück"))
        see("Alles im Lot")
        see("Quitt (1)")
        val lena = runBlocking { persons.observeAll().first() }.single().person.id
        val booked = runBlocking { entries.observeForPerson(lena).first() }
        assertThat(booked.map { it.amount }).containsExactly(
            Money.of(31, 20),
            Money.of(12),
            Money.of(12),
            Money.of(-20),
            Money.of(-35, 20),
        )
    }
}
