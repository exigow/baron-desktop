package baron.warnings

import baron.client.ClientMatch
import baron.invoice.InvoiceText.CLIENT_ROW
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object AmbiguousClientWarning : WarningContributor<InvoiceContext> {
    override fun label(strings: Strings) =
        strings.message("warning.ambiguous.client.title")

    override fun description(strings: Strings) =
        strings.message("warning.ambiguous.client.description")

    override fun warning(context: InvoiceContext): Warning? {
        if (context.row != CLIENT_ROW || context.clientMatch != ClientMatch.Ambiguous) return null
        return context.warning(0) { message("warning.ambiguous.client.message") }
    }
}
