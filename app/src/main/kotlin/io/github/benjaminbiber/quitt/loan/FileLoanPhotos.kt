package io.github.benjaminbiber.quitt.loan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import io.github.benjaminbiber.quitt.core.image.ImageScale
import io.github.benjaminbiber.quitt.core.image.ImageSize
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Legt die Fotos unter `files/loan-photos` ab, als JPEG mit höchstens [MAX_EDGE] Pixeln Kantenlänge und richtig
 * herum gedreht. Der Dateiname ist der Hash des Bildes: Gleiches Bild, gleiche Adresse.
 */
class FileLoanPhotos(private val context: Context, private val io: CoroutineDispatcher, private val clock: Clock) :
    LoanPhotos {
    private val folder: File get() = File(context.filesDir, FOLDER)

    override suspend fun keep(source: String): String? = withContext(io) { shrink(source.toUri())?.let(::save) }

    override suspend fun store(jpeg: ByteArray): String? = withContext(io) { jpeg.takeIf(::isImage)?.let(::save) }

    override suspend fun read(address: String): ByteArray? = withContext(io) {
        val file = fileOf(address) ?: return@withContext null
        try {
            file.takeIf { it.isFile }?.readBytes()
        } catch (e: IOException) {
            Log.w(TAG, "Foto nicht lesbar", e)
            null
        }
    }

    override suspend fun retainOnly(keepSince: Instant, used: suspend () -> Collection<String>) = withContext(io) {
        val copies = folder.listFiles().orEmpty().filter { it.lastModified() < keepSince.toEpochMilli() }
        if (copies.isEmpty()) return@withContext
        val keep = used().toSet()
        copies.filter { it.address() !in keep }.forEach { it.delete() }
    }

    /** Verkleinert beim Lesen, so weit es geht, und dann genau auf [MAX_EDGE]. */
    private fun shrink(uri: Uri): ByteArray? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            val options = BitmapFactory.Options().apply {
                inSampleSize = ImageScale.sampleSize(ImageSize(bounds.outWidth, bounds.outHeight), MAX_EDGE)
            }
            open(uri).use { BitmapFactory.decodeStream(it, null, options) }?.let { decoded ->
                val upright = upright(decoded, orientation(uri))
                ByteArrayOutputStream().use { out ->
                    upright.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
                    out.toByteArray()
                }
            }
        }
    } catch (e: Exception) {
        // Jede Galerie und jede Kamera-App wirft anderes; für den Nutzer heißt es immer: anderes Foto wählen.
        Log.w(TAG, "Foto nicht lesbar", e)
        null
    }

    private fun open(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw IOException("Kein Inhalt hinter $uri")

    /** Drehung aus den EXIF-Daten; ohne lesbare Daten bleibt das Bild, wie es ist. */
    private fun orientation(uri: Uri): Int = try {
        open(uri).use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    } catch (e: IOException) {
        Log.w(TAG, "EXIF nicht lesbar", e)
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun upright(bitmap: Bitmap, orientation: Int): Bitmap {
        val target = ImageScale.fit(ImageSize(bitmap.width, bitmap.height), MAX_EDGE)
        val matrix = Matrix().apply {
            postScale(target.width.toFloat() / bitmap.width, target.height.toFloat() / bitmap.height)
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    postScale(-1f, 1f)
                }
            }
        }
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun isImage(bytes: ByteArray): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    /**
     * Erst daneben schreiben, dann umbenennen: So liegt unter dem Hash nie ein halbes Bild. Eine schon vorhandene
     * Kopie gilt als frisch abgelegt, damit das Aufräumen sie nicht gleich wieder löscht.
     */
    private fun save(bytes: ByteArray): String? = try {
        folder.mkdirs()
        val target = File(folder, "${bytes.sha256()}.jpg")
        if (!target.exists()) {
            val draft = File(folder, "${target.name}.tmp")
            draft.writeBytes(bytes)
            if (!draft.renameTo(target)) throw IOException("Umbenennen gescheitert")
        }
        target.setLastModified(clock.millis())
        target.address()
    } catch (e: IOException) {
        Log.w(TAG, "Foto nicht gespeichert", e)
        null
    }

    /** Nur Adressen aus dem eigenen Ordner; alles andere geht diese Klasse nichts an. */
    private fun fileOf(address: String): File? {
        val uri = address.toUri()
        if (uri.scheme != "file") return null
        val file = File(uri.path ?: return null)
        return file.takeIf { it.parentFile?.canonicalPath == folder.canonicalPath }
    }

    private fun File.address(): String = Uri.fromFile(this).toString()

    private fun ByteArray.sha256(): String =
        MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }

    companion object {
        /** Längste Kante in Pixeln: scharf genug, um Kratzer zu erkennen, klein genug für viele Fotos. */
        const val MAX_EDGE = 1024
        private const val QUALITY = 80
        private const val FOLDER = "loan-photos"
        private const val TAG = "LoanPhotos"
    }
}
