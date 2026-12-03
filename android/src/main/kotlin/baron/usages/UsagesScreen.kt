package baron.usages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.ui.EmptyState
import baron.ui.ScreenBar
import java.time.LocalDate

@Composable
fun UsagesScreen(model: AppModel, target: Any, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    val invoices = model.usages(target)
    val today = remember { LocalDate.now() }
    Scaffold(
        modifier,
        topBar = {
            ScreenBar("${strings.message("usages.title")}: ${model.titleOf(target)}", onBack = { navigation.back() })
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (invoices.isEmpty()) {
                EmptyState(strings.message("statistics.income.empty"))
                return@Column
            }
            LazyColumn(
                Modifier.fillMaxSize()
                    .testTag("usages")
            ) {
                items(invoices, key = { it.id }) { inv ->
                    ListItem(
                        modifier = Modifier.clickable { navigation.open(Screen.Invoice(inv.id)) }
                            .testTag("usage.row"),
                        supportingContent = { Text(inv.client, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingContent = { Text(strings.dates.elapsed(inv.date, today)) }
                    ) { Text(model.title(inv), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}
