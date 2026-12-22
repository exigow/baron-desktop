package baron.invoice

import baron.edits.Edit
import baron.invoice.InvoiceText.detailsText
import baron.invoice.PaymentMethodMigration.withPaymentMethod
import baron.language.Language
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentMethodMigrationTest {
    private val language = PaymentMethods.language
    private val invoice = InvoiceRow.draft(7, "2026-11-28", client = "Hotel")
        .copy(paymentMethod = "transfer")

    @BeforeTest
    fun speakPolish() {
        PaymentMethods.language = Language.Polish
    }

    @AfterTest
    fun restoreLanguage() {
        PaymentMethods.language = language
    }

    @Test
    fun `adds the payment method to an edit stored before the field existed`() {
        val old = Edit("FV 7\n28.11.2026\t29.11.2026\t\nHotel\n\n", "\n28.11.2026\t28.11.2026\t\nHotel\n\n")
        val edit = withPaymentMethod(old, invoice)
        assertEquals("FV 7\n28.11.2026\t29.11.2026\t\tPrzelew\nHotel\n\n", edit.text)
        assertEquals(detailsText(invoice), edit.base)
    }

    @Test
    fun `keeps the payment method chosen in an edit`() {
        val edit = Edit(detailsText(invoice).replace("Przelew", "Gotówka"), detailsText(invoice))
        assertEquals(edit, withPaymentMethod(edit, invoice))
    }

    @Test
    fun `shows the payment method of an edit stored in another language`() {
        val english = Edit(detailsText(invoice).replace("Przelew", "Cash"), detailsText(invoice))
        assertEquals(detailsText(invoice).replace("Przelew", "Gotówka"), withPaymentMethod(english, invoice).text)
    }
}
