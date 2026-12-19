package io.github.benjaminbiber.quitt.data.db

import androidx.room.TypeConverter
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.data.model.BookingMode

/** Enums stehen als Name in der Datenbank, damit eine neue Reihenfolge nichts verschiebt. */
class Converters {
    @TypeConverter fun fromEntryKind(value: EntryKind): String = value.name

    @TypeConverter fun toEntryKind(value: String): EntryKind = EntryKind.valueOf(value)

    @TypeConverter fun fromCategory(value: Category): String = value.name

    @TypeConverter fun toCategory(value: String): Category = Category.valueOf(value)

    @TypeConverter fun fromFrequency(value: Frequency): String = value.name

    @TypeConverter fun toFrequency(value: String): Frequency = Frequency.valueOf(value)

    @TypeConverter fun fromBookingMode(value: BookingMode): String = value.name

    @TypeConverter fun toBookingMode(value: String): BookingMode = BookingMode.valueOf(value)

    @TypeConverter fun fromEndKind(value: RecurrenceEndKind): String = value.name

    @TypeConverter fun toEndKind(value: String): RecurrenceEndKind = RecurrenceEndKind.valueOf(value)

    @TypeConverter fun fromLoanDirection(value: LoanDirection): String = value.name

    @TypeConverter fun toLoanDirection(value: String): LoanDirection = LoanDirection.valueOf(value)
}
