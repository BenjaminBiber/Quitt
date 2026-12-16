package io.github.benjaminbiber.quitt.core.payment

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import org.junit.Test

class GiroCodeTest {
    private val iban = checkNotNull(Iban.parse("DE89 3704 0044 0532 0130 00"))

    private fun content(
        holder: String = "Max Muster",
        amount: Money = Money.of(96, 40),
        purpose: String = "Quitt: Hüttenwochenende",
    ) = GiroCode.content(holder, iban, amount, purpose)

    @Test
    fun `entspricht zeilengenau dem Beispiel`() {
        assertThat(content()).isEqualTo(
            "BCD\n002\n1\nSCT\n\nMax Muster\nDE89370400440532013000\nEUR96.40\n\n\nQuitt: Hüttenwochenende",
        )
    }

    @Test
    fun `kürzt Name auf 70 und Zweck auf 140 Zeichen`() {
        val lines = checkNotNull(content(holder = "n".repeat(90), purpose = "z".repeat(200))).split("\n")
        assertThat(lines[5]).isEqualTo("n".repeat(70))
        assertThat(lines[10]).isEqualTo("z".repeat(140))
    }

    @Test
    fun `bleibt auch mit Umlauten und Emojis unter 331 Byte`() {
        listOf("ü", "€", "🎉").forEach { char ->
            val text = checkNotNull(content(holder = char.repeat(90), purpose = char.repeat(200)))
            assertThat(text.toByteArray().size).isAtMost(331)
            assertThat(text).doesNotContain("�")
            assertThat(String(text.toByteArray())).isEqualTo(text)
        }
    }

    @Test
    fun `Umbrüche in Name und Zweck verschieben keine Zeilen`() {
        val lines = checkNotNull(content(holder = "Max\nMuster", purpose = "Quitt:\r\nPizza")).split("\n")
        assertThat(lines).hasSize(11)
        assertThat(lines[5]).isEqualTo("Max Muster")
        assertThat(lines[10]).isEqualTo("Quitt: Pizza")
    }

    @Test
    fun `Betrag nur von einem Cent bis knapp einer Milliarde`() {
        assertThat(content(amount = Money(1))).contains("\nEUR0.01\n")
        assertThat(content(amount = Money(99_999_999_999))).contains("\nEUR999999999.99\n")
        assertThat(content(amount = Money.ZERO)).isNull()
        assertThat(content(amount = Money(-1))).isNull()
        assertThat(content(amount = Money(100_000_000_000))).isNull()
    }

    @Test
    fun `ohne Namen kein Code, ohne Zweck kein Umbruch am Ende`() {
        assertThat(content(holder = " ")).isNull()
        assertThat(content(purpose = "")).endsWith("\nEUR96.40")
    }
}
