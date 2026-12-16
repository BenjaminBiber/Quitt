package io.github.benjaminbiber.quitt.core.split

import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.core.money.sum
import kotlin.random.Random
import org.junit.Assert.assertThrows
import org.junit.Test

class SplitCalculatorTest {
    @Test
    fun `gleich aufgeteilt bekommt der erste den Restcent`() {
        assertThat(SplitCalculator.split(Money(1000), 3, Split.Equal))
            .containsExactly(Money(334), Money(333), Money(333)).inOrder()
    }

    @Test
    fun `Anteile verteilen den Rest an den groessten Rest`() {
        assertThat(SplitCalculator.split(Money(10), 3, Split.Shares(listOf(1, 2, 0))))
            .containsExactly(Money(3), Money(7), Money(0)).inOrder()
    }

    @Test
    fun `genaue Betraege werden uebernommen`() {
        assertThat(SplitCalculator.split(Money(500), 2, Split.Exact(listOf(Money(200), Money(300)))))
            .containsExactly(Money(200), Money(300)).inOrder()
    }

    @Test
    fun `ungueltige Eingaben werfen`() {
        val fehler = listOf(
            { SplitCalculator.split(Money(500), 2, Split.Exact(listOf(Money(200), Money(200)))) },
            { SplitCalculator.split(Money(0), 1, Split.Equal) },
            { SplitCalculator.split(Money(100), 0, Split.Equal) },
            { SplitCalculator.split(Money(100), 2, Split.Shares(listOf(1))) },
            { SplitCalculator.split(Money(100), 2, Split.Shares(listOf(0, 0))) },
            { SplitCalculator.split(Money(100), 2, Split.Shares(listOf(-1, 2))) },
        )
        fehler.forEach { assertThrows(IllegalArgumentException::class.java) { it() } }
    }

    @Test
    fun `tausend zufaellige Aufteilungen ergeben immer den Gesamtbetrag`() {
        val random = Random(42)
        repeat(1000) {
            val total = Money(random.nextLong(1, 10_000_000))
            val count = random.nextInt(1, 12)
            val split = if (random.nextBoolean()) {
                Split.Equal
            } else {
                Split.Shares(List(count) { random.nextInt(0, 10) }.let { if (it.sum() == 0) it.map { 1 } else it })
            }
            assertThat(SplitCalculator.split(total, count, split).sum()).isEqualTo(total)
        }
    }
}
