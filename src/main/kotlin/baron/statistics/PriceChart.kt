package baron.statistics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import baron.cost.price.PricePoint
import baron.cost.price.PriceSummary
import baron.language.Strings.Companion.LocalStrings
import baron.statistics.ChartFrame.Companion.OUTLINE
import baron.statistics.ChartFrame.Companion.crisp
import baron.statistics.ChartFrame.Companion.crispWidth
import baron.statistics.ChartViewport.Companion.WIDEST_DAILY_MONTH
import org.jetbrains.jewel.foundation.theme.JewelTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun PriceChart(
    series: List<PriceSummary>,
    until: YearMonth,
    sources: (PricePoint) -> List<ChartSource>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val contrast = JewelTheme.globalColors.text.normal
    val dark = JewelTheme.isDark
    val points = remember(series) {
        series.flatMapIndexed { index, prices -> prices.points.map { index to it } }
            .sortedBy { it.second.day }
    }
    val first = remember(points) { YearMonth.from(points.first().second.day) }
    val months = remember(points, until) {
        val last = maxOf(YearMonth.from(points.last().second.day), until)
        generateSequence(first) { it.plusMonths(1) }
            .takeWhile { it <= last }
            .toList()
    }
    val axis = { intervals: Int ->
        val scale = PriceScale(points.map { it.second.price.toDouble() }, intervals)
        ChartAxis(scale.labels, scale.ticks.map(scale::fraction), null, scale::fraction)
    }
    val day = { place: Any -> (place as? LocalDate)?.let(strings.dates::day) }
    MonthChart(months, points, axis, modifier, WIDEST_DAILY_MONTH, monthLines = true, day) { frame, marked ->
        val radius = 5.dp.toPx()
        val border = crispWidth(OUTLINE.toPx())
        val places = points.map { (_, point) ->
            val month = ChronoUnit.MONTHS.between(first, YearMonth.from(point.day))
                .toInt()
            val x = frame.x(month, day = point.day.dayOfMonth, days = point.day.lengthOfMonth())
            Offset(x, frame.y(point.price.toDouble()))
        }
        points.indexOfFirst { it.second.day == marked }
            .let(places::getOrNull)
            ?.let { crisp(it.x) }
            ?.let { drawLine(contrast, Offset(it, frame.top), Offset(it, frame.bottom), border) }
        points.indices.groupBy { points[it].first }
            .forEach { (index, own) ->
                val line = SeriesMark.color(index, dark)
                own.zipWithNext()
                    .forEach { (from, to) -> drawLine(line, places[from], places[to], radius / 2) }
            }
        points.mapIndexed { i, (index, point) ->
            val color = SeriesMark.color(index, dark)
            val mark = SeriesMark.of(index)
            mark.draw(this, color, radius, places[i])
            if (marked == point.day) mark.draw(this, contrast, radius + border / 2, places[i], Stroke(border))
            val area = Rect(places[i], 2 * radius)
            ChartMark.of(area, point.price, color, point.day, shape = mark) { sources(point) }
        }
    }
}
