package io.github.benjaminbiber.quitt

import android.app.Dialog
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.EntryPointAccessors
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.feature.settings.SettingsEntryPoint
import io.github.benjaminbiber.quitt.ui.navigation.DEEP_LINK_NEW_ENTRY
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager
import org.robolectric.shadows.ShadowSystemClock
import org.robolectric.util.ReflectionHelpers

/** Die echte Activity mit echten Einstellungen; nur die Anmeldung selbst ersetzt `lock.unlock()`. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp-420dpi")
class MainActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<QuittApplication>()
    private val entryPoint = EntryPointAccessors.fromApplication(app, SettingsEntryPoint::class.java)
    private val repository = entryPoint.settingsRepository()
    private val lock = entryPoint.appLockController()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @After
    fun tearDown() = scenario.close()

    private fun start(settings: Settings, deviceLock: Boolean = true, deepLink: String? = null) {
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(deviceLock)
        Shadow.extract<ShadowBiometricManager>(app.getSystemService(BiometricManager::class.java))
            .setCanAuthenticate(deviceLock)
        runBlocking {
            repository.update { settings }
            val database = Room.databaseBuilder(app, QuittDatabase::class.java, QuittDatabase.FILE_NAME).build()
            Fixtures.insertMockup(
                RoomPersonRepository(database, Fixtures.clock),
                RoomEntryRepository(database, Fixtures.clock),
            )
            database.close()
        }
        scenario = ActivityScenario.launch(intent(deepLink))
    }

    private fun intent(deepLink: String?) = Intent(app, MainActivity::class.java).apply {
        if (deepLink != null) setAction(Intent.ACTION_VIEW).setData(deepLink.toUri())
    }

    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun <T : Any> onActivity(block: (MainActivity) -> T): T {
        lateinit var result: T
        scenario.onActivity { result = block(it) }
        return result
    }

    private fun isSecure() = onActivity { it.window.attributes.flags and FLAG_SECURE != 0 }

    private fun awayFor(seconds: Long) {
        scenario.moveToState(Lifecycle.State.CREATED)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(seconds))
        scenario.moveToState(Lifecycle.State.RESUMED)
    }

    private fun assertNothingLeaks() {
        compose.onNodeWithText("Lena", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("€", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Euro", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `gesperrt steht vor dem Entsperren kein Name und kein Betrag im Baum`() {
        start(Settings(appLock = true))

        waitFor("Entsperren")
        assertNothingLeaks()
        compose.onNodeWithText("Auswertung").assertDoesNotExist()

        compose.runOnIdle { lock.unlock() }
        waitFor("Lena Maurer")
    }

    @Test
    fun `ohne Sperre erscheint die Übersicht sofort`() {
        start(Settings.DEFAULT)

        waitFor("Lena Maurer")
        assertThat(isSecure()).isFalse()
    }

    @Test
    fun `nach mehr als 60 Sekunden im Hintergrund wieder gesperrt, darunter nicht`() {
        start(Settings(appLock = true))
        waitFor("Entsperren")
        compose.runOnIdle { lock.unlock() }
        waitFor("Lena Maurer")

        awayFor(seconds = 50)
        compose.onNodeWithText("Entsperren").assertDoesNotExist()
        waitFor("Lena Maurer")

        awayFor(seconds = 61)
        waitFor("Entsperren")
        assertNothingLeaks()
    }

    @Test
    fun `nach dem Entsperren ist dieselbe Seite offen`() {
        start(Settings(appLock = true))
        waitFor("Entsperren")
        compose.runOnIdle { lock.unlock() }
        waitFor("Auswertung")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        waitFor("Aussehen")

        awayFor(seconds = 61)
        waitFor("Entsperren")
        compose.onNodeWithText("Aussehen").assertDoesNotExist()
        compose.runOnIdle { lock.unlock() }

        waitFor("Aussehen")
    }

    @Test
    fun `FLAG_SECURE folgt der Einstellung`() {
        start(Settings.DEFAULT)
        waitFor("Lena Maurer")
        assertThat(isSecure()).isFalse()

        runBlocking { lock.enable() }
        compose.waitUntil(10_000) { isSecure() }
        compose.onNodeWithText("Entsperren").assertDoesNotExist()

        runBlocking { lock.disable() }
        compose.waitUntil(10_000) { !isSecure() }
    }

    @Test
    fun `ein Deep Link beim Start öffnet sich erst nach dem Entsperren`() {
        start(Settings(appLock = true), deepLink = DEEP_LINK_NEW_ENTRY)
        waitFor("Entsperren")
        compose.onNodeWithText("Anschreiben").assertDoesNotExist()

        compose.runOnIdle { lock.unlock() }

        // „Anschreiben“ steht auch auf der Übersicht, die Frage nach dem Zahler nur im Editor.
        waitFor("Ich hab bezahlt")
        compose.onNodeWithText("Ich hab bezahlt").assertIsDisplayed()
    }

    @Test
    fun `ein Deep Link an die gesperrte laufende App wartet bis nach dem Entsperren`() {
        start(Settings(appLock = true))
        waitFor("Entsperren")

        onActivity { shadowDeliver(it) }
        compose.onNodeWithText("Anschreiben").assertDoesNotExist()
        compose.onNodeWithText("Entsperren").assertIsDisplayed()

        compose.runOnIdle { lock.unlock() }
        waitFor("Ich hab bezahlt")
    }

    /** Wie das System bei einer laufenden Activity: `onNewIntent`. */
    private fun shadowDeliver(activity: MainActivity) = ReflectionHelpers.callInstanceMethod<Any?>(
        activity,
        "onNewIntent",
        ReflectionHelpers.ClassParameter.from(
            Intent::class.java,
            intent(DEEP_LINK_NEW_ENTRY),
        ),
    ) ?: Unit

    @Test
    fun `ohne Gerätesperre sperrt die App niemanden aus und meldet es einmal`() {
        start(Settings(appLock = true), deviceLock = false)

        waitFor("App-Sperre ist aus")
        assertThat(runBlocking { repository.settings.first() }.appLock).isFalse()
        compose.onNodeWithText("Verstanden").performClick()
        compose.onNodeWithText("App-Sperre ist aus").assertDoesNotExist()
        waitFor("Lena Maurer")
    }

    @Test
    fun `die Design-Wahl wirkt sofort`() {
        start(Settings(theme = ThemeMode.DARK))
        waitFor("Lena Maurer")
        assertThat(hasDarkStatusBarIcons()).isFalse()
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        waitFor("Hell")

        compose.onNodeWithText("Hell").performClick()

        compose.waitUntil(10_000) { hasDarkStatusBarIcons() }
        assertThat(runBlocking { repository.settings.first() }.theme).isEqualTo(ThemeMode.LIGHT)
    }

    @Test
    fun `die Einstellungen führen zu den Zahlungsdaten und zurück`() {
        start(Settings.DEFAULT)
        waitFor("Lena Maurer")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        waitFor("Zahlungsdaten")

        compose.onNodeWithText("Zahlungsdaten").performScrollTo().performClick()
        waitFor("Bleibt auf deinem Handy und landet nur in Nachrichten, die du selbst teilst.")

        compose.onNodeWithContentDescription("Zurück").performClick()
        waitFor("Aussehen")
    }

    private fun hasDarkStatusBarIcons() = onActivity {
        WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars
    }

    /** So zeigt BiometricPrompt bis Android 8.1 den Fingerabdruck an; ohne `alertDialogTheme` stürzt es ab. */
    @Test
    fun `AppCompat-Dialoge gehen im Theme der App`() {
        start(Settings.DEFAULT)

        val showing = onActivity { activity ->
            // AppCompat kommt nur zur Laufzeit über Biometric mit, daher per Reflection.
            val builder = Class.forName("androidx.appcompat.app.AlertDialog\$Builder")
            val dialog = builder.getMethod("show")
                .invoke(builder.getConstructor(Context::class.java).newInstance(activity)) as Dialog
            dialog.isShowing.also { dialog.dismiss() }
        }

        assertThat(showing).isTrue()
    }
}
