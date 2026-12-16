package io.github.benjaminbiber.quitt.lock

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.data.settings.Settings
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AppLockControllerTest {
    private var now = 1_000L
    private val settings = FakeSettingsRepository(Settings(appLock = true))
    private val authenticator = FakeAuthenticator()
    private val lock = AppLockController({ now }, settings, authenticator)

    private fun awayFor(millis: Long) {
        lock.onBackground()
        now += millis
        lock.onForeground()
    }

    @Test
    fun `ein Kaltstart ist gesperrt, auch nach dem ersten onForeground`() {
        lock.onForeground()

        assertThat(lock.state.value).isEqualTo(LockState.Locked)
    }

    @Test
    fun `bis 60 Sekunden im Hintergrund bleibt die App offen, darüber nicht`() {
        lock.unlock()

        awayFor(60_000)
        assertThat(lock.state.value).isEqualTo(LockState.Unlocked)

        awayFor(60_001)
        assertThat(lock.state.value).isEqualTo(LockState.Locked)
    }

    @Test
    fun `mehrere kurze Ausflüge zählen nicht zusammen`() {
        lock.unlock()

        repeat(5) { awayFor(40_000) }

        assertThat(lock.state.value).isEqualTo(LockState.Unlocked)
    }

    @Test
    fun `Zeit im Vordergrund sperrt nicht`() {
        lock.unlock()
        awayFor(1_000)
        now += 600_000
        lock.onForeground()

        assertThat(lock.state.value).isEqualTo(LockState.Unlocked)
    }

    @Test
    fun `gesperrt bleibt gesperrt, auch nach kurzer Abwesenheit`() {
        awayFor(10)

        assertThat(lock.state.value).isEqualTo(LockState.Locked)
    }

    @Test
    fun `ohne Gerätesperre geht die App-Sperre aus und wird einmal gemeldet`() = runTest {
        authenticator.current = AuthAvailability.NoDeviceLock

        lock.releaseIfDeviceLockMissing()

        assertThat(settings.settings.value.appLock).isFalse()
        assertThat(lock.deviceLockMissing.value).isTrue()

        lock.noticeSeen()
        lock.releaseIfDeviceLockMissing()
        assertThat(lock.deviceLockMissing.value).isFalse()
    }

    @Test
    fun `eine nur vorübergehend gestörte Anmeldung schaltet die Sperre nicht ab`() = runTest {
        authenticator.current = AuthAvailability.TemporarilyUnavailable

        lock.releaseIfDeviceLockMissing()

        assertThat(settings.settings.value.appLock).isTrue()
        assertThat(lock.deviceLockMissing.value).isFalse()
    }
}
