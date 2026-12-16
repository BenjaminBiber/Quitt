package io.github.benjaminbiber.quitt.core.ledger

import io.github.benjaminbiber.quitt.core.money.Money

public object Settlement {
    /** Buchungsbetrag einer Rückzahlung: gleicht [balance] um [paid] (> 0, <= |balance|) aus. */
    public fun entryAmount(balance: Money, paid: Money): Money {
        require(paid.isPositive) { "Zahlung muss positiv sein: $paid" }
        require(paid <= balance.abs()) { "Zahlung $paid übersteigt den Saldo $balance" }
        return if (balance.isPositive) -paid else paid
    }
}
