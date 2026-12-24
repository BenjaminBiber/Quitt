package io.github.benjaminbiber.quitt.data.backup

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.backup
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.entry
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.item
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.loan
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.order
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.person
import io.github.benjaminbiber.quitt.data.backup.BackupTestData.Companion.purchase
import java.time.LocalDate
import org.junit.Test

class BackupCodecTest {
    private val day = LocalDate.of(2026, 12, 1)
    private val valid = BackupCodec.encode(backup()).decodeToString()

    private fun problem(text: String) =
        (BackupCodec.decode(text.encodeToByteArray()) as? BackupReading.Rejected)?.problem

    @Test
    fun `die Datei trägt Format, Version und lesbare Werte`() {
        assertThat(valid).contains("\"format\": \"quitt-backup\"")
        assertThat(valid).contains("\"version\": 3")
        assertThat(valid).contains("\"createdAt\": \"2026-12-16T09:00:00Z\"")
        assertThat(valid).contains("\"amountCents\": 1200")
        assertThat(valid).contains("\"date\": \"2026-12-01\"")
        assertThat(valid).contains("\"lentOn\": \"2026-12-01\"")
        assertThat(valid).contains("\"photo\": \"/9j/4AAQSkZJRg==\"")
        assertThat(BackupCodec.decode(valid.encodeToByteArray())).isEqualTo(BackupReading.Valid(backup()))
    }

    @Test
    fun `unbekannte Felder und ein BOM stören nicht`() {
        val extended = "\uFEFF" + valid.replaceFirst("{", "{ \"farbe\": {\"a\": [1, 2]}, ")

        assertThat(BackupCodec.decode(extended.encodeToByteArray())).isEqualTo(BackupReading.Valid(backup()))
    }

    @Test
    fun `eine neuere Version wird erkannt, auch wenn ihr Inhalt anders aussieht`() {
        assertThat(problem(valid.replace("\"version\": 3", "\"version\": 4"))).isEqualTo(BackupProblem.NEWER_VERSION)
        assertThat(problem("{\"format\":\"quitt-backup\",\"version\":7,\"persons\":\"anders\"}"))
            .isEqualTo(BackupProblem.NEWER_VERSION)
    }

    @Test
    fun `fremdes JSON ist keine Sicherung`() {
        assertThat(problem("{}")).isEqualTo(BackupProblem.NOT_A_BACKUP)
        assertThat(problem("{\"format\":\"andere-app\",\"version\":9}")).isEqualTo(BackupProblem.NOT_A_BACKUP)
    }

    @Test
    fun `abgeschnittene und unlesbare Dateien gelten als beschädigt`() {
        listOf(
            "",
            "Einkaufsliste",
            "[]",
            valid.dropLast(1),
            valid.take(valid.length / 2),
            valid + "Rest",
            valid.replace("\"version\": 3", "\"version\": 0"),
            valid.replace("2026-12-01", "2026-02-30"),
            valid.replace("2026-12-16T09:00:00Z", "gestern"),
            valid.replace("\"FOOD\"", "\"MOND\""),
            valid.replace("\"processedUntil\"", "\"umbenannt\""),
        ).forEach { assertWithMessage(it.take(80)).that(problem(it)).isEqualTo(BackupProblem.DAMAGED) }
        val brokenUtf8 = valid.replace("Lena", "L#na").encodeToByteArray()
        brokenUtf8[brokenUtf8.indexOf('#'.code.toByte())] = 0xC3.toByte()
        assertThat(BackupCodec.decode(brokenUtf8)).isEqualTo(BackupReading.Rejected(BackupProblem.DAMAGED))
    }

    @Test
    fun `falsche Verweise, doppelte IDs und unmögliche Werte werden abgelehnt`() {
        val booked = entry(orderId = 1, occurrence = day)
        mapOf(
            "Buchung ohne Person" to backup(entries = listOf(entry(personId = 9))),
            "Buchung ohne Auftrag" to backup(entries = listOf(entry(orderId = 9))),
            "Auftrag ohne Person" to backup(orders = listOf(order(personId = 9))),
            "doppelte Person" to backup(persons = listOf(person(), person())),
            "doppelter Kontakt" to backup(persons = listOf(person(1, "k"), person(2, "k"))),
            "doppelte Buchung" to backup(entries = listOf(entry(), entry())),
            "doppelter Auftrag" to backup(orders = listOf(order(), order())),
            "doppelter Termin" to backup(entries = listOf(booked, booked.copy(id = 2))),
            "ID null" to backup(entries = listOf(entry(id = 0))),
            "Betrag zu groß" to backup(entries = listOf(entry(cents = Long.MIN_VALUE))),
            "Jahr zu groß" to backup(entries = listOf(entry(date = LocalDate.MAX))),
            "Intervall null" to backup(orders = listOf(order(interval = 0))),
            "Anzahl null" to backup(orders = listOf(order(endCount = 0))),
            "zwei Enden" to backup(orders = listOf(order(endCount = 1, end = day))),
            "Leihe ohne Person" to backup(loans = listOf(loan(personId = 9))),
            "doppelte Leihe" to backup(loans = listOf(loan(), loan())),
            "Foto kein Base64" to backup(loans = listOf(loan(photo = "kein Foto!"))),
            "Buchung ohne Anschaffung" to backup(entries = listOf(entry().copy(purchaseId = 9))),
            "doppelte Anschaffung" to backup(purchases = listOf(purchase(), purchase())),
            "doppelte Position" to backup(
                purchases = listOf(
                    purchase().copy(items = listOf(item())),
                    purchase(id = 2).copy(items = listOf(item())),
                ),
            ),
            "Position zu teuer" to
                backup(purchases = listOf(purchase().copy(items = listOf(item(cents = Long.MAX_VALUE))))),
            "Anschaffung zu teuer" to backup(purchases = listOf(purchase(cents = Long.MAX_VALUE))),
            "Leihe im Jahr 0" to backup(loans = listOf(loan(lentOn = LocalDate.of(0, 1, 1)))),
        ).forEach { (name, file) ->
            assertWithMessage(name).that(BackupCodec.decode(BackupCodec.encode(file)))
                .isEqualTo(BackupReading.Rejected(BackupProblem.DAMAGED))
        }
    }

    @Test
    fun `Sicherungen aus Version 1 und 2 haben keine Anschaffungen und bleiben gültig`() {
        val old = backup(loans = emptyList(), purchases = emptyList())
        listOf(1, 2).forEach { version ->
            val text = BackupCodec.encode(old).decodeToString()
                .replace("\"version\": 3", "\"version\": $version")
                .replace(Regex(",\\s*\"(loans|purchases)\": \\[\\s*]"), "")
                .replace(Regex(",\\s*\"purchaseId\": null"), "")

            listOf("loans", "purchases", "purchaseId").forEach { assertThat(text).doesNotContain(it) }
            assertThat(BackupCodec.decode(text.encodeToByteArray()))
                .isEqualTo(BackupReading.Valid(old.copy(version = version)))
        }
    }

    @Test
    fun `mehrere Personen ohne Kontakt und eine leere Sicherung sind gültig`() {
        listOf(
            backup(persons = listOf(person(1), person(2))),
            backup(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            backup(loans = listOf(loan(photo = null))),
            backup(entries = listOf(entry().copy(purchaseId = 1))),
        ).forEach { assertThat(BackupCodec.decode(BackupCodec.encode(it))).isEqualTo(BackupReading.Valid(it)) }
    }
}
