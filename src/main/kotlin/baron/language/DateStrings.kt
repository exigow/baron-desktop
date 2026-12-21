package baron.language

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.time.Duration

class DateStrings(
    private val strings: Strings,
    private val locale: Locale
) {
    fun monthName(iso: String) =
        runCatching { YearMonth.parse(iso).month.getDisplayName(TextStyle.FULL_STANDALONE, locale) }.getOrDefault(iso)

    fun monthShort(month: Month) =
        month.getDisplayName(TextStyle.SHORT_STANDALONE, locale)

    fun monthTitle(month: YearMonth) =
        month.format(DateTimeFormatter.ofPattern("LLLL uuuu", locale))

    fun weekdayName(day: DayOfWeek) =
        day.getDisplayName(TextStyle.SHORT_STANDALONE, locale)

    fun dayName(iso: String) =
        runCatching {
            LocalDate.parse(iso)
                .format(
                    DateTimeFormatter.ofLocalizedPattern("MMMd")
                        .withLocale(locale)
                )
        }
            .getOrDefault(iso)

    fun day(date: LocalDate): String =
        date.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(locale)
        )

    fun elapsed(iso: String, today: LocalDate) =
        runCatching {
            val date = LocalDate.parse(iso)
            val days = ChronoUnit.DAYS.between(date, today)
                .toInt()
            val months = ChronoUnit.MONTHS.between(date, today)
                .toInt()
            val years = ChronoUnit.YEARS.between(date, today)
                .toInt()
            when {
                days < 1 -> strings.message("time.today")
                months < 1 -> strings.counted(
                    days,
                    "time.ago.days.one",
                    "time.ago.days.many",
                    few = "time.ago.days.few"
                )
                years < 1 -> strings.counted(
                    months,
                    "time.ago.months.one",
                    "time.ago.months.many",
                    few = "time.ago.months.few"
                )

                else -> strings.counted(years, "time.ago.years.one", "time.ago.years.many", few = "time.ago.years.few")
            }
        }.getOrDefault(iso)

    fun daysAgo(iso: String, today: LocalDate) =
        runCatching {
            val days = ChronoUnit.DAYS.between(LocalDate.parse(iso), today)
                .toInt()
            if (days < 1) strings.message("time.today")
            else strings.counted(days, "time.days.one", "time.days.many", few = "time.days.few")
        }.getOrDefault(iso)

    fun frozenInvoice(sentOn: LocalDate?): String {
        val time = sentOn?.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(locale)
        )
            ?: return strings.message("invoice.frozen.undated")
        return strings.message("invoice.frozen.dated", "time" to time)
    }

    fun syncedAgo(elapsed: Duration) =
        strings.message("sync.done", "elapsed" to ago(elapsed))

    private fun ago(elapsed: Duration): String {
        val minutes = elapsed.inWholeMinutes.toInt()
        val hours = elapsed.inWholeHours.toInt()
        val days = elapsed.inWholeDays.toInt()
        return when {
            minutes < 1 -> strings.message("time.ago.moment")
            hours < 1 -> strings.counted(
                minutes,
                "time.ago.minutes.one",
                "time.ago.minutes.many",
                few = "time.ago.minutes.few"
            )
            days < 1 -> strings.counted(hours, "time.ago.hours.one", "time.ago.hours.many", few = "time.ago.hours.few")
            else -> strings.counted(
                days,
                "time.ago.days.one",
                "time.ago.days.many",
                few = "time.ago.days.few"
            )
        }
    }
}
