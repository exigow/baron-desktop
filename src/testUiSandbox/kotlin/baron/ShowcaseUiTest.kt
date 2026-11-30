package baron

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import baron.infakt.model.InfaktInvoice
import baron.language.Language
import baron.toolWindow.ToolWindow
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ShowcaseUiTest : BaseUiTest() {
    @Test
    fun `issues invoices and synchronizes them with inFakt`() {
        createsClient(CLIENT)
        createsProduct(PRODUCT)
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newInvoice()
            toggleToolWindow(ToolWindow.Invoices)
            assertFalse(isShown(ToolWindow.Invoices))
            hit(Key.Tab)
            type("Scha")
            pick("Schab wieprzowy b/k")
            quantityAndPrice("3", "28.90")

            newProduct()
            type(PRODUCT)
            hit(Key.Tab)
            type("kg")
            hit(Key.Tab)
            type("62.00")
            hit(Key.Tab)
            type("5")
            openTab(INVOICE_TAB)
            hit(Key.Enter)
            type("Sand")
            pick(PRODUCT)
            quantityAndPrice("4", "62.00")

            newClient()
            type(CLIENT)
            hit(Key.Tab)
            type(TAX_CODE)
            hit(Key.Tab)
            type("Długa")
            hit(Key.Tab)
            type("12")
            hit(Key.Tab, times = 2)
            type("80-827")
            hit(Key.Tab)
            type("Gdańsk")
            hit(Key.Tab, times = 4)
            type("14")
            listOf(CLIENT, TAX_CODE, "Długa", "80-827", "Gdańsk").forEach {
                onNodeWithTag("client.editor").assertTextContains(it, substring = true)
            }
            openTab(INVOICE_TAB)
            jumpToStart()
            hit(Key.Tab, times = CLIENT_CELL)
            type("Bar M")
            pick(CLIENT)

            openSendPrompt()
            confirmSend()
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

            duplicateInvoice(first.number.orEmpty())
            toggleToolWindow(ToolWindow.Invoices)
            val shown = shownCount("${first.number} (1)")
            clearCell()
            assertEquals(0, shownCount("${first.number} (1)"))
            assertEquals(shown, shownCount(INVOICE_TAB))
            jumpToEnd()
            hit(Key.DirectionUp)
            hit(Key.MoveEnd)
            hit(Key.Enter)
            type("Cytr")
            pick("Cytryny")
            quantityAndPrice("2", "9.50")
            sendToInfakt()

            val copy = sandboxInvoicesOf(CLIENT).single { it.id != first.id }
            assertEquals(services(first) + "Cytryny 2.0 kg 950 5%", services(copy))
            assertEquals(1, sandboxClients(CLIENT).size)
            assertEquals(0, unsavedInvoices())

            updateSentInvoice(copy)
        }
    }

    private fun ComposeUiTest.updateSentInvoice(sent: InfaktInvoice) {
        changeQuantity("5")
        assertEquals(1, unsavedInvoices())
        sendToInfakt()

        val updated = sandboxInvoicesOf(CLIENT).single { it.number == sent.number }
        assertEquals(sent.id, updated.id)
        assertContains(services(updated), "Schab wieprzowy b/k 5.0 kg 2890 5%")
        assertEquals(0, unsavedInvoices())
    }

    private fun ComposeUiTest.quantityAndPrice(quantity: String, price: String) {
        hit(Key.Tab)
        type(quantity)
        hit(Key.Tab, times = 2)
        type(price)
    }

    private fun services(invoice: InfaktInvoice) =
        invoice.services.map { "${it.name} ${it.quantity} ${it.unit} ${it.unitNetPrice} ${it.taxSymbol}%" }

    private companion object {
        const val CLIENT = "Bar Mleczny Jutrzenka"
        const val TAX_CODE = "5842731965"
        const val PRODUCT = "Sandacz filet"
        const val CLIENT_CELL = 4
        val INVOICE_TAB = Language.Polish.strings.titles.newInvoiceNumber(1)
    }
}
