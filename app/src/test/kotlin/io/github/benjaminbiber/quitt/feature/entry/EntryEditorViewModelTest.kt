package io.github.benjaminbiber.quitt.feature.entry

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
import io.github.benjaminbiber.quitt.data.model.EntryId
import io.github.benjaminbiber.quitt.data.model.NewPurchase
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.model.PurchaseId
import io.github.benjaminbiber.quitt.data.model.PurchaseShare
import io.github.benjaminbiber.quitt.data.model.SplitInfo
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.repo.PurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.RoomEntryRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPersonRepository
import io.github.benjaminbiber.quitt.data.repo.RoomPurchaseRepository
import io.github.benjaminbiber.quitt.data.repo.RoomStandingOrderRepository
import io.github.benjaminbiber.quitt.data.repo.StandingOrderRepository
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceEndKind
import io.github.benjaminbiber.quitt.feature.standing.RecurrenceInput
import io.github.benjaminbiber.quitt.standing.StandingOrderProcessor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntryEditorViewModelTest {
    private lateinit var db: QuittDatabase
    private val viewModels = ViewModels()
    private lateinit var persons: PersonRepository
    private lateinit var entries: EntryRepository
    private lateinit var purchases: PurchaseRepository
    private lateinit var orders: StandingOrderRepository
    private lateinit var processor: StandingOrderProcessor
    private lateinit var people: Fixtures.People

    @Before
    fun setUp() {
        db = inMemoryDatabase()
        persons = RoomPersonRepository(db, Fixtures.clock)
        entries = RoomEntryRepository(db, Fixtures.clock)
        purchases = RoomPurchaseRepository(db, Fixtures.clock)
        orders = RoomStandingOrderRepository(db, Fixtures.clock)
        processor = StandingOrderProcessor(orders, persons, Fixtures.clock)
        people = runBlocking { Fixtures.insertMockup(persons, entries) }
    }

    @After
    fun tearDown() {
        viewModels.finish()
        db.close()
    }

    private fun viewModel(
        person: PersonId? = null,
        entry: EntryId? = null,
        handle: SavedStateHandle = SavedStateHandle(),
        purchase: PurchaseId? = null,
    ) = viewModels.keep(
        EntryEditorViewModel(
            persons = persons,
            entries = entries,
            purchases = purchases,
            orders = orders,
            processor = processor,
            clock = Fixtures.clock,
            savedState = handle,
            personId = person,
            entryId = entry,
            purchaseId = purchase,
            categoryName = { it.name },
        ),
    )

    private suspend fun EntryEditorViewModel.await(check: (EntryEditorState) -> Boolean) = await({ state }, check)

    private suspend fun entriesOf(id: PersonId) = entries.observeForPerson(id).first()

    /** Wie nach einem Prozesstod: neues Handle nur mit dem Gesicherten. */
    private fun SavedStateHandle.afterProcessDeath() = SavedStateHandle(keys().associateWith { get<Any?>(it) })

    @Test
    fun `Betrag plus Person reicht zum Speichern`() = runBlocking<Unit> {
        val vm = viewModel(person = people.tom)
        assertThat(vm.state.canSave).isFalse()
        vm.change { copy(amount = AmountInput("12,50")) }
        assertThat(vm.state.canSave).isTrue()

        vm.save()
        vm.await { it.status == EditorStatus.SAVED }

        val entry = entriesOf(people.tom).single { it.title == "OTHER" }
        assertThat(entry.amount).isEqualTo(Money(12_50))
        assertThat(entry.date).isEqualTo(Fixtures.today)
    }

    @Test
    fun `doppeltes Antippen speichert nur einmal und zu dritt entsteht eine Gruppe`() = runBlocking<Unit> {
        val vm = viewModel()
        vm.change {
            addPersons(listOf(people.lena, people.jonas)).copy(amount = AmountInput("62,40"), title = "Raclette")
        }

        vm.save()
        vm.save()
        vm.await { it.status == EditorStatus.SAVED }
        vm.save()

        val lena = entriesOf(people.lena).single { it.title == "Raclette" }
        val jonas = entriesOf(people.jonas).single { it.title == "Raclette" }
        assertThat(listOf(lena.amount, jonas.amount)).containsExactly(Money(20_80), Money(20_80))
        assertThat(lena.split).isEqualTo(jonas.split)
        assertThat(lena.split?.partyCount).isEqualTo(3)
        assertThat(lena.split?.groupId).isNotEmpty()
    }

    @Test
    fun `Ändern behält ID und Gruppe`() = runBlocking<Unit> {
        val before = entriesOf(people.lena).single { it.title == "Hüttenwochenende" }
        val vm = viewModel(entry = before.id)
        vm.await { it.status == EditorStatus.READY }
        assertThat(vm.state.isDirty).isFalse()
        assertThat(vm.state.draft.amount.display).isEqualTo("62,40")

        vm.change { copy(amount = AmountInput("70"), title = "Hütte", category = Category.HOME) }
        vm.save()
        vm.await { it.status == EditorStatus.SAVED }

        assertThat(entries.get(before.id))
            .isEqualTo(before.copy(amount = Money(70_00), title = "Hütte", category = Category.HOME))
        assertThat(before.split).isEqualTo(SplitInfo("huette", Money(249_60), 4))
        assertThat(entriesOf(people.lena)).hasSize(4)
    }

    @Test
    fun `Eingaben überleben den Prozesstod`() {
        val handle = SavedStateHandle()
        val vm = viewModel(person = people.lena, handle = handle)
        vm.change { withPayer(other = true).copy(amount = AmountInput("12,5"), title = "Kino") }

        val restored = viewModel(person = people.lena, handle = handle.afterProcessDeath())

        assertThat(restored.state.draft).isEqualTo(vm.state.draft)
        assertThat(restored.state.isDirty).isTrue()
    }

    @Test
    fun `auch beim Ändern überleben Eingaben den Prozesstod`() = runBlocking<Unit> {
        val id = entriesOf(people.tom).single().id
        val handle = SavedStateHandle()
        val vm = viewModel(entry = id, handle = handle)
        vm.await { it.status == EditorStatus.READY }
        vm.change { copy(title = "Festival") }

        val restored = viewModel(entry = id, handle = handle.afterProcessDeath())
        restored.await { it.status == EditorStatus.READY }

        assertThat(restored.state.draft.title).isEqualTo("Festival")
        assertThat(restored.state.isDirty).isTrue()
    }

    @Test
    fun `gelöschte Buchung wird gemeldet`() = runBlocking<Unit> {
        val vm = viewModel(entry = EntryId(999))

        vm.await { it.status == EditorStatus.MISSING }
    }

    @Test
    fun `schlägt die zuletzt benutzten Personen vor, bis jemand gewählt ist`() = runBlocking<Unit> {
        persons.create("Anna Weber")
        val vm = viewModel()

        val state = vm.await { it.people.size == 4 }
        assertThat(state.suggestions.map { it.name })
            .containsExactly("Lena Maurer", "Jonas Seidl", "Tom Kern").inOrder()

        vm.change { addPersons(listOf(people.lena)) }
        assertThat(vm.state.suggestions).isEmpty()
        assertThat(vm.state.selected.map { it.name }).containsExactly("Lena Maurer")
    }

    @Test
    fun `Wiederholen legt je Person einen Dauerauftrag an und bucht heute genau einmal`() = runBlocking<Unit> {
        val vm = viewModel()
        vm.change {
            addPersons(listOf(people.lena, people.jonas)).copy(
                amount = AmountInput("30"),
                title = "Streaming",
                category = Category.SUBSCRIPTION,
                repeat = RecurrenceInput(start = Fixtures.today),
            )
        }
        val lenaBefore = entriesOf(people.lena).size

        vm.save()
        vm.save()
        vm.await { it.status == EditorStatus.SAVED }
        // Ein weiterer Lauf, wie beim nächsten App-Start, bucht nichts doppelt.
        processor.run()

        val all = orders.observeAll().first()
        assertThat(all.map { it.personId }).containsExactly(people.lena, people.jonas)
        assertThat(all.map { it.amount }).containsExactly(Money(10_00), Money(10_00))
        assertThat(all.map { it.recurrence.start }.distinct()).containsExactly(Fixtures.today)
        val streaming = entriesOf(people.lena).filter { it.title == "Streaming" }
        assertThat(streaming).hasSize(1)
        assertThat(streaming.single().standingOrderId).isNotNull()
        assertThat(streaming.single().date).isEqualTo(Fixtures.today)
        assertThat(entriesOf(people.lena)).hasSize(lenaBefore + 1)
        assertThat(entriesOf(people.jonas).count { it.title == "Streaming" }).isEqualTo(1)
    }

    @Test
    fun `Wiederholung überlebt den Prozesstod`() {
        val handle = SavedStateHandle()
        val vm = viewModel(person = people.lena, handle = handle)
        vm.change {
            copy(repeat = RecurrenceInput(start = date, interval = 2, end = RecurrenceEndKind.AFTER, endCount = 5))
        }

        val restored = viewModel(person = people.lena, handle = handle.afterProcessDeath())

        assertThat(restored.state.draft.repeat).isEqualTo(vm.state.draft.repeat)
    }

    @Test
    fun `eine Anschaffung aufteilen übernimmt ihre Angaben und macht sie zu einer aufgeteilten`() = runBlocking<Unit> {
        val day = Fixtures.today.minusDays(3)
        val id = purchases.add(NewPurchase(Money(90_00), "Drucker", Category.HOME, day))
        val vm = viewModel(purchase = id)
        vm.await { it.status == EditorStatus.READY }
        assertThat(vm.state.distributing).isTrue()
        assertThat(vm.state.isDirty).isFalse()
        assertThat(vm.state.canSave).isFalse()

        vm.change { addPersons(listOf(people.lena, people.jonas)) }
        vm.save()
        vm.save()
        vm.await { it.status == EditorStatus.SAVED }

        val lena = entriesOf(people.lena).single { it.purchaseId == id }
        assertThat(lena.amount).isEqualTo(Money(30_00))
        assertThat(lena.title).isEqualTo("Drucker")
        assertThat(lena.category).isEqualTo(Category.HOME)
        assertThat(lena.date).isEqualTo(day)
        assertThat(purchases.get(id)?.shares).containsExactly(
            PurchaseShare("Lena Maurer", Money(30_00)),
            PurchaseShare("Jonas Seidl", Money(30_00)),
        )
    }

    @Test
    fun `eine Anschaffung lässt sich nicht zweimal aufteilen`() = runBlocking<Unit> {
        val id = purchases.add(NewPurchase(Money(90_00), "Drucker", Category.HOME, Fixtures.today))
        val first = viewModel(purchase = id)
        val second = viewModel(purchase = id)
        listOf(first, second).forEach { vm ->
            vm.await { it.status == EditorStatus.READY }
            vm.change { addPersons(listOf(people.lena)) }
        }
        first.save()
        first.await { it.status == EditorStatus.SAVED }

        second.save()
        second.await { it.status == EditorStatus.MISSING }
        viewModel(purchase = id).await { it.status == EditorStatus.MISSING }

        assertThat(entriesOf(people.lena).filter { it.purchaseId == id }).hasSize(1)
    }

    @Test
    fun `auch beim Aufteilen überlebt die Auswahl den Prozesstod`() = runBlocking<Unit> {
        val id = purchases.add(NewPurchase(Money(90_00), "Drucker", Category.HOME, Fixtures.today))
        val handle = SavedStateHandle()
        val vm = viewModel(purchase = id, handle = handle)
        vm.await { it.status == EditorStatus.READY }
        vm.change { addPersons(listOf(people.lena)) }

        val restored = viewModel(purchase = id, handle = handle.afterProcessDeath())
        restored.await { it.status == EditorStatus.READY }

        assertThat(restored.state.draft).isEqualTo(vm.state.draft)
    }

    @Test
    fun `gleiche Vornamen werden ausgeschrieben`() = runBlocking<Unit> {
        val other = persons.create("Lena Vogt")
        val vm = viewModel()
        vm.await { it.people.size == 4 }
        vm.change { addPersons(listOf(people.lena, people.tom, other)) }

        assertThat(vm.state.shortName(people.lena)).isEqualTo("Lena Maurer")
        assertThat(vm.state.shortName(people.tom)).isEqualTo("Tom")
    }
}
