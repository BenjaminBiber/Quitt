package io.github.benjaminbiber.quitt.feature.backup

/** Was die Seite „Sicherung“ auslösen kann. */
class BackupActions(
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onRestore: () -> Unit = {},
    val onCsv: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)
