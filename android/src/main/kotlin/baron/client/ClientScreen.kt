package baron.client

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import baron.AppModel
import baron.client.ClientDetails.CLIENT_LINES
import baron.language.Strings.Companion.LocalStrings
import baron.text.TextCells
import baron.ui.EntityFields
import baron.ui.EntityScreen
import baron.ui.FormField

@Composable
fun ClientScreen(model: AppModel, client: ClientRow, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val tab = ClientTab(client.id)
    val text = model.clientEdits.text(client)
    val lines = text.split('\n')
    EntityScreen(
        model,
        tab,
        strings.message(if (client.id < 0) "client.new.hint" else "phone.client.local"),
        "client.editor",
        modifier
    ) {
        EntityFields(
            CLIENT_LINES.map { line -> line.map { it.title(strings) } },
            text,
            { model.clientEdits.change(client, it) },
            model.warningsOf(tab, text),
            "client",
            setOf(ClientField.DaysToPayment.title(strings))
        )
        FormField(
            strings.message("client.field.note"),
            lines.drop(CLIENT_LINES.size)
                .joinToString("\n"),
            { note ->
                val fields = lines.take(CLIENT_LINES.size)
                    .let { it + List(CLIENT_LINES.size - it.size) { "" } }
                model.clientEdits.change(client, (fields + note.replace('\t', ' ')).joinToString("\n"))
            },
            "client.note",
            singleLine = false
        )
    }
}
