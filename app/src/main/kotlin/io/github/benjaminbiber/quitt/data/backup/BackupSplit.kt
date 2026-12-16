package io.github.benjaminbiber.quitt.data.backup

import kotlinx.serialization.Serializable

/** Angaben zur geteilten Ausgabe, zu der eine Buchung gehört. */
@Serializable
data class BackupSplit(val groupId: String, val totalCents: Long, val partyCount: Int)
