package baron

import androidx.compose.ui.test.ExperimentalTestApi
import baron.language.Language
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SyncConflictUiTest : BaseUiTest() {
    @Test
    fun `keeps an invoice changed in inFakt in the meantime`() {
        val number = "BARON-PHONE-${System.currentTimeMillis()}"
        createsInvoice(number)
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")
            newInvoice()
            type("invoice.Client", "PHU KOR")
            pick("PHU KORMORAN Marek Zawadzki")
            type("line.0.Name", "Schab")
            pick("Schab wieprzowy b/k")
            type("line.0.Quantity", "3")
            type("invoice.Number", number)
            sendToInfakt()
            val created = sandboxInvoices(number).single()

            type("line.0.Quantity", "5")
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
