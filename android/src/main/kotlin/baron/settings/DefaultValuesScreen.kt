package baron.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.invoice.InvoiceField
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.invoice.InvoiceText.money
import baron.invoice.InvoiceText.quantity
import baron.invoice.service.ServiceColumn
import baron.language.Strings.Companion.LocalStrings
import baron.text.TextCells
import baron.ui.FormField
import baron.ui.ScreenBar
import kotlin.math.roundToLong

object DefaultValuesScreen {
    fun number(entered: String): Double? =
        entered.trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it >= 0 }

    fun valid(entered: String): Boolean =
        entered.isBlank() || number(entered) != null
}

@Composable
fun DefaultValuesScreen(model: AppModel, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val settings = model.settings
    val preferences = settings.preferences
    var enteredQuantity by remember { mutableStateOf(preferences.defaultQuantity?.let(::quantity).orEmpty()) }
    var enteredPrice by remember { mutableStateOf(settings.defaultPrice?.let(::money).orEmpty()) }
    var notes by remember { mutableStateOf(preferences.defaultNotes) }
    Scaffold(
        modifier,
        topBar = { ScreenBar(strings.message("settings.default"), onBack = { model.navigation.back() }) }
    ) { padding ->
        Column(
            Modifier.padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.message("settings.default.hint"), style = MaterialTheme.typography.bodyMedium)
            FormField(
                ServiceColumn.Quantity.title(strings), enteredQuantity, { enteredQuantity = it }, "defaults.quantity",
                numeric = true
            )
            FormField(
                ServiceColumn.UnitNet.title(strings), enteredPrice, { enteredPrice = it }, "defaults.price",
                numeric = true
            )
            FormField(
                InvoiceField.Notes.title(strings), notes, { notes = TextCells.clean(it) }, "defaults.notes",
                singleLine = false
            )
            Button(
                {
                    settings.prefer {
                        it.copy(
                            defaultQuantity = DefaultValuesScreen.number(enteredQuantity),
                            defaultPrice = DefaultValuesScreen.number(enteredPrice)
                                ?.let { p -> (p * GROSZE_PER_ZLOTY).roundToLong().toDouble() / GROSZE_PER_ZLOTY },
                            defaultNotes = notes.trim()
                        )
                    }
                    model.navigation.back()
                },
                Modifier.testTag("defaults.save"),
                enabled = DefaultValuesScreen.valid(enteredQuantity) && DefaultValuesScreen.valid(enteredPrice)
            ) { Text(strings.message("button.save")) }
        }
    }
}
