package baron.invoice.paste

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.quantity

object SmartPaste {
    var enabled by mutableStateOf(false)

    fun rows(list: String, units: List<String>): List<String> {
        val families = units.map(ShoppingUnits::family)
            .toSet()
        return ShoppingListParser.parse(list) { ShoppingUnits.isUnit(it, families) }
            .map { line ->
                val unit = line.unit.takeIf { it.isNotBlank() }
                    ?.let { ShoppingUnits.spelled(it, units) }
                    .orEmpty()
                val cells = listOf(line.name, line.quantity?.let(::quantity).orEmpty(), unit)
                cells.joinToString("\t") + "\t".repeat(SERVICE_COLUMNS.size - 1 - UNIT_COLUMN)
            }
    }
}
