package baron.invoice

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.invoice.CollectiveInvoices.date
import baron.invoice.CollectiveInvoices.issued
import baron.invoice.InvoiceField.Companion.EDITED_DATE
import baron.invoice.InvoiceText.invoiceClientOf
import baron.language.Strings.Companion.LocalStrings
import baron.ui.FormField
import baron.ui.Prompt
import baron.util.PolishOrder
import java.time.LocalDate

@Composable
fun CollectivePrompt(
    proformas: List<String>,
    onCreate: (from: LocalDate, to: LocalDate, clients: List<String>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val today = remember { LocalDate.now() }
    var enteredFrom by remember { mutableStateOf(today.withDayOfMonth(1).format(EDITED_DATE)) }
    var enteredTo by remember { mutableStateOf(today.format(EDITED_DATE)) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val from = date(enteredFrom)
    val to = date(enteredTo)
    val period = if (from != null && to != null && from <= to) from..to else null
    val clients = remember(proformas, period) {
        if (period == null) emptyList()
        else issued(proformas, period.start, period.endInclusive).map(::invoiceClientOf)
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy(PolishOrder) { it.key })
    }
    val checked = clients.map { it.key }
        .filter { it in selected }
    Prompt(
        strings.message("collective.invoice.title"),
        null,
        strings.message("button.create"),
        period != null && checked.isNotEmpty(),
        onConfirm = { period?.let { onCreate(it.start, it.endInclusive, checked) } },
        onCancel = onCancel,
        modifier = modifier
    ) {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FormField(
                strings.message("collective.invoice.from"), enteredFrom, { enteredFrom = it }, "collective.from",
                Modifier.weight(1f)
            )
            FormField(
                strings.message("collective.invoice.to"), enteredTo, { enteredTo = it }, "collective.to",
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(strings.message("collective.invoice.clients"), style = MaterialTheme.typography.titleSmall)
        if (clients.isEmpty()) {
            Text(
                strings.message("statistics.income.empty"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        for ((client, count) in clients) {
            val toggle = { selected = if (client in selected) selected - client else selected + client }
            Row(
                Modifier.fillMaxWidth()
                    .clickable(onClick = toggle)
                    .testTag("collective.client"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(client in selected, { toggle() })
                Text(client, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(count.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
