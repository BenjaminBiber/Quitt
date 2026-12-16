package io.github.benjaminbiber.quitt.data.settings

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val appLock: Boolean = false,
    val overviewSort: OverviewSort = OverviewSort.AMOUNT,
    val payment: PaymentDetails = PaymentDetails.EMPTY,
) {
    companion object {
        val DEFAULT = Settings()
    }
}
