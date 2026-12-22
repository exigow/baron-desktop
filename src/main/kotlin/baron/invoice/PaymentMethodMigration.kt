package baron.invoice

import baron.edits.Edit
import baron.invoice.PaymentMethods.relabeled

object PaymentMethodMigration {
    fun withPaymentMethod(edit: Edit, inv: InvoiceRow): Edit {
        val saved = InvoiceField.PaymentMethod.text(inv)
        return edit.copy(text = relabeled(edit.text, saved), base = relabeled(edit.base, saved))
    }
}
