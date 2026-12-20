package baron.infakt.error

import java.time.Duration

object RetryAfter {
    private val SECONDS = Regex("""in (\d+) seconds""")
    private val MINUTES = Regex("""po (?:(\d+) minu\w+)?(?: i )?(?:(\d+) sekund\w+)?""")

    // important detail: inFakt passes the limit of KSeF on in Polish, "Spróbuj ponownie po 25 minutach i 41 sekundach"
    fun of(reason: String): Duration? {
        val seconds = SECONDS.find(reason)
            ?.let { Duration.ofSeconds(it.groupValues[1].toLong()) }
        return seconds ?: MINUTES.findAll(reason)
            .map { it.groupValues[1].toLongOrNull() to it.groupValues[2].toLongOrNull() }
            .firstOrNull { it.first != null || it.second != null }
            ?.let { (minutes, rest) -> Duration.ofMinutes(minutes ?: 0).plusSeconds(rest ?: 0) }
    }
}
