package io.github.benjaminbiber.quitt.contacts

/** Private Kopien der Kontaktfotos, damit ein Foto den Kontakt überlebt (FR-04). */
interface ContactPhotos {
    /**
     * Kopiert das Foto und liefert die Adresse der Kopie; gleiches Bild, gleiche Adresse.
     * `null`, wenn es sich nicht lesen oder ablegen lässt.
     */
    suspend fun keep(photoUri: String): String?

    /** Löscht alle Kopien, deren Adresse nicht in [used] steht. Ohne Kopien wird [used] gar nicht erst gefragt. */
    suspend fun retainOnly(used: suspend () -> Collection<String>)

    /** Kopiert nichts und lässt jede Adresse, wie sie ist. */
    object Uncopied : ContactPhotos {
        override suspend fun keep(photoUri: String): String = photoUri

        override suspend fun retainOnly(used: suspend () -> Collection<String>) = Unit
    }
}
