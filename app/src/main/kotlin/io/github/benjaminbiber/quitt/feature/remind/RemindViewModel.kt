package io.github.benjaminbiber.quitt.feature.remind

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.benjaminbiber.quitt.core.ledger.EntryKind
import io.github.benjaminbiber.quitt.core.payment.Iban
import io.github.benjaminbiber.quitt.core.payment.PayPalLink
import io.github.benjaminbiber.quitt.core.reminder.ReminderText
import io.github.benjaminbiber.quitt.core.reminder.ReminderTone
import io.github.benjaminbiber.quitt.data.model.Entry
import io.github.benjaminbiber.quitt.data.model.PersonBalance
import io.github.benjaminbiber.quitt.data.model.PersonId
import io.github.benjaminbiber.quitt.data.repo.EntryRepository
import io.github.benjaminbiber.quitt.data.repo.PersonRepository
import io.github.benjaminbiber.quitt.data.settings.PaymentDetails
import io.github.benjaminbiber.quitt.data.settings.SettingsRepository
import io.github.benjaminbiber.quitt.feature.person.firstName
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Erinnerung an eine Person: Text in der gewählten Tonlage, frei änderbar, und GiroCode. */
@HiltViewModel
class RemindViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    persons: PersonRepository,
    entries: EntryRepository,
    settings: SettingsRepository,
    private val sharer: ReminderSharer,
) : ViewModel() {
    private val personId = PersonId(checkNotNull(savedState.get<Long>(PERSON_ID)) { "personId fehlt" })

    val state: StateFlow<RemindState> = combine(
        persons.observe(personId),
        entries.observeForPerson(personId),
        settings.settings,
    ) { person, list, current ->
        if (person == null || !person.balance.isPositive) {
            RemindState.Gone
        } else {
            RemindState.Loaded(reminder(person, list, current.payment))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), RemindState.Loading)

    // Compose-Zustand statt Flow: Ein Textfeld verliert sonst beim schnellen Tippen Zeichen.
    var tone by mutableStateOf(savedState.get<ReminderTone>(TONE) ?: ReminderTone.CASUAL)
        private set

    /** Von Hand geänderter Text; `null`, solange der Vorschlag gilt. */
    var editedText by mutableStateOf(savedState.get<String>(EDITED_TEXT))
        private set

    var attachGiroCode by mutableStateOf(savedState.get<Boolean>(ATTACH) ?: true)
        private set

    /** Neue Tonlage, neuer Vorschlag: Eigene Änderungen entfallen. */
    fun selectTone(value: ReminderTone) {
        tone = value
        savedState[TONE] = value
        resetText()
    }

    fun editText(value: String) {
        editedText = value
        savedState[EDITED_TEXT] = value
    }

    fun resetText() {
        editedText = null
        savedState[EDITED_TEXT] = null
    }

    fun setAttached(value: Boolean) {
        attachGiroCode = value
        savedState[ATTACH] = value
    }

    /** Auftrag für das Teilen-Menü, `null`, wenn es nichts zu erinnern gibt. */
    suspend fun shareIntent(giroCode: Bitmap?): Intent? {
        val loaded = state.value as? RemindState.Loaded ?: return null
        return sharer.intent(editedText ?: loaded.reminder.compose(tone), giroCode.takeIf { attachGiroCode })
    }

    private fun reminder(person: PersonBalance, entries: List<Entry>, payment: PaymentDetails) = ReminderText(
        name = firstName(person.person.name),
        amount = person.balance,
        titles = entries.filter { it.kind == EntryKind.EXPENSE && it.amount.isPositive }.map { it.title },
        payPalUrl = PayPalLink.parseName(payment.payPalName)?.let { PayPalLink.url(it, person.balance) },
        iban = Iban.parse(payment.iban),
        holder = payment.holder,
    )

    private companion object {
        /** Name des Arguments in `Route.Remind`. */
        const val PERSON_ID = "personId"
        const val TONE = "tone"
        const val EDITED_TEXT = "editedText"
        const val ATTACH = "attach"
        const val STOP_TIMEOUT = 5_000L
    }
}
