package baron.warnings

import baron.client.ClientMatch
import baron.invoice.price.PriceHistory
import baron.invoice.service.VatRates
import baron.warnings.WarningContributor.Companion.invoiceWarnings
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class UnknownPaymentMethodWarningTest {
    @Test
    fun `marks a payment method that inFakt does not offer`() {
        val text = text("Gotuwka")
        val warning = warnings(text).single()
        assertEquals("Gotuwka", text.substring(warning.range.start, warning.range.end))
    }

    @Test
    fun `accepts an offered payment method in any language and none at all`() {
        listOf("Gotówka", "cash", "Bank transfer", "").forEach { method ->
            assertEquals(emptyList(), warnings(text(method)))
        }
    }

    private fun warnings(text: String) =
        invoiceWarnings(
            text, emptySet(), emptySet(), ClientMatch.Resolved, null, PriceHistory(emptyList()),
            VatRates.of(emptyList(), emptyList()), LocalDate.of(2026, 11, 29), null, null, { false },
            mapOf(UnknownPaymentMethodWarning to Severity.Error)
        )

    private fun text(method: String) =
        "1/11/2026\n28.11.2026\t28.11.2026\t\t$method\nHotel\n\n"
}
