package baron.client

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import baron.client.ClientDetails.CLIENT_LINES
import baron.client.ClientDetails.clientText
import baron.editor.fields.FieldsEditor
import baron.editor.tabs.EditorTabs
import baron.language.Strings.Companion.LocalStrings
import baron.warnings.Warning

object ClientDetails {
    val CLIENT_LINES = listOf(
        listOf(ClientField.Name),
        listOf(ClientField.TaxCode),
        listOf(
            ClientField.Street,
            ClientField.StreetNumber,
            ClientField.FlatNumber,
            ClientField.PostCode,
            ClientField.City,
            ClientField.Country
        ),
        listOf(ClientField.Email),
        listOf(ClientField.PhoneNumber),
        listOf(ClientField.DaysToPayment)
    )

    fun clientText(client: ClientRow) =
        CLIENT_LINES.joinToString("\n") { line -> line.joinToString("\t") { it.text(client) } } + "\n" + client.note

    fun editedClient(client: ClientRow, text: String): ClientRow {
        val lines = text.split('\n')
        val cells = CLIENT_LINES.flatMapIndexed { row, fields ->
            val line = lines.getOrElse(row) { "" }
                .split('\t')
            fields.mapIndexed { c, field ->
                field to line.getOrElse(c) { "" }
                    .trim()
            }
        }
            .toMap()
        return client.copy(
            name = cells.getValue(ClientField.Name),
            taxCode = cells.getValue(ClientField.TaxCode),
            street = cells.getValue(ClientField.Street),
            streetNumber = cells.getValue(ClientField.StreetNumber),
            flatNumber = cells.getValue(ClientField.FlatNumber),
            postCode = cells.getValue(ClientField.PostCode),
            city = cells.getValue(ClientField.City),
            country = cells.getValue(ClientField.Country),
            note = lines.drop(CLIENT_LINES.size)
                .joinToString("\n"),
            email = cells.getValue(ClientField.Email),
            phoneNumber = cells.getValue(ClientField.PhoneNumber),
            daysToPayment = cells.getValue(ClientField.DaysToPayment)
        )
    }
}

@Composable
fun ClientDetails(
    client: ClientRow,
    edits: ClientEdits,
    warningsOf: (Any, String) -> List<Warning>,
    tabs: EditorTabs,
    focusRequester: FocusRequester
) {
    val strings = LocalStrings.current
    FieldsEditor(
        ClientTab(client.id), CLIENT_LINES.map { line -> line.map { it.title(strings) } }, { edits.text(client) },
        clientText(client), { edits.change(client, it) }, warningsOf, tabs, focusRequester, "client.editor",
        noteTitle = strings.message("client.field.note")
    )
}
