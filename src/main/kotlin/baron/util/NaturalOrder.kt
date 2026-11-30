package baron.util

object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val x = chunkEnd(a, i)
            val y = chunkEnd(b, j)
            val order = if (isDigit(a[i]) && isDigit(b[j])) compareNumbers(a, i, x, b, j, y)
            else PolishOrder.compare(a.substring(i, x), b.substring(j, y))
            if (order != 0) return order
            i = x
            j = y
        }
        return when {
            i < a.length -> 1
            j < b.length -> -1
            else -> a.compareTo(b)
        }
    }

    private fun isDigit(c: Char) =
        c in '0'..'9'

    private fun chunkEnd(text: String, start: Int): Int {
        val digits = isDigit(text[start])
        var end = start + 1
        while (end < text.length && isDigit(text[end]) == digits) end++
        return end
    }

    private fun compareNumbers(a: String, aStart: Int, aEnd: Int, b: String, bStart: Int, bEnd: Int): Int {
        var i = aStart
        var j = bStart
        while (i < aEnd - 1 && a[i] == '0') i++
        while (j < bEnd - 1 && b[j] == '0') j++
        return compareValuesBy(a.substring(i, aEnd), b.substring(j, bEnd), { it.length }, { it })
    }
}
