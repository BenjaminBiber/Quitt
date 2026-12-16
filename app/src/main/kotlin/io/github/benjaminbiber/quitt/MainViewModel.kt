package io.github.benjaminbiber.quitt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Einstellungen für den Rahmen der App; `null`, bis sie geladen sind. Übersteht das Drehen. */
@HiltViewModel
class MainViewModel @Inject constructor(repository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<Settings?> = repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
