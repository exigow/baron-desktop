package baron.invoice.service

import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.InvoiceText.money
import baron.invoice.InvoiceText.quantity

object ServiceRows {
    fun prefilledRow(
        line: String,
        product: ServiceLine,
        past: ServiceLine? = null,
        defaultQuantity: Double? = null,
        defaultPrice: Long? = null
    ): String {
        val cells = line.split('\t')
            .toMutableList()
        while (cells.size < SERVICE_COLUMNS.size) cells += ""
        if (cells[QUANTITY_COLUMN].isBlank()) defaultQuantity?.let { cells[QUANTITY_COLUMN] = quantity(it) }
        val unit = past?.unit?.takeIf { it.isNotBlank() } ?: product.unit
        if (unit.isNotBlank()) cells[UNIT_COLUMN] = unit
        if (past != null) cells[PRICE_COLUMN] = money(past.unitNet)
        else if (cells[PRICE_COLUMN].isBlank()) defaultPrice?.let { cells[PRICE_COLUMN] = money(it) }
        val vat = product.taxSymbol.ifBlank { past?.taxSymbol.orEmpty() }
        if (vat.isNotBlank()) cells[VAT_COLUMN] = vat
        return cells.joinToString("\t")
    }
}
