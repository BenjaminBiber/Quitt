package io.github.benjaminbiber.quitt.loan

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Ziel für ein Foto aus der Kamera-App: eine Datei unter `cache/camera`, die die Kamera über eine `content://`-Adresse
 * beschreiben darf. Ohne eigene Kamera-Berechtigung, die Kamera-App fragt selbst.
 */
object CameraFiles {
    private const val FOLDER = "camera"

    /** Räumt frühere Aufnahmen weg: Sie sind längst als verkleinerte Kopie abgelegt oder verworfen. */
    fun newTarget(context: Context): Uri {
        val folder = File(context.cacheDir, FOLDER)
        folder.listFiles()?.forEach { it.delete() }
        folder.mkdirs()
        val file = File(folder, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    }
}
