package io.github.benjaminbiber.quitt.feature.remind

import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.payment.Iban
import io.github.benjaminbiber.quitt.core.payment.PayPalLink
import io.github.benjaminbiber.quitt.core.reminder.ReminderText
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.data.settings.Settings
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** Erfundene Daten: Lena schuldet Max 96,40 €. Die IBAN ist das bekannte Beispiel aus der Norm. */
object RemindSamples {
    val payment = PaymentDetails("Max Muster", "DE89370400440532013000", "maxmuster")
    private val amount = Money.of(96, 40)

    val withoutPayment = RemindState.Loaded(
        ReminderText("Lena", amount, listOf("Handyvertrag", "Hüttenwochenende", "Festivalticket")),
    )
    val withPayment = RemindState.Loaded(
        withoutPayment.reminder.copy(
            payPalUrl = PayPalLink.url(payment.payPalName, amount),
            iban = Iban.parse(payment.iban),
            holder = payment.holder,
        ),
    )

    class FakeSettings(payment: PaymentDetails = PaymentDetails.EMPTY) : SettingsRepository {
        override val settings = MutableStateFlow(Settings.DEFAULT.copy(payment = payment))

        override suspend fun update(transform: (Settings) -> Settings) {
            settings.value = transform(settings.value)
        }
    }
}
