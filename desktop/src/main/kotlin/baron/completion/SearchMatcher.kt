package baron.completion

import baron.completion.CompletionFilter.matchedChars
import org.jetbrains.jewel.foundation.search.SpeedSearchMatcher

object SearchMatcher {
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
}
