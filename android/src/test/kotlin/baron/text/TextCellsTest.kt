package baron.text

import kotlin.test.Test
import kotlin.test.assertEquals

class TextCellsTest {
    private val text = "a\tb\n\nc\td\te\nnote"

    @Test
    fun `reads a cell, and a missing one as empty`() {
        assertEquals("b", TextCells.cell(text, 0, 1))
        assertEquals("e", TextCells.cell(text, 2, 2))
        assertEquals("", TextCells.cell(text, 1, 3))
        assertEquals("", TextCells.cell(text, 9, 0))
    }

    @Test
    fun `changes a cell and keeps the others`() {
        assertEquals("a\tB\n\nc\td\te\nnote", TextCells.withCell(text, 0, 1, "B"))
        assertEquals("a\tb\n\t\tx\nc\td\te\nnote", TextCells.withCell(text, 1, 2, "x"))
    }

    @Test
    fun `pads the changed row to the width of its table`() {
        assertEquals("a\tb\nx\t\t\t\nc\td\te\nnote", TextCells.withCell(text, 1, 0, "x", width = 4))
    }

    @Test
    fun `keeps the separators out of a typed value`() {
        assertEquals("a\tone two three\n\nc\td\te\nnote", TextCells.withCell(text, 0, 1, "one\ttwo\nthree"))
    }

    @Test
    fun `finds the end of a cell and the cell of an offset`() {
        assertEquals(3, TextCells.cellEnd(text, 0, 1))
        assertEquals(text.indexOf("\te\n"), TextCells.cellEnd(text, 2, 1))
        assertEquals(0 to 1, TextCells.cellOf(text, 3))
        assertEquals(2 to 2, TextCells.cellOf(text, text.indexOf('e')))
        assertEquals(3 to 0, TextCells.cellOf(text, text.length))
    }
}
