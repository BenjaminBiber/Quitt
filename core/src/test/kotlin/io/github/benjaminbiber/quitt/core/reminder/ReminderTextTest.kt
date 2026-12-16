package io.github.benjaminbiber.quitt.core.reminder

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.payment.Iban
import org.junit.Test

class ReminderTextTest {
    private val lena = ReminderText(
        name = "Lena",
        amount = Money.of(96, 40),
        titles = listOf("Hüttenwochenende", "Handyvertrag", "Festivalticket", "Pizzaabend"),
    )

    /** `Money.format` trennt Betrag und € mit einem geschützten Leerzeichen. */
    private fun ReminderText.plain(tone: ReminderTone) = compose(tone).replace(' ', ' ')

    @Test
    fun `nennt Betrag und höchstens drei Posten`() {
        assertThat(lena.plain(ReminderTone.CASUAL)).isEqualTo(
            "Hey Lena, kleine Erinnerung: Da sind noch 96,40 € offen " +
                "(Hüttenwochenende, Handyvertrag, Festivalticket). Magst du mir das bei Gelegenheit schicken?",
        )
    }

    @Test
    fun `alle Tonlagen nennen Name, Betrag und Posten und unterscheiden sich`() {
        val texts = ReminderTone.entries.map { lena.plain(it) }
        texts.forEach {
            assertThat(it).contains("Lena")
            assertThat(it).contains("96,40 €")
            assertThat(it).contains("(Hüttenwochenende, Handyvertrag, Festivalticket)")
            assertThat(it).doesNotContain("Pizzaabend")
        }
        assertThat(texts).containsNoDuplicates()
    }

    @Test
    fun `ohne Posten keine Klammer, gleiche Titel nur einmal`() {
        assertThat(lena.copy(titles = listOf(" ")).compose(ReminderTone.CASUAL)).doesNotContain("(")
        assertThat(lena.copy(titles = listOf("Netflix", "Netflix ", "Pizza")).items).isEqualTo("Netflix, Pizza")
    }

    @Test
    fun `Zahlungsdaten stehen als eigene Zeilen darunter`() {
        val text = lena.copy(
            payPalUrl = "https://paypal.me/maxmuster/96.40EUR",
            iban = Iban.parse("DE89370400440532013000"),
            holder = "Max Muster",
        ).compose(ReminderTone.SHORT)
        assertThat(text).endsWith(
            "Danke dir!\n\nPayPal: https://paypal.me/maxmuster/96.40EUR\n" +
                "IBAN: DE89 3704 0044 0532 0130 00 (Max Muster)",
        )
    }

    @Test
    fun `ohne Zahlungsdaten weder Link noch IBAN`() {
        val text = lena.compose(ReminderTone.FORMAL)
        assertThat(text).doesNotContain("PayPal")
        assertThat(text).doesNotContain("IBAN")
        assertThat(text).doesNotContain("\n")
    }
}
