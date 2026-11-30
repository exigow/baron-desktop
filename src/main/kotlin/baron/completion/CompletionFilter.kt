package baron.completion

import baron.completion.SpanSearch.approximate
import baron.completion.SpanSearch.free
import baron.completion.SpanSearch.occurrences
import baron.completion.SpanSearch.pieces
import baron.completion.SpanSearch.preferred
import baron.completion.lookup.LookupElement
import org.jetbrains.jewel.foundation.search.SpeedSearchMatcher
import java.text.Normalizer

object CompletionFilter {
    private val DIACRITICS = Regex("\\p{Mn}+")
    private val WORD_BOUNDARY = Regex("\\s+|(?<=\\p{L})(?=\\p{Nd})|(?<=\\p{Nd})(?=\\p{L})")

    fun matchedChars(text: String, typed: String, typos: Boolean = false) =
        match(text, typed, typos)?.chars

    fun searchMatcher(typed: String) =
        SpeedSearchMatcher { text ->
            val chars =
                matchedChars(text.orEmpty(), typed) ?: return@SpeedSearchMatcher SpeedSearchMatcher.MatchResult.NoMatch
            val ranges = chars.fold(emptyList<IntRange>()) { ranges, at ->
                val last = ranges.lastOrNull()
                if (last != null && last.last + 1 == at) ranges.dropLast(1) + listOf(last.first..at)
                else ranges + listOf(at..at)
            }
            SpeedSearchMatcher.MatchResult.Match(ranges)
        }

    fun completionMatches(suggestions: List<LookupElement>, typed: String): List<LookupElement> {
        val first = words(typed).firstOrNull()
            .orEmpty()

        fun ranked(typos: Boolean) =
            suggestions.mapNotNull { s -> match(s.lookupString, typed, typos)?.let { s to it.typos } }
                .sortedWith(
                    compareBy<Pair<LookupElement, Int>> { it.second }.thenByDescending { it.first.priority }
                        .thenBy { !fold(it.first.lookupString).startsWith(first) }
                )
                .map { it.first }
        return ranked(typos = false).ifEmpty { ranked(typos = true) }
    }

    private class Match(
        val chars: List<Int>,
        val typos: Int
    )

    private fun folded(c: Char) =
        when (val lower = c.lowercaseChar()) {
            'ł' -> 'l'
            else -> Normalizer.normalize(lower.toString(), Normalizer.Form.NFD)
                .replace(DIACRITICS, "")
                .singleOrNull()
                ?: lower
        }

    private fun fold(text: String) =
        text.filter { it.isLetterOrDigit() }
            .map(::folded)
            .joinToString("")

    private fun words(typed: String) =
        typed.split(WORD_BOUNDARY)
            .map(::fold)
            .filter { it.isNotEmpty() }

    private fun wordStarts(text: String, positions: List<Int>): Set<Int> =
        positions.indices
            .filter { it == 0 || (positions[it - 1] until positions[it]).any { at -> text[at].isWhitespace() } }
            .toSet()

    private fun takenChars(text: String, positions: List<Int>, taken: BooleanArray): List<Int> =
        positions.indices.filter { taken[it] }
            .flatMap { i ->
                val gap =
                    if (i + 1 < taken.size && taken[i + 1]) positions[i] + 1 until positions[i + 1] else IntRange.EMPTY
                listOf(positions[i]) + gap.filterNot { gap.any { at -> text[at].isWhitespace() } }
            }

    private fun match(text: String, typed: String, typos: Boolean): Match? {
        val positions = text.indices.filter { text[it].isLetterOrDigit() }
        val squashed = positions.map { folded(text[it]) }
            .joinToString("")
        val wordStarts = wordStarts(text, positions)
        val taken = BooleanArray(squashed.length)
        var from = 0
        var total = 0
        for (word in words(typed)) {
            val spans = preferred(free(occurrences(squashed, word), taken), from)
                ?: pieces(squashed, word, wordStarts, taken, from)
                ?: pieces(squashed, word, wordStarts, taken, 0)
                ?: (if (typos) preferred(approximate(squashed, word, taken), from) else null)
                ?: return null
            spans.forEach { span -> taken.fill(true, span.start, span.end) }
            from = spans.last().end
            total += spans.sumOf { it.typos }
        }
        return Match(takenChars(text, positions, taken), total)
    }
}
