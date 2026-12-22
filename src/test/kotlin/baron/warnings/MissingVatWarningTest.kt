package baron.warnings

import baron.client.ClientMatch
import baron.invoice.InvoiceRow
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.invoice.service.VatRates
import baron.language.Language
import baron.warnings.WarningContributor.Companion.invoiceWarnings
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class MissingVatWarningTest {
    private val sent = InvoiceRow.draft(1, "2026-11-01")
        .copy(services = listOf(line("Dowóz", "23"), line("Sandacz filet", "8")))
    private val rates = VatRates.of(listOf(sent), listOf(line("Sandacz filet", "5")))

    @Test
    fun `reports only services without a VAT rate`() {
        assertEquals(listOf(4, 5), warnings("Schab\t1\tkg\t10.00\t5\nKarkówka\t1\tkg\t10.00\t\nDorsz").map { it.row })
    }

    @Test
    fun `sets the rate of the product or of a past service of that name`() {
        assertEquals("Sandacz filet\t1\tkg\t10.00\t5", fixed("Sandacz filet\t1\tkg\t10.00"))
        assertEquals("dowóz\t\t\t\t23", fixed("dowóz"))
    }

    @Test
    fun `offers the rate of a similarly named service`() {
        val fix = warnings("Sandacz filety").single().fixes.single()
        assertEquals("Set VAT rate to 5, as in \"Sandacz filet\"", fix.text(Language.English.strings))
    }

    @Test
    fun `offers no rate for a service that was never sold`() {
        assertEquals(emptyList(), warnings("Karkówka").single().fixes)
    }

    private fun fixed(row: String): String {
        val text = text(row)
        return warnings(row).single().fixes.single()
            .applyFix(text).text.split('\n')[3]
    }

    private fun warnings(rows: String) =
        invoiceWarnings(
            text(rows), emptySet(), emptySet(), ClientMatch.Resolved, null, PriceHistory(emptyList()), rates,
            LocalDate.of(2026, 11, 29), null, null, { false }, mapOf(MissingVatWarning to Severity.Error)
        )

    private fun text(rows: String) =
        "1/11/2026\n28.11.2026\t28.11.2026\t\t\nHotel\n$rows\n"

    private fun line(name: String, taxSymbol: String) =
        ServiceLine(name, 1.0, "kg", 1000, 0, taxSymbol)
}
