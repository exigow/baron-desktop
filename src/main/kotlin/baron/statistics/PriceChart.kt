package baron.statistics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baron.cost.price.PricePoint
import baron.statistics.PriceChart.HALF_DAY
import baron.statistics.PriceChart.WIDEST_MONTH
import org.jetbrains.jewel.foundation.theme.JewelTheme
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object PriceChart {
    const val HALF_DAY = 0.5f
    val WIDEST_MONTH = 720.dp
}

@Composable
fun PriceChart(points: List<PricePoint>, until: YearMonth, modifier: Modifier = Modifier) {
    val color = SeriesColors.of(0, JewelTheme.isDark)
    val first = remember(points) { YearMonth.from(points.first().date) }
    val months = remember(points, until) {
        val last = maxOf(YearMonth.from(points.last().date), until)
        generateSequence(first) { it.plusMonths(1) }
            .takeWhile { it <= last }
            .toList()
    }
    val axis = { intervals: Int ->
        val scale = PriceScale(points.map { it.price.toDouble() }, intervals)
        ChartAxis(scale.ticks.map { "%.2f".format(it) }, scale.ticks.map(scale::fraction), null, scale::fraction)
    }
    MonthChart(months, points, axis, modifier, Dp.Infinity, WIDEST_MONTH) { frame ->
        val places = points.map { point ->
            val month = ChronoUnit.MONTHS.between(first, YearMonth.from(point.date)).toInt()
            val part = (point.date.dayOfMonth - HALF_DAY) / point.date.lengthOfMonth()
            Offset(frame.x(month, part), frame.y(point.price.toDouble()))
        }
        places.forEach { drawCircle(color, 4.dp.toPx(), it) }
    }
}
