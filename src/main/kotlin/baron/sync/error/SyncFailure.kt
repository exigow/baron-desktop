package baron.sync.error

import baron.infakt.error.InfaktApiError
import baron.infakt.error.NoApiKeyError
import baron.invoice.InvoiceRow
import baron.language.Strings
import java.io.IOException

object SyncFailure {
    fun Strings.failure(e: Throwable) =
        when (e) {
            is NoApiKeyError -> message("api.error.no.key")
            is InfaktApiError -> if (e.rejectsKey) message("api.error.key.rejected") else prompts.apiFailed(e.status)
            is UnresolvedClientError -> prompts.sendUnresolvedClient(title(e.invoice, e.number))
            is UnknownPaymentMethodError ->
                message("send.unknown.payment.method", "number" to title(e.invoice, e.number), "method" to e.method)

            is UnknownTaxRateError -> prompts.sendUnknownTaxRate(title(e.invoice, e.number), e.service)
            is RejectedInvoiceError -> prompts.sendRejected(title(e.invoice, e.number), e.reasons.joinToString(" "))
            is RejectedRowError -> prompts.sendRejectedRow(e.name, e.reasons.joinToString(" "))
            is IOException -> message("api.error.connection")
            else -> e.message.orEmpty()
        }

    private fun Strings.title(invoice: InvoiceRow, number: String) =
        number.ifBlank { titles.newInvoiceNumber((-invoice.id).toInt(), proforma = invoice.proforma) }
}
