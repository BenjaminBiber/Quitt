package io.github.benjaminbiber.quitt.feature.picker

/** Alles, was der Picker nach außen meldet. */
data class PersonPickerActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onItemClick: (PickerItem) -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCreate: (String) -> Unit = {},
    val onGrantPermission: () -> Unit = {},
    val onPickSingleContact: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)
