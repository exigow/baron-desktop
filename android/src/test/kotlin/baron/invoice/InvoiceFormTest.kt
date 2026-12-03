package baron.invoice

import baron.invoice.InvoiceText.detailsText
import baron.invoice.service.ServiceLine
import kotlin.test.Test
import kotlin.test.assertEquals

class InvoiceFormTest {
    private val saved = InvoiceRow.draft(1, "2026-11-20", client = "Bar", paymentDate = "2026-12-04", notes = "Thanks")
        .copy(number = "7/11/2026", services = listOf(ServiceLine("Schab", 3.0, "kg", 2890, 9104, "5")))
    private val form = InvoiceForm(detailsText(saved))

    @Test
    fun `reads the fields and the lines of an invoice`() {
        assertEquals("7/11/2026", form.field(InvoiceField.Number))
        assertEquals("20.11.2026", form.field(InvoiceField.IssueDate))
        assertEquals("04.12.2026", form.field(InvoiceField.PaymentDate))
        assertEquals("Bar", form.field(InvoiceField.Client))
        assertEquals("Thanks", form.field(InvoiceField.Notes))
        assertEquals(listOf(listOf("Schab", "3", "kg", "28.90", "5")), form.services)
    }

    @Test
    fun `changes one field and nothing else`() {
        val changed = InvoiceForm(form.withField(InvoiceField.SaleDate, "21.11.2026"))
        assertEquals("21.11.2026", changed.field(InvoiceField.SaleDate))
        assertEquals("20.11.2026", changed.field(InvoiceField.IssueDate))
        assertEquals(form.text, changed.withField(InvoiceField.SaleDate, "20.11.2026"))
        assertEquals("Bye", InvoiceForm(form.withField(InvoiceField.Notes, "Bye")).notes)
    }

    @Test
    fun `shows the only empty line of a new invoice as a line to fill in`() {
        val new = InvoiceForm(detailsText(InvoiceRow.draft(-1, "2026-11-20")))
        assertEquals(listOf(listOf("", "", "", "", "")), new.services)
        val typed = InvoiceForm(new.withService(0, 0, "Schab"))
        assertEquals(listOf(listOf("Schab", "", "", "", "")), typed.services)
        assertEquals("Schab\t\t\t\t", InvoiceText.serviceLines(typed.text).single())
    }

    @Test
    fun `adds a line after the last one and removes any of them`() {
        val added = InvoiceForm(InvoiceForm(form.withNewService()).withService(1, 0, "Karkówka"))
        assertEquals(listOf("Schab", "Karkówka"), added.services.map { it.first() })
        assertEquals("Thanks", added.notes)
        assertEquals(listOf("Karkówka"), InvoiceForm(added.withoutService(0)).services.map { it.first() })
        assertEquals(form.text, added.withoutService(1))
    }

    @Test
    fun `keeps an empty line when the last one is removed`() {
        val emptied = InvoiceForm(form.withoutService(0))
        assertEquals(listOf(listOf("", "", "", "", "")), emptied.services)
        assertEquals("Thanks", emptied.notes)
        assertEquals("Bar", emptied.field(InvoiceField.Client))
    }

    @Test
    fun `finds where a cell ends`() {
        assertEquals(form.text.indexOf("Bar") + 3, form.fieldEnd(InvoiceField.Client))
        assertEquals(form.text.indexOf("28.90") + 5, form.serviceEnd(0, InvoiceText.PRICE_COLUMN))
        assertEquals(form.text.length, form.fieldEnd(InvoiceField.Notes))
    }
}
