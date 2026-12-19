package io.github.benjaminbiber.quitt.feature.loan

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.await
import io.github.benjaminbiber.quitt.core.loan.LoanDirection
import io.github.benjaminbiber.quitt.core.loan.LoanPeriod
import io.github.benjaminbiber.quitt.core.loan.LoanTerm
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.LoanId
import io.github.benjaminbiber.quitt.data.model.NewLoan
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.RoomLoanRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.loan.FakeLoanPhotos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoanEditorViewModelTest {
    private val today = Fixtures.today
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private val photos = FakeLoanPhotos()
    private val persons by lazy { RoomPersonRepository(db, Fixtures.clock) }
    private val loans by lazy { RoomLoanRepository(db, Fixtures.clock, photos) }
    private var lena = PersonId(0)

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        lena = runBlocking { persons.create("Lena Maurer") }
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
    }

    private fun viewModel(
        loan: LoanId? = null,
        person: PersonId? = null,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = viewModels.keep(
        LoanEditorViewModel(persons, loans, photos, Fixtures.clock, saved, personId = person, loanId = loan),
    )

    private suspend fun LoanEditorViewModel.await(check: (LoanEditorState) -> Boolean) = await({ state }, check)

    private suspend fun drill() =
        loans.add(NewLoan(lena, LoanDirection.LENT, "Bohrmaschine", "Regal", null, today.minusDays(3), null))

    @Test
    fun `neu verliehen mit Frist, die Person ist vorausgewählt`() = runBlocking<Unit> {
        val vm = viewModel(person = lena)
        vm.await { it.personName == "Lena" }
        vm.change { copy(title = "Zelt", reason = "Festival", term = LoanTerm.For(LoanPeriod.ONE_WEEK)) }

        vm.save()
        vm.await { it.status == LoanEditorStatus.SAVED }

        val saved = loans.observeForPerson(lena).first().single()
        assertThat(saved.title).isEqualTo("Zelt")
        assertThat(saved.reason).isEqualTo("Festival")
        assertThat(saved.lentOn).isEqualTo(today)
        assertThat(saved.dueOn).isEqualTo(today.plusWeeks(1))
        assertThat(saved.returnedOn).isNull()
    }

    @Test
    fun `ohne Titel und Foto lässt sich nichts speichern, doppeltes Speichern legt nur eins an`() = runBlocking<Unit> {
        val vm = viewModel(person = lena)
        assertThat(vm.state.canSave).isFalse()
        vm.save()

        vm.change { copy(title = "Leiter") }
        vm.save()
        vm.save()
        vm.await { it.status == LoanEditorStatus.SAVED }

        assertThat(loans.observeForPerson(lena).first()).hasSize(1)
    }

    @Test
    fun `ein Foto genügt, ein unlesbares Foto sagt das und ändert nichts`() = runBlocking<Unit> {
        photos.sources["content://galerie/1"] = byteArrayOf(1, 2, 3)
        val vm = viewModel(person = lena)

        vm.keepPhoto("content://galerie/9")
        vm.await { it.photo == PhotoState.FAILED }
        assertThat(vm.state.draft.photoUri).isNull()

        vm.keepPhoto("content://galerie/1")
        val kept = vm.await { it.draft.photoUri != null }
        assertThat(kept.photo).isEqualTo(PhotoState.IDLE)
        assertThat(kept.canSave).isTrue()
        assertThat(photos.read(checkNotNull(kept.draft.photoUri))).isEqualTo(byteArrayOf(1, 2, 3))
    }

    @Test
    fun `ändern, als zurück melden und wieder öffnen`() = runBlocking<Unit> {
        val id = drill()
        val vm = viewModel(loan = id)
        vm.await { it.status == LoanEditorStatus.READY && it.loan != null }
        assertThat(vm.state.draft.title).isEqualTo("Bohrmaschine")
        assertThat(vm.state.isDirty).isFalse()

        vm.change { copy(reason = "Regal und Lampe") }
        vm.markReturned()
        vm.await { it.status == LoanEditorStatus.SAVED }

        val returned = checkNotNull(loans.get(id))
        assertThat(returned.reason).isEqualTo("Regal und Lampe")
        assertThat(returned.returnedOn).isEqualTo(today)

        val again = viewModel(loan = id)
        again.await { it.loan != null }
        assertThat(again.state.returned).isTrue()
        again.markOpen()
        again.await { it.status == LoanEditorStatus.SAVED }
        assertThat(checkNotNull(loans.get(id)).returnedOn).isNull()
    }

    @Test
    fun `nach dem Löschen meldet sich die Leihe als verschwunden`() = runBlocking<Unit> {
        val id = drill()
        val vm = viewModel(loan = id)
        vm.await { it.loan != null }

        vm.delete()
        vm.await { it.status == LoanEditorStatus.DELETED }

        assertThat(loans.get(id)).isNull()
        viewModel(loan = id).await { it.status == LoanEditorStatus.MISSING }
    }

    @Test
    fun `der Entwurf übersteht den Neustart, etwa während die Kamera offen ist`() = runBlocking<Unit> {
        val saved = SavedStateHandle()
        val first = viewModel(person = lena, saved = saved)
        first.change { copy(title = "Zelt", term = LoanTerm.Until(today.plusDays(5))) }

        val second = viewModel(person = lena, saved = saved)

        assertThat(second.state.draft).isEqualTo(first.state.draft)
        assertThat(second.state.isDirty).isTrue()
    }
}
