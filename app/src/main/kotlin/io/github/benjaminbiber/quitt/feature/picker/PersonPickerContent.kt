package io.github.benjaminbiber.quitt.feature.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.ui.components.DialogButton
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.PersonAvatar
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.QuittButtonStyle
import io.github.benjaminbiber.quitt.ui.components.QuittChip
import io.github.benjaminbiber.quitt.ui.components.SectionLabel
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors
import io.github.benjaminbiber.quitt.ui.theme.balanceColors

internal const val PICKER_SEARCH = "picker_search"

/** Zustandsloser Picker; [PersonPickerScreen] verdrahtet ihn mit ViewModel und Berechtigung. */
@Composable
fun PersonPickerContent(
    state: PersonPickerUiState,
    multiple: Boolean,
    permission: ContactPermission,
    actions: PersonPickerActions,
    modifier: Modifier = Modifier,
) {
    var nameDialog by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    ScrollUpAfterSearch(state.query, listState)
    PageScaffold(
        title = stringResource(if (multiple) R.string.picker_title_multiple else R.string.picker_title_single),
        onBack = actions.onBack,
        // Nach einer Suche ist die Tastatur noch offen; der Knopf muss darüber stehen.
        modifier = modifier.imePadding(),
        bottomBar = {
            if (multiple && state.selected.isNotEmpty()) {
                QuittButton(
                    text = pluralStringResource(R.plurals.picker_confirm, state.selected.size, state.selected.size),
                    onClick = actions.onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                        .heightIn(min = 58.dp),
                )
            }
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding), state = listState) {
            item(key = "search") { SearchField(state.query, actions.onQueryChange) }
            if (multiple && state.selected.isNotEmpty()) {
                item(key = "chips") { SelectedChips(state.selected, actions.onItemClick) }
            }
            state.createName?.let { name ->
                item(key = "create") { CreateRow(name) { actions.onCreate(name) } }
            }
            if (permission != ContactPermission.Granted) {
                item(key = "permission") { PermissionPanel(permission, actions) { nameDialog = true } }
            }
            section("recent", R.string.picker_recent, state.recent, state, actions.onItemClick)
            section("all", R.string.picker_all, state.items, state, actions.onItemClick)
        }
    }
    if (nameDialog) {
        NameDialog(
            onDismiss = { nameDialog = false },
            onCreate = {
                nameDialog = false
                actions.onCreate(it)
            },
        )
    }
}

/** Ist die Suche wieder leer, stehen Suchfeld und Auswahl oben, auch wenn die Treffer gescrollt waren. */
@Composable
private fun ScrollUpAfterSearch(query: String, listState: LazyListState) {
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        if (searching && query.isEmpty()) listState.scrollToItem(0)
        searching = query.isNotEmpty()
    }
}

private fun LazyListScope.section(
    key: String,
    label: Int,
    items: List<PickerItem>,
    state: PersonPickerUiState,
    onClick: (PickerItem) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "label_$key") { SectionLabel(stringResource(label)) }
    items(items, key = { "${key}_${it.key}" }) { PickerRow(it, state.isSelected(it), onClick) }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.picker_search)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = quittFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag(PICKER_SEARCH),
    )
}

@Composable
private fun SelectedChips(selected: List<PickerItem>, onRemove: (PickerItem) -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        selected.forEach { item ->
            val remove = stringResource(R.string.picker_remove, item.name)
            QuittChip(
                text = item.name,
                selected = true,
                onClick = { onRemove(item) },
                modifier = Modifier.semantics { stateDescription = remove },
                leading = { PersonAvatar(item.name, item.photoUri, size = 24.dp) },
            )
        }
    }
}

@Composable
private fun CreateRow(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.balanceColors.incomingText)
        Text(
            text = stringResource(R.string.picker_create, name),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.balanceColors.incomingText,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun PermissionPanel(permission: ContactPermission, actions: PersonPickerActions, onNameOnly: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (permission == ContactPermission.NotAsked) {
                Text(
                    text = stringResource(R.string.picker_permission_explain),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                QuittButton(
                    text = stringResource(R.string.picker_permission_grant),
                    onClick = actions.onGrantPermission,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                QuittButton(
                    text = stringResource(R.string.picker_pick_single_contact),
                    onClick = actions.onPickSingleContact,
                    modifier = Modifier.fillMaxWidth(),
                )
                QuittButton(
                    text = stringResource(R.string.picker_name_only),
                    onClick = onNameOnly,
                    style = QuittButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (permission == ContactPermission.DeniedPermanently) {
                    QuittButton(
                        text = stringResource(R.string.picker_open_settings),
                        onClick = actions.onOpenSettings,
                        style = QuittButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerRow(item: PickerItem, selected: Boolean, onClick: (PickerItem) -> Unit) {
    val selectedText = stringResource(R.string.picker_selected)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onClick(item) }
            .semantics { if (selected) stateDescription = selectedText }
            .heightIn(min = 64.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PersonAvatar(item.name, item.photoUri)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Text(item.name, style = MaterialTheme.typography.titleMedium)
            item.phone?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.balanceColors.incomingText,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun NameDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.picker_name_only)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.picker_name_label)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = quittFieldColors(),
            )
        },
        confirmButton = {
            DialogButton(stringResource(R.string.picker_name_create), { onCreate(name) }, enabled = name.isNotBlank())
        },
        dismissButton = { DialogButton(stringResource(R.string.picker_name_cancel), onDismiss) },
    )
}
