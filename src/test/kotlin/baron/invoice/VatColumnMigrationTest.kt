package baron.invoice

import baron.edits.Edit
import baron.invoice.InvoiceText.detailsText
import baron.invoice.VatColumnMigration.migrated
import baron.invoice.service.ServiceLine
import baron.invoice.service.Shops
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class VatColumnMigrationTest {
    private val invoice = InvoiceRow.draft(7, "2026-11-28")
        .copy(services = listOf(ServiceLine("Schab", 3.0, "kg", 2890, 0, "5")))
    private val fields = detailsText(invoice).split('\n')
        .take(InvoiceText.FIELD_LINES)
        .joinToString("\n")

    @BeforeTest
    fun enableShops() {
        Shops.enabled = true
    }

    @AfterTest
    fun disableShops() {
        Shops.enabled = false
    }

    @Test
    fun `adds the VAT column to an edit stored before the column existed`() {
        val old = Edit("$fields\nSchab\t4\tkg\t28.90\nDowóz\t1\t\t50.00\n", "$fields\nSchab\t3\tkg\t28.90\n")
        val edit = migrated(old, invoice)
        assertEquals("$fields\nSchab\t4\tkg\t28.90\t5\t\nDowóz\t1\t\t50.00\t\t\n", edit.text)
        assertEquals(detailsText(invoice), edit.base)
    }

    @Test
    fun `keeps an edit that has the VAT and shop columns`() {
        val edit = Edit("$fields\nSchab\t4\tkg\t28.90\t8\tMięsny\n", detailsText(invoice))
        assertEquals(edit, migrated(edit, invoice))
    }

    @Test
    fun `adds the shop column to an edit stored before the column existed`() {
        val old = Edit("$fields\nSchab\t4\tkg\t28.90\t8\n", "$fields\nSchab\t3\tkg\t28.90\t5\n")
        assertEquals(Edit("$fields\nSchab\t4\tkg\t28.90\t8\t\n", detailsText(invoice)), migrated(old, invoice))
    }

    @Test
    fun `drops the shop column from an edit when shops are disabled`() {
        val shown = Edit("$fields\nSchab\t4\tkg\t28.90\t8\tMięsny\n", detailsText(invoice))
        Shops.enabled = false
        assertEquals(Edit("$fields\nSchab\t4\tkg\t28.90\t8\n", detailsText(invoice)), migrated(shown, invoice))
        assertEquals("$fields\nSchab\t3\tkg\t28.90\t5\n", detailsText(invoice))
    }

    @Test
    fun `keeps the base of an invoice changed in inFakt meanwhile`() {
        val base = "$fields\nSchab\t1\tkg\t28.90\n"
        assertEquals(base, migrated(Edit("$fields\nSchab\t4\tkg\t28.90\n", base), invoice).base)
    }
}
