package io.github.benjaminbiber.quitt.core.ledger

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import org.junit.Assert.assertThrows
import org.junit.Test

class SettlementTest {
    @Test
    fun `Person zahlt mir einen Teil zurueck`() {
        assertThat(Settlement.entryAmount(Money(9640), Money(2000))).isEqualTo(Money(-2000))
    }

    @Test
    fun `ich zahle meine Schuld ganz zurueck`() {
        assertThat(Settlement.entryAmount(Money(-3950), Money(3950))).isEqualTo(Money(3950))
    }

    @Test
    fun `ungueltige Zahlungen werfen`() {
        listOf(Money(0), Money(-100), Money(9641)).forEach { paid ->
            assertThrows(IllegalArgumentException::class.java) { Settlement.entryAmount(Money(9640), paid) }
        }
        assertThrows(IllegalArgumentException::class.java) { Settlement.entryAmount(Money.ZERO, Money(1)) }
    }

    @Test
    fun `Namen der Aufzaehlungen bleiben stabil`() {
        assertThat(EntryKind.entries.map { it.name }).containsExactly("EXPENSE", "REPAYMENT").inOrder()
        assertThat(Category.entries.map { it.name })
            .containsExactly("FOOD", "GROCERIES", "TRAVEL", "HOME", "LEISURE", "SUBSCRIPTION", "GIFT", "OTHER")
            .inOrder()
    }
}
