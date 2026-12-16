package io.github.benjaminbiber.quitt.feature.settle

import androidx.annotation.StringRes
import io.github.benjaminbiber.quitt.R

/** Wie zurückgezahlt wurde; wird zum Titel der Buchung. */
enum class SettleMethod(@get:StringRes val label: Int) {
    CASH(R.string.settle_method_cash),
    PAYPAL(R.string.settle_method_paypal),
    TRANSFER(R.string.settle_method_transfer),
}
