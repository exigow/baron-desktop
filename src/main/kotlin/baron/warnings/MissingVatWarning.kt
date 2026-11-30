package baron.warnings

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object MissingVatWarning : WarningContributor<InvoiceContext> {
    override val severity = Severity.Error

    override fun label(strings: Strings) =
        strings.message("warning.missing.vat.title")

    override fun description(strings: Strings) =
        strings.message("warning.missing.vat.description")

    override fun warning(context: InvoiceContext): Warning? {
        if (context.row < FIELD_LINES || context.cell(VAT_COLUMN).isNotBlank()) return null
        return context.warning(VAT_COLUMN, fixes(context)) { message("warning.missing.vat.message") }
    }

    private fun fixes(context: InvoiceContext): List<QuickFix> {
        val known = context.vatRates.of(context.name)
        val similar = if (known == null) context.vatRates.similar(context.name) else null
        val rate = known ?: similar?.taxSymbol ?: return emptyList()
        return listOf(
            QuickFix(
                { similar?.let { inspection.setVatAs(rate, it.name.trim()) } ?: inspection.setVat(rate) },
                { message("quickfix.set.vat.family") },
                this,
                context.cellsFix(mapOf(VAT_COLUMN to rate))
            )
        )
    }
}
