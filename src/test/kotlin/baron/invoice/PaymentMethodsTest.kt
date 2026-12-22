package baron.invoice

import baron.invoice.InvoiceText.detailsText
import baron.invoice.PaymentMethods.label
import baron.invoice.PaymentMethods.lookups
import baron.invoice.PaymentMethods.method
import baron.invoice.PaymentMethods.relabeled
import baron.language.Language
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentMethodsTest {
    private val language = PaymentMethods.language
    private val invoice = InvoiceRow.draft(7, "2026-11-28")
        .copy(paymentMethod = "cash")

    @BeforeTest
    fun speakPolish() {
        PaymentMethods.language = Language.Polish
    }

    @AfterTest
    fun restoreLanguage() {
        PaymentMethods.language = language
    }

    @Test
    fun `names a payment method in the language of the app`() {
        assertEquals("Gotówka", label("cash"))
        PaymentMethods.language = Language.English
        assertEquals("Cash", label("cash"))
    }

    @Test
    fun `shows a payment method without a name as inFakt sends it`() {
        assertEquals("blik", label("blik"))
        assertEquals("blik", method(" blik "))
    }

    @Test
    fun `reads a payment method typed in any language and case`() {
        assertEquals("delivery", method("za pobraniem"))
        assertEquals("delivery", method("Cash on delivery"))
    }

    @Test
    fun `shows the payment method of an invoice among its dates`() {
        assertEquals("28.11.2026\t28.11.2026\t\tGotówka", detailsText(invoice).split('\n')[InvoiceText.DATES_ROW])
    }

    @Test
    fun `renames the payment method of an edit when the language changes`() {
        val polish = detailsText(invoice)
        PaymentMethods.language = Language.English
        assertEquals(detailsText(invoice), relabeled(polish))
    }

    @Test
    fun `offers the payment methods of inFakt and then those only used on invoices`() {
        val offered = lookups(listOf(invoice, invoice.copy(paymentMethod = "blik"), invoice.copy(paymentMethod = "")))
            .map { it.lookupString }
        assertEquals(listOf("Przelew", "Gotówka", "Karta płatnicza"), offered.take(3))
        assertEquals(PaymentMethod.entries.size + 1, offered.size)
        assertEquals("blik", offered.last())
    }
}
