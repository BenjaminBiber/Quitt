package io.github.benjaminbiber.quitt.data.backup

import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * Verliehenes oder Geliehenes in einer Sicherung (seit Version 2). [photo] ist das verkleinerte JPEG als Base64,
 * damit eine Sicherung eine einzige Datei bleibt; `null` ohne Foto.
 */
@Serializable
data class BackupLoan(
    val id: Long,
    val personId: Long,
    val direction: LoanDirection,
    val title: String,
    val reason: String = "",
    val photo: String? = null,
    @Serializable(with = LocalDateSerializer::class) val lentOn: LocalDate,
    @Serializable(with = LocalDateSerializer::class) val dueOn: LocalDate? = null,
    @Serializable(with = LocalDateSerializer::class) val returnedOn: LocalDate? = null,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
)
