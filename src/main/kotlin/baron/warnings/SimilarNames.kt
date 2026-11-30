package baron.warnings

import kotlin.math.abs

object SimilarNames {
    const val MIN_SIMILAR_LENGTH = 4

    fun similarName(name: String, names: Collection<String>): String? {
        val typed = name.trim()
            .lowercase()
        if (typed.length < MIN_SIMILAR_LENGTH) return null
        val allowed = when {
            typed.length < 12 -> 1
            typed.length < 24 -> 2
            else -> 3
        }
        return names.asSequence()
            .map {
                it to it.trim()
                    .lowercase()
            }
            .filter { (_, known) -> abs(known.length - typed.length) <= allowed }
            .map { (known, lower) -> known to editDistance(typed, lower, allowed) }
            .filter { it.second <= allowed }
            .minByOrNull { it.second }?.first
    }

    fun editDistance(a: String, b: String, limit: Int): Int {
        var beforePrevious = IntArray(b.length + 1)
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            var best = i
            for (j in 1..b.length) {
                var d = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                val transposed = i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]
                if (transposed) d = minOf(d, beforePrevious[j - 2] + 1)
                current[j] = d
                best = minOf(best, d)
            }
            if (best > limit) return limit + 1
            val reused = beforePrevious
            beforePrevious = previous
            previous = current
            current = reused
        }
        return previous[b.length]
    }
}
