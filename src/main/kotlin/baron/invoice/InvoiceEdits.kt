package baron.invoice

import baron.client.ClientRow
import baron.edits.ClientBinding
import baron.edits.Edit
import baron.edits.RowEdits
import baron.invoice.InvoiceText.numberOf
import baron.invoice.PaymentMethods.relabeled
import baron.invoice.service.Shops.shaped
import baron.language.Strings

class InvoiceEdits(
    restored: Map<Long, Edit> = emptyMap()
) : RowEdits<InvoiceRow>(restored, InvoiceRow::id, InvoiceText::detailsText) {
    override fun isEdited(id: Long) =
        super.isEdited(id) || id < 0

    fun number(inv: InvoiceRow) =
        numberOf(edits[inv.id]?.text ?: inv.number).ifBlank { inv.number }

    fun title(inv: InvoiceRow, strings: Strings) =
        number(inv).ifBlank { strings.titles.newInvoiceNumber((-inv.id).toInt(), proforma = inv.proforma) }

    fun client(id: Long) =
        edits[id]?.client

    fun bind(inv: InvoiceRow, client: ClientRow) =
        store(inv, text(inv), ClientBinding(client.id, client.name.trim()))

    fun rebase(id: Long, base: String) {
        edits[id]?.let { edits[id] = it.copy(base = base) }
    }

    fun reshape() {
        all().forEach { (id, edit) ->
            edits[id] = edit.copy(text = relabeled(shaped(edit.text)), base = relabeled(shaped(edit.base)))
        }
    }

    fun sent(id: Long, sent: Edit, saved: InvoiceRow) {
        val current = edits.remove(id) ?: return
        if (current.text != sent.text) edits[saved.id] = current.copy(base = savedText(saved))
    }

    override fun isSaved(row: InvoiceRow, text: String, client: ClientBinding?) =
        super.isSaved(
            row,
            text,
            client
        ) && !(client != null && client.id != row.clientData?.id && client.name == row.client.trim())
}
