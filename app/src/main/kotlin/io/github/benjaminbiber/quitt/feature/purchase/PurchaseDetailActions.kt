package io.github.benjaminbiber.quitt.feature.purchase

import io.github.benjaminbiber.quitt.data.model.PurchaseItemId

/** Was sich auf der Seite einer Anschaffung tun lässt. */
class PurchaseDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onAddItem: () -> Unit = {},
    val onOpenItem: (PurchaseItemId) -> Unit = {},
    val onDistribute: () -> Unit = {},
)
