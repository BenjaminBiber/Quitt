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
import io.github.benjaminbiber.quitt.data.model.NewPurchaseItem
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseItemId
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PurchaseItemEditorViewModelTest {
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

    private suspend fun raclette() =
        purchases.add(NewPurchase(Money.ZERO, "Raclette-Abend", Category.FOOD, Fixtures.today))

    private fun viewModel(id: PurchaseId, item: PurchaseItemId? = null, handle: SavedStateHandle = SavedStateHandle()) =
        viewModels.keep(PurchaseItemEditorViewModel(purchases, Fixtures.clock, handle, id, item, "Position"))

    private suspend fun PurchaseItemEditorViewModel.await(status: PurchaseEditorStatus) =
        await({ state }) { it.status == status }

    private suspend fun items() = purchases.observeAll().first().single().items

    @Test
    fun `hinzufügen braucht einen Betrag, doppeltes Antippen speichert einmal`() = runBlocking<Unit> {
        val vm = viewModel(raclette())
        vm.await(PurchaseEditorStatus.READY)
        assertThat(vm.state.purchaseTitle).isEqualTo("Raclette-Abend")
        vm.change { copy(title = "Käse") }
        assertThat(vm.state.canSave).isFalse()
        vm.change { copy(title = "", amount = AmountInput("28,5")) }

        vm.save()
        vm.save()
        vm.await(PurchaseEditorStatus.SAVED)

        assertThat(items().single().title).isEqualTo("Position")
        assertThat(items().single().amount).isEqualTo(Money(28_50))
    }

    @Test
    fun `ändern und löschen`() = runBlocking<Unit> {
        val id = raclette()
        purchases.addItem(id, NewPurchaseItem(Money(28_50), "Käse", Fixtures.today))
        val item = items().single().id
        val vm = viewModel(id, item)
        vm.await(PurchaseEditorStatus.READY)
        assertThat(vm.state.isDirty).isFalse()
        vm.change { copy(amount = AmountInput("30")) }
        vm.save()
        vm.await(PurchaseEditorStatus.SAVED)
        assertThat(items().single().amount).isEqualTo(Money(30_00))

        val again = viewModel(id, item)
        again.await(PurchaseEditorStatus.READY)
        again.delete()
        again.await(PurchaseEditorStatus.DELETED)
        assertThat(items()).isEmpty()
        viewModel(id, item).await(PurchaseEditorStatus.MISSING)
    }

    @Test
    fun `Eingaben überleben den Prozesstod`() = runBlocking<Unit> {
        val id = raclette()
        val handle = SavedStateHandle()
        val vm = viewModel(id, handle = handle)
        vm.await(PurchaseEditorStatus.READY)
        vm.change { copy(amount = AmountInput("12,5"), title = "Getränke") }

        val copy = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        val restored = viewModel(id, handle = copy)
        restored.await(PurchaseEditorStatus.READY)

        assertThat(restored.state.draft).isEqualTo(vm.state.draft)
        assertThat(restored.state.isDirty).isTrue()
    }
}
