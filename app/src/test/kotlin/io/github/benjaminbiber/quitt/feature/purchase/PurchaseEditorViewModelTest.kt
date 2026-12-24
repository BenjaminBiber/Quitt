package io.github.benjaminbiber.quitt.feature.purchase

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.benjaminbiber.quitt.ViewModels
import io.github.benjaminbiber.quitt.await
import io.github.benjaminbiber.quitt.core.ledger.Category
import io.github.benjaminbiber.quitt.core.money.AmountInput
import io.github.benjaminbiber.quitt.core.money.Money
import io.github.benjaminbiber.quitt.data.Fixtures
import io.github.benjaminbiber.quitt.data.db.QuittDatabase
import io.github.benjaminbiber.quitt.data.inMemoryDatabase
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PurchaseEditorViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private val purchases by lazy { RoomPurchaseRepository(db, Fixtures.clock) }

    @Before
    fun setUp() {
        db = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
    }

    private fun viewModel(id: PurchaseId? = null, handle: SavedStateHandle = SavedStateHandle()) =
        viewModels.keep(PurchaseEditorViewModel(purchases, Fixtures.clock, handle, id) { it.name })

    private suspend fun PurchaseEditorViewModel.await(status: PurchaseEditorStatus) = await({ state }) {
        it.status ==
            status
    }

    private suspend fun all() = purchases.observeAll().first()

    @Test
    fun `der Betrag genügt, doppeltes Antippen speichert einmal`() = runBlocking<Unit> {
        val vm = viewModel()
        assertThat(vm.state.canSave).isFalse()
        vm.change { copy(amount = AmountInput("12,50")) }

        vm.save()
        vm.save()
        vm.await(PurchaseEditorStatus.SAVED)

        val saved = all().single()
        assertThat(saved.amount).isEqualTo(Money(12_50))
        assertThat(saved.title).isEqualTo("OTHER")
        assertThat(saved.date).isEqualTo(Fixtures.today)
    }

    @Test
    fun `ändern, und was es nicht mehr gibt, fehlt`() = runBlocking<Unit> {
        val id = purchases.add(NewPurchase(Money(9_00), "Kohle", Category.GROCERIES, Fixtures.today))
        val vm = viewModel(id)
        vm.await(PurchaseEditorStatus.READY)
        assertThat(vm.state.isDirty).isFalse()
        vm.change { copy(title = "Grillkohle") }
        vm.save()
        vm.await(PurchaseEditorStatus.SAVED)
        assertThat(all().single().title).isEqualTo("Grillkohle")

        purchases.delete(id)
        viewModel(id).await(PurchaseEditorStatus.MISSING)
    }

    @Test
    fun `der Titel genügt, dann geht es mit den Positionen weiter`() = runBlocking<Unit> {
        val vm = viewModel()
        vm.change { copy(title = "Raclette-Abend") }
        vm.save()
        vm.await(PurchaseEditorStatus.SAVED)

        val saved = all().single()
        assertThat(saved.amount).isEqualTo(Money.ZERO)
        assertThat(vm.state.collecting).isEqualTo(saved.id)

        val priced = viewModel()
        priced.change { copy(amount = AmountInput("5")) }
        priced.save()
        priced.await(PurchaseEditorStatus.SAVED)
        assertThat(priced.state.collecting).isNull()
    }

    @Test
    fun `Eingaben überleben den Prozesstod`() {
        val handle = SavedStateHandle()
        val vm = viewModel(handle = handle)
        vm.change { copy(amount = AmountInput("12,5"), title = "Kino", category = Category.LEISURE) }

        val restored = viewModel(handle = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }))

        assertThat(restored.state.draft).isEqualTo(vm.state.draft)
        assertThat(restored.state.isDirty).isTrue()
    }
}
