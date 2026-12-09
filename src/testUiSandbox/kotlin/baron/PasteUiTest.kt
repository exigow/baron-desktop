package baron

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test

class PasteUiTest : BaseUiTest() {
    @Test
    fun `pastes a copied row into a new row`() =
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newInvoice()
            hit(Key.Tab)
            type("Scha")
            pick(PRODUCT)
            hit(Key.Tab)
            type("2")
            hit(Key.Tab, times = 2)
            type("28.90")
            onNodeWithTag("invoice.editor").assertTextContains("\n$SCHAB\n", substring = true)

            copyRow()
            pasteIntoNewRow()
            onNodeWithTag("invoice.editor").assertTextContains("\n$SCHAB\n$SCHAB\n", substring = true)
        }

    @Test
    fun `pastes a shopping list as rows`() {
        enablesSmartPaste()
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            newInvoice()
            hit(Key.Tab)
            paste("Schab 2kg\nziemniaki 5\nHomar 1 szt")
            onNodeWithTag("invoice.editor")
                .assertTextContains("\nSchab\t2\tkg\t\t\nziemniaki\t5\t\t\t\nHomar\t1\tszt.\t\t\n", substring = true)
        }
    }

    private companion object {
        const val PRODUCT = "Schab wieprzowy b/k"
        const val SCHAB = "$PRODUCT\t2\tkg\t28.90\t5"
    }
}
