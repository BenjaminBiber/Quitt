package io.github.benjaminbiber.quitt.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.core.money.Money

private const val NBSP = ' '
private const val MINUS = '−'

/** „187,70 €“ ohne Vorzeichen, mit [signed] „+ 62,40 €“ bzw. „− 20,00 €“ (echtes Minus). */
internal fun Money.displayText(signed: Boolean): String {
    val text = abs().format()
    return when {
        !signed || isZero -> text
        isPositive -> "+$NBSP$text"
        else -> "$MINUS$NBSP$text"
    }
}

/** Für TalkBack: „12 Euro 50“, mit [signed] „plus 12 Euro 50“ bzw. „minus 12 Euro 50“. */
@Composable
internal fun spokenAmount(amount: Money, signed: Boolean): String {
    val cents = amount.abs().cents
    val euros = cents / CENTS_PER_EURO
    val rest = (cents % CENTS_PER_EURO).toInt()
    val text = if (rest == 0) {
        stringResource(R.string.components_amount_spoken_whole, euros)
    } else {
        stringResource(R.string.components_amount_spoken, euros, rest)
    }
    return when {
        !signed || amount.isZero -> text
        amount.isPositive -> stringResource(R.string.components_amount_plus, text)
        else -> stringResource(R.string.components_amount_minus, text)
    }
}

private const val CENTS_PER_EURO = 100L
