package io.github.benjaminbiber.quitt

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.lock.AppLockController
import io.github.benjaminbiber.quitt.lock.AppLockGate
import io.github.benjaminbiber.quitt.lock.BiometricAuthenticator
import io.github.benjaminbiber.quitt.lock.DeviceLockMissingDialog
import io.github.benjaminbiber.quitt.lock.LockState
import io.github.benjaminbiber.quitt.ui.components.LocalNumberPad
import io.github.benjaminbiber.quitt.ui.navigation.QuittApp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme
import javax.inject.Inject
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** `FragmentActivity`, weil `BiometricPrompt` sie verlangt. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var lock: AppLockController

    @Inject lateinit var authenticator: BiometricAuthenticator

    private val viewModel: MainViewModel by viewModels()

    /** Erst gesetzt, wenn Fenster und Systemleisten schon dazu passen. */
    private var settings by mutableStateOf<Settings?>(null)

    /** Was zuletzt komponiert wurde, siehe [holdOutdatedFrames]. */
    private var lockScreenShown = false

    private val isLocked: Boolean get() = settings?.appLock == true && lock.state.value == LockState.Locked

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { settings == null }
        enableEdgeToEdge()
        viewModel.settings.value?.let(::apply)
        lifecycleScope.launch { viewModel.settings.filterNotNull().collect(::apply) }
        setContent { settings?.let { Content(it) } }
        holdOutdatedFrames()
    }

    /** Nach der Rückkehr stünde für einen Augenblick noch der alte Inhalt da: erst zeichnen, wenn die Sperre steht. */
    private fun holdOutdatedFrames() {
        findViewById<View>(android.R.id.content).viewTreeObserver.addOnPreDrawListener { !isLocked || lockScreenShown }
    }

    override fun onStart() {
        super.onStart()
        lock.onForeground()
        lifecycleScope.launch { lock.releaseIfDeviceLockMissing() }
    }

    override fun onStop() {
        lock.onBackground()
        super.onStop()
    }

    /** Der Schutz des Fensters steht, bevor der erste Inhalt erscheint. */
    private fun apply(new: Settings) {
        if (new.appLock) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark(new.theme) }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        settings = new
    }

    private fun isDark(theme: ThemeMode): Boolean = when (theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM ->
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    @Composable
    private fun Content(settings: Settings) {
        // Außerhalb der Sperre, damit nach dem Entsperren dieselbe Seite offen ist. Den Deep Link aus dem
        // Start-Intent öffnet der NavController, sobald QuittApp erstmals erscheint, also nie vor dem Entsperren.
        val navController = rememberNavController()
        // Deep Links aus Benachrichtigung oder Widget, während die App schon läuft.
        var pendingDeepLink by rememberSaveable { mutableStateOf<Intent?>(null) }
        DisposableEffect(Unit) {
            val listener = Consumer<Intent> { pendingDeepLink = it }
            addOnNewIntentListener(listener)
            onDispose { removeOnNewIntentListener(listener) }
        }
        // Ohne Lifecycle: Die Sperre soll beim Zurückkehren nicht erst auf ON_START warten.
        val lockState by lock.state.collectAsState()
        val locked = settings.appLock && lockState == LockState.Locked
        SideEffect { lockScreenShown = locked }
        val deviceLockMissing by lock.deviceLockMissing.collectAsStateWithLifecycle()
        val promptTitle = stringResource(R.string.settings_lock_prompt_unlock)

        QuittTheme(darkTheme = isDark(settings.theme)) {
            AppLockGate(
                locked = locked,
                authenticate = { authenticator.authenticate(this, promptTitle) },
                onUnlocked = lock::unlock,
                onNotUnlocked = { lifecycleScope.launch { lock.releaseIfDeviceLockMissing() } },
            ) {
                CompositionLocalProvider(LocalNumberPad provides settings.numberPad) {
                    QuittApp(navController = navController)
                }
                LaunchedEffect(pendingDeepLink) {
                    val intent = pendingDeepLink ?: return@LaunchedEffect
                    // Der erste Eintrag heißt: Der Graph steht.
                    navController.currentBackStackEntryFlow.first()
                    navController.handleDeepLink(intent)
                    pendingDeepLink = null
                }
                if (deviceLockMissing) DeviceLockMissingDialog(onDismiss = lock::noticeSeen)
            }
        }
    }
}
