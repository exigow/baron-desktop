package baron.warnings

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.money
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object MissingPriceWarning : WarningContributor<InvoiceContext> {
    override val severity = Severity.Error

    override fun label(strings: Strings) =
        strings.message("warning.missing.price.title")

    override fun description(strings: Strings) =
        strings.message("warning.missing.price.description")

    override fun warning(context: InvoiceContext): Warning? {
        val missing = context.cell(PRICE_COLUMN).isBlank() ||
            context.price != null && context.price == context.defaultPrice
        if (context.row < FIELD_LINES || !missing) return null
        return context.warning(PRICE_COLUMN, fixes(context)) { message("warning.missing.price.message") }
    }

    private fun fixes(context: InvoiceContext): List<QuickFix> {
        val unit = context.cell(UNIT_COLUMN)
        val past = context.history.forService(context.name, unit.ifBlank { null })
            .firstOrNull { it.line.unitNet != context.defaultPrice } ?: return emptyList()
        val price = money(past.line.unitNet)
        val changed = mapOf(UNIT_COLUMN to unit.ifBlank { past.line.unit }, PRICE_COLUMN to price)
        val date = past.date
        val issueDate = context.issueDate
        return listOf(
            QuickFix(
                { inspection.setPrice(price, date, issueDate) },
                { message("quickfix.set.price.family") },
                this,
                context.cellsFix(changed)
            )
        )
    }
}
