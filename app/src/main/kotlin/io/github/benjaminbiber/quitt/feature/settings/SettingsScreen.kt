package io.github.benjaminbiber.quitt.feature.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.BuildConfig
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.lock.AuthResult
import io.github.benjaminbiber.quitt.ui.navigation.QuittNavigator
import io.github.benjaminbiber.quitt.ui.navigation.Route
import kotlinx.coroutines.launch

private const val SOURCE_URL = "https://github.com/BenjaminBiber/Quitt"

/** Design, App-Sperre, Wege zu Zahlungsdaten und Sicherung, Angaben zur App (FR-50, FR-51). */
@Composable
fun SettingsScreen(navigator: QuittNavigator) {
    val context = LocalContext.current.applicationContext
    val dependencies = remember(context) {
        EntryPointAccessors.fromApplication(context, SettingsEntryPoint::class.java)
    }
    val viewModel = viewModel {
        SettingsViewModel(
            dependencies.settingsRepository(),
            dependencies.appLockController(),
            dependencies.authenticator(),
        )
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshAvailability()
        onPauseOrDispose { }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? FragmentActivity
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val promptTitle = stringResource(R.string.settings_lock_prompt_enable)
    var lockError by remember { mutableStateOf<String?>(null) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    val onVersion = rememberDemoDataTrigger(dependencies.demoData().orElse(null))

    if (showLicenses) {
        LicensesPage(onBack = { showLicenses = false })
        return
    }
    SettingsContent(
        state = state,
        lockError = lockError,
        version = BuildConfig.VERSION_NAME,
        actions = SettingsActions(
            onBack = navigator::back,
            onTheme = viewModel::selectTheme,
            onNumberPad = viewModel::selectNumberPad,
            onLock = { enable ->
                lockError = null
                if (!enable) {
                    viewModel.disableLock()
                } else if (activity != null) {
                    scope.launch {
                        val result = viewModel.enableLock {
                            dependencies.authenticator().authenticate(activity, promptTitle)
                        }
                        lockError = (result as? AuthResult.Failed)?.message
                    }
                }
            },
            onPayment = { navigator.open(Route.PaymentDetailsEditor) },
            onBackup = { navigator.open(Route.BackupPage) },
            onSource = { uriHandler.openOrIgnore(SOURCE_URL) },
            onLicenses = { showLicenses = true },
            onVersion = onVersion,
        ),
    )
}

/** Ohne Browser auf dem Gerät passiert nichts, statt dass die App abstürzt. */
private fun UriHandler.openOrIgnore(uri: String) {
    try {
        openUri(uri)
    } catch (_: ActivityNotFoundException) {
        // Kein Browser installiert.
    } catch (_: IllegalArgumentException) {
        // So meldet Compose denselben Fall.
    }
}
