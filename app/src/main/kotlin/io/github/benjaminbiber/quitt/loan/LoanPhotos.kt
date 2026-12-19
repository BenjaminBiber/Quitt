package io.github.benjaminbiber.quitt.loan

import java.time.Instant

/**
 * Fotos von Verliehenem im privaten Speicher der App. Jedes Bild wird beim Ablegen verkleinert, damit auch viele
 * Fotos wenig Platz brauchen und in eine Sicherung passen.
 */
interface LoanPhotos {
    /** Liest das Bild hinter [source] (`content://` oder `file://`), verkleinert es und legt es ab; sonst `null`. */
    suspend fun keep(source: String): String?

    /** Legt ein schon verkleinertes JPEG ab, etwa aus einer Sicherung. `null`, wenn es kein lesbares Bild ist. */
    suspend fun store(jpeg: ByteArray): String?

    /** Inhalt einer abgelegten Kopie; `null`, wenn es sie nicht gibt oder [address] nicht von hier stammt. */
    suspend fun read(address: String): ByteArray?

    /** Löscht alle Kopien, die nicht in [used] stehen und vor [keepSince] zuletzt abgelegt wurden. */
    suspend fun retainOnly(keepSince: Instant, used: suspend () -> Collection<String>)

    /** Legt nichts ab, für Tests ohne Dateien. */
    object None : LoanPhotos {
        override suspend fun keep(source: String): String? = null

        override suspend fun store(jpeg: ByteArray): String? = null

        override suspend fun read(address: String): ByteArray? = null

        override suspend fun retainOnly(keepSince: Instant, used: suspend () -> Collection<String>) = Unit
    }
}
