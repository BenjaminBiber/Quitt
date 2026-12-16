package io.github.benjaminbiber.quitt.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.settings.NumberPad
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.data.settings.ThemeMode
import io.github.benjaminbiber.quitt.lock.AuthAvailability
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.SectionLabel

/** Zustandslose Seite, damit Tests und Bilder ohne Hilt auskommen. */
@Composable
internal fun SettingsContent(state: SettingsState?, lockError: String?, version: String, actions: SettingsActions) {
    PageScaffold(title = stringResource(R.string.settings_title), onBack = actions.onBack) { padding ->
        if (state == null) return@PageScaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            SectionLabel(stringResource(R.string.settings_appearance))
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    ChoiceRow(themeLabel(mode), mode == state.settings.theme) { actions.onTheme(mode) }
                }
            }

            SectionLabel(stringResource(R.string.settings_number_pad))
            Column(Modifier.selectableGroup()) {
                NumberPad.entries.forEach { pad ->
                    ChoiceRow(numberPadLabel(pad), pad == state.settings.numberPad) { actions.onNumberPad(pad) }
                }
            }

            SectionLabel(stringResource(R.string.settings_protection))
            SwitchRow(
                title = stringResource(R.string.settings_lock),
                detail = lockDetail(state.lockAvailability),
                checked = state.settings.appLock,
                enabled = state.lockSwitchEnabled,
                onChange = actions.onLock,
            )
            if (lockError != null) {
                Text(
                    text = lockError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            SectionLabel(stringResource(R.string.settings_receive))
            LinkRow(stringResource(R.string.settings_payment), actions.onPayment, paymentDetail(state.settings.payment))

            SectionLabel(stringResource(R.string.settings_data))
            LinkRow(stringResource(R.string.settings_backup), actions.onBackup)

            AboutSection(version, actions)
        }
    }
}

@Composable
private fun themeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    },
)

@Composable
private fun numberPadLabel(numberPad: NumberPad): String = stringResource(
    when (numberPad) {
        NumberPad.QUITT -> R.string.settings_number_pad_quitt
        NumberPad.ANDROID -> R.string.settings_number_pad_android
    },
)

@Composable
private fun lockDetail(availability: AuthAvailability): String = stringResource(
    when (availability) {
        AuthAvailability.Available -> R.string.settings_lock_detail
        AuthAvailability.NoDeviceLock -> R.string.settings_lock_no_device_lock
        AuthAvailability.TemporarilyUnavailable -> R.string.settings_lock_unavailable
    },
)

@Composable
private fun paymentDetail(payment: PaymentDetails): String = when {
    payment.iban.isNotBlank() -> shortIban(payment.iban)
    payment.payPalName.isNotBlank() -> stringResource(R.string.settings_payment_paypal, payment.payPalName)
    else -> stringResource(R.string.settings_payment_empty)
}
