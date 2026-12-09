package baron.invoice

import baron.edits.Edit
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.InvoiceText.detailsText
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.invoice.service.Shops.shaped

object VatColumnMigration {
    fun migrated(edit: Edit, inv: InvoiceRow): Edit {
        val saved = detailsText(inv)
        val rates = inv.services.associate { serviceKey(it.name) to it.taxSymbol }
        val text = services(edit.text) { cells ->
            if (cells.size == VAT_COLUMN) cells + rates[serviceKey(cells.first())].orEmpty() else cells
        }
        val savedWithoutVat = services(saved) { it.take(VAT_COLUMN) }
        val base = if (edit.base == savedWithoutVat) saved else shaped(edit.base)
        return edit.copy(text = shaped(text), base = base)
    }

    private fun services(text: String, change: (List<String>) -> List<String>): String {
        val lines = text.split('\n')
        return lines.mapIndexed { row, line ->
            if (row < FIELD_LINES || row == lines.lastIndex) line
            else change(line.split('\t')).joinToString("\t")
        }
            .joinToString("\n")
    }
}
