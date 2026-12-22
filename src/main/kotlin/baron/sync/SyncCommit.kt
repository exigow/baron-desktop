package baron.sync

import baron.client.ClientRow
import baron.edits.Edit
import baron.infakt.InfaktApi.createClient
import baron.infakt.InfaktApi.createProduct
import baron.infakt.InfaktApi.fetchInvoice
import baron.infakt.InfaktApi.saveInvoice
import baron.infakt.InfaktKeys.apiKey
import baron.infakt.InfaktRows.clientRequest
import baron.infakt.InfaktRows.invoiceRow
import baron.infakt.InfaktRows.productRequest
import baron.infakt.error.InfaktApiError
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktInvoiceRequest
import baron.infakt.model.InfaktProduct
import baron.infakt.model.InfaktServiceRequest
import baron.invoice.ClientReference
import baron.invoice.InvoiceField
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.InvoiceText.detailsText
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.notesOf
import baron.invoice.InvoiceText.numberOf
import baron.invoice.InvoiceText.serviceLines
import baron.invoice.PaymentMethods.isOffered
import baron.invoice.PaymentMethods.methodCell
import baron.invoice.service.Shops
import baron.invoice.service.Shops.sentText
import baron.product.ProductRow
import baron.sync.cache.Cache
import baron.sync.conflict.InvoiceConflict
import baron.sync.error.RejectedInvoiceError
import baron.sync.error.RejectedRowError
import baron.sync.error.UnknownPaymentMethodError
import baron.sync.error.UnknownTaxRateError
import baron.sync.error.UnresolvedClientError
import java.nio.file.Path
import kotlin.math.roundToLong

object SyncCommit {
    private const val PERCENT = 100.0

    fun commitToApi(
        cacheFile: Path, edited: Map<InvoiceRow, Edit>, clients: ClientReference, drafts: Drafts = Drafts()
    ): InvoiceCommit {
        apiKey()
        val requests = edited.mapValues { (inv, edit) ->
            invoiceRequest(inv, edit, clients, drafts.clients.keys)
        }
        val remotes = edited.keys.filter { it.id >= 0 }
            .associate { it.id to fetchInvoice(it.id) }
        val conflicts = edited.filterKeys { it.id >= 0 }
            .mapNotNull { (inv, edit) -> conflict(inv, edit, remotes[inv.id]) }
        val sent = LinkedHashMap<Long, InfaktInvoice>()
        val newClients = LinkedHashMap<Long, InfaktClient>()
        val newProducts = LinkedHashMap<Long, InfaktProduct>()
        val failure = runCatching {
            requests.filterKeys { inv -> conflicts.none { it.invoice.id == inv.id } }
                .forEach { (inv, request) ->
                    val client = request.clientId?.takeIf { it < 0 }
                        ?.let { id -> newClients.getOrPut(id) { create(drafts.clients.getValue(id)) } }
                    request.services.orEmpty()
                        .mapNotNull { drafts.product(it.name) }
                        .forEach { product -> newProducts.getOrPut(product.id) { create(product) } }
                    val resolved = if (client == null) request else request.copy(clientId = client.id)
                    val edit = edited.getValue(inv)
                    val onlyShops = request.clientId == null && sentText(edit.text) == sentText(edit.base)
                    val saved = remotes[inv.id]?.takeIf { onlyShops } ?: send(inv, resolved, numberOf(edit.text))
                    if (Shops.enabled) Shops.keep(saved.id, edit.text)
                    sent[inv.id] = saved
                }
        }.exceptionOrNull()
        val fresh = conflicts.mapNotNull { it.remote } + sent.values
        Cache.open(cacheFile)
            .use {
                if (fresh.isNotEmpty()) it.writer.upsert(fresh)
                if (newClients.isNotEmpty()) it.writer.upsertClients(newClients.values.toList())
                if (newProducts.isNotEmpty()) it.writer.upsertProducts(newProducts.values.toList())
            }
        return InvoiceCommit(sent, conflicts, failure, newClients, newProducts)
    }

