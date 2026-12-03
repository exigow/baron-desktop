package baron.invoice

import baron.client.ClientRow
import baron.completion.CompletionFilter.completionMatches
import baron.completion.CompletionResult
import baron.completion.InsertionContext
import baron.completion.lookup.LookupElement
import baron.edits.ClientBinding
import baron.invoice.InvoiceCaret.columnAt
import baron.invoice.InvoiceCaret.rowAt
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.NOTES_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.issueDateOf
import baron.invoice.completion.CompletionContributor
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.invoice.service.ServiceRows.prefilledRow
import baron.language.Strings
import baron.text.CellText.cellAround

class InvoiceCompletion(
    private val inv: InvoiceRow,
    private val products: List<ServiceLine>,
    private val history: PriceHistory,
    private val completions: Map<Int, List<LookupElement>>,
    private val clientReference: ClientReference,
    private val binding: () -> ClientBinding?,
    private val defaultQuantity: Double?,
    private val defaultPrice: Long?,
    private val defaultNotes: String,
    private val strings: Strings
) {
    fun matches(text: String, caret: Int, explicit: Boolean): List<LookupElement> {
        val cell = cellAround(text, caret)
        val typed = text.substring(cell.start, caret)
        val cells = text.split('\n')[text.take(cell.start)
            .count { it == '\n' }].split('\t')
        val column = columnAt(text, caret)
        val context = CompletionContext(
            products,
            history,
            cells.first(),
            cells.getOrNull(UNIT_COLUMN)
                .orEmpty(),
            clientReference.resolve(inv, invoiceClientOf(text), binding()),
            strings,
            issueDateOf(text, inv)
        )
        val emptyNotes =
            column == NOTES_COLUMN && defaultNotes.isNotEmpty() && text.substring(cell.start, cell.end)
                .isBlank()
        val result =
            CompletionResult(if (emptyNotes) listOf(LookupElement(defaultNotes)) else completions[column].orEmpty())
        CompletionContributor.forColumn(column)
            ?.complete(context, result)
        return completionMatches(result.elements, typed)
            .takeUnless { !explicit && it.singleOrNull()?.lookupString == typed }
            .orEmpty()
    }

    fun completed(text: String, caret: Int, element: LookupElement, wholeCell: Boolean): Completed {
        val caretCell = cellAround(text, caret)
        val caretColumn = columnAt(text, caret)
        val end = if (wholeCell) caretCell.end else caret
        var changed = text.replaceRange(caretCell.start, end, element.lookupString)
        val product = products.firstOrNull { it.name.equals(element.lookupString.trim(), ignoreCase = true) }
            ?: history.forService(element.lookupString, null)
                .firstOrNull()?.line
        if (caretColumn == 0 && rowAt(changed, caretCell.start) >= FIELD_LINES && product != null) {
            val lineStart = changed.lastIndexOf('\n', caretCell.start - 1) + 1
            val lineEnd = changed.indexOf('\n', caretCell.start)
                .takeIf { it >= 0 } ?: changed.length
            val client = clientReference.resolve(inv, invoiceClientOf(changed), binding())
            val past = history.latestByService(client)[serviceKey(product.name)]?.line
            changed = changed.replaceRange(
                lineStart,
                lineEnd,
                prefilledRow(changed.substring(lineStart, lineEnd), product, past, defaultQuantity, defaultPrice)
            )
        }
        val insertion = InsertionContext(changed, caretCell.start + element.lookupString.length)
        element.insertHandler?.handleInsert(insertion)
        val client = element.target as? ClientRow
        val completed = client?.let { PaymentTerm.applied(insertion.text, it) } ?: insertion.text
        return Completed(completed, insertion.caret + completed.length - insertion.text.length, client)
    }

    class Completed(
        val text: String,
        val caret: Int,
        val client: ClientRow?
    )
}
