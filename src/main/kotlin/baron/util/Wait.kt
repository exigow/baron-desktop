package baron.util

import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

object Wait {
    val TICK = 20.seconds
    private const val HOUR = 60L

    fun text(until: Instant?, now: Instant): String? {
        val left = until?.let { Duration.between(now, it) }
            ?.takeIf { it.isPositive } ?: return null
        val minutes = (left.seconds + HOUR - 1) / HOUR
        return if (minutes < HOUR) "$minutes min" else "${minutes / HOUR} h ${minutes % HOUR} min"
    }
}
