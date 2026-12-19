package io.github.benjaminbiber.quitt.data.model

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import java.time.LocalDate

/** Leihe vor dem Speichern, ohne id, Rückgabe und createdAt. */
data class NewLoan(
    val personId: PersonId,
    val direction: LoanDirection,
    val title: String,
    val reason: String,
    val photoUri: String?,
    val lentOn: LocalDate,
    val dueOn: LocalDate?,
)
