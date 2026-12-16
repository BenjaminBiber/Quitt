package io.github.benjaminbiber.quitt.data.backup

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.data.db.EntryEntity
import io.github.benjaminbiber.quitt.data.db.PersonEntity
import io.github.benjaminbiber.quitt.ui.components.label
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Buchungen als CSV, wie Excel sie auf Deutsch erwartet: UTF-8 mit BOM (sonst brechen Umlaute), Semikolon,
 * Dezimalkomma. Älteste Buchung zuerst.
 */
class CsvExporter @Inject constructor(@ApplicationContext private val context: Context) {
    fun export(persons: List<PersonEntity>, entries: List<EntryEntity>): ByteArray {
        val names = persons.associate { it.id to it.name }
        val header = listOf(
            R.string.backup_csv_date,
            R.string.backup_csv_person,
            R.string.backup_csv_title,
            R.string.backup_csv_category,
            R.string.backup_csv_kind,
            R.string.backup_csv_amount,
        ).map(context::getString)
        val rows = entries.sortedWith(compareBy({ it.dateEpochDay }, { it.id })).map { entry ->
            listOf(
                LocalDate.ofEpochDay(entry.dateEpochDay).format(DATE),
                text(names[entry.personId].orEmpty()),
                text(entry.title),
                text(context.getString(entry.category.label)),
                text(context.getString(entry.kind.label)),
                entry.amountCents.toBigDecimal().movePointLeft(2).toPlainString().replace('.', ','),
            )
        }
        return (listOf(header) + rows)
            .joinToString(separator = "", prefix = BOM) { it.joinToString(";", postfix = "\r\n") }
            .encodeToByteArray()
    }

    private val EntryKind.label: Int
        get() = when (this) {
            EntryKind.EXPENSE -> R.string.backup_csv_expense
            EntryKind.REPAYMENT -> R.string.backup_csv_repayment
        }

    private companion object {
        const val BOM = "\uFEFF"
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

        /** Zeichen, mit denen eine Tabelle eine Formel beginnen lässt; Tab und Umbruch überliest sie davor. */
        const val FORMULA_START = "=+-@\t\r\n"

        fun text(value: String): String {
            val safe = if (value.isNotEmpty() && value[0] in FORMULA_START) "'$value" else value
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
    }
}
