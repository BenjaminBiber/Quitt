package io.github.benjaminbiber.quitt.data.repo

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.recurrence.Recurrence
import io.github.benjaminbiber.quitt.core.recurrence.RecurrenceEnd
import io.github.benjaminbiber.quitt.data.db.EntryEntity
import io.github.benjaminbiber.quitt.data.db.PersonBalanceRow
import io.github.benjaminbiber.quitt.data.db.PersonEntity
import io.github.benjaminbiber.quitt.data.db.RecurrenceEndKind
import io.github.benjaminbiber.quitt.data.db.StandingOrderEntity
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewEntry
import io.github.benjaminbiber.quitt.data.model.NewStandingOrder
import io.github.benjaminbiber.quitt.data.model.Person
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.model.StandingOrder
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import java.time.Instant
import java.time.LocalDate

internal fun PersonEntity.toModel(): Person = Person(
    id = PersonId(id),
    name = name,
    contactLookupKey = contactLookupKey,
    photoUri = photoUri,
    phone = phone,
    archived = archived,
    createdAt = Instant.ofEpochMilli(createdAt),
    nameEdited = nameEdited,
)

internal fun Person.toEntity(): PersonEntity = PersonEntity(
    id = id.value,
    name = name,
    contactLookupKey = contactLookupKey,
    photoUri = photoUri,
    phone = phone,
    archived = archived,
    createdAt = createdAt.toEpochMilli(),
    nameEdited = nameEdited,
)

internal fun PersonBalanceRow.toModel(): PersonBalance = PersonBalance(
    person = person.toModel(),
    balance = Money(balanceCents),
    entryCount = entryCount,
    lastEntryTitle = lastEntryTitle,
    lastEntryDate = lastEntryEpochDay?.let(LocalDate::ofEpochDay),
)

internal fun EntryEntity.toModel(): Entry = Entry(
    id = EntryId(id),
    personId = PersonId(personId),
    kind = kind,
    amount = Money(amountCents),
    title = title,
    category = category,
    date = LocalDate.ofEpochDay(dateEpochDay),
    split = splitInfo(),
    standingOrderId = standingOrderId?.let(::StandingOrderId),
    occurrenceDate = occurrenceEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
    purchaseId = purchaseId?.let(::PurchaseId),
)

private fun EntryEntity.splitInfo(): SplitInfo? {
    val groupId = splitGroupId ?: return null
    val total = splitTotalCents ?: return null
    val count = splitPartyCount ?: return null
    return SplitInfo(groupId, Money(total), count)
}

internal fun Entry.toEntity(): EntryEntity = EntryEntity(
    id = id.value,
    personId = personId.value,
    kind = kind,
    amountCents = amount.cents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    splitGroupId = split?.groupId,
    splitTotalCents = split?.total?.cents,
    splitPartyCount = split?.partyCount,
    standingOrderId = standingOrderId?.value,
    occurrenceEpochDay = occurrenceDate?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
    purchaseId = purchaseId?.value,
)

internal fun NewEntry.toEntity(createdAt: Instant): EntryEntity = EntryEntity(
    personId = personId.value,
    kind = kind,
    amountCents = amount.cents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    splitGroupId = split?.groupId,
    splitTotalCents = split?.total?.cents,
    splitPartyCount = split?.partyCount,
    standingOrderId = standingOrderId?.value,
    occurrenceEpochDay = occurrenceDate?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
    purchaseId = purchaseId?.value,
)

internal fun StandingOrderEntity.toModel(): StandingOrder = StandingOrder(
    id = StandingOrderId(id),
    personId = PersonId(personId),
    amount = Money(amountCents),
    title = title,
    category = category,
    recurrence = Recurrence(
        start = LocalDate.ofEpochDay(startEpochDay),
        frequency = frequency,
        interval = interval,
        end = recurrenceEnd(),
    ),
    mode = mode,
    paused = paused,
    processedUntil = processedUntilEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

private fun StandingOrderEntity.recurrenceEnd(): RecurrenceEnd = when (endKind) {
    RecurrenceEndKind.NEVER -> RecurrenceEnd.Never
    RecurrenceEndKind.ON -> RecurrenceEnd.On(LocalDate.ofEpochDay(requireNotNull(endEpochDay)))
    RecurrenceEndKind.AFTER -> RecurrenceEnd.After(requireNotNull(endCount))
}

internal val RecurrenceEnd.kind: RecurrenceEndKind
    get() = when (this) {
        RecurrenceEnd.Never -> RecurrenceEndKind.NEVER
        is RecurrenceEnd.On -> RecurrenceEndKind.ON
        is RecurrenceEnd.After -> RecurrenceEndKind.AFTER
    }

internal val RecurrenceEnd.epochDay: Long? get() = (this as? RecurrenceEnd.On)?.date?.toEpochDay()

internal val RecurrenceEnd.count: Int? get() = (this as? RecurrenceEnd.After)?.count

internal fun NewStandingOrder.toEntity(createdAt: Instant): StandingOrderEntity = StandingOrderEntity(
    personId = personId.value,
    amountCents = amount.cents,
    title = title,
    category = category,
    frequency = recurrence.frequency,
    interval = recurrence.interval,
    startEpochDay = recurrence.start.toEpochDay(),
    endKind = recurrence.end.kind,
    endEpochDay = recurrence.end.epochDay,
    endCount = recurrence.end.count,
    mode = mode,
    paused = false,
    processedUntilEpochDay = null,
    createdAt = createdAt.toEpochMilli(),
)
