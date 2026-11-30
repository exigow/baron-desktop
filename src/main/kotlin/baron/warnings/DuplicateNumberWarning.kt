package baron.warnings

import baron.invoice.InvoiceText.NUMBER_ROW
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object DuplicateNumberWarning : WarningContributor<InvoiceContext> {
    override fun label(strings: Strings) =
        strings.message("warning.duplicate.number.title")

    override fun description(strings: Strings) =
        strings.message("warning.duplicate.number.description")

    override fun warning(context: InvoiceContext) =
        if (context.row == NUMBER_ROW && context.taken(context.name.trim())) {
            context.warning(0) { message("warning.duplicate.number.message") }
        } else {
            null
        }
}
