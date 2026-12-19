package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.data.db.LoanEntity
import io.github.benjaminbiber.quitt.data.model.Loan
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonId
import java.time.Instant
import java.time.LocalDate

internal fun LoanEntity.toModel(): Loan = Loan(
    id = LoanId(id),
    personId = PersonId(personId),
    direction = direction,
    title = title,
    reason = reason,
    photoUri = photoUri,
    lentOn = LocalDate.ofEpochDay(lentEpochDay),
    dueOn = dueEpochDay?.let(LocalDate::ofEpochDay),
    returnedOn = returnedEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun Loan.toEntity(): LoanEntity = LoanEntity(
    id = id.value,
    personId = personId.value,
    direction = direction,
    title = title,
    reason = reason,
    photoUri = photoUri,
    lentEpochDay = lentOn.toEpochDay(),
    dueEpochDay = dueOn?.toEpochDay(),
    returnedEpochDay = returnedOn?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

internal fun NewLoan.toEntity(createdAt: Instant): LoanEntity = LoanEntity(
    personId = personId.value,
    direction = direction,
    title = title,
    reason = reason,
    photoUri = photoUri,
    lentEpochDay = lentOn.toEpochDay(),
    dueEpochDay = dueOn?.toEpochDay(),
    returnedEpochDay = null,
    createdAt = createdAt.toEpochMilli(),
)
