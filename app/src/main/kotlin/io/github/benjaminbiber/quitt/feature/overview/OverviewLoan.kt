package io.github.benjaminbiber.quitt.feature.overview

import io.github.benjaminbiber.quitt.data.model.Loan

/** Offene Leihe in der Übersicht, mit dem Namen der Person für „bei Lena seit 3 Wochen“. */
data class OverviewLoan(val loan: Loan, val personName: String)
