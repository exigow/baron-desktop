package baron.warnings

import baron.client.ClientField.City
import baron.client.ClientField.PostCode
import baron.client.ClientField.Street
import baron.language.Strings
import baron.warnings.WarningContributor.ClientContext

object MissingAddressWarning : WarningContributor<ClientContext> {
    override fun label(strings: Strings) =
        strings.message("warning.missing.address.title")

    override fun description(strings: Strings) =
        strings.message("warning.missing.address.description")

    override fun warning(context: ClientContext) =
        if (listOf(Street, PostCode, City).all {
                context.cell(it)
                    .isBlank()
            }) {
            context.warning(Street) { message("warning.missing.address.message") }
        } else null
}
