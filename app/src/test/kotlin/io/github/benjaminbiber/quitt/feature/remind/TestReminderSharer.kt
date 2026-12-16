package io.github.benjaminbiber.quitt.feature.remind

import android.content.Context
import android.net.Uri
import io.github.benjaminbiber.quitt.data.Fixtures
import java.io.File
import org.robolectric.Shadows.shadowOf

/**
 * `FileProvider` vergleicht Pfade mit „/“ und findet deshalb unter Windows keinen freigegebenen Ordner.
 * Nur dort entsteht die Adresse von Hand; auf Linux (CI) läuft der echte Weg.
 */
class TestReminderSharer(private val context: Context) : ReminderSharer(context, Fixtures.clock) {
    override fun uriFor(file: File): Uri {
        if (File.separatorChar == '/') return super.uriFor(file)
        val uri = Uri.parse("content://${context.packageName}.share/share/${file.name}")
        shadowOf(context.contentResolver).registerInputStream(uri, file.inputStream())
        return uri
    }
}
