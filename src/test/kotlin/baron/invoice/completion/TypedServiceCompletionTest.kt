package baron.invoice.completion

import baron.completion.CompletionResult
import baron.completion.lookup.LookupElement
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.price.PastPrice
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.language.Language
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TypedServiceCompletionTest {
    private val history = PriceHistory(
        listOf(
            past("Transport", KOWALSKI, frozen = true),
            past("transport ", KOWALSKI, frozen = true),
            past("Transport", KOWALSKI, frozen = true),
            past("Schab", KOWALSKI, frozen = true),
            past("Montaż", KOWALSKI, frozen = false),
            past("Dostawa", NOWAK, frozen = true),
        )
    )

    @Test
    fun `offers and marks services typed in the client's invoices sent to KSeF`() {
        assertEquals(listOf("Transport" to true, "Schab" to false), suggestions(KOWALSKI))
        assertEquals(listOf("Dostawa" to true, "Schab" to false), suggestions(NOWAK))
        assertEquals(listOf("Schab" to false), suggestions(null))
    }

    private fun past(name: String, client: Long, frozen: Boolean) =
        PastPrice(ServiceLine(name, 1.0, "kg", 1000, 0, "23"), "2026-03-01", "", client, frozen)

    private fun suggestions(client: Long?) =
        CompletionResult(listOf(LookupElement("Schab"))).also {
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
        }.elements.map { it.lookupString to (it.infoText?.text?.startsWith("no product") == true) }

    companion object {
        private const val KOWALSKI = 1L
        private const val NOWAK = 2L
    }
}
