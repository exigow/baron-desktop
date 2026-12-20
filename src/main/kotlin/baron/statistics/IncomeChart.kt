package baron.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.language.Strings.Companion.LocalStrings
import org.jetbrains.jewel.foundation.theme.JewelTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun IncomeChart(series: IncomeSeries, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val months = series.months
    val dark = JewelTheme.isDark
    val axis = { intervals: Int ->
        val scale = IncomeScale(months.flatMap { listOf(it.gained, it.lost) }, intervals)
        ChartAxis(
            scale.ticks.map { strings.number(it / GROSZE_PER_ZLOTY) },
            scale.ticks.map(scale::fraction),
            scale.fraction(0)
        ) { scale.fraction(it.toLong()) }
    }
    MonthChart(months.map { it.month }, months to strings, axis, modifier) { frame ->
        val slot = frame.slot
        val barWidth = min(min(slot * 0.7f, slot - 2.dp.toPx()), max(32.dp.toPx(), slot * 0.45f)).coerceAtLeast(1f)
        val segmentGap = 2.dp.toPx()
        frame.visible.forEach { i ->
            val month = months[i]
            val x = frame.x(i) - barWidth / 2
            val outerUp = month.parts.indexOfLast { it > 0 }
            val outerDown = month.parts.indexOfLast { it < 0 }
            var up = 0L
            var down = 0L
            month.parts.forEachIndexed { group, part ->
                if (part == 0L) return@forEachIndexed
                val start = frame.y((if (part > 0) up else down).toDouble())
                if (part > 0) up += part else down += part
                val full = frame.y((if (part > 0) up else down).toDouble())
                val outer = group == if (part > 0) outerUp else outerDown
                val end = when {
                    outer || abs(full - start) <= 2 * segmentGap -> full
                    part > 0 -> full + segmentGap
                    else -> full - segmentGap
                }
                drawRect(
                    SeriesColors.of(group, dark),
                    Offset(x, min(end, start)),
                    Size(barWidth, abs(end - start))
                )
            }
        }
    }
}
