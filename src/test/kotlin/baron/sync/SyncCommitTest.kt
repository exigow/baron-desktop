package baron.sync

import baron.client.ClientRow
import baron.edits.ClientBinding
import baron.edits.Edit
import baron.invoice.ClientReference
import baron.invoice.InvoiceRow
import baron.sync.SyncCommit.invoiceRequest
import baron.sync.error.UnknownPaymentMethodError
import baron.sync.error.UnknownTaxRateError
import baron.sync.error.UnresolvedClientError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SyncCommitTest {
    private val invoice = InvoiceRow.draft(-1, "2026-11-28")
    private val clients = ClientReference(listOf(ClientRow(-1, "Bar Mleczny"), ClientRow(5, "Hotel")))

    @Test
    fun `sends an invoice of a new client under its local id`() {
        val request = invoiceRequest(invoice, edit("Bar Mleczny", -1), clients, newClients = setOf(-1))
        assertEquals(-1, request.clientId)
        assertEquals(listOf("Schab"), request.services?.map { it.name })
    }

    @Test
    fun `sends a service that is not a product with the VAT rate of its row`() {
        val service = invoiceRequest(invoice, edit("Hotel", 5, "Dowóz\t1\t\t50.00\t23"), clients).services?.single()
        assertEquals("23", service?.taxSymbol)
        assertEquals(6150, service?.grossPrice)
    }

    @Test
    fun `does not send an invoice with a service without a VAT rate`() {
        listOf("Schab\t3\tkg\t28.90", "Schab\t3\tkg\t28.90\t ").forEach { row ->
            assertFailsWith<UnknownTaxRateError> { invoiceRequest(invoice, edit("Hotel", 5, row), clients) }
        }
    }

    @Test
    fun `does not send an invoice of a client that cannot be created`() {
        assertFailsWith<UnresolvedClientError> { invoiceRequest(invoice, edit("Bar Mleczny", -1), clients) }
    }

    @Test
    fun `sends an invoice of a client known to inFakt`() {
        assertEquals(5, invoiceRequest(invoice, edit("Hotel", 5), clients).clientId)
    }

    @Test
    fun `sends a new pro forma invoice without a number`() {
        val proforma = invoice.copy(kind = InvoiceRow.PROFORMA)
        val request = invoiceRequest(proforma, edit("Hotel", 5), clients)
        assertEquals("proforma", request.kind)
        assertNull(request.number)
    }

    @Test
    fun `does not send the shop of a service`() {
        val saved = invoice.copy(id = 7)
        val base = "\n28.11.2026\t28.11.2026\t\t\nHotel\nSchab\t3\tkg\t28.90\t5\t\n"
        val request = invoiceRequest(saved, Edit(base.replace("5\t\n", "5\tMięsny\n"), base), clients)
        assertNull(request.services)
    }

    @Test
    fun `sends the payment method as inFakt names it`() {
        assertEquals("cash", invoiceRequest(invoice, edit("Hotel", 5, method = "Gotówka"), clients).paymentMethod)
    }

    @Test
    fun `does not send an invoice with a payment method that inFakt does not offer`() {
        val sent = invoiceRequest(invoice, edit("Hotel", 5, method = "przelew"), clients)
        assertEquals("transfer", sent.paymentMethod)
        val error = assertFailsWith<UnknownPaymentMethodError> {
            invoiceRequest(invoice, edit("Hotel", 5, method = "Gotuwka"), clients)
        }
        assertEquals("Gotuwka", error.method)
        val saved = invoice.copy(id = 7, paymentMethod = "blik")
        assertEquals("blik", invoiceRequest(saved, edit("Hotel", 5, method = "blik"), clients).paymentMethod)
    }

    @Test
    fun `leaves the payment method to inFakt when none is chosen`() {
        assertNull(invoiceRequest(invoice, edit("Hotel", 5), clients).paymentMethod)
    }

    private fun edit(
        client: String, id: Long, service: String = "Schab\t3\tkg\t28.90\t5", method: String = ""
    ) =
        Edit("\n28.11.2026\t28.11.2026\t\t$method\n$client\n$service\n", "", ClientBinding(id, client))
}
