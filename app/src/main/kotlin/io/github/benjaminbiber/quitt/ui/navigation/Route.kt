package io.github.benjaminbiber.quitt.ui.navigation

import kotlinx.serialization.Serializable

/** Alle Ziele der App. IDs stehen als `Long` in der Route, `QuittNavHost` wandelt sie in Wertklassen um. */
@Serializable
sealed interface Route {
    // Reiter
    @Serializable data object Overview : Route

    @Serializable data object Purchases : Route

    @Serializable data object StandingOrders : Route

    @Serializable data object Insights : Route

    // Seiten
    @Serializable data class PersonDetail(val personId: Long) : Route

    @Serializable
    data class EntryEditor(val personId: Long? = null, val entryId: Long? = null, val purchaseId: Long? = null) : Route

    @Serializable data class PurchaseDetail(val purchaseId: Long) : Route

    @Serializable data class PurchaseItemEditor(val purchaseId: Long, val itemId: Long? = null) : Route

    @Serializable data class PurchaseEditor(val purchaseId: Long? = null) : Route

    @Serializable data class StandingOrderEditor(val orderId: Long? = null, val personId: Long? = null) : Route

    @Serializable data class LoanEditor(val personId: Long? = null, val loanId: Long? = null) : Route

    @Serializable data class PersonPicker(val multiple: Boolean = true) : Route

    @Serializable data class Settle(val personId: Long) : Route

    @Serializable data class Remind(val personId: Long) : Route

    @Serializable data object PaymentDetailsEditor : Route

    @Serializable data object SettingsPage : Route

    @Serializable data object BackupPage : Route
}
