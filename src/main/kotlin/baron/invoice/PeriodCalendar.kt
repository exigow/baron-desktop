package baron.invoice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import baron.invoice.PeriodCalendar.ARROW
import baron.invoice.PeriodCalendar.WEEKDAYS
import baron.invoice.PeriodCalendar.WEEKS
import baron.invoice.PeriodCalendar.dayAt
import baron.invoice.PeriodCalendar.dayIn
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import org.jetbrains.jewel.foundation.Stroke
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.InputFieldState
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.focusOutline
import org.jetbrains.jewel.ui.theme.textFieldStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object PeriodCalendar {
    const val WEEKS = 6
    const val WEEKDAYS = 7
    val ARROW = 20.dp

    fun dayIn(month: YearMonth, week: Int, weekday: Int) =
        (week * WEEKDAYS + weekday - month.atDay(1).dayOfWeek.value + 2).takeIf { it in 1..month.lengthOfMonth() }
            ?.let(month::atDay)

    fun dayAt(month: YearMonth, grid: Rect, at: Offset): LocalDate? {
        if (at !in grid) return null
        val week = ((at.y - grid.top) * WEEKS / grid.height).toInt()
            .coerceIn(0, WEEKS - 1)
        val weekday = ((at.x - grid.left) * WEEKDAYS / grid.width).toInt()
            .coerceIn(0, WEEKDAYS - 1)
        return dayIn(month, week, weekday)
    }
}

@Composable
fun PeriodCalendar(
    month: YearMonth,
    period: ClosedRange<LocalDate>,
    onShow: (YearMonth) -> Unit,
    onDrag: (from: LocalDate, to: LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val months = listOf(month, month.plusMonths(1))
    val shown by rememberUpdatedState(months)
    val dragged by rememberUpdatedState(onDrag)
    val grids = remember { mutableStateMapOf<Int, Rect>() }
    var placed by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val style = JewelTheme.textFieldStyle
    val focus = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val state = InputFieldState.of(enabled = true, focused = focused, hovered = hovered)
    val background by style.colors.backgroundFor(state)
    val border by style.colors.borderFor(state)
    val content by style.colors.contentFor(state)
    val shape = RoundedCornerShape(style.metrics.cornerSize)
    fun dayAt(at: Offset): LocalDate? {
        val inRoot = placed?.takeIf { it.isAttached }
            ?.localToRoot(at) ?: return null
        return shown.indices.firstNotNullOfOrNull { i -> grids[i]?.let { dayAt(shown[i], it, inRoot) } }
    }
    Row(
        modifier.fillMaxWidth()
            .hoverable(interaction)
            .background(background, shape)
            .focusOutline(state, shape, Stroke.Alignment.Center)
            .border(style.metrics.borderWidth, border, shape)
            .focusRequester(focus)
            .focusable(interactionSource = interaction)
            .padding(style.metrics.contentPadding)
            .onGloballyPositioned { placed = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    focus.requestFocus()
                    val start = dayAt(down.position) ?: return@awaitEachGesture
                    dragged(start, start)
                    drag(down.id) { change ->
                        dayAt(change.position)?.let { dragged(start, it) }
                        change.consume()
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        months.forEachIndexed { i, shownMonth ->
            PeriodCalendarMonth(
                shownMonth,
                period,
                content,
                style.metrics.minSize.height,
                { grids[i] = it },
                onPrevious = { onShow(month.minusMonths(1)) }.takeIf { i == 0 },
                onNext = { onShow(month.plusMonths(1)) }.takeIf { i == months.lastIndex },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PeriodCalendarMonth(
    month: YearMonth,
    period: ClosedRange<LocalDate>,
    content: Color,
    headerHeight: Dp,
    onPlaceGrid: (Rect) -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val selection = LocalTextSelectionColors.current.backgroundColor
    val today = remember { LocalDate.now() }
    val marker = JewelTheme.globalColors.text.error
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth()
                .height(headerHeight), verticalAlignment = Alignment.CenterVertically
        ) {
            if (onPrevious == null) Spacer(Modifier.width(headerHeight))
            else Box(
                Modifier.size(headerHeight)
                    .clickable(onClick = onPrevious)
                    .testTag("calendar.previous"),
                contentAlignment = Alignment.Center
            ) {
                Icon(BaronIcons.Previous, null, Modifier.size(ARROW))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(strings.dates.monthTitle(month), color = content)
            }
            if (onNext == null) Spacer(Modifier.width(headerHeight))
            else Box(
                Modifier.size(headerHeight)
                    .clickable(onClick = onNext)
                    .testTag("calendar.next"),
                contentAlignment = Alignment.Center
            ) {
                Icon(BaronIcons.Next, null, Modifier.size(ARROW))
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .height(headerHeight), verticalAlignment = Alignment.CenterVertically
        ) {
            DayOfWeek.entries.forEach {
                Text(
                    strings.dates.weekdayName(it), Modifier.weight(1f), color = JewelTheme.globalColors.text.info,
                    textAlign = TextAlign.Center, overflow = TextOverflow.Visible, softWrap = false, maxLines = 1
                )
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .onGloballyPositioned { onPlaceGrid(it.boundsInRoot()) }) {
            repeat(WEEKS) { week ->
                Row(
                    Modifier.fillMaxWidth()
                        .aspectRatio(WEEKDAYS.toFloat())
                ) {
                    repeat(WEEKDAYS) { weekday ->
                        val day = dayIn(month, week, weekday)
                        if (day == null) {
                            Spacer(
                                Modifier.weight(1f)
                                    .fillMaxHeight()
                            )
                        } else {
                            Box(
                                Modifier.weight(1f)
                                    .fillMaxHeight()
                                    .background(if (day in period) selection else Color.Transparent)
                                    .testTag("calendar.day.$day"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.dayOfMonth.toString(),
                                    color = if (day == today) marker else content,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
