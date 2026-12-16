package io.github.benjaminbiber.quitt.feature.backup

/** [busy]: Es wird gerade gelesen oder geschrieben. Mit [preview] fragt die Seite, ob alles ersetzt werden soll. */
data class BackupState(
    val busy: Boolean = false,
    val preview: BackupPreview? = null,
    val message: BackupMessage? = null,
)
