package baron.invoice.completion

import baron.completion.InsertHandler
import baron.completion.InsertionContext
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.service.ServiceLine.Companion.unitStem
import baron.text.CellText.cellAround

class UnitInsertHandler(
    private val unit: String
) : InsertHandler {
    override fun handleInsert(context: InsertionContext) {
        val text = context.text
        val lineStart = text.lastIndexOf('\n', context.caret - 1) + 1
        val unitCell =
            cellAround(text, generateSequence(lineStart) { text.indexOf('\t', it) + 1 }.elementAt(UNIT_COLUMN))
        if (unitStem(text.substring(unitCell.start, unitCell.end)) == unitStem(unit)) return
        context.text = text.replaceRange(unitCell.start, unitCell.end, unit)
        context.caret += unit.length - unitCell.length
    }
}
