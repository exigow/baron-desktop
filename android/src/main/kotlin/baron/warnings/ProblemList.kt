package baron.warnings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.client.ClientTab
import baron.completion.CompletionFilter.matchedChars
import baron.language.Strings.Companion.LocalStrings
import baron.themes.SeverityColor
import baron.ui.EmptyState

@Composable
fun ProblemList(model: AppModel, search: String, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val warnings = model.warnings
    val tabs = remember(warnings, model.invoices, model.clientRows, search, strings) {
        val owners = model.invoices.map<_, Any> { it.id } + model.clientRows.map { ClientTab(it.id) }
        owners.filter { it in warnings && (search.isBlank() || matchedChars(model.titleOf(it), search) != null) }
    }
    if (tabs.isEmpty()) {
        EmptyState(strings.message("warnings.empty"), modifier)
        return
    }
    LazyColumn(
        modifier.fillMaxSize()
            .testTag("problems")
    ) {
        items(tabs, key = { it.toString() }) { tab ->
            Column(
                Modifier.fillMaxWidth()
                    .clickable { model.navigation.openTab(tab) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("problem.row")
            ) {
                Text(
                    model.titleOf(tab),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
                for (warning in warnings[tab].orEmpty()) {
                    Text(
                        warning.message(strings),
                        color = SeverityColor.of(warning.severity),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
