package baron.statistics

import baron.language.Strings
import baron.util.Wait
import java.time.Instant

object PriceFacts {
    private const val HOURLY = 64

    // important detail: KSeF hands out 64 invoices an hour
    fun partial(loaded: Int, pending: Int, resumesAt: Instant?, now: Instant, strings: Strings): String {
        val based = strings.message(
            "statistics.prices.partial",
            "loaded" to loaded, "all" to loaded + pending, "hours" to (pending + HOURLY - 1) / HOURLY
        )
        val next = Wait.text(resumesAt, now)
            ?.let { strings.message("statistics.prices.partial.next", "wait" to it) }
        return listOfNotNull(based, next).joinToString(" ")
    }
}
