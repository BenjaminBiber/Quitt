package io.github.benjaminbiber.quitt.feature.standing

/** Was sich im Editor „Dauerauftrag“ tun lässt. */
class StandingOrderEditorActions(
    val onChange: (StandingOrderDraft.() -> StandingOrderDraft) -> Unit = {},
    val onBack: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onPickPerson: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