    fun invoiceRequest(
        inv: InvoiceRow, edit: Edit, clients: ClientReference, newClients: Set<Long> = emptySet()
    ): InfaktInvoiceRequest {
        val lines = edit.text.split('\n')
        val cells = buildMap {
            INVOICE_LINES.forEachIndexed { row, fields ->
                val line = lines.getOrElse(row) { "" }
                    .split('\t')
                fields.forEachIndexed { c, field ->
                    put(
                        field,
                        line.getOrElse(c) { "" }
                            .trim()
                    )
                }
            }
            put(InvoiceField.Notes, notesOf(edit.text).trim())
        }

        fun value(field: InvoiceField) =
            cells[field]?.takeIf { !(field.optional || field.date) || it.isNotEmpty() }
                ?.let(field::apiValue)

        val services = serviceLines(edit.text).map { row ->
            row.split('\t')
                .map { it.trim() }
        }
            .filterNot { row -> row.all { it.isEmpty() } }
            .map { row ->
                fun cell(i: Int) =
                    row.getOrElse(i) { "" }

                fun number(s: String) =
                    s.replace(',', '.')
                        .toDoubleOrNull()

                val name = cell(0)
                val taxSymbol = cell(VAT_COLUMN).ifEmpty { throw UnknownTaxRateError(inv, numberOf(edit.text), name) }
                val quantity = number(cell(QUANTITY_COLUMN))
                val unitNetPrice = number(cell(PRICE_COLUMN))?.let { (it * GROSZE_PER_ZLOTY).roundToLong() }
                InfaktServiceRequest(
                    name = name,
                    quantity = quantity,
                    unit = cell(UNIT_COLUMN),
                    unitNetPrice = unitNetPrice,
                    grossPrice = grossPrice(quantity, unitNetPrice, taxSymbol),
                    taxSymbol = taxSymbol
                )
            }
        val method = cells[InvoiceField.PaymentMethod].orEmpty()
        if (!isOffered(method, inv.paymentMethod)) throw UnknownPaymentMethodError(inv, numberOf(edit.text), method)
        val new = inv.id < 0
        return InfaktInvoiceRequest(
            number = value(InvoiceField.Number),
            invoiceDate = value(InvoiceField.IssueDate),
            saleDate = value(InvoiceField.SaleDate),
            paymentDate = value(InvoiceField.PaymentDate),
            paymentMethod = value(InvoiceField.PaymentMethod),
            clientId = changedClient(inv, edit, clients, newClients),
            notes = value(InvoiceField.Notes),
            kind = inv.kind.takeIf { new },
            currency = inv.currency.takeIf { new },
            services = services.takeIf { new || serviceLines(sentText(edit.text)) != serviceLines(sentText(edit.base)) }
        )
    }

    private fun send(inv: InvoiceRow, request: InfaktInvoiceRequest, number: String): InfaktInvoice =
        try {
            saveInvoice(inv.id.takeIf { it >= 0 }, request)
        } catch (e: InfaktApiError) {
            throw if (e.invalid) RejectedInvoiceError(inv, number, e.details.ifEmpty { listOf(e.reason) }, e) else e
        }

    private fun create(client: ClientRow): InfaktClient =
        try {
            createClient(clientRequest(client))
        } catch (e: InfaktApiError) {
            throw rejected(client.name, e)
        }

    private fun create(product: ProductRow): InfaktProduct =
        try {
            createProduct(productRequest(product))
        } catch (e: InfaktApiError) {
            throw rejected(product.line.name, e)
        }

    private fun rejected(name: String, e: InfaktApiError): Exception =
        if (e.invalid) RejectedRowError(name.trim(), e.details.ifEmpty { listOf(e.reason) }, e) else e

    private fun grossPrice(quantity: Double?, unitNetPrice: Long?, taxSymbol: String): Long? {
        if (quantity == null || unitNetPrice == null) return null
        val net = (quantity * unitNetPrice).roundToLong()
        return net + (net * (taxSymbol.toIntOrNull() ?: 0) / PERCENT).roundToLong()
    }

    private fun conflict(inv: InvoiceRow, edit: Edit, remote: InfaktInvoice?): InvoiceConflict? {
        // important detail: a base without a payment method was stored before the methods were cached.
        val saved = remote?.let(::invoiceRow)
            ?.let { if (methodCell(edit.base).isEmpty()) it.copy(paymentMethod = "") else it }
        return if (saved != null && detailsText(saved) == edit.base) null else InvoiceConflict(inv, remote)
    }

    private fun changedClient(inv: InvoiceRow, edit: Edit, clients: ClientReference, newClients: Set<Long>): Long? {
        val id = clients.resolve(inv, invoiceClientOf(edit.text), edit.client)
        if (inv.id >= 0 && id == inv.clientData?.id) return null
        return id?.takeIf { it >= 0 || it in newClients } ?: throw UnresolvedClientError(inv, numberOf(edit.text))
    }
}
