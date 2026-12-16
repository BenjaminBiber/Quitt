package io.github.benjaminbiber.quitt.feature.remind

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.feature.person.isLargeFont
import io.github.benjaminbiber.quitt.ui.components.PageScaffold
import io.github.benjaminbiber.quitt.ui.components.QuittButton
import io.github.benjaminbiber.quitt.ui.components.quittFieldColors

/** Zustandslose Seite „Zahlungsdaten“, auch für Bilder und Tests. Ohne [form] wird noch geladen. */
@Composable
fun PaymentDetailsContent(
    form: PaymentForm?,
    onEdit: (PaymentForm) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PageScaffold(
        title = stringResource(R.string.remind_payment_title),
        onBack = onBack,
        modifier = modifier,
        bottomBar = {
            QuittButton(
                text = stringResource(R.string.remind_payment_save),
                onClick = onSave,
                enabled = form != null,
                modifier = Modifier
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
            )
        },
    ) { padding ->
        if (form == null) return@PageScaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.remind_payment_privacy),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Field(
                value = form.holder,
                onChange = { onEdit(form.copy(holder = it)) },
                label = R.string.remind_payment_holder,
                error = R.string.remind_payment_holder_missing.takeIf { form.holderError },
                keyboard = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )
            Field(
                value = form.iban,
                onChange = { onEdit(form.copy(iban = it)) },
                label = R.string.remind_payment_iban,
                error = R.string.remind_payment_iban_invalid.takeIf { form.ibanError },
                keyboard = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            )
            Field(
                value = form.payPal,
                onChange = { onEdit(form.copy(payPal = it)) },
                label = R.string.remind_payment_paypal,
                hint = R.string.remind_payment_paypal_hint,
                error = R.string.remind_payment_paypal_invalid.takeIf { form.payPalError },
                keyboard = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
            )
        }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes error: Int?,
    keyboard: KeyboardOptions,
    @StringRes hint: Int? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.replace("\n", "")) },
        label = { Text(stringResource(label)) },
        supportingText = (error ?: hint)?.let { { Text(stringResource(it)) } },
        isError = error != null,
        keyboardOptions = keyboard,
        // Bei großer Schrift passt eine IBAN nicht in eine Zeile.
        singleLine = !isLargeFont(),
        shape = MaterialTheme.shapes.medium,
        colors = quittFieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}
