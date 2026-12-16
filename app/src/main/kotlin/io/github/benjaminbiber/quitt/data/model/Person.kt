package io.github.benjaminbiber.quitt.data.model

import java.time.Instant

data class Person(
    val id: PersonId,
    val name: String,
    val contactLookupKey: String?,
    val photoUri: String?,
    val phone: String?,
    val archived: Boolean,
    val createdAt: Instant,
)
