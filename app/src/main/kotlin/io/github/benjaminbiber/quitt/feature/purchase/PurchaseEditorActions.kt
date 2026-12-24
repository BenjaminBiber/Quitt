package io.github.benjaminbiber.quitt.feature.purchase

/** Was sich auf der Seite tun lässt. */
class PurchaseEditorActions(
    val onChange: (PurchaseDraft.() -> PurchaseDraft) -> Unit = {},
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
