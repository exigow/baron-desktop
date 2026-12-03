package baron.language

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

object DayPattern {
    fun formatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale)
}
