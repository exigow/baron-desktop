package baron.invoice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.language.Strings.Companion.LocalStrings
import baron.ui.FormField
import baron.warnings.QuickFix
import baron.warnings.Warning

@Composable
fun ServiceCard(
    service: Int,
    cells: List<String>,
    warnings: Map<Pair<Int, Int>, List<Warning>>,
    enabled: Boolean,
    onChange: (column: Int, value: String) -> Unit,
    suggestions: (column: Int) -> List<LookupElement>,
    onPick: (column: Int, element: LookupElement) -> Unit,
    onFix: (QuickFix) -> Unit,
    onRemove: () -> Unit,
    onOpenProduct: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current

    @Composable
    fun Cell(column: Int, numeric: Boolean, modifier: Modifier = Modifier) {
        FormField(
            SERVICE_COLUMNS[column].title(strings),
            cells[column],
            { onChange(column, it) },
            "line.$service.${SERVICE_COLUMNS[column].name}",
            modifier,
            enabled = enabled,
            numeric = numeric,
            warnings = warnings[FIELD_LINES + service to column].orEmpty(),
            onFix = onFix,
            suggestions = { suggestions(column) },
            onPick = { onPick(column, it) }
        )
    }
    OutlinedCard(
        modifier.fillMaxWidth()
            .testTag("line.$service")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    strings.message("phone.line.title", "count" to service + 1),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                if (onOpenProduct != null) {
                    TextButton(onOpenProduct, Modifier.testTag("line.$service.open")) {
                        Text(strings.message("phone.product.open"))
                    }
                }
                if (enabled) {
                    IconButton(onRemove, Modifier.testTag("line.$service.remove")) {
                        Icon(Icons.Filled.Delete, strings.message("phone.line.remove"))
                    }
                }
            }
            Cell(0, numeric = false)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Cell(QUANTITY_COLUMN, numeric = true, Modifier.weight(1f))
                Cell(UNIT_COLUMN, numeric = false, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Cell(PRICE_COLUMN, numeric = true, Modifier.weight(1f))
                Cell(VAT_COLUMN, numeric = true, Modifier.weight(1f))
            }
        }
    }
}
