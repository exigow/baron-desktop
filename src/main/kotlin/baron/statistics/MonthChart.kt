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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberCursorPositionProvider
import baron.actions.menu.SubmenuTitle
import baron.language.Strings.Companion.LocalStrings
import baron.statistics.ChartFrame.Companion.crisp
import baron.statistics.ChartViewport.Companion.WIDEST_MONTH
import baron.statistics.ChartViewport.Companion.ZOOM_STEP
import baron.statistics.IncomeScale.Companion.intervals
import baron.statistics.IncomeScale.Companion.monthLabelStep
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.HorizontalScrollbar
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.menuStyle
import org.jetbrains.jewel.ui.theme.tooltipStyle
import org.jetbrains.jewel.ui.typography
import java.time.Month
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MonthChart(
    months: List<YearMonth>,
    key: Any,
    axis: (intervals: Int) -> ChartAxis,
    modifier: Modifier = Modifier,
    widestMonth: Dp = WIDEST_MONTH,
    monthLines: Boolean = false,
    placeLabel: (place: Any) -> String? = { null },
    content: DrawScope.(frame: ChartFrame, marked: Any?) -> List<ChartMark>
) {
    val strings = LocalStrings.current
    val measurer = rememberTextMeasurer()
    val axisStyle = JewelTheme.defaultTextStyle.copy(color = JewelTheme.globalColors.text.info)
    val grid = JewelTheme.menuStyle.colors.itemColors.separator
    val density = LocalDensity.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    val intervals = intervals(area.height.toFloat(), with(density) { 44.dp.toPx() })
    val currentAxis by rememberUpdatedState(axis)
    val scale = remember(key, intervals) { currentAxis(intervals) }
    val tickLabels = remember(scale, measurer, axisStyle) { scale.labels.map { measurer.measure(it, axisStyle) } }
    val monthLabels = remember(months, measurer, axisStyle, strings) {
        months.associateWith { measurer.measure("${strings.dates.monthShort(it.month)} ${it.year}", axisStyle) }
    }
    val gap = with(density) { 6.dp.toPx() }
    val widest = with(density) { widestMonth.toPx() }
    val left = tickLabels.maxOf { it.size.width } + gap
    var zoomed by remember(months) { mutableStateOf<Float?>(null) }
    var scrolled by remember(months) { mutableFloatStateOf(0f) }
    fun viewport(width: Float) =
        ChartViewport(months.size, (width - left).coerceAtLeast(1f), widest, zoomed, scrolled)
    val reach = with(density) { 24.dp.toPx() }
    // important detail: half a month to each side, so the mark never drops between two neighbouring months
    fun within() =
        max(reach, viewport(area.width.toFloat()).slot / 2)

    val pan = rememberScrollableState { delta ->
        val before = viewport(area.width.toFloat()).scroll
        scrolled = viewport(area.width.toFloat()).pan(-delta).scroll
        before - scrolled
    }
    val marks = remember { ChartMarks() }
    var marked by remember(key) { mutableStateOf<Int?>(null) }
    var menu by remember(key) { mutableStateOf<Int?>(null) }
    val tooltip = JewelTheme.tooltipStyle
    val tooltipStyle = JewelTheme.typography.h3TextStyle.copy(tooltip.colors.content, fontWeight = FontWeight.Normal)
    val keys = Modifier.onKeyEvent {
        if (it.type != KeyEventType.KeyDown) return@onKeyEvent false
        when (it.key) {
            Key.DirectionLeft, Key.DirectionRight -> {
                marked = marks.next(marked, forward = it.key == Key.DirectionRight)
                val at = marked?.let { index -> marks.drawn[index].area.center.x }
                if (at != null && at !in left..area.width.toFloat()) {
                    val edge = if (at < left) left else area.width.toFloat()
                    scrolled = viewport(area.width.toFloat()).pan(at - edge + if (at < left) -reach else reach).scroll
                }
                marked != null
            }

            Key.Enter, Key.NumPadEnter -> (marked != null).also { menu = marked }
            Key.Escape -> (marked != null).also { marked = null }
            else -> false
        }
    }
    val scrollbar = remember(months) { ChartScrollbarAdapter({ viewport(area.width.toFloat()) }) { scrolled = it } }
    Box(keys.then(modifier)) {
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
                .pointerInput(months, left, widest) {
                    detectDragGestures { _, dragged ->
                        scrolled = viewport(size.width.toFloat()).pan(-dragged.x).scroll
                    }
                }
                .onPointerEvent(PointerEventType.Move) {
                    if (menu == null) marked = marks.at(it.changes.first().position, within())
                }
                .onPointerEvent(PointerEventType.Exit) { if (menu == null) marked = null }
                .onPointerEvent(PointerEventType.Press) {
                    if (!it.buttons.isSecondaryPressed) return@onPointerEvent
                    marked = marks.at(it.changes.first().position, within())
                    menu = marked
                }
        ) {
            val lineHeight = tickLabels.first().size.height
            val top = lineHeight / 2f
            val bottom = size.height - lineHeight - gap
            if (bottom <= top || size.width <= left) return@Canvas
            val view = viewport(size.width)
            val slot = view.slot
            val origin = left - view.scroll
            val frame = ChartFrame(origin, slot, top, bottom, view.visible, scale)
            scale.fractions.forEachIndexed { i, fraction ->
                val label = tickLabels[i]
                val y = frame.y(fraction)
                drawLine(grid, Offset(left, crisp(y)), Offset(size.width, crisp(y)))
                drawText(label, topLeft = Offset(left - gap - label.size.width, y - lineHeight / 2f))
            }
            clipRect(left = left) {
                view.visible.filter { it > 0 && (monthLines || months[it].month == Month.JANUARY) }
                    .map { crisp(frame.x(it, 0f)) }
                    .forEach { drawLine(grid, Offset(it, top), Offset(it, bottom)) }
            }
            scale.baseline?.let { crisp(frame.y(it)) }
                ?.let { drawLine(grid, Offset(left, it), Offset(size.width, it)) }
            val place = marked?.let(marks.drawn::getOrNull)?.place
            clipRect(left = left) { marks.drawn = content(frame, place) }
            val every = monthLabelStep(slot, monthLabels.values.maxOf { it.size.width } + gap)
            clipRect(left = left) {
                view.visible.forEach { i ->
                    val month = months[i]
                    if (every == null || (month.monthValue - 1) % every != 0) return@forEach
                    val name = monthLabels.getValue(month)
                    drawText(name, topLeft = Offset(frame.x(i) - name.size.width / 2f, bottom + gap / 2))
                }
            }
            val mark = marked?.let(marks.drawn::getOrNull) ?: return@Canvas
            val corner = CornerRadius(4.dp.toPx())
            // important detail: the exact place of the mark, over the month names and never past either end,
            // important detail: as large as the values it dates, so it grows up from the bottom edge
            placeLabel(mark.place)?.takeIf { mark.area.center.x in left..size.width }
                ?.let { measurer.measure(it, tooltipStyle) }
                ?.let { label ->
                    val box = Size(label.size.width + 2 * gap, label.size.height + gap - 1)
                    val start = mark.area.center.x - box.width / 2
                    val from = Offset(max(left, min(start, size.width - box.width)), size.height - box.height)
                    val at = crisp(Rect(from, box))
                    drawRoundRect(tooltip.colors.background, at.topLeft, at.size, corner)
                    drawRoundRect(tooltip.colors.border, at.topLeft, at.size, corner, style = Stroke(1.dp.toPx()))
                    drawText(label, topLeft = Offset(at.left + gap, at.top + (at.height - label.size.height) / 2))
                }
            val rows = marks.drawn.filter { it.place == mark.place }
                .sortedBy { it.level }
            val inset = 8.dp.toPx()
            val swatch = 12.dp.toPx()
            val labels = rows.map { measurer.measure(it.text, tooltipStyle) }
            val height = labels.first().size.height + inset
            val between = 2.dp.toPx()
            // important detail: each value sits at its own height, pushed apart where they would overlap
            val tops = rows.runningFold(Float.NEGATIVE_INFINITY) { above, row ->
                max(row.level - height / 2, above + height + between)
            }
                .drop(1)
            val lift = max(0f, tops.last() + height - bottom)
            val boxes = labels.map { Size(swatch + it.size.width + 3 * inset, height) }
            // important detail: all of them go to one side, the right unless the widest would not fit there
            val onRight = mark.area.right + gap + boxes.maxOf { it.width } <= size.width
            rows.forEachIndexed { i, row ->
                val box = boxes[i]
                val at = Offset(
                    if (onRight) row.area.right + gap else max(0f, row.area.left - gap - box.width),
                    max(0f, tops[i] - lift)
                )
                drawRoundRect(tooltip.colors.background, at, box, corner)
                drawRoundRect(tooltip.colors.border, at, box, corner, style = Stroke(1.dp.toPx()))
                val sample = Rect(Offset(at.x + inset, at.y + (height - swatch) / 2), Size(swatch, swatch))
                if (row.shape == null) drawRoundRect(row.color, sample.topLeft, sample.size, CornerRadius(2.dp.toPx()))
                else row.shape.drawInside(this, row.color, sample)
                drawText(labels[i], topLeft = Offset(at.x + 2 * inset + swatch, at.y + inset / 2))
            }
        }
        menu?.let(marks.drawn::getOrNull)
            ?.let { mark ->
                PopupMenu(
                    onDismissRequest = { menu = null; true },
                    popupPositionProvider = rememberCursorPositionProvider()
                ) {
                    submenu(submenu = {
                        mark.sources().forEach { source ->
                            selectableItem(false, onClick = { menu = null; source.open() }) { Text(source.title) }
                        }
                    }) { SubmenuTitle(strings.message("chart.usages.open")) }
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
