package io.github.benjaminbiber.quitt.feature.purchase

import java.time.LocalDate

/** Was der Editor „Position“ zeigt. [purchaseTitle] ist die Anschaffung, zu der sie gehört. */
data class PurchaseItemEditorState(
    val draft: PurchaseDraft,
    val today: LocalDate,
    val baseline: PurchaseDraft = draft,
    val editing: Boolean = false,
    val purchaseTitle: String = "",
    val status: PurchaseEditorStatus = PurchaseEditorStatus.READY,
) {
    val isDirty: Boolean get() = draft != baseline

    val canSave: Boolean get() = status == PurchaseEditorStatus.READY && draft.hasAmount
}
