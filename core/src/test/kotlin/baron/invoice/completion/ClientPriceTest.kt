package baron.invoice.completion

import baron.completion.CompletionFilter.completionMatches
import baron.completion.CompletionResult
import baron.completion.lookup.LookupElement
import baron.invoice.service.ServiceRows.prefilledRow
import baron.invoice.InvoiceText.money
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.price.PastPrice
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.language.Language
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClientPriceTest {
    private val history = PriceHistory(
        listOf(
            PastPrice(line("Schab", 2500), "2026-03-01", "Kowalski", KOWALSKI),
            PastPrice(line("Schab", 2900), "2026-02-01", "Nowak", NOWAK),
            PastPrice(line("schab ", 2000), "2026-01-01", "Kowalski", KOWALSKI),
            PastPrice(line("Szynka", 3100, "szt."), "2026-01-01", "Kowalski", KOWALSKI),
        )
    )

    @Test
    fun `uses the latest price the client paid`() {
        assertEquals(2500, history.latestByService(KOWALSKI)["schab"]?.line?.unitNet)
        assertEquals(2900, history.latestByService(NOWAK)["schab"]?.line?.unitNet)
        assertNull(history.latestByService(NOWAK)["szynka"])
        assertEquals(emptyMap(), history.latestByService(null))
    }

    @Test
    fun `shows only prices the client paid`() {
        val general = listOf(LookupElement("Schab"), LookupElement("Kura"), LookupElement("Szynka"))
        val shown = productSuggestions(general, KOWALSKI).map { Triple(it.lookupString, it.typeText, it.priority) }
        assertEquals(
            listOf(
                Triple("Schab", money(2500), 1.0),
                Triple("Szynka", money(3100), 1.0),
                Triple("Kura", null, 0.0)
            ), shown
        )
    }

    @Test
    fun `sorts by usages within the client`() {
        val general = listOf(LookupElement("Kura"), LookupElement("Szynka"), LookupElement("Schab"))
        val sorted = { client: Long? -> productSuggestions(general, client).map { it.lookupString } }
        assertEquals(listOf("Schab", "Szynka", "Kura"), sorted(KOWALSKI))
        assertEquals(listOf("Schab", "Kura", "Szynka"), sorted(NOWAK))
        assertEquals(listOf("Kura", "Szynka", "Schab"), sorted(null))
    }

    @Test
    fun `prioritizes products the client bought`() {
        val general = listOf(LookupElement("Schab wieprzowy"), LookupElement("Kotlet schabowy", priority = 1.0))
        assertEquals(
            listOf("Kotlet schabowy", "Schab wieprzowy"),
            completionMatches(general, "schab").map { it.lookupString })
    }

    @Test
    fun `prefills the past price and unit`() {
        val product = line("Szynka", 0, "kg")
        assertEquals("Szynka\t2\tszt.\t31.00\t23", prefilledRow("Szynka\t2\t\t", product, line("Szynka", 3100, "szt.")))
        assertEquals("Szynka\t2\tkg\t10.00\t23", prefilledRow("Szynka\t2\t\t10.00", product))
    }

    @Test
    fun `prefills the default quantity unless typed`() {
        val product = line("Szynka", 0, "kg")
        assertEquals("Szynka\t0.5\tkg\t\t23", prefilledRow("Szynka", product, defaultQuantity = 0.5))
        assertEquals("Szynka\t0.5\tkg\t\t23", prefilledRow("Szynka\t\t\t", product, defaultQuantity = 0.5))
        assertEquals("Szynka\t2\tkg\t\t23", prefilledRow("Szynka\t2\t\t", product, defaultQuantity = 0.5))
        assertEquals("Szynka\t\tkg\t\t23", prefilledRow("Szynka\t\t\t", product))
    }

    @Test
    fun `prefills the default price without a past one`() {
        val product = line("Szynka", 0, "kg")
        assertEquals("Szynka\t\tkg\t5.00\t23", prefilledRow("Szynka\t\t\t", product, defaultPrice = 500))
        assertEquals("Szynka\t\tkg\t7.00\t23", prefilledRow("Szynka\t\t\t7.00", product, defaultPrice = 500))
        assertEquals(
            "Szynka\t\tszt.\t31.00\t23",
            prefilledRow("Szynka\t\t\t", product, line("Szynka", 3100, "szt."), defaultPrice = 500)
        )
    }

    @Test
    fun `prefills the VAT rate of the product`() {
        assertEquals("Szynka\t\tkg\t\t5", prefilledRow("Szynka\t\t\t\t23", line("Szynka", 0).copy(taxSymbol = "5")))
        assertEquals("Usługa\t\tkg\t\t8", prefilledRow("Usługa\t\t\t\t8", line("Usługa", 0).copy(taxSymbol = "")))
    }

    private fun line(name: String, unitNet: Long, unit: String = "kg") =
        ServiceLine(name, 1.0, unit, unitNet, 0, "23")

    private fun productSuggestions(general: List<LookupElement>, client: Long?) =
        CompletionResult(general).also {
            ProductContributor.complete(
                CompletionContext(
                    emptyList(),
                    history,
                    "",
                    "",
                    client,
                    Language.English.strings,
                    LocalDate.of(2026, 4, 1)
                ), it
            )
        }.elements

    companion object {
        private const val KOWALSKI = 1L
        private const val NOWAK = 2L
    }
}
