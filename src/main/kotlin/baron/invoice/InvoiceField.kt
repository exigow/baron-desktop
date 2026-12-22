package baron.invoice

import baron.language.Strings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class InvoiceField(
    val date: Boolean = false,
    val optional: Boolean = false
) {
    Number(optional = true),
    IssueDate(date = true),
    SaleDate(date = true),
    PaymentDate(date = true),
    PaymentMethod(optional = true),
    Client,
    Notes;

    fun title(strings: Strings) =
        when (this) {
            Number -> strings.message("invoice.field.number")
            IssueDate -> strings.message("invoice.field.issue.date")
            SaleDate -> strings.message("invoice.field.sale.date")
            PaymentDate -> strings.message("invoice.field.payment.date")
            PaymentMethod -> strings.message("invoice.field.payment.method")
            Client -> strings.message("invoice.field.client")
            Notes -> strings.message("invoice.field.notes")
        }

    fun text(inv: InvoiceRow) =
        when (this) {
            Number -> inv.number
            IssueDate -> inv.date
            SaleDate -> inv.saleDate
            PaymentDate -> inv.paymentDate
            PaymentMethod -> PaymentMethods.label(inv.paymentMethod)
            Client -> inv.client
            Notes -> inv.notes
        }.let { if (date) editedDate(it) else it }

    fun apiValue(cell: String) =
        when {
            date -> isoDate(cell)
            this == PaymentMethod -> PaymentMethods.method(cell)
            else -> cell
        }

    companion object {
        val EDITED_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")
        val TYPED_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d.M.uuuu")

        fun editedDate(iso: String) =
            runCatching {
                LocalDate.parse(iso)
                    .format(EDITED_DATE)
            }.getOrDefault(iso)

        fun isoDate(edited: String) =
            runCatching {
                LocalDate.parse(edited.trim(), TYPED_DATE)
                    .toString()
            }.getOrDefault(edited)
    }
}
