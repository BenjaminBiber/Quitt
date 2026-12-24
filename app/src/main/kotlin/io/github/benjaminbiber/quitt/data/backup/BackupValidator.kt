package io.github.benjaminbiber.quitt.data.backup

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Base64
import kotlin.math.absoluteValue

/**
 * Prüft, was das Format allein nicht sichert: eindeutige IDs, gültige Verweise und Werte, mit denen die App rechnen
 * kann. Die Grenzen liegen weit über allem, was sich in Quitt eingeben lässt; eine echte Sicherung scheitert nie daran.
 */
internal object BackupValidator {
    private const val MAX_CENTS = 1_000_000_000_000L
    private const val MAX_INTERVAL = 999
    private val ids = 1L..Int.MAX_VALUE
    private val years = 1900..2999

    fun isValid(file: BackupFile): Boolean {
        val personIds = file.persons.map { it.id }.toSet()
        val orderIds = file.standingOrders.map { it.id }.toSet()
        val purchaseIds = file.purchases.map { it.id }.toSet()
        return isValid(file.createdAt) &&
            file.persons.all { it.id in ids && isValid(it.createdAt) } &&
            file.standingOrders.all { it.personId in personIds && isValid(it) } &&
            file.entries.all {
                it.personId in personIds &&
                    (it.standingOrderId == null || it.standingOrderId in orderIds) &&
                    (it.purchaseId == null || it.purchaseId in purchaseIds) &&
                    isValid(it)
            } &&
            file.loans.all { it.personId in personIds && isValid(it) } &&
            file.purchases.all { isValid(it) } &&
            hasNoDuplicates(file)
    }

    private fun hasNoDuplicates(file: BackupFile): Boolean = file.persons.isUnique { it.id } &&
        file.persons.isUnique { it.contactLookupKey } &&
        file.standingOrders.isUnique { it.id } &&
        file.entries.isUnique { it.id } &&
        file.loans.isUnique { it.id } &&
        file.purchases.isUnique { it.id } &&
        file.purchases.flatMap { it.items }.isUnique { it.id } &&
        file.entries.isUnique { entry ->
            // Ein Termin eines Dauerauftrags ist höchstens einmal gebucht.
            entry.standingOrderId?.let { order -> entry.occurrenceDate?.let { order to it } }
        }

    private fun isValid(entry: BackupEntry): Boolean = entry.id in ids &&
        isValid(entry.amountCents) &&
        isValid(entry.date) &&
        isValid(entry.occurrenceDate) &&
        isValid(entry.createdAt) &&
        (entry.split == null || (isValid(entry.split.totalCents) && entry.split.partyCount >= 1))

    private fun isValid(order: BackupStandingOrder): Boolean = order.id in ids &&
        isValid(order.amountCents) &&
        order.interval in 1..MAX_INTERVAL &&
        isValid(order.startDate) &&
        isValid(order.endDate) &&
        (order.endCount == null || (order.endCount >= 1 && order.endDate == null)) &&
        isValid(order.processedUntil) &&
        isValid(order.createdAt)

    private fun isValid(loan: BackupLoan): Boolean = loan.id in ids &&
        isValid(loan.lentOn) &&
        isValid(loan.dueOn) &&
        isValid(loan.returnedOn) &&
        isValid(loan.createdAt) &&
        (loan.photo == null || isBase64(loan.photo))

    private fun isValid(purchase: BackupPurchase): Boolean = purchase.id in ids &&
        isValid(purchase.amountCents) &&
        isValid(purchase.date) &&
        isValid(purchase.createdAt) &&
        purchase.items.all { it.id in ids && isValid(it.amountCents) && isValid(it.date) && isValid(it.createdAt) }

    private fun isBase64(text: String): Boolean = try {
        Base64.getDecoder().decode(text).isNotEmpty()
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun isValid(cents: Long): Boolean = cents.absoluteValue in 0..MAX_CENTS

    private fun isValid(date: LocalDate?): Boolean = date == null || date.year in years

    private fun isValid(instant: Instant): Boolean = instant >= EARLIEST && instant < LATEST

    private val EARLIEST = LocalDate.of(years.first, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC)
    private val LATEST = LocalDate.of(years.last, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC)

    /** `null` zählt nicht mit, wie bei einem eindeutigen Index. */
    private fun <T> List<T>.isUnique(key: (T) -> Any?): Boolean {
        val seen = HashSet<Any>()
        return all { item -> key(item)?.let(seen::add) ?: true }
    }
}
