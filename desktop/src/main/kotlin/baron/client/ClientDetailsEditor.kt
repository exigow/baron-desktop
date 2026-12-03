package baron.client

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import baron.client.ClientDetails.CLIENT_LINES
import baron.client.ClientDetails.clientText
import baron.editor.fields.FieldsEditor
import baron.editor.tabs.EditorTabs
import baron.language.Strings.Companion.LocalStrings
import baron.warnings.Warning

@Composable
fun ClientDetailsEditor(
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
