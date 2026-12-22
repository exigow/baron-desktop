package baron.invoice

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.invoice.InvoiceEditing.fieldsIntact
import baron.invoice.InvoicePaste.pasted
import baron.invoice.InvoicePaste.withRows
import baron.invoice.paste.SmartPaste
import baron.invoice.service.Shops
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InvoicePasteTest {
    @BeforeTest
    fun enableShops() {
        Shops.enabled = true
    }

    @AfterTest
    fun disableShops() {
        Shops.enabled = false
        SmartPaste.enabled = false
    }

    @Test
    fun `pastes a copied row into the empty row below`() {
        val before = invoice("$SCHAB\n\t\t\t\t\t")
        val pasted = paste(before, before.indexOf("\n\t\t\t\t\t") + 1, SCHAB)
        assertEquals(invoice("$SCHAB\n$SCHAB"), pasted.text)
        assertEquals(pasted.text.lastIndexOf('\n'), pasted.selection.end)
    }

    @Test
    fun `pastes a copied row below the row with the caret`() {
        val before = invoice("$SCHAB\n$KURA")
        assertEquals(invoice("$SCHAB\n$SCHAB\n$KURA"), paste(before, before.indexOf(SCHAB) + 2, "$SCHAB\n").text)
        assertEquals(
            invoice("$SCHAB\n$KURA\n$SCHAB\n$KURA"),
            paste(before, before.indexOf(KURA), "$SCHAB\r\n$KURA").text
        )
    }

    @Test
    fun `pastes copied cells over the cells from the caret`() {
        val before = invoice("$SCHAB\n$KURA")
        val pasted = paste(before, before.indexOf(KURA) + "Kura\t".length, "7\tszt.")
        assertEquals(invoice("$SCHAB\nKura\t7\tszt.\t9.00\t5\t"), pasted.text)
        assertEquals(pasted.text.indexOf("szt.") + "szt.".length, pasted.selection.end)
    }

    @Test
    fun `keeps the table when the pasted row is too wide`() {
        val before = invoice(SCHAB)
        val pasted = paste(before, before.indexOf(SCHAB), "a\tb\tc\td\te\tf\tg").text
        assertEquals(invoice("$SCHAB\na\tb\tc\td\te\tf g"), pasted)
        assertTrue(fieldsIntact(pasted))
    }

    @Test
    fun `pastes rows as plain text into the fields and the notes`() {
        val before = invoice(SCHAB)
        val inNotes = paste(before, before.length, "$SCHAB\n$KURA").text
        assertEquals(before + "Schab 2 kg 28.90 5 Kura 1 kg 9.00 5 ", inNotes)
        val inClient = paste(before, before.indexOf("Jan"), "a\tb\n").text
        assertEquals(before.replace("Jan", "a b Jan"), inClient)
        assertTrue(fieldsIntact(inNotes) && fieldsIntact(inClient))
    }

    @Test
    fun `pastes a shopping list as rows and a single line as plain text`() {
        SmartPaste.enabled = true
        val before = invoice("$SCHAB\n$KURA")
        val list = "Schab 2kg\nziemniaki 5\nHomar 1 szt\ncoś na obiad"
        val rows = "Schab\t2\tkg\t\t\t\nziemniaki\t5\t\t\t\t\nHomar\t1\tszt.\t\t\t\ncoś na obiad\t\t\t\t\t"
        assertEquals(invoice("$SCHAB\n$rows\n$KURA"), paste(before, before.indexOf(SCHAB) + 2, list).text)
        SmartPaste.enabled = false
        val plain = "Schab 2kg\t\t\t\t\t\nziemniaki 5\t\t\t\t\t\nHomar 1 szt\t\t\t\t\t\ncoś na obiad\t\t\t\t\t"
        assertEquals(invoice("$SCHAB\n$plain\n$KURA"), paste(before, before.indexOf(SCHAB) + 2, list).text)
        val typed = TextFieldValue(before, TextRange(before.indexOf(KURA)))
        val line = "Homar 1 szt"
        val after = TextFieldValue(before.replace(KURA, line + KURA), TextRange(typed.selection.end + line.length))
        assertNull(pasted(typed, after))
    }

    @Test
    fun `replaces the selection with the pasted row`() {
        val before = invoice("$SCHAB\n$KURA")
        val start = before.indexOf(KURA)
        val selected = TextFieldValue(before, TextRange(start, start + KURA.length))
        val after = TextFieldValue(before.replace(KURA, SCHAB), TextRange(start + SCHAB.length))
        assertEquals(invoice("$SCHAB\n$SCHAB"), pasted(selected, after)?.text)
    }

    @Test
    fun `leaves typing and plain pastes alone`() {
        val before = TextFieldValue(invoice(SCHAB), TextRange(0))
        assertNull(pasted(before, TextFieldValue("7" + before.text, TextRange(1))))
        assertNull(pasted(before, before.copy(selection = TextRange(3))))
    }

    @Test
    fun `leaves the text alone when a selection collapses to its end`() {
        val text = invoice("$SCHAB\n$KURA")
        val all = TextFieldValue(text, TextRange(0, text.length))
        assertNull(pasted(all, all.copy(selection = TextRange(text.length))))
        val rows = TextFieldValue(text, TextRange(text.indexOf(SCHAB), text.indexOf(KURA) + 4))
        assertNull(pasted(rows, rows.copy(selection = TextRange(rows.selection.end))))
    }

    @Test
    fun `adds rows after the last row when the caret is outside the table`() {
        val before = invoice(SCHAB)
        assertEquals(invoice("$SCHAB\n$KURA"), withRows(before, 0, listOf(KURA)).text)
        assertEquals(invoice("$SCHAB\n$KURA"), withRows(before, before.length, listOf(KURA)).text)
        assertEquals(invoice(KURA), withRows(invoice("\t\t\t\t\t"), 0, listOf(KURA)).text)
    }

    @Test
    fun `fits the pasted row to the table without the shop column`() {
        Shops.enabled = false
        val row = SCHAB.trimEnd('\t')
        val before = invoice(row)
        assertEquals(invoice("$row\na\tb\tc\td\te f"), paste(before, before.indexOf(row), "a\tb\tc\td\te\tf").text)
    }

    private fun invoice(rows: String): String =
        "1\n01.06.2026\t01.06.2026\t\t\nJan\n$rows\n"

    private fun paste(text: String, at: Int, clipboard: String): TextFieldValue {
        val after = TextFieldValue(text.replaceRange(at, at, clipboard), TextRange(at + clipboard.length))
        return checkNotNull(pasted(TextFieldValue(text, TextRange(at)), after))
    }

    private companion object {
        const val SCHAB = "Schab\t2\tkg\t28.90\t5\t"
        const val KURA = "Kura\t1\tkg\t9.00\t5\t"
    }
}
