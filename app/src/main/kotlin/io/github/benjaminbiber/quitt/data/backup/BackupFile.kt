package io.github.benjaminbiber.quitt.data.backup

import java.time.Instant
import kotlinx.serialization.Serializable

/**
 * Inhalt einer Sicherungsdatei, bewusst getrennt von den Tabellen: Das Format bleibt lesbar, auch wenn sich die
 * Datenbank ändert. Feldnamen sind Teil des Formats; wer sie ändert, erhöht [VERSION] und liest alte Dateien weiter.
 * Version 2 bringt [loans]; eine ältere App lehnt solche Dateien ab, statt das Ausgeliehene still zu verlieren.
 * Version 3 bringt [purchases], aus demselben Grund mit neuer Nummer.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = VERSION,
    @Serializable(with = InstantSerializer::class) val createdAt: Instant,
    val persons: List<BackupPerson>,
    val entries: List<BackupEntry>,
    val standingOrders: List<BackupStandingOrder>,
    val loans: List<BackupLoan> = emptyList(),
    val purchases: List<BackupPurchase> = emptyList(),
) {
    companion object {
        const val FORMAT = "quitt-backup"
        const val VERSION = 3
    }
}
