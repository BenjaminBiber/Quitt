package io.github.benjaminbiber.quitt.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Einstellungen in DataStore. Fehlende, leere oder unbekannte Werte fallen auf [Settings.DEFAULT] zurück. */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {
    override val settings: Flow<Settings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }
        .distinctUntilChanged()

    override suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings(): Settings {
        val default = Settings.DEFAULT
        return Settings(
            theme = enumOrDefault(this[THEME], default.theme),
            appLock = this[APP_LOCK] ?: default.appLock,
            overviewSort = enumOrDefault(this[OVERVIEW_SORT], default.overviewSort),
            payment = PaymentDetails(
                holder = this[PAYMENT_HOLDER] ?: default.payment.holder,
                iban = this[PAYMENT_IBAN] ?: default.payment.iban,
                payPalName = this[PAYMENT_PAYPAL] ?: default.payment.payPalName,
            ),
            numberPad = enumOrDefault(this[NUMBER_PAD], default.numberPad),
        )
    }

    private fun MutablePreferences.write(settings: Settings) {
        this[THEME] = settings.theme.name
        this[APP_LOCK] = settings.appLock
        this[OVERVIEW_SORT] = settings.overviewSort.name
        this[PAYMENT_HOLDER] = settings.payment.holder
        this[PAYMENT_IBAN] = settings.payment.iban
        this[PAYMENT_PAYPAL] = settings.payment.payPalName
        this[NUMBER_PAD] = settings.numberPad.name
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        // Schlüsselnamen sind gespeichert: nicht ändern.
        val THEME = stringPreferencesKey("theme")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val OVERVIEW_SORT = stringPreferencesKey("overview_sort")
        val PAYMENT_HOLDER = stringPreferencesKey("payment_holder")
        val PAYMENT_IBAN = stringPreferencesKey("payment_iban")
        val PAYMENT_PAYPAL = stringPreferencesKey("payment_paypal")
        val NUMBER_PAD = stringPreferencesKey("number_pad")
    }
}
