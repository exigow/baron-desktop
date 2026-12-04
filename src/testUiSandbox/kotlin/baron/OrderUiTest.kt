package baron

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertTrue

class OrderUiTest : BaseUiTest() {
    @Test
    fun `creates an invoice from a pasted order`() =
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newOrderInvoice()
            type("Korm")
            pick(CLIENT)
            type("Schab 2kg\nziemniaki 5\nHomar 1 szt")
            waitForOrderRow("Schab wieprzowy b/k")
            waitForOrderRow("Ziemniaki młode")
            waitForOrderRow("Homar")

            createOrderInvoice()
            listOf(
                CLIENT,
                SCHAB,
                "Ziemniaki młode\t5\tkg\t3.50\t5",
                "Homar\t1\tszt."
            ).forEach { onNodeWithTag("invoice.editor").assertTextContains(it, substring = true) }

            focusInvoice()
            jumpToStart()
            hit(Key.DirectionDown, times = FIRST_PRODUCT_ROW)
            copyRow()
            pasteIntoNewRow()
            onNodeWithTag("invoice.editor").assertTextContains("\n$SCHAB\n$SCHAB\nZiemniaki", substring = true)
        }

    @Test
    fun `creates an invoice from an order without a client`() =
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newOrderInvoice()
            hit(Key.Tab)
            type("Schab wieprzowy 2kg")
            waitForOrderRow("Schab wieprzowy")
            checkProforma()

            createOrderInvoice()
            onNodeWithTag("invoice.editor").assertTextContains("Schab wieprzowy\t2\tkg", substring = true)
            assertTrue(shownCount("Nowa faktura pro forma (1)") > 0)
        }

    private companion object {
        const val CLIENT = "PHU KORMORAN Marek Zawadzki"
        const val SCHAB = "Schab wieprzowy b/k\t2\tkg\t28.90\t5"
        const val FIRST_PRODUCT_ROW = 3
    }
}
