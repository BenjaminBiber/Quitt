package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.data.model.Purchase
import java.time.LocalDate

/**
 * Was der Editor zeigt. [baseline] ist der Entwurf vor der ersten Eingabe, [purchase] die Anschaffung, die gerade
 * geändert wird, sonst `null`.
 */
data class PurchaseEditorState(
    val draft: PurchaseDraft,
    val today: LocalDate,
    val baseline: PurchaseDraft = draft,
    val editing: Boolean = false,
    val purchase: Purchase? = null,
    val status: PurchaseEditorStatus = PurchaseEditorStatus.READY,
) {
    val isDirty: Boolean get() = draft != baseline

    val canSave: Boolean get() = status == PurchaseEditorStatus.READY && draft.isComplete
}
