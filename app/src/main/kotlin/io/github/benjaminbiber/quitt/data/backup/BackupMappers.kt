package io.github.benjaminbiber.quitt.data.backup

import io.github.benjaminbiber.quitt.data.db.EntryEntity
import io.github.benjaminbiber.quitt.data.db.LoanEntity
import io.github.benjaminbiber.quitt.data.db.PersonEntity
import io.github.benjaminbiber.quitt.data.db.PurchaseEntity
import io.github.benjaminbiber.quitt.data.db.PurchaseItemEntity
import io.github.benjaminbiber.quitt.data.db.RecurrenceEndKind
import io.github.benjaminbiber.quitt.data.db.StandingOrderEntity
import java.time.Instant
import java.time.LocalDate

internal fun PersonEntity.toBackup(): BackupPerson = BackupPerson(
    id = id,
    name = name,
    contactLookupKey = contactLookupKey,
    photoUri = photoUri,
    phone = phone,
    archived = archived,
    createdAt = Instant.ofEpochMilli(createdAt),
    nameEdited = nameEdited,
)

internal fun BackupPerson.toEntity(): PersonEntity = PersonEntity(
    id = id,
    name = name,
    contactLookupKey = contactLookupKey,
    photoUri = photoUri,
    phone = phone,
    archived = archived,
    createdAt = createdAt.toEpochMilli(),
    nameEdited = nameEdited,
)

internal fun EntryEntity.toBackup(): BackupEntry = BackupEntry(
    id = id,
    personId = personId,
    kind = kind,
    amountCents = amountCents,
    title = title,
    category = category,
    date = LocalDate.ofEpochDay(dateEpochDay),
    split = splitGroupId?.let { group ->
        splitTotalCents?.let { total -> splitPartyCount?.let { count -> BackupSplit(group, total, count) } }
    },
    standingOrderId = standingOrderId,
    occurrenceDate = occurrenceEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
    purchaseId = purchaseId,
)

internal fun BackupEntry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    personId = personId,
    kind = kind,
    amountCents = amountCents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    splitGroupId = split?.groupId,
    splitTotalCents = split?.totalCents,
    splitPartyCount = split?.partyCount,
    standingOrderId = standingOrderId,
    occurrenceEpochDay = occurrenceDate?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
    purchaseId = purchaseId,
)

internal fun StandingOrderEntity.toBackup(): BackupStandingOrder = BackupStandingOrder(
    id = id,
    personId = personId,
    amountCents = amountCents,
    title = title,
    category = category,
    frequency = frequency,
    interval = interval,
    startDate = LocalDate.ofEpochDay(startEpochDay),
    endDate = endEpochDay.takeIf { endKind == RecurrenceEndKind.ON }?.let(LocalDate::ofEpochDay),
    endCount = endCount.takeIf { endKind == RecurrenceEndKind.AFTER },
    mode = mode,
    paused = paused,
    processedUntil = processedUntilEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun BackupStandingOrder.toEntity(): StandingOrderEntity = StandingOrderEntity(
    id = id,
    personId = personId,
    amountCents = amountCents,
    title = title,
    category = category,
    frequency = frequency,
    interval = interval,
    startEpochDay = startDate.toEpochDay(),
    endKind = when {
        endDate != null -> RecurrenceEndKind.ON
        endCount != null -> RecurrenceEndKind.AFTER
        else -> RecurrenceEndKind.NEVER
    },
    endEpochDay = endDate?.toEpochDay(),
    endCount = endCount,
    mode = mode,
    paused = paused,
    processedUntilEpochDay = processedUntil?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

/** [photo] ist das JPEG als Base64 oder `null`. */
internal fun LoanEntity.toBackup(photo: String?): BackupLoan = BackupLoan(
    id = id,
    personId = personId,
    direction = direction,
    title = title,
    reason = reason,
    photo = photo,
    lentOn = LocalDate.ofEpochDay(lentEpochDay),
    dueOn = dueEpochDay?.let(LocalDate::ofEpochDay),
    returnedOn = returnedEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

/** [photoUri] ist die neu abgelegte Kopie des Fotos oder `null`. */
internal fun BackupLoan.toEntity(photoUri: String?): LoanEntity = LoanEntity(
    id = id,
    personId = personId,
    direction = direction,
    title = title,
    reason = reason,
    photoUri = photoUri,
    lentEpochDay = lentOn.toEpochDay(),
    dueEpochDay = dueOn?.toEpochDay(),
    returnedEpochDay = returnedOn?.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

internal fun PurchaseEntity.toBackup(items: List<PurchaseItemEntity>): BackupPurchase = BackupPurchase(
    id = id,
    amountCents = amountCents,
    title = title,
    category = category,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
    items = items.map { it.toBackup() },
)

internal fun BackupPurchase.toEntity(): PurchaseEntity = PurchaseEntity(
    id = id,
    amountCents = amountCents,
    title = title,
    category = category,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)

private fun PurchaseItemEntity.toBackup(): BackupPurchaseItem = BackupPurchaseItem(
    id = id,
    amountCents = amountCents,
    title = title,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun BackupPurchaseItem.toEntity(purchaseId: Long): PurchaseItemEntity = PurchaseItemEntity(
    id = id,
    purchaseId = purchaseId,
    amountCents = amountCents,
    title = title,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt.toEpochMilli(),
)
