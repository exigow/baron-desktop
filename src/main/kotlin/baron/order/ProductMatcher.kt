package baron.order

import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.util.PolishOrder
import baron.warnings.SimilarNames.editDistance
import java.text.Normalizer
import kotlin.math.abs

class ProductMatcher(
    names: Collection<String>
) {
    private val candidates = names.filter { it.isNotBlank() }
        .distinctBy(::serviceKey)
        .map { Candidate(it.trim(), words(it)) }

    fun match(typed: String, bought: (String) -> Int): String? {
        val query = words(typed)
        if (query.isEmpty()) return null
        return candidates.mapNotNull { candidate ->
            if (candidate.words.size < query.size) return@mapNotNull null
            similarity(query, candidate.words)?.let { Scored(candidate.name, it, candidate.words.size - query.size) }
        }
            .minWithOrNull(
                compareByDescending<Scored> { it.similarity }.thenBy { it.extraWords > 0 }
                    .thenByDescending { bought(it.name) }
                    .thenBy { it.extraWords }
                    .thenBy(PolishOrder) { it.name }
            )?.name
    }

    private class Candidate(
        val name: String,
        val words: List<String>
    )

    private class Scored(
        val name: String,
        val similarity: Double,
        val extraWords: Int
    )

    private fun similarity(query: List<String>, words: List<String>): Double? {
        val free = words.toMutableList()
        val matched = query.map { typed ->
            val best = free.map { it to similarity(typed, it) }
                .maxByOrNull { it.second }
            best?.also { free.remove(it.first) }?.second ?: 0.0
        }
        return matched.takeIf { found -> found.all { it >= MIN_WORD_SIMILARITY } }
            ?.average()
    }

    private fun similarity(typed: String, word: String): Double {
        val longest = maxOf(typed.length, word.length)
        return when {
            typed == word -> 1.0
            (typed + word).any { it.isDigit() } -> 0.0
            minOf(typed.length, word.length) >= MIN_STEM_LENGTH && (typed.startsWith(word) || word.startsWith(typed)) ->
                MIN_WORD_SIMILARITY
            abs(typed.length - word.length) > longest * (1 - MIN_WORD_SIMILARITY) -> 0.0
            else -> 1.0 - editDistance(typed, word, longest / 2).toDouble() / longest
        }
    }

    private fun words(text: String): List<String> =
        Normalizer.normalize(
            text.lowercase()
                .replace('ł', 'l'),
            Normalizer.Form.NFD
        )
            .replace(DIACRITICS, "")
            .split(SEPARATORS)
            .filter { it.isNotEmpty() }

    companion object {
        private const val MIN_WORD_SIMILARITY = 0.75
        private const val MIN_STEM_LENGTH = 4
        private val DIACRITICS = Regex("\\p{Mn}+")
        private val SEPARATORS = Regex("[^\\p{L}\\p{Nd}]+")
    }
}
