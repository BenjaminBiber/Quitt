package io.github.benjaminbiber.quitt.feature.purchase

/** Was sich auf der Seite „Position“ tun lässt. */
class PurchaseItemEditorActions(
    val onChange: (PurchaseDraft.() -> PurchaseDraft) -> Unit = {},
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
