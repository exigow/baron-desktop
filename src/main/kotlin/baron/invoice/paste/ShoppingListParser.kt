package baron.invoice.paste

object ShoppingListParser {
    private const val TIMES = "x"
    private val NUMBER = Regex("^$TIMES?(\\d+(?:[.,]\\d+)?)(?:(\\p{L}+)\\.?)?\$")
    private val WORD = Regex("^\\p{L}+\\.?\$")
    private val BLANKS = Regex("[\\p{Z}\\p{C}]+")
    private val EDGES = charArrayOf(' ', '-', '–', '*', '•', ':', ',', ';')

    fun parse(text: String, isUnit: (String) -> Boolean): List<ShoppingLine> =
        text.lines()
            .map {
                BLANKS.replace(it, " ")
                    .trim(*EDGES)
            }
            .filter { it.isNotEmpty() }
            .map { line ->
                val words = line.split(' ')
                trailing(words, isUnit) ?: leading(words, isUnit) ?: ShoppingLine(line, null, "")
            }

    private fun trailing(words: List<String>, isUnit: (String) -> Boolean): ShoppingLine? {
        val last = words.last()
        val glued = NUMBER.matchEntire(last)
        val spaced = words.getOrNull(words.size - 2)
            ?.takeIf { glued == null && WORD.matches(last) }
            ?.let(NUMBER::matchEntire)
            ?.takeIf { it.groupValues[2].isEmpty() }
        val number = glued ?: spaced
        val unit = if (spaced == null) glued?.groupValues?.get(2).orEmpty() else last
        val name = words.dropLast(if (spaced == null) 1 else 2)
            .dropLastWhile { it == TIMES }
            .joinToString(" ")
            .trimEnd(*EDGES)
        return number?.takeIf { name.isNotEmpty() && (unit.isEmpty() || isUnit(unit)) }
            ?.let { ordered(name, it.groupValues[1], unit) }
    }

    private fun leading(words: List<String>, isUnit: (String) -> Boolean): ShoppingLine? {
        val number = NUMBER.matchEntire(words.first())
        val glued = number?.groupValues?.get(2).orEmpty()
        val spaced = words.getOrNull(1)
            ?.takeIf { glued.isEmpty() && words.size > 2 && WORD.matches(it) && isUnit(it) }
            .orEmpty()
        val unknown = glued.takeUnless { it.isEmpty() || isUnit(it) }
        val name = (listOfNotNull(unknown) + words.drop(if (spaced.isEmpty()) 1 else 2).dropWhile { it == TIMES })
            .joinToString(" ")
            .trimStart(*EDGES)
        return number?.takeIf { name.isNotEmpty() }
            ?.let { ordered(name, it.groupValues[1], if (unknown == null) glued + spaced else "") }
    }

    private fun ordered(name: String, quantity: String, unit: String): ShoppingLine =
        ShoppingLine(
            name,
            quantity.replace(',', '.')
                .toDoubleOrNull(),
            if (ShoppingUnits.isTimes(unit)) "" else unit.trimEnd('.')
        )
}
