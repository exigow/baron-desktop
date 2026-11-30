package baron.warnings

import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object UnknownProductWarning : WarningContributor<InvoiceContext> {
    override fun label(strings: Strings) =
        strings.message("warning.unknown.product.title")

    override fun description(strings: Strings) =
        strings.message("warning.unknown.product.description")

    override fun warning(context: InvoiceContext) =
        context.unknownProductWarning()
}
