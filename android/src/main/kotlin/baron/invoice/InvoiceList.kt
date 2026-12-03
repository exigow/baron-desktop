package baron.invoice

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.completion.CompletionFilter.matchedChars
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.money
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.ui.EditedDot
import java.time.YearMonth

object InvoiceList {
    const val DRAFT_ALPHA = 0.6f
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InvoiceList(
    model: AppModel,
    invoices: List<InvoiceRow>,
    search: String,
    onActions: (InvoiceRow) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val months = remember(invoices, search, strings) {
        invoices.filter {
            val shown = "${model.title(it)} ${invoiceClientOf(model.edits.text(it))}"
            search.isBlank() || matchedChars(shown, search) != null
        }
            .groupBy { it.month }
    }
    LazyColumn(
        modifier.fillMaxSize()
            .testTag("invoices")
    ) {
        months.forEach { (month, inMonth) ->
            stickyHeader(key = month) {
                Text(
                    runCatching { strings.dates.monthTitle(YearMonth.parse(month)) }.getOrDefault(month),
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            items(inMonth, key = { it.id }) { inv ->
                ListItem(
                    modifier = Modifier.combinedClickable(
                        onClick = { model.navigation.open(Screen.Invoice(inv.id)) },
                        onLongClick = { onActions(inv) }
                    )
                        .alpha(if (inv.draft) InvoiceList.DRAFT_ALPHA else 1f)
                        .testTag("invoice.row"),
                    supportingContent = {
                        Text(invoiceClientOf(model.edits.text(inv)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingContent = { EditedDot(model.isEdited(inv.id), model.hasErrors(inv.id)) },
                    trailingContent = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${money(inv.gross)} ${inv.currency}", style = MaterialTheme.typography.bodyMedium)
                            Text(strings.dates.dayName(inv.date), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                ) { Text(model.title(inv), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}
