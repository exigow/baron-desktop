package baron.completion

object SpanSearch {
    private const val MIN_PIECE_LENGTH = 2
    private const val CHARS_PER_TYPO = 4
    private const val MAX_TYPOS = 2

    class Span(
        val start: Int,
        val end: Int,
        val typos: Int
    )

    fun occurrences(text: String, word: String) =
        generateSequence(
            text.indexOf(word)
                .takeIf { it >= 0 }) {
            text.indexOf(word, it + 1)
                .takeIf { i -> i >= 0 }
        }
            .map { Span(it, it + word.length, 0) }

    fun pieces(
        text: String,
        word: String,
        wordStarts: Set<Int>,
        taken: BooleanArray,
        from: Int,
        at: Int = 0
    ): List<Span>? {
        if (at == word.length) return emptyList()
        return (word.length downTo at + MIN_PIECE_LENGTH).asSequence()
            .flatMap { end ->
                occurrences(text, word.substring(at, end))
                    .filter { span ->
                        span.start >= from && (at == 0 || span.start in wordStarts) &&
                            (span.start until span.end).none { taken[it] }
                    }
                    .map { span -> span to end }
            }
            .firstNotNullOfOrNull { (span, end) ->
                pieces(text, word, wordStarts, taken, span.end, end)?.let { rest -> listOf(span) + rest }
            }
    }

    fun free(spans: Sequence<Span>, taken: BooleanArray): List<Span> =
        spans.filter { span -> (span.start until span.end).none { taken[it] } }
            .toList()

    fun preferred(spans: List<Span>, from: Int): List<Span>? =
        (spans.firstOrNull { it.start >= from } ?: spans.firstOrNull())?.let { listOf(it) }

    fun approximate(text: String, word: String, taken: BooleanArray): List<Span> =
        free(approximateOccurrences(text, word, allowedTypos(word)).asSequence(), taken)
            .let { spans -> spans.filter { it.typos == spans.minOfOrNull { s -> s.typos } } }
            .groupBy { it.start }.values.map { spans -> spans.maxBy { it.end } }

    private fun allowedTypos(word: String) =
        if (word.all { it.isLetter() }) (word.length / CHARS_PER_TYPO).coerceAtMost(MAX_TYPOS) else 0

    private fun approximateOccurrences(text: String, word: String, limit: Int): List<Span> {
        val m = word.length
        var before = IntArray(m + 1) { it }
        var beforeStart = IntArray(m + 1)
        var cost = IntArray(m + 1) { it }
        var start = IntArray(m + 1)
        val found = mutableListOf<Span>()
        for (j in 1..text.length) {
            val next = IntArray(m + 1)
            val nextStart = IntArray(m + 1).also { it[0] = j }
            for (i in 1..m) {
                next[i] = cost[i - 1] + if (word[i - 1] == text[j - 1]) 0 else 1
                nextStart[i] = start[i - 1]
                val transposed = i > 1 && j > 1 && word[i - 1] == text[j - 2] && word[i - 2] == text[j - 1]
                if (transposed && before[i - 2] + 1 < next[i]) {
                    next[i] = before[i - 2] + 1
                    nextStart[i] = beforeStart[i - 2]
                }
                if (next[i - 1] + 1 < next[i]) {
                    next[i] = next[i - 1] + 1
                    nextStart[i] = nextStart[i - 1]
                }
                if (cost[i] + 1 < next[i]) {
                    next[i] = cost[i] + 1
                    nextStart[i] = start[i]
                }
            }
            if (next[m] <= limit && nextStart[m] < j) found += Span(nextStart[m], j, next[m])
            before = cost
            beforeStart = start
            cost = next
            start = nextStart
        }
        return found
    }
}
