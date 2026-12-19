package io.github.benjaminbiber.quitt.loan

import java.time.Instant

/**
 * Fotos im Speicher statt in Dateien. Die Adresse folgt aus dem Inhalt, wie bei [FileLoanPhotos]: Gleiches Bild,
 * gleiche Adresse, auch in einem zweiten Exemplar.
 */
class FakeLoanPhotos : LoanPhotos {
    val stored = mutableMapOf<String, ByteArray>()

    /** Was [keep] für eine Quelle liefert; fehlt sie, gilt das Bild als unlesbar. */
    val sources = mutableMapOf<String, ByteArray>()

    override suspend fun keep(source: String): String? = sources[source]?.let { store(it) }

    override suspend fun store(jpeg: ByteArray): String? {
        if (jpeg.isEmpty()) return null
        val address = "file:///fotos/${jpeg.contentHashCode()}.jpg"
        stored[address] = jpeg
        return address
    }

    override suspend fun read(address: String): ByteArray? = stored[address]

    override suspend fun retainOnly(keepSince: Instant, used: suspend () -> Collection<String>) {
        val keep = used().toSet()
        stored.keys.retainAll(keep)
    }
}
