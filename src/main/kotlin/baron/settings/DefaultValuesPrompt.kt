package baron.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import baron.editor.editorTextStyle
import baron.language.Strings.Companion.LocalStrings
import baron.ui.Prompt
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField

@Composable
fun DefaultValuesPrompt(
    quantity: String?, price: String?, notes: String, onSave: (Double?, Double?, String) -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val shown = quantity.orEmpty()
    var enteredQuantity by remember { mutableStateOf(TextFieldValue(shown, TextRange(0, shown.length))) }
    var enteredPrice by remember { mutableStateOf(TextFieldValue(price.orEmpty())) }
    var enteredNotes by remember { mutableStateOf(TextFieldValue(notes)) }
    val field = remember { FocusRequester() }
    val style = editorTextStyle()
    fun positive(entered: TextFieldValue) =
        entered.text.trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it > 0 }

    fun valid(entered: TextFieldValue) =
        entered.text.isBlank() || positive(entered) != null
    Prompt(
        strings.message("settings.default"),
        strings.message("settings.default.hint"),
        strings.message("button.save"),
        valid(enteredQuantity) && valid(enteredPrice),
        {
            onSave(
                positive(enteredQuantity),
                positive(enteredPrice),
                enteredNotes.text.trim()
                    .replace('\t', ' ')
            )
        },
        onCancel,
        modifier,
        initialFocus = field
    ) {
        listOf(
            Triple("service.field.quantity", enteredQuantity) { entered: TextFieldValue -> enteredQuantity = entered },
            Triple("service.field.unit.net", enteredPrice) { entered: TextFieldValue -> enteredPrice = entered },
            Triple("invoice.field.notes", enteredNotes) { entered: TextFieldValue -> enteredNotes = entered }
        ).forEachIndexed { index, (label, entered, onChange) ->
            Spacer(Modifier.height(if (index == 0) 12.dp else 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.message(label), Modifier.width(96.dp))
                TextField(
                    entered,
                    onChange,
                    if (index == 0) Modifier.weight(1f)
                        .focusRequester(field) else Modifier.weight(1f),
                    textStyle = style
                )
            }
        }
    }
}
