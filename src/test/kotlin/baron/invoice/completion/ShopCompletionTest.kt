package baron.invoice.completion

import baron.completion.CompletionResult
import baron.completion.lookup.LookupElement
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.price.PriceHistory
import baron.language.Language
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopCompletionTest {
    @Test
    fun `shows the time since a saved shop was last used`() {
        val result = CompletionResult(
            listOf(
                LookupElement("Biedronka", target = "2026-03-29"),
                LookupElement("Lidl", target = "2026-04-01"),
                LookupElement("Makro")
            )
        )
        ShopContributor.complete(
            CompletionContext(
                emptyList(),
                PriceHistory(emptyList()),
                "",
                "",
                null,
                Language.English.strings,
                LocalDate.of(2026, 4, 1)
            ), result
        )
        assertEquals(
            listOf("Biedronka" to "3 days", "Lidl" to "today", "Makro" to null),
            result.elements.map { it.lookupString to it.infoText?.text }
        )
    }
}
