package baron.invoice

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals

class AlignedCellsTest {
    private val text = "1\n\t\t\t\nJan\n\t\t\t\t\nDo faktur: 7/PROF, 13/PROF"

    @Test
    fun `finds the words of the notes`() {
        assertEquals(
            listOf("Do", "faktur:", "7/PROF", "13/PROF"),
            InvoiceText.noteWords(text)
                .map { text.substring(it) }
        )
    }

    @Test
    fun `leaves room for an icon after a linked word`() {
        val words = InvoiceText.noteWords(text)
        val linked = words[2]
        val shown = AlignedCells(emptyList(), emptyList(), setOf(linked.last + 1)).filter(AnnotatedString(text))
        assertEquals("Do faktur: 7/PROF  , 13/PROF", shown.text.text.substringAfterLast('\n').trim())
        val end = shown.offsetMapping.originalToTransformed(linked.last + 1)
        assertEquals("7/PROF", shown.text.text.substring(end - 6, end))
        assertEquals(linked.last + 1, shown.offsetMapping.transformedToOriginal(end + 1))
        assertEquals(text.length, shown.offsetMapping.transformedToOriginal(shown.text.length))
    }

    @Test
    fun `colors only the default quantity and price`() {
        val rows = "1\n\t\t\t\nJan\n\t\t\t\t\nmycie\t1\tszt\t0,01\t\nmycie\t2\tszt\t5.00\t\n"
        val shown = AlignedCells(
            emptyList(),
            emptyList(),
            defaultQuantity = 1.0,
            defaultPrice = 1,
            defaultColor = Color.Gray
        ).filter(AnnotatedString(rows)).text
        assertEquals(listOf("1", "0,01"), shown.spanStyles.map { shown.text.substring(it.start, it.end) })
    }

    @Test
    fun `colors only the vat of the product`() {
        val rows = "1\n\t\t\t\nJan\n\t\t\t\t\n" +
            "Mycie \t2\tszt\t5.00\t23\nmycie\t2\tszt\t5.00\t8\ninne\t2\tszt\t5.00\t23\n"
        val shown = AlignedCells(
            emptyList(),
            emptyList(),
            productVat = mapOf("mycie" to "23"),
            defaultColor = Color.Gray
        ).filter(AnnotatedString(rows)).text
        assertEquals(listOf("23"), shown.spanStyles.map { shown.text.substring(it.start, it.end) })
        assertEquals(shown.text.indexOf("23"), shown.spanStyles.single().start)
    }
}
