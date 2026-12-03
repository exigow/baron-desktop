package baron.actions

import baron.AppModel
import baron.client.ClientRow
import baron.invoice.CollectiveInvoices
import baron.invoice.InvoiceField
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.CLIENT_ROW
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.NUMBER_ROW
import baron.invoice.InvoiceText.detailsText
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.numberOf
import baron.invoice.PaymentTerm
import baron.invoice.service.ServiceLine
import baron.navigation.Screen
import baron.product.ProductRow
import java.time.LocalDate

class Creation(
    private val model: AppModel
) {
    private val navigation get() = model.navigation
    private val edits get() = model.edits
    private val newInvoices get() = model.newInvoices
    private val clientReference get() = model.clientReference

    fun createInvoice(proforma: Boolean) {
        val kind = if (proforma) InvoiceRow.PROFORMA else "vat"
        val today = LocalDate.now()
            .toString()
        val notes = model.settings.preferences.defaultNotes
        val created = newInvoices.create { InvoiceRow.draft(it, today, kind = kind, notes = notes) }
        navigation.open(Screen.Invoice(created.id))
    }

    fun createClient() =
        navigation.open(Screen.Client(model.newClients.create { ClientRow(it, "") }.id))

    fun createProduct() =
        navigation.open(
            Screen.Product(model.newProducts.create { ProductRow(it, ServiceLine("", 0.0, "", 0, 0, "")) }.id)
        )

    fun duplicateInvoice(source: InvoiceRow) {
        val lines = edits.text(source)
            .split('\n')
        val client = clientReference.resolve(source, lines.getOrElse(CLIENT_ROW) { "" }, edits.client(source.id))
            ?.let(model.knownClients::get)
        val copy = newInvoices.create {
            InvoiceRow.draft(
                it, source.date, client?.name?.trim() ?: source.client, source.kind, source.currency,
                source.paymentDate.ifEmpty { PaymentTerm.dueDate(source.date, client) }, client, lines.last()
            )
        }
        val number = edits.number(source)
            .takeIf { it.isNotBlank() }
            ?.let { original ->
                generateSequence(1) { it + 1 }.map { "$original ($it)" }
                    .first { model.numberOwners[source.kind to it].isNullOrEmpty() }
            }
        val text = lines.toMutableList()
            .apply {
                number?.let { set(NUMBER_ROW, it) }
                set(CLIENT_ROW, client?.name?.trim() ?: lines[CLIENT_ROW])
            }
        edits.change(copy, text.joinToString("\n"))
        navigation.open(Screen.Invoice(copy.id))
    }

    fun proformas(): List<String> =
        model.invoices.filter { it.proforma }
            .map(edits::text)

    fun createCollectiveInvoices(from: LocalDate, to: LocalDate, clients: List<String>) {
        val created = clients.map { createCollectiveInvoice(from, to, it) }
        created.singleOrNull()
            ?.let { navigation.open(Screen.Invoice(it.id)) }
    }

    private fun createCollectiveInvoice(from: LocalDate, to: LocalDate, client: String): InvoiceRow {
        val sources = model.invoices.filter { it.proforma }
            .map { it to edits.text(it) }
            .filter { invoiceClientOf(it.second) == client }
        val texts = CollectiveInvoices.issued(sources.map { it.second }, from, to)
        val currency = sources.firstOrNull { it.second == texts.firstOrNull() }?.first?.currency ?: "PLN"
        val linked = sources.map { (inv, _) -> clientReference.resolve(inv, client, edits.client(inv.id)) }
            .distinct()
            .singleOrNull()
            ?.let(model.clientsById::get)
        val today = LocalDate.now()
            .toString()
        val copy = newInvoices.create {
            InvoiceRow.draft(
                it,
                today,
                client,
                currency = currency,
                paymentDate = PaymentTerm.dueDate(today, linked),
                clientData = linked
            )
        }
        val notes = model.strings.titles.collectiveInvoiceNotes(
            from.format(InvoiceField.EDITED_DATE),
            to.format(InvoiceField.EDITED_DATE),
            texts.map(::numberOf)
                .filter { it.isNotBlank() }
        )
        val fields = detailsText(copy).split('\n')
            .take(FIELD_LINES)
        edits.change(copy, (fields + CollectiveInvoices.rows(texts) + notes).joinToString("\n"))
        return copy
    }
}
