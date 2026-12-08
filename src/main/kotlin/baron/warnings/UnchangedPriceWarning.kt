package baron.warnings

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext
import java.time.LocalDate
import java.time.Period

object UnchangedPriceWarning : WarningContributor<InvoiceContext> {
    private const val YEARS = 1

    override fun label(strings: Strings) =
        strings.message("warning.unchanged.price.title")

    override fun description(strings: Strings) =
        strings.message("warning.unchanged.price.description")

    override fun warning(context: InvoiceContext): Warning? {
        val unchanged = context.price
            ?.takeIf { context.row >= FIELD_LINES && it != context.defaultPrice }
            ?.let { price ->
                context.history.forService(
                    context.name,
                    context.cell(UNIT_COLUMN)
                        .ifBlank { null })
                    .firstOrNull()
                    ?.takeIf { it.line.unitNet == price }
            }
            ?.let { past -> runCatching { Period.between(LocalDate.parse(past.date), context.issueDate) }.getOrNull() }
            ?.takeIf { it.years >= YEARS } ?: return null
        return context.warning(PRICE_COLUMN) {
            inspection.unchangedFor(
                unchanged.years,
                unchanged.months > 0 || unchanged.days > 0
            )
        }
    }
}
