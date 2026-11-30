package baron.warnings

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.money
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object LowerPriceWarning : WarningContributor<InvoiceContext> {
    override fun label(strings: Strings) =
        strings.message("warning.lower.price.title")

    override fun description(strings: Strings) =
        strings.message("warning.lower.price.description")

    override fun warning(context: InvoiceContext): Warning? {
        val past = context.price
            ?.takeIf { context.row >= FIELD_LINES && it != context.defaultPrice }
            ?.let { price ->
                context.history.forService(context.name, context.cell(UNIT_COLUMN))
                    .firstOrNull()
                    ?.takeIf { price < it.line.unitNet }
            } ?: return null
        val latest = past.line.unitNet
        val date = past.date
        val issueDate = context.issueDate
        val fix = QuickFix(
            { inspection.setPrice(money(latest), date, issueDate) },
            { message("quickfix.set.price.family") },
            this,
            context.cellsFix(mapOf(PRICE_COLUMN to money(latest)))
        )
        return context.warning(PRICE_COLUMN, listOf(fix)) { inspection.lowerThanLatest(money(latest)) }
    }
}
