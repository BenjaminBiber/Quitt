package io.github.benjaminbiber.quitt.feature.backup

/** Was in der gewählten Datei steckt; [date] ist fertig formatiert, etwa „16. Dezember“. */
data class BackupPreview(val persons: Int, val entries: Int, val date: String)
