package io.github.benjaminbiber.quitt.data.repo

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.loan.FakeLoanPhotos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoanRepositoryTest {
    private lateinit var db: QuittDatabase
    private val photos = FakeLoanPhotos()
    private val today = Fixtures.today
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val loans by lazy { RoomLoanRepository(db, Fixtures.clock, photos) }

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `anlegen, lesen, ändern, zurückmelden, löschen`() = runTest {
        val lena = persons.create("Lena Maurer")
        val id = loans.add(NewLoan(lena, LoanDirection.LENT, "Zelt", "Festival", null, today, today.plusDays(7)))

        val loan = checkNotNull(loans.get(id))
        assertThat(loan.title).isEqualTo("Zelt")
        assertThat(loan.createdAt).isEqualTo(Fixtures.clock.instant())

        loans.update(loan.copy(title = "Zelt für vier"))
        loans.markReturned(id, today)
        assertThat(loans.get(id)).isEqualTo(loan.copy(title = "Zelt für vier", returnedOn = today))
        assertThat(loans.observeOpen().first()).isEmpty()

        loans.markReturned(id, null)
        assertThat(loans.observeOpen().first().map { it.id }).containsExactly(id)

        loans.delete(id)
        assertThat(loans.get(id)).isNull()
    }

    @Test
    fun `offen nur, was nicht zurück ist, je Person auch das Zurückgegebene`() = runTest {
        val lena = persons.create("Lena Maurer")
        val tom = persons.create("Tom Kern")
        loans.add(NewLoan(lena, LoanDirection.LENT, "Zelt", "", null, today.minusDays(9), null))
        val back = loans.add(NewLoan(lena, LoanDirection.LENT, "Beamer", "", null, today.minusDays(5), null))
        loans.add(NewLoan(tom, LoanDirection.BORROWED, "Roman", "", null, today.minusDays(2), null))
        loans.markReturned(back, today)

        assertThat(loans.observeOpen().first().map { it.title }).containsExactly("Zelt", "Roman").inOrder()
        assertThat(loans.observeForPerson(lena).first().map { it.title }).containsExactly("Beamer", "Zelt").inOrder()
    }

    @Test
    fun `mit der Person verschwindet auch ihr Ausgeliehenes`() = runTest {
        val lena = persons.create("Lena Maurer")
        loans.add(NewLoan(lena, LoanDirection.LENT, "Zelt", "", null, today, null))

        persons.delete(lena)

        assertThat(db.backupDao().loans()).isEmpty()
    }

    @Test
    fun `beim Aufräumen bleiben nur Fotos, die zu einer Leihe gehören`() = runTest {
        val lena = persons.create("Lena Maurer")
        val used = checkNotNull(photos.store(byteArrayOf(1)))
        val unused = checkNotNull(photos.store(byteArrayOf(2)))
        loans.add(NewLoan(lena, LoanDirection.LENT, "", "", used, today, null))

        loans.deleteUnusedPhotos()

        assertThat(photos.stored.keys).containsExactly(used)
        assertThat(photos.stored.keys).doesNotContain(unused)
    }
}
