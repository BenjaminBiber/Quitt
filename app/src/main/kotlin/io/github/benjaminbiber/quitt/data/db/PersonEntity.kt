package io.github.benjaminbiber.quitt.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Zeile der Tabelle `persons`. Ohne Kontakt ist [contactLookupKey] `null`; mehrere `null` sind erlaubt. */
@Entity(
    tableName = "persons",
    indices = [Index(value = ["contactLookupKey"], unique = true)],
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val contactLookupKey: String?,
    val photoUri: String?,
    val phone: String?,
    val archived: Boolean,
    /** Millisekunden seit 1970. */
    val createdAt: Long,
    /** Selbst vergebener Name; das Auffrischen aus dem Kontakt lässt ihn stehen. Seit Version 2. */
    @ColumnInfo(defaultValue = "0") val nameEdited: Boolean = false,
)
