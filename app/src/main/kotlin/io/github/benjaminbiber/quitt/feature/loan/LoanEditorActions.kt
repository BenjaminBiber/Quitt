package io.github.benjaminbiber.quitt.feature.loan

/** Was sich im Editor „Verleihen“ tun lässt. */
class LoanEditorActions(
    val onChange: (LoanDraft.() -> LoanDraft) -> Unit = {},
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onPickPerson: () -> Unit = {},
    val onTakePhoto: () -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onMarkReturned: () -> Unit = {},
    val onMarkOpen: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
