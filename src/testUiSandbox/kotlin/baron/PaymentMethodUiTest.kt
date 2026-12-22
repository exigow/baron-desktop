package baron

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentMethodUiTest : BaseUiTest() {
    @Test
    fun `sends an invoice paid by the chosen payment method`() {
        val number = "BARON-TEST-${System.currentTimeMillis()}"
        createsInvoice(number)
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")
            newInvoice()
            type("PHU KOR")
            pick("PHU KORMORAN Marek Zawadzki")
            hit(Key.Tab)
            type("Schab")
            pick("Schab wieprzowy b/k")
            hit(Key.Tab)
            type("3")
            jumpToStart()
            type(number)
            hit(Key.Tab, times = PAYMENT_METHOD_CELL)
            type("Got")
            pick("Gotówka")
            onNodeWithTag("invoice.editor").assertTextContains("\tGotówka\n", substring = true)
            sendToInfakt()

            assertEquals("cash", sandboxInvoices(number).single().paymentMethod)
            onNodeWithTag("invoice.editor").assertTextContains("\tGotówka\n", substring = true)
            assertEquals(0, unsavedInvoices())
        }
    }

    private companion object {
        const val PAYMENT_METHOD_CELL = 4
    }
}
