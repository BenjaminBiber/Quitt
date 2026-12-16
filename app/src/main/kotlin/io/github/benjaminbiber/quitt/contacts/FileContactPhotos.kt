package io.github.benjaminbiber.quitt.contacts

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Legt die Kopien im privaten Speicher der App ab. Der Dateiname ist der Hash des Bildes: Ein neues Foto
 * bekommt damit eine neue Adresse, und der Bildspeicher der Oberfläche zeigt nie ein veraltetes.
 */
class FileContactPhotos(private val context: Context, private val io: CoroutineDispatcher) : ContactPhotos {
    private val folder: File get() = File(context.filesDir, FOLDER)

    override suspend fun keep(photoUri: String): String? = withContext(io) {
        val bytes = read(photoUri) ?: return@withContext null
        val target = File(folder, bytes.sha256())
        if (target.exists() || write(target, bytes)) target.address() else null
    }

    override suspend fun retainOnly(used: suspend () -> Collection<String>) = withContext(io) {
        val copies = folder.listFiles().orEmpty()
        if (copies.isEmpty()) return@withContext
        val keep = used().toSet()
        copies.filter { it.address() !in keep }.forEach { it.delete() }
    }

    private fun read(photoUri: String): ByteArray? = try {
        context.contentResolver.openInputStream(photoUri.toUri())?.use { it.readBytes() }?.takeIf { it.isNotEmpty() }
    } catch (e: Exception) {
        // Ohne Freigabe oder ohne Bild wirft jedes Adressbuch anderes; dann bleibt es beim bisherigen Foto.
        Log.w(TAG, "Kontaktfoto nicht lesbar", e)
        null
    }

    /** Erst daneben schreiben, dann umbenennen: So liegt unter dem Hash nie ein halbes Bild. */
    private fun write(target: File, bytes: ByteArray): Boolean = try {
        folder.mkdirs()
        val draft = File(folder, "${target.name}.tmp")
        draft.writeBytes(bytes)
        draft.renameTo(target)
    } catch (e: IOException) {
        Log.w(TAG, "Kontaktfoto nicht gespeichert", e)
        false
    }

    private fun File.address(): String = Uri.fromFile(this).toString()

    private fun ByteArray.sha256(): String =
        MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }

    private companion object {
        const val FOLDER = "contact-photos"
        const val TAG = "ContactPhotos"
    }
}
