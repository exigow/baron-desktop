package baron.text

object TextCells {
    fun clean(value: String): String =
        value.replace('\t', ' ')
            .replace('\n', ' ')
            .replace("\r", "")

    fun cell(text: String, row: Int, column: Int): String =
        text.split('\n')
            .getOrNull(row)
            ?.split('\t')
            ?.getOrNull(column)
            .orEmpty()

    fun withCell(text: String, row: Int, column: Int, value: String, width: Int = 0): String {
        val lines = text.split('\n')
            .toMutableList()
        while (lines.size <= row) lines += ""
        val cells = lines[row].split('\t')
            .toMutableList()
        while (cells.size < maxOf(width, column + 1)) cells += ""
        cells[column] = clean(value)
        lines[row] = cells.joinToString("\t")
        return lines.joinToString("\n")
    }

    fun cellEnd(text: String, row: Int, column: Int): Int {
        val lines = text.split('\n')
        val line = lines.getOrElse(row) { "" }
        val start = lines.take(row)
            .sumOf { it.length + 1 }
        return start + line.split('\t')
            .take(column + 1)
            .sumOf { it.length + 1 } - 1
    }

    fun cellOf(text: String, offset: Int): Pair<Int, Int> {
        val before = text.take(offset)
        val row = before.count { it == '\n' }
        return row to before.substringAfterLast('\n')
            .count { it == '\t' }
    }
}
