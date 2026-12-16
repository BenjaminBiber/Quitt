package io.github.benjaminbiber.quitt.core.payment

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class IbanTest {
    @Test
    fun `nimmt gültige IBANs mit Leerzeichen und Kleinbuchstaben an`() {
        assertThat(Iban.parse("DE89 3704 0044 0532 0130 00")?.value).isEqualTo("DE89370400440532013000")
        assertThat(Iban.parse(" de89370400440532013000 ")?.value).isEqualTo("DE89370400440532013000")
        assertThat(Iban.parse("AT61 1904 3002 3457 3201")).isNotNull()
        assertThat(Iban.parse("CH93 0076 2011 6238 5295 7")).isNotNull()
        assertThat(Iban.parse("GB82 WEST 1234 5698 7654 32")).isNotNull()
        assertThat(Iban.parse("NO93 8601 1117 947")).isNotNull()
    }

    @Test
    fun `lehnt falsche Prüfziffer und Zahlendreher ab`() {
        assertThat(Iban.parse("DE88 3704 0044 0532 0130 00")).isNull()
        assertThat(Iban.parse("DE89 3704 0044 0532 0310 00")).isNull()
    }

    @Test
    fun `lehnt falsche Länge und fremde Zeichen ab`() {
        listOf("", "DE", "DE89 3704 0044 0532 0130", "DE89-3704-0044-0532-0130-00", "89370400440532013000")
            .forEach { assertThat(Iban.parse(it)).isNull() }
    }

    @Test
    fun `prüft die Länge des Landes auch bei stimmiger Prüfziffer`() {
        // 98 − (Rest mit Prüfziffer 00): rechnerisch richtig, aber für Deutschland zu kurz.
        val body = "37040044053201300"
        val valid = (2..98).map { "XX%02d$body".format(it) }.count { Iban.parse(it) != null }
        val german = (2..98).map { "DE%02d$body".format(it) }.count { Iban.parse(it) != null }
        assertThat(valid).isEqualTo(1)
        assertThat(german).isEqualTo(0)
    }

    @Test
    fun `findet die IBAN in kopiertem Text`() {
        val expected = Iban.parse("DE89370400440532013000")
        listOf(
            "DE89 3704 0044 0532 0130 00",
            "de89370400440532013000",
            "IBAN:DE89370400440532013000",
            "Max Muster\nIBAN: DE89 3704 0044 0532 0130 00\nBIC: COBADEFFXXX",
            "Meine IBAN ist DE89 3704 0044 0532 0130 00, danke!",
            "DE89\u00A03704\u00A00044\u00A00532\u00A00130\u00A000 BIC COBADEFFXXX",
            "Alt: DE88 3704 0044 0532 0130 00, neu: DE89 3704 0044 0532 0130 00",
        ).forEach { assertThat(Iban.find(it)).isEqualTo(expected) }
        assertThat(Iban.find("NL91 ABNA 0417 1643 00 BIC ABNANL2A")?.value).isEqualTo("NL91ABNA0417164300")
    }

    @Test
    fun `findet in Text ohne gültige IBAN nichts`() {
        listOf("", "Hallo Max", "DE89 3704", "DE88 3704 0044 0532 0130 00", "XDE89370400440532013000")
            .forEach { assertThat(Iban.find(it)).isNull() }
    }

    @Test
    fun `zeigt Vierergruppen`() {
        assertThat(Iban.parse("DE89370400440532013000")?.formatted).isEqualTo("DE89 3704 0044 0532 0130 00")
    }
}
