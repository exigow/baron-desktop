package baron.invoice

import baron.client.ClientRow
import baron.invoice.service.ServiceLine
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Serializable
data class InvoiceRow(
    val id: Long,
    val number: String,
    val date: String,
    val status: String,
    val paymentDate: String,
    val net: Long,
    val tax: Long,
    val gross: Long,
    val currency: String,
    val client: String,
    val services: List<ServiceLine>,
    val kind: String,
    val clientData: ClientRow? = null,
    val saleDate: String = "",
    val notes: String = "",
    val ksefNumber: String = "",
    val paymentMethod: String = ""
) {
    val proforma get() = kind == PROFORMA
    val draft get() = status == "draft"
    val frozen get() = ksefNumber.isNotEmpty()
    val ksefDate
        get() = ksefNumber.split('-')
            .getOrNull(1)
            ?.let { runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
    val month get() = date.take(7)
    val year get() = date.take(4)

    companion object {
        const val PROFORMA = "proforma"

        fun draft(
            id: Long, date: String, client: String = "", kind: String = "vat", currency: String = "PLN",
            paymentDate: String = "", clientData: ClientRow? = null, notes: String = ""
        ) =
            InvoiceRow(
                id,
                "",
                date,
                "draft",
                paymentDate,
                0,
                0,
                0,
                currency,
                client,
                emptyList(),
                kind,
                clientData,
                saleDate = date,
                notes = notes
            )
    }
}
