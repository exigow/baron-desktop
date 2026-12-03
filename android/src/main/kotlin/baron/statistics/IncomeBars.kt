package baron.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.language.Strings.Companion.LocalStrings
import java.time.Month
import kotlin.math.abs

object IncomeBars {
    val AXIS = 64.dp
    val SLOT = 36.dp
    val LABELS = 36.dp
    const val INTERVALS = 5
    const val BAR_FILL = 0.7f
}

@Composable
fun IncomeBars(series: IncomeSeries, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelSmall.copy(color = colors.onSurfaceVariant)
    val months = series.months
    val scale = remember(months) { IncomeScale(months.map { it.net }, IncomeBars.INTERVALS) }
    Row(modifier) {
        Canvas(
            Modifier.width(IncomeBars.AXIS)
                .fillMaxHeight()
        ) {
            val plot = size.height - IncomeBars.LABELS.toPx()
            for (tick in scale.ticks) {
                val label = measurer.measure(strings.number(tick / GROSZE_PER_ZLOTY), style)
                val y = plot * (1 - scale.fraction(tick)) - label.size.height / 2f
                drawText(label, topLeft = Offset(size.width - label.size.width - 8.dp.toPx(), y.coerceAtLeast(0f)))
            }
        }
        Box(
            Modifier.weight(1f)
                .horizontalScroll(rememberScrollState(Int.MAX_VALUE))
        ) {
            Canvas(
                Modifier.width(IncomeBars.SLOT * months.size)
                    .fillMaxHeight()
            ) {
                val plot = size.height - IncomeBars.LABELS.toPx()
                val slot = IncomeBars.SLOT.toPx()
                val zero = plot * (1 - scale.fraction(0))
                for (tick in scale.ticks) {
                    val y = plot * (1 - scale.fraction(tick))
                    drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y))
                }
                months.forEachIndexed { index, income ->
                    val x = index * slot
                    val y = plot * (1 - scale.fraction(income.net))
                    val bar = slot * IncomeBars.BAR_FILL
                    drawRect(
                        colors.primary,
                        Offset(x + (slot - bar) / 2, minOf(y, zero)),
                        Size(bar, abs(zero - y))
                    )
                    val month = measurer.measure(strings.dates.monthShort(income.month.month), style)
                    drawText(month, topLeft = Offset(x + (slot - month.size.width) / 2, plot + 4.dp.toPx()))
                    if (income.month.month == Month.JANUARY || index == 0) {
                        val year = measurer.measure(income.month.year.toString(), style)
                        drawText(year, topLeft = Offset(x + 2.dp.toPx(), plot + 4.dp.toPx() + month.size.height))
                    }
                }
            }
        }
    }
}
