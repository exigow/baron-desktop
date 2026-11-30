package baron.warnings

import baron.client.ClientField.TaxCode
import baron.language.Strings
import baron.warnings.WarningContributor.ClientContext

object MissingTaxCodeWarning : WarningContributor<ClientContext> {
    override fun label(strings: Strings) =
        strings.message("warning.missing.tax.code.title")

    override fun description(strings: Strings) =
        strings.message("warning.missing.tax.code.description")

    override fun warning(context: ClientContext) =
        if (context.cell(TaxCode)
                .isBlank()
        ) context.warning(TaxCode) { message("warning.missing.tax.code.message") } else null
}
