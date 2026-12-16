package io.github.benjaminbiber.quitt.feature.picker

/**
 * [recent] nur bei leerer Suche; [items] ohne die Personen aus [recent] und ohne Kontakte, die schon
 * eine Person sind. [createName] ist gesetzt, wenn die Suche nichts findet.
 */
data class PersonPickerUiState(
    val query: String = "",
    val recent: List<PickerItem> = emptyList(),
    val items: List<PickerItem> = emptyList(),
    val selected: List<PickerItem> = emptyList(),
    val createName: String? = null,
) {
    fun isSelected(item: PickerItem): Boolean = selected.any { it.key == item.key }
}
