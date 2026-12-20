package baron.cost

import baron.invoice.InvoiceField.Companion.editedDate
import baron.language.Strings

enum class CostField {
    Number,
    IssueDate,
    ReceivedDate,
    PaymentDate,
    Seller;

    fun title(strings: Strings): String =
        when (this) {
            Seller -> strings.message("cost.field.seller")
            Number -> strings.message("cost.field.number")
            IssueDate -> strings.message("cost.field.issue.date")
            ReceivedDate -> strings.message("cost.field.received.date")
            PaymentDate -> strings.message("cost.field.payment.date")
        }

    fun text(cost: CostRow): String =
        when (this) {
            Seller -> cost.seller
            Number -> cost.number
            IssueDate -> editedDate(cost.date)
            ReceivedDate -> editedDate(cost.receivedDate)
            PaymentDate -> editedDate(cost.dueDate)
        }
}
