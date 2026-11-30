package baron

import androidx.compose.ui.input.key.Key
import baron.language.Language
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class SyncConflictUiTest : BaseUiTest() {
    @Test
    fun `keeps an invoice changed in inFakt in the meantime`() {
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
            sendToInfakt()
            val created = sandboxInvoices(number).single()

            changeQuantity("5")
            changeNotesInSandbox(created, "Changed elsewhere")
            sendToInfakt()

            waitForNotification(Language.Polish.strings.prompts.sendConflict(number))
            val kept = sandboxInvoices(number).single()
            assertEquals("Changed elsewhere", kept.notes)
            assertContains(kept.services.map { "${it.name} ${it.quantity}" }, "Schab wieprzowy b/k 3.0")
            assertEquals(1, unsavedInvoices())
        }
    }
}
