package baron.invoice

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import baron.editor.ShownText
import baron.invoice.InvoiceCaret.isNumeric
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.service.ServiceLine.Companion.serviceKey
import kotlin.math.roundToLong

data class AlignedCells(
    private val fieldWidths: List<List<Int>>,
    private val widths: List<Int>,
    private val inlays: Set<Int> = emptySet(),
    private val defaultQuantity: Double? = null,
    private val defaultPrice: Long? = null,
    private val productVat: Map<String, String> = emptyMap(),
    private val defaultColor: Color = Color.Unspecified
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val shown = ShownText(original, inlays)
        val defaultStyle = SpanStyle(color = defaultColor)
        var start = 0
        val lines = original.split('\n')
        lines.forEachIndexed { row, line ->
            val notes = row >= FIELD_LINES && row == lines.lastIndex
            if (row < FIELD_LINES || notes) {
                start = shown.putLabeled(
                    line,
                    start,
                    fieldWidths.getOrNull(row)
                        .orEmpty(),
                    if (row == FIELD_LINES - 1) "\n\n" else "\n"
                )
                return@forEachIndexed
            }
            val cells = line.split('\t')
            cells.forEachIndexed { c, cell ->
                val pad = " ".repeat((widths.getOrElse(c) { 0 } - cell.length).coerceAtLeast(0))
                shown.put(if (isNumeric(c)) " $pad" else " ", start)
                val end = shown.putCell(cell, start, style = defaultStyle.takeIf { isDefault(c, cell, cells.first()) })
                if (!isNumeric(c)) shown.put(pad, end)
                if (end < original.length) shown.put(if (original[end] == '\t') " " else "\n", end)
                start = end + 1
            }
        }
        return shown.transformed()
    }

    private fun isDefault(column: Int, cell: String, service: String): Boolean {
        val number = cell.trim()
            .replace(',', '.')
            .toDoubleOrNull()
        return when (column) {
            QUANTITY_COLUMN -> number != null && number == defaultQuantity
            PRICE_COLUMN -> number != null && (number * GROSZE_PER_ZLOTY).roundToLong() == defaultPrice
            VAT_COLUMN -> cell.isNotBlank() && cell.trim() == productVat[serviceKey(service)]
            else -> false
        }
    }
}
