package io.github.benjaminbiber.quitt.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.dataStore(file: File = File(folder.root, "settings.preferences_pb")): DataStore<Preferences> =
        dataStoreIn(backgroundScope, file)

    private fun dataStoreIn(scope: CoroutineScope, file: File): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    @Test
    fun `ohne gespeicherte Werte gelten die Standards`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore())

        val settings = repository.settings.first()

        assertThat(settings.theme).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.appLock).isFalse()
        assertThat(settings.overviewSort).isEqualTo(OverviewSort.AMOUNT)
        assertThat(settings.payment).isEqualTo(PaymentDetails("", "", ""))
        assertThat(settings).isEqualTo(Settings.DEFAULT)
    }

    @Test
    fun `update ändert die Einstellungen und der Flow meldet es`() = runTest {
        val repository = DataStoreSettingsRepository(dataStore())

        repository.settings.test {
            assertThat(awaitItem()).isEqualTo(Settings.DEFAULT)

            repository.update { it.copy(theme = ThemeMode.DARK, appLock = true) }
            assertThat(awaitItem()).isEqualTo(Settings.DEFAULT.copy(theme = ThemeMode.DARK, appLock = true))

            repository.update {
                it.copy(
                    overviewSort = OverviewSort.NAME,
                    payment = PaymentDetails("Max Beispiel", "DE02120300000000202051", "maxbeispiel"),
                )
            }
            val latest = awaitItem()
            assertThat(latest.theme).isEqualTo(ThemeMode.DARK)
            assertThat(latest.overviewSort).isEqualTo(OverviewSort.NAME)
            assertThat(latest.payment.payPalName).isEqualTo("maxbeispiel")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `Werte überstehen einen neuen DataStore auf derselben Datei`() = runTest {
        val file = File(folder.root, "settings.preferences_pb")
        val firstJob = Job()
        val first = DataStoreSettingsRepository(dataStoreIn(CoroutineScope(coroutineContext + firstJob), file))
        first.update { it.copy(numberPad = NumberPad.ANDROID) }
        first.update { it.copy(theme = ThemeMode.LIGHT, payment = PaymentDetails("Max Beispiel", "", "")) }
        firstJob.cancelAndJoin()

        val second = DataStoreSettingsRepository(dataStore(file))

        val settings = second.settings.first()
        assertThat(settings.theme).isEqualTo(ThemeMode.LIGHT)
        assertThat(settings.numberPad).isEqualTo(NumberPad.ANDROID)
        assertThat(settings.payment.holder).isEqualTo("Max Beispiel")
    }

    @Test
    fun `leere oder unbekannte Enum-Werte fallen auf den Standard zurück`() = runTest {
        val store = dataStore()
        store.edit {
            it[stringPreferencesKey("theme")] = "NEON"
            it[stringPreferencesKey("overview_sort")] = ""
        }

        val settings = DataStoreSettingsRepository(store).settings.first()

        assertThat(settings.theme).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.overviewSort).isEqualTo(OverviewSort.AMOUNT)
    }

    @Test
    fun `gespeicherte Namen bleiben lesbar`() = runTest {
        val store = dataStore()
        store.edit {
            it[stringPreferencesKey("theme")] = "DARK"
            it[stringPreferencesKey("overview_sort")] = "RECENT"
        }

        val settings = DataStoreSettingsRepository(store).settings.first()

        assertThat(settings.theme).isEqualTo(ThemeMode.DARK)
        assertThat(settings.overviewSort).isEqualTo(OverviewSort.RECENT)
    }
}
