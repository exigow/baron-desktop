package baron.warnings

import baron.client.ClientMatch
import baron.invoice.InvoiceText.CLIENT_ROW
import baron.language.Strings
import baron.warnings.SimilarNames.similarName
import baron.warnings.WarningContributor.InvoiceContext

object UnknownClientWarning : WarningContributor<InvoiceContext> {
    override fun label(strings: Strings) =
        strings.message("warning.unknown.client.title")

    override fun description(strings: Strings) =
        strings.message("warning.unknown.client.description")

    override fun warning(context: InvoiceContext): Warning? {
        if (context.row != CLIENT_ROW || context.clientMatch != ClientMatch.Unknown) return null
        val similar = similarName(context.name, context.clients)
        return context.warning(0) {
            similar?.let { inspection.similarToClient(it) } ?: message("warning.unknown.client.message")
        }
    }
}
