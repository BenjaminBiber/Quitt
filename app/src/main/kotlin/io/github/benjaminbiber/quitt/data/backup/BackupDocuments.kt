package io.github.benjaminbiber.quitt.data.backup

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject

/** Liest und schreibt die Dateien, die der Nutzer im Dialog des Systems gewählt hat. */
class BackupDocuments @Inject constructor(@ApplicationContext private val context: Context) {
    /** Der ganze Inhalt oder `null`, wenn er größer als [limit] ist. */
    fun read(source: Uri, limit: Int = MAX_BYTES): ByteArray? {
        val input = context.contentResolver.openInputStream(source) ?: throw IOException("Datei nicht lesbar")
        return input.use {
            // Die Größenangabe des Anbieters kann fehlen oder falsch sein, deshalb zählt nur, was wirklich ankommt.
            val result = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var count = it.read(buffer)
            while (count >= 0) {
                if (result.size() + count > limit) return@use null
                result.write(buffer, 0, count)
                count = it.read(buffer)
            }
            result.toByteArray()
        }
    }

    /** Ersetzt den Inhalt; `wt` kürzt eine vorhandene Datei, damit kein Rest der alten stehen bleibt. */
    fun write(target: Uri, bytes: ByteArray) {
        val output =
            context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("Datei nicht schreibbar")
        output.use { it.write(bytes) }
    }

    companion object {
        /** Reicht für einige Hundert Fotos von Ausgeliehenem und passt noch sicher in den Speicher. */
        const val MAX_BYTES = 50 * 1024 * 1024
    }
}
