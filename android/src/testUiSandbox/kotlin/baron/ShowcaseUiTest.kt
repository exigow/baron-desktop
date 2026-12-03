package baron

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import baron.infakt.model.InfaktInvoice
import baron.language.Language
import baron.navigation.HomeTab
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShowcaseUiTest : BaseUiTest() {
    @Test
    fun `issues invoices and synchronizes them with inFakt`() {
        createsClient(CLIENT)
        createsProduct(PRODUCT)
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newInvoice()
            type("line.0.Name", "Scha")
            pick("Schab wieprzowy b/k")
            type("line.0.Quantity", "3")
            type("line.0.UnitNet", "28.90")
            goBack()

            newProduct()
            type("product.0.0", PRODUCT)
            type("product.1.0", "kg")
            type("product.2.0", "62.00")
            type("product.3.0", "5")
            goBack()
            openInvoice(INVOICE)
            tap("invoice.addLine")
            type("line.1.Name", "Oko")
            pick(PRODUCT)
            type("line.1.Quantity", "4")
            type("line.1.UnitNet", "62.00")
            goBack()

            newClient()
            type("client.0.0", CLIENT)
            type("client.1.0", TAX_CODE)
            type("client.2.0", "Długa")
            type("client.2.1", "12")
            type("client.2.3", "80-827")
            type("client.2.4", "Gdańsk")
            type("client.5.0", "14")
            goBack()
            openInvoice(INVOICE)
            type("invoice.Client", "Tawerna")
            pick(CLIENT)

            sendToInfakt()
            val first = sandboxInvoicesOf(CLIENT).single()
            assertEquals(
                listOf("Schab wieprzowy b/k 3.0 kg 2890 5%", "$PRODUCT 4.0 kg 6200 5%"),
                services(first)
            )
            assertEquals("draft", first.status)
            assertEquals("vat", first.kind)
            assertEquals(
                LocalDate.now()
                    .toString(),
                first.invoiceDate
            )
            assertEquals(33470, first.netPrice)
            assertEquals(TAX_CODE, sandboxClients(CLIENT).single().nip)
            assertEquals(6200, sandboxProducts(PRODUCT).single().unitNetPrice)
            assertEquals(0, unsavedInvoices())

            duplicateInvoice()
            type("invoice.Number", "")
            tap("invoice.addLine")
            type("line.2.Name", "Cytr")
            pick("Cytryny")
            type("line.2.Quantity", "2")
            type("line.2.UnitNet", "9.50")
            sendToInfakt()

            val copy = sandboxInvoicesOf(CLIENT).single { it.id != first.id }
            assertEquals(services(first) + "Cytryny 2.0 kg 950 5%", services(copy))
            assertEquals(1, sandboxClients(CLIENT).size)
            assertEquals(0, unsavedInvoices())

            updateSentInvoice(copy)
            goBack()
            goBack()
            showTab(HomeTab.Problems)
        }
    }

    private fun ComposeUiTest.updateSentInvoice(sent: InfaktInvoice) {
        type("line.0.Quantity", "5")
        assertEquals(1, unsavedInvoices())
        sendToInfakt()

        val updated = sandboxInvoicesOf(CLIENT).single { it.number == sent.number }
        assertEquals(sent.id, updated.id)
        assertContains(services(updated), "Schab wieprzowy b/k 5.0 kg 2890 5%")
        assertEquals(0, unsavedInvoices())
    }

    private fun services(invoice: InfaktInvoice) =
        invoice.services.map { "${it.name} ${it.quantity} ${it.unit} ${it.unitNetPrice} ${it.taxSymbol}%" }

    private companion object {
        const val CLIENT = "Tawerna Pod Żaglami"
        const val TAX_CODE = "5842731965"
        const val PRODUCT = "Okoń filet"
        val INVOICE = Language.Polish.strings.titles.newInvoiceNumber(1)
    }
}
