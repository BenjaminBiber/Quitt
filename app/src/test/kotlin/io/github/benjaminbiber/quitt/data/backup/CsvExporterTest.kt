package io.github.benjaminbiber.quitt.data.backup

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class CsvExporterTest {
    private val exporter = CsvExporter(ApplicationProvider.getApplicationContext())

    private fun csv(vararg entries: BackupEntry, name: String = "Jörg Weiß") = exporter.export(
        listOf(BackupTestData.person().copy(name = name).toEntity()),
        entries.map { it.toEntity() },
    )

    private fun titleCell(title: String) = csv(BackupTestData.entry().copy(title = title)).decodeToString()
        .substringAfter("\r\n").substringAfter("\"Jörg Weiß\";").substringBeforeLast(";\"Essen\"")

    @Test
    fun `UTF-8 mit BOM, Semikolon, Dezimalkomma und Windows-Zeilenenden`() {
        val bytes = csv(
            BackupTestData.entry(id = 2, cents = -12_50, date = LocalDate.of(2026, 12, 16))
                .copy(kind = EntryKind.REPAYMENT, title = "Überweisung"),
            BackupTestData.entry(id = 1, cents = 123_456_05),
            BackupTestData.entry(id = 3, cents = -5, date = LocalDate.of(2026, 12, 17)),
        )

        assertThat(bytes.take(3)).containsExactly(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()).inOrder()
        assertThat(bytes.decodeToString().removePrefix("\uFEFF")).isEqualTo(
            "Datum;Person;Titel;Kategorie;Art;Betrag\r\n" +
                "01.12.2026;\"Jörg Weiß\";\"Pizza\";\"Essen\";\"Ausgabe\";123456,05\r\n" +
                "16.12.2026;\"Jörg Weiß\";\"Überweisung\";\"Essen\";\"Rückzahlung\";-12,50\r\n" +
                "17.12.2026;\"Jörg Weiß\";\"Pizza\";\"Essen\";\"Ausgabe\";-0,05\r\n",
        )
    }

    @Test
    fun `Trennzeichen, Anführungszeichen und Umbrüche bleiben in ihrer Zelle`() {
        assertThat(titleCell("Brot; \"Käse\"\nWein")).isEqualTo("\"Brot; \"\"Käse\"\"\nWein\"")
    }

    @Test
    fun `was wie eine Formel beginnt, bleibt Text`() {
        listOf("=1+1", "+49", "-Rest", "@SUM(A1)", "\t=1").forEach {
            assertThat(titleCell(it)).isEqualTo("\"'$it\"")
        }
        assertThat(titleCell("1=1")).isEqualTo("\"1=1\"")
        assertThat(csv(BackupTestData.entry(), name = "=HYPERLINK(\"x\")").decodeToString())
            .contains("\"'=HYPERLINK(\"\"x\"\")\"")
    }
}
