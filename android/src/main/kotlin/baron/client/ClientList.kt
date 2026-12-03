package baron.client

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import baron.AppModel
import baron.completion.CompletionFilter.matchedChars
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.ui.EditedDot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClientList(
    model: AppModel,
    clients: List<ClientRow>,
    search: String,
    onActions: (ClientRow) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val shown = remember(clients, search, strings) {
        clients.filter { search.isBlank() || matchedChars(model.clientEdits.title(it, strings), search) != null }
    }
    LazyColumn(
        modifier.fillMaxSize()
            .testTag("clients")
    ) {
        items(shown, key = { it.id }) { client ->
            val tab = ClientTab(client.id)
            val details = listOf(client.taxCode, client.city).filter { it.isNotBlank() }
                .joinToString(", ")
            ListItem(
                modifier = Modifier.combinedClickable(
                    onClick = { model.navigation.open(Screen.Client(client.id)) },
                    onLongClick = { onActions(client) }
                )
                    .testTag("client.row"),
                supportingContent = if (details.isEmpty()) null else ({ Text(details, maxLines = 1) }),
                leadingContent = { EditedDot(model.isEdited(tab), model.hasErrors(tab)) },
                trailingContent = model.clientCounts[client.id]?.let { count -> ({ Text(count.toString()) }) }
            ) { Text(model.clientEdits.title(client, strings), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}
