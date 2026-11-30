package baron.client

import baron.edits.Edit
import baron.edits.RowEdits
import baron.language.Strings

class ClientEdits(
    restored: Map<Long, Edit> = emptyMap()
) : RowEdits<ClientRow>(restored, ClientRow::id, ClientDetails::clientText) {
    fun title(client: ClientRow, strings: Strings) =
        (editedName(client) ?: client.name).trim()
            .ifEmpty { if (client.id < 0) strings.titles.newClientName((-client.id).toInt()) else "" }
}
