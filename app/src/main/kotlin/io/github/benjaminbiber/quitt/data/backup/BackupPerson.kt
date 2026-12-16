package io.github.benjaminbiber.quitt.data.backup

import java.time.Instant
import kotlinx.serialization.Serializable

/** Person in einer Sicherung. */
@Serializable
data class BackupPerson(
    val id: Long,
    val name: String,
    val contactLookupKey: String? = null,
    val photoUri: String? = null,
    val phone: String? = null,
    val archived: Boolean = false,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
)
