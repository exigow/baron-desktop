package baron.invoice.completion

import androidx.compose.ui.text.AnnotatedString
import baron.completion.CompletionResult
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceText.money
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.service.ServiceLine.Companion.serviceKey

object ProductContributor : CompletionContributor {
    override fun complete(context: CompletionContext, result: CompletionResult) {
        val client = context.client ?: return
        val latest = context.history.latestByService(client)
        val bought = context.history.forClient(client)
        val counts = bought.groupingBy { serviceKey(it.line.name) }
            .eachCount()
        val saved = result.elements.map { serviceKey(it.lookupString) }
            .toSet()
        val typed = bought.filter { it.frozen }
            .map { it.line.name }
            .filterNot { it.isBlank() || serviceKey(it) in saved }
            .groupBy(::serviceKey).values
            .map { names ->
                names.groupingBy { it }
                    .eachCount()
                    .maxBy { it.value }.key
            }
            .map {
                LookupElement(
                    it,
                    infoText = AnnotatedString(context.strings.message("completion.product.missing"))
                )
            }
        result.elements = (result.elements + typed).map { element ->
            val past = latest[serviceKey(element.lookupString)] ?: return@map element
            element.copy(
                typeText = money(past.line.unitNet),
                infoText = AnnotatedString(
                    listOfNotNull(element.infoText?.text, context.strings.dates.daysAgo(past.date, context.today))
                        .joinToString("  ")
                ),
                priority = 1.0
            )
        }
            .sortedByDescending { counts[serviceKey(it.lookupString)] ?: 0 }
    }
}
