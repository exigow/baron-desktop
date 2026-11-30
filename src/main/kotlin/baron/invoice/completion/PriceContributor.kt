package baron.invoice.completion

import androidx.compose.ui.text.AnnotatedString
import baron.completion.CompletionResult
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceText.money
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.service.ServiceLine.Companion.unitStem

object PriceContributor : CompletionContributor {
    override fun complete(context: CompletionContext, result: CompletionResult) {
        val client = context.client
        result.elements = context.history.forService(context.service, context.unit.ifBlank { null })
            .filter { client != null && it.clientId == client }
            .distinctBy { it.line.unitNet to unitStem(it.line.unit) }
            .map { past ->
                LookupElement(
                    money(past.line.unitNet),
                    tailText = " / ${past.line.unit}",
                    infoText = AnnotatedString(context.strings.dates.daysAgo(past.date, context.today)),
                    insertHandler = UnitInsertHandler(past.line.unit)
                )
            }
    }
}
