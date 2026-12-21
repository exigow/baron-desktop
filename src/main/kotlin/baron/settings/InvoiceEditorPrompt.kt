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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import baron.editor.editorTextStyle
import baron.language.Strings.Companion.LocalStrings
import baron.ui.Prompt
import org.jetbrains.jewel.ui.component.CheckboxRow
import org.jetbrains.jewel.ui.component.GroupHeader
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField

@Composable
fun InvoiceEditorPrompt(
    quantity: String?,
    price: String?,
    notes: String,
    shops: Boolean,
    smartPaste: Boolean,
    checkForUpdates: Boolean,
    onSave: (
        quantity: Double?, price: Double?, notes: String, shops: Boolean, smartPaste: Boolean, checkForUpdates: Boolean
    ) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val shown = quantity.orEmpty()
    var enteredQuantity by remember { mutableStateOf(TextFieldValue(shown, TextRange(0, shown.length))) }
    var enteredPrice by remember { mutableStateOf(TextFieldValue(price.orEmpty())) }
    var enteredNotes by remember { mutableStateOf(TextFieldValue(notes)) }
    var shopsChecked by remember { mutableStateOf(shops) }
    var smartPasteChecked by remember { mutableStateOf(smartPaste) }
    var checkForUpdatesChecked by remember { mutableStateOf(checkForUpdates) }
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
        strings.message("settings.editor"),
        null,
        strings.message("button.save"),
        valid(enteredQuantity) && valid(enteredPrice),
        {
            onSave(
                positive(enteredQuantity),
                positive(enteredPrice),
                enteredNotes.text.trim()
                    .replace('\t', ' '),
                shopsChecked,
                smartPasteChecked,
                checkForUpdatesChecked
            )
        },
        onCancel,
        modifier,
        initialFocus = field
    ) {
        Spacer(Modifier.height(12.dp))
        GroupHeader(strings.message("settings.editor.defaults"))
        listOf(
            Triple("service.field.quantity", enteredQuantity) { entered: TextFieldValue -> enteredQuantity = entered },
            Triple("service.field.unit.net", enteredPrice) { entered: TextFieldValue -> enteredPrice = entered },
            Triple("invoice.field.notes", enteredNotes) { entered: TextFieldValue -> enteredNotes = entered }
        ).forEachIndexed { index, (label, entered, onChange) ->
            Spacer(Modifier.height(8.dp))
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
        Spacer(Modifier.height(16.dp))
        GroupHeader(strings.message("settings.editor.features"))
        Spacer(Modifier.height(8.dp))
        CheckboxRow(
            checked = shopsChecked,
            onCheckedChange = { shopsChecked = it },
            modifier = Modifier.testTag("settings.editor.shops")
        ) { Text(strings.message("settings.editor.shops")) }
        Spacer(Modifier.height(8.dp))
        CheckboxRow(
            checked = smartPasteChecked,
            onCheckedChange = { smartPasteChecked = it },
            modifier = Modifier.testTag("settings.editor.smart.paste")
        ) { Text(strings.message("settings.editor.smart.paste")) }
        Spacer(Modifier.height(8.dp))
        CheckboxRow(
            checked = checkForUpdatesChecked,
            onCheckedChange = { checkForUpdatesChecked = it },
            modifier = Modifier.testTag("settings.editor.updates")
        ) { Text(strings.message("settings.editor.updates")) }
    }
}
