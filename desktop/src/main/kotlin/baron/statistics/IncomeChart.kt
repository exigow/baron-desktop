package baron.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.language.Strings.Companion.LocalStrings
import baron.statistics.ChartViewport.Companion.ZOOM_STEP
import baron.statistics.IncomeScale.Companion.intervals
import baron.statistics.IncomeScale.Companion.monthLabelStep
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.HorizontalScrollbar
import org.jetbrains.jewel.ui.theme.menuStyle
import java.time.Month
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun IncomeChart(series: IncomeSeries, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val measurer = rememberTextMeasurer()
    val months = series.months
    val axisStyle = JewelTheme.defaultTextStyle.copy(fontSize = 11.sp, color = JewelTheme.globalColors.text.info)
    val grid = JewelTheme.menuStyle.colors.itemColors.separator
    val dark = JewelTheme.isDark
    val density = LocalDensity.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    val intervals = intervals(area.height.toFloat(), with(density) { 44.dp.toPx() })
    val scale = remember(months, intervals) {
        IncomeScale(months.flatMap { listOf(it.gained, it.lost) }, intervals)
    }
    val tickLabels = remember(scale, measurer, axisStyle, strings) {
        scale.ticks.map { measurer.measure(strings.number(it / GROSZE_PER_ZLOTY), axisStyle) }
    }
    val monthLabels = remember(measurer, axisStyle, strings) {
        Month.entries.associateWith { measurer.measure(strings.dates.monthShort(it), axisStyle) }
    }
    val yearLabels = remember(months, measurer, axisStyle) {
        months.map { it.month.year }
            .distinct()
            .associateWith { measurer.measure(it.toString(), axisStyle) }
    }
    val gap = with(density) { 6.dp.toPx() }
    val fit = with(density) { 72.dp.toPx() }
    val widest = with(density) { 120.dp.toPx() }
    val left = tickLabels.maxOf { it.size.width } + gap
    var zoomed by remember(months) { mutableStateOf<Float?>(null) }
    var scrolled by remember(months) { mutableFloatStateOf(0f) }
    fun viewport(width: Float) =
        ChartViewport(months.size, (width - left).coerceAtLeast(1f), fit, widest, zoomed, scrolled)
    val pan = rememberScrollableState { delta ->
        val before = viewport(area.width.toFloat()).scroll
        scrolled = viewport(area.width.toFloat()).pan(-delta).scroll
        before - scrolled
    }
    val scrollbar = remember(months) { ChartScrollbarAdapter({ viewport(area.width.toFloat()) }) { scrolled = it } }
    Box(modifier) {
        Canvas(
            Modifier.fillMaxSize()
                .padding(8.dp)
                .onSizeChanged { area = it }
                .onPointerEvent(PointerEventType.Scroll) {
                    val change = it.changes.firstOrNull() ?: return@onPointerEvent
                    val next = viewport(size.width.toFloat())
                        .zoom(ZOOM_STEP.pow(-change.scrollDelta.y), change.position.x - left)
                    zoomed = next.zoomed
                    scrolled = next.scroll
                    change.consume()
                }
                .pointerInput(months, left, fit, widest) {
                    detectDragGestures { _, dragged ->
                        scrolled = viewport(size.width.toFloat()).pan(-dragged.x).scroll
                    }
                }
        ) {
            val lineHeight = tickLabels.first().size.height
            val top = lineHeight / 2f
            val bottom = size.height - 2 * lineHeight - gap
            if (bottom <= top || size.width <= left) return@Canvas
            val view = viewport(size.width)
            val slot = view.slot
            val origin = left - view.scroll
            val barWidth = min(min(slot * 0.7f, slot - 2.dp.toPx()), max(32.dp.toPx(), slot * 0.45f)).coerceAtLeast(1f)

            fun y(value: Long) =
                bottom - scale.fraction(value) * (bottom - top)

            val zero = y(0)
            scale.ticks.forEachIndexed { i, tick ->
                val label = tickLabels[i]
                drawLine(grid, Offset(left, y(tick)), Offset(size.width, y(tick)))
                drawText(label, topLeft = Offset(left - gap - label.size.width, y(tick) - lineHeight / 2f))
            }
            val segmentGap = 2.dp.toPx()
            clipRect(left = left) {
                view.visible.forEach { i ->
                    val month = months[i]
                    val x = origin + slot * i + (slot - barWidth) / 2
                    val outerUp = month.parts.indexOfLast { it > 0 }
                    val outerDown = month.parts.indexOfLast { it < 0 }
                    var up = 0L
                    var down = 0L
                    month.parts.forEachIndexed { group, part ->
                        if (part == 0L) return@forEachIndexed
                        val start = y(if (part > 0) up else down)
                        if (part > 0) up += part else down += part
                        val full = y(if (part > 0) up else down)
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
            drawLine(grid, Offset(left, zero), Offset(size.width, zero))
            val every = monthLabelStep(slot, monthLabels.values.maxOf { it.size.width } + gap)
            val first = view.visible.first
            val nextJanuary = (first + 1..months.lastIndex).firstOrNull { months[it].month.month == Month.JANUARY }
            var free = 0f
            clipRect(left = left) {
                view.visible.forEach { i ->
                    val month = months[i]
                    val center = origin + slot * i + slot / 2
                    val name = monthLabels.getValue(month.month.month)
                    if (every != null && (month.month.monthValue - 1) % every == 0) {
                        drawText(name, topLeft = Offset(center - name.size.width / 2f, bottom + gap / 2))
                    }
                    val year = yearLabels.getValue(month.month.year)
                    val x = if (i == first) max(center - year.size.width / 2f, left) else center - year.size.width / 2f
                    val starts = when {
                        month.month.month == Month.JANUARY -> true
                        i != first -> false
                        nextJanuary == null -> true
                        else -> {
                            val january = origin + slot * nextJanuary + slot / 2 - year.size.width / 2f
                            january >= x + year.size.width + gap
                        }
                    }
                    if (!starts || x < free) return@forEach
                    drawText(year, topLeft = Offset(x, bottom + gap / 2 + lineHeight))
                    free = x + year.size.width + gap
                }
            }
        }
        if (viewport(area.width.toFloat()).zoomed != null) {
            HorizontalScrollbar(
                pan,
                Modifier.align(Alignment.BottomStart)
                    .padding(start = 8.dp + with(density) { left.toDp() }, end = 8.dp, bottom = 1.dp)
                    .fillMaxWidth(),
                keepVisible = true,
                adapter = scrollbar
            )
        }
    }
}
