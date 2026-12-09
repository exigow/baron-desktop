package baron.invoice

import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ShoppingListXlsxTest {
    @Test
    fun `writes a name and an amount per item with a checkbox beside it`() {
        val groups = listOf(
            ShoppingGroup("mięsny", listOf(ShoppingItem("Schab", "12 kg", "Jan"), ShoppingItem("Boczek", "", "Ewa"))),
            ShoppingGroup("bez sklepu", listOf(ShoppingItem("Sól & pieprz <drobny>", "2 szt", "")))
        )
        val title = "Lista zakupów 09.12.2026"
        val parts = parts(ShoppingListXlsx.bytes(title, groups))
        val sheet = parts.getValue("xl/worksheets/sheet1.xml")
        val rows = Regex("<row r=\"(\\d+)\"[^>]*>(.*?)</row>").findAll(sheet)
            .map { row ->
                val cells = Regex("<c r=\"([A-Z]+)\\d+\"[^>]*>(?:<v>|<is><t[^>]*>)(.*?)</").findAll(row.groupValues[2])
                    .joinToString(" | ") { it.groupValues[1] + "=" + it.groupValues[2] }
                row.groupValues[1] + ": " + cells
            }
            .toList()
        val expected = listOf(
            "1: A=Lista zakupów 09.12.2026",
            "2: A=mięsny",
            "3: A=Schab | C=12 kg | D=Jan",
            "4: A=Boczek | D=Ewa",
            "5: A=bez sklepu",
            "6: A=Sól &amp; pieprz &lt;drobny&gt; | C=2 szt"
        )
        assertEquals(expected, rows)
        val checkboxes = Regex("<x:Anchor>1, \\d+, (\\d+),").findAll(parts.getValue("xl/drawings/vmlDrawing1.vml"))
            .map { it.groupValues[1].toInt() + 1 }
            .toList()
        assertEquals(listOf(3, 4, 6), checkboxes)
        assertContains(sheet, "<c r=\"B2\" s=\"5\"/><c r=\"C2\" s=\"5\"/><c r=\"D2\" s=\"5\"/>")
        assertContains(sheet, "<c r=\"A4\" s=\"2\"")
        assertContains(sheet, "<c r=\"B4\" s=\"2\"/><c r=\"C4\" s=\"2\"/><c r=\"D4\" s=\"2\"")
        assertContains(sheet, "<c r=\"A1\" s=\"8\"")
        assertContains(sheet, "<mergeCell ref=\"A1:D1\"/>")
        assertContains(sheet, "<row r=\"1\" ht=\"30\" customHeight=\"1\">")
        assertContains(parts.getValue("xl/styles.xml"), "<fgColor rgb=\"FFD9EAD3\"/>")
    }

    @Test
    fun `names the file and the sheet without forbidden characters`() {
        val title = "Lista 09/12/2026 (1 z 2 faktur) i jeszcze dłużej"
        val workbook = parts(ShoppingListXlsx.bytes(title, emptyList()))
            .getValue("xl/workbook.xml")
        assertContains(workbook, "<sheet name=\"Lista 09-12-2026 (1 z 2 faktur)\"")
        assertEquals("Lista 09-12-2026.xlsx", ShoppingListXlsx.fileName("Lista 09/12/2026"))
    }

    private fun parts(xlsx: ByteArray): Map<String, String> =
        ZipInputStream(xlsx.inputStream()).use { zip ->
            generateSequence(zip::getNextEntry).associate { it.name to zip.readBytes().decodeToString() }
        }
}
