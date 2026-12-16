package io.github.benjaminbiber.quitt.feature.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.settings.DataStoreSettingsRepository
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.lock.AppLockController
import io.github.benjaminbiber.quitt.lock.AuthAvailability
import io.github.benjaminbiber.quitt.lock.AuthResult
import io.github.benjaminbiber.quitt.lock.FakeAuthenticator
import io.github.benjaminbiber.quitt.lock.FakeSettingsRepository
import io.github.benjaminbiber.quitt.lock.LockState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val settings = FakeSettingsRepository()
    private val authenticator = FakeAuthenticator()
    private val lock = AppLockController({ 0L }, settings, authenticator)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SettingsViewModel(settings, lock, authenticator)

    @Test
    fun `Einschalten verlangt eine erfolgreiche Anmeldung`() = runTest {
        val viewModel = viewModel()

        viewModel.enableLock { AuthResult.Cancelled }
        assertThat(settings.settings.value.appLock).isFalse()
        viewModel.enableLock { AuthResult.Failed("Zu viele Versuche.") }
        assertThat(settings.settings.value.appLock).isFalse()

        viewModel.enableLock { AuthResult.Success }
        assertThat(settings.settings.value.appLock).isTrue()
        // Wer sich gerade angemeldet hat, steht nicht sofort vor dem Sperrbildschirm.
        assertThat(lock.state.value).isEqualTo(LockState.Unlocked)
    }

    @Test
    fun `Ausschalten geht ohne Anmeldung`() = runTest {
        val viewModel = viewModel()
        viewModel.enableLock { AuthResult.Success }

        viewModel.disableLock()

        assertThat(settings.settings.value.appLock).isFalse()
    }

    @Test
    fun `der Schalter folgt der Gerätesperre`() = runTest {
        authenticator.current = AuthAvailability.NoDeviceLock
        val viewModel = viewModel()
        assertThat(viewModel.state.filterNotNull().first().lockSwitchEnabled).isFalse()

        authenticator.current = AuthAvailability.Available
        viewModel.refreshAvailability()

        assertThat(viewModel.state.filterNotNull().first { it.lockSwitchEnabled }.settings.appLock).isFalse()
    }

    @Test
    fun `die Design-Wahl übersteht einen Neustart`() = runTest {
        val file = File(folder.root, "settings.preferences_pb")
        fun repository(scope: CoroutineScope) =
            DataStoreSettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))

        val firstRun = Job()
        val first = SettingsViewModel(
            repository(CoroutineScope(coroutineContext + firstRun)),
            lock,
            authenticator,
        )
        first.selectTheme(ThemeMode.LIGHT)
        first.state.filterNotNull().first { it.settings.theme == ThemeMode.LIGHT }
        firstRun.cancelAndJoin()

        val second = SettingsViewModel(repository(backgroundScope), lock, authenticator)

        assertThat(second.state.filterNotNull().first().settings.theme).isEqualTo(ThemeMode.LIGHT)
    }

    @Test
    fun `die IBAN ist gekürzt`() {
        assertThat(shortIban("DE89 3704 0044 0532 0130 00")).isEqualTo("DE89 … 3000")
        assertThat(shortIban("DE89370400440532013000")).isEqualTo("DE89 … 3000")
        assertThat(shortIban("DE89")).isEqualTo("DE89")
    }

    @Test
    fun `Lizenzabsätze laufen ohne feste Umbrüche`() {
        assertThat(licenseParagraphs("Eins\n  zwei\n\n\n drei\r\n\r\nvier\n"))
            .containsExactly("Eins zwei", "drei", "vier").inOrder()
    }
}
