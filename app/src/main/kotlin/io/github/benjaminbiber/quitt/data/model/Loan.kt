package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanStatus
import java.time.Instant
import java.time.LocalDate

/**
 * Etwas, das ich verliehen ([LoanDirection.LENT]) oder mir geliehen habe ([LoanDirection.BORROWED]). Es hat einen
 * [title], ein Foto ([photoUri]) oder beides; [reason] ist leer, wenn kein Grund angegeben ist. [dueOn] ist der Tag,
 * bis zu dem es zurück sein soll, [returnedOn] der Tag, an dem es zurückkam.
 */
data class Loan(
    val id: LoanId,
    val personId: PersonId,
    val direction: LoanDirection,
    val title: String,
    val reason: String,
    val photoUri: String?,
    val lentOn: LocalDate,
    val dueOn: LocalDate?,
    val returnedOn: LocalDate?,
    val createdAt: Instant,
) {
    val isReturned: Boolean get() = returnedOn != null

    fun status(today: LocalDate): LoanStatus = LoanStatus.of(dueOn, returnedOn, today)

    companion object {
        /** Was zuerst zurück sein soll, zuerst; ohne Frist am Ende, dort was am längsten weg ist zuerst. */
        val byDue: Comparator<Loan> = compareBy<Loan, LocalDate?>(nullsLast()) { it.dueOn }
            .thenBy { it.lentOn }
            .thenBy { it.id.value }
    }
}
