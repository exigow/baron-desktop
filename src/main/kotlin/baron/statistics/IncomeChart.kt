package baron.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.language.Strings.Companion.LocalStrings
import baron.statistics.ChartFrame.Companion.OUTLINE
import baron.statistics.ChartFrame.Companion.crisp
import baron.statistics.ChartFrame.Companion.crispWidth
import baron.statistics.IncomeChart.BAR_SHARE
import baron.statistics.IncomeChart.GROSZE_SCALE
import baron.statistics.IncomeChart.WIDEST_BAR
import org.jetbrains.jewel.foundation.theme.JewelTheme
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.min

object IncomeChart {
    const val GROSZE_SCALE = 2
    const val BAR_SHARE = 0.7f
    val WIDEST_BAR = 48.dp
}

@Composable
fun IncomeChart(
    series: IncomeSeries,
    sources: (Set<Long>) -> List<ChartSource>,
    modifier: Modifier = Modifier
) {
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
    val contrast = JewelTheme.globalColors.text.normal
    MonthChart(months.map { it.month }, months to strings, axis, modifier) { frame, marked ->
        val slot = frame.slot
        val width = min(min(slot * BAR_SHARE, slot - 2.dp.toPx()), WIDEST_BAR.toPx()).coerceAtLeast(1f)
        val segmentGap = 2.dp.toPx()
        val marks = mutableListOf<ChartMark>()
        months.forEachIndexed { i, month ->
            val parts = month.parts
            val gained = parts.indices.filter { parts[it] > 0 }
            val lost = parts.indices.filter { parts[it] < 0 }
            val bars = HashMap<Int, Rect>()
            for ((order, outer) in listOf(gained.reversed() to gained.firstOrNull(), lost to lost.lastOrNull())) {
                var sum = 0L
                for (group in order) {
                    val start = frame.y(sum.toDouble())
                    sum += parts[group]
                    val full = frame.y(sum.toDouble())
                    val end = when {
                        group == outer || abs(full - start) <= 2 * segmentGap -> full
                        full < start -> full + segmentGap
                        else -> full - segmentGap
                    }
                    val bar = Rect(Offset(frame.x(i) - width / 2, min(end, start)), Size(width, abs(end - start)))
                    bars[group] = crisp(bar)
                }
            }
            for (group in (gained + lost).sorted()) {
                val bar = bars.getValue(group)
                val color = SeriesColors.of(group, dark)
                val amount = BigDecimal.valueOf(parts[group], GROSZE_SCALE)
                val level = if (parts[group] > 0) bar.top else bar.bottom
                marks += ChartMark.of(bar, amount, color, i, level) {
                    sources(month.invoices.getOrNull(group).orEmpty())
                }
                if (i !in frame.visible) continue
                drawRect(color, bar.topLeft, bar.size)
                val border = crispWidth(OUTLINE.toPx())
                val around = bar.inflate(border / 2)
                if (marked == i) drawRect(contrast, around.topLeft, around.size, style = Stroke(border))
            }
        }
        marks
    }
}
