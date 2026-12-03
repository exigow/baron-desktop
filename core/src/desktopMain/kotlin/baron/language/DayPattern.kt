package baron.language

import java.time.format.DateTimeFormatter
import java.util.Locale

object DayPattern {
    fun formatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofLocalizedPattern("MMMd")
            .withLocale(locale)
}
