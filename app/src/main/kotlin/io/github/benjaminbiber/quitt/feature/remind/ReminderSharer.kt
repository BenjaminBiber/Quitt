package io.github.benjaminbiber.quitt.feature.remind

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Bereitet eine Erinnerung für das Teilen-Menü vor. Quitt verschickt selbst nichts. */
open class ReminderSharer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    /** `ACTION_SEND` mit [text] und, falls angegeben, dem GiroCode als PNG. */
    suspend fun intent(text: String, giroCode: Bitmap?): Intent {
        val image = withContext(Dispatchers.IO) {
            deleteOldFiles()
            giroCode?.let(::write)
        }
        return Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            if (image == null) {
                type = "text/plain"
            } else {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, image)
                // Erst ClipData gibt dem Teilen-Menü das Leserecht für die Vorschau.
                clipData = ClipData.newRawUri(null, image)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private val folder get() = File(context.cacheDir, "share")

    private fun deleteOldFiles() {
        folder.listFiles()?.forEach(File::delete)
    }

    private fun write(bitmap: Bitmap): Uri {
        folder.mkdirs()
        // Eigener Name je Bild, damit andere Apps keine alte Vorschau zeigen.
        val file = File(folder, "girocode-${clock.millis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return uriFor(file)
    }

    /** Adresse, unter der andere Apps [file] lesen dürfen. */
    protected open fun uriFor(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.share", file)
}
