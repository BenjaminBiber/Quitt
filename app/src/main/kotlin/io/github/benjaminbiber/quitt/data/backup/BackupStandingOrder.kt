package io.github.benjaminbiber.quitt.data.backup

import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.recurrence.Frequency
import io.github.benjaminbiber.quitt.data.model.BookingMode
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * Dauerauftrag in einer Sicherung. Ohne [endDate] und [endCount] läuft er unbegrenzt, beide zugleich sind ungültig.
 * [processedUntil] ist die Wassermarke, dank der nach dem Wiederherstellen nichts doppelt gebucht wird.
 */
@Serializable
data class BackupStandingOrder(
    val id: Long,
    val personId: Long,
    val amountCents: Long,
    val title: String,
    val category: Category,
    val frequency: Frequency,
    val interval: Int,
    @Serializable(with = LocalDateSerializer::class) val startDate: LocalDate,
    @Serializable(with = LocalDateSerializer::class) val endDate: LocalDate? = null,
    val endCount: Int? = null,
    val mode: BookingMode,
    val paused: Boolean,
    // Ohne Standardwert: Fehlt die Wassermarke, würde sonst alles ab dem Start noch einmal gebucht.
    @Serializable(with = LocalDateSerializer::class) val processedUntil: LocalDate?,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
)
