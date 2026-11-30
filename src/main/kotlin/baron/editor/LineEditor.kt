package baron.editor

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberCursorPositionProvider
import baron.editor.EditorText.lineHunks
import baron.editor.EditorText.rollbackHunk
import baron.editor.LineEditor.GUTTER_WIDTH
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.HorizontalScrollbar
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.VerticalScrollbar
import org.jetbrains.jewel.ui.theme.colorPalette
import org.jetbrains.jewel.ui.theme.menuStyle
import org.jetbrains.jewel.ui.typography
import androidx.compose.foundation.gestures.Orientation as GestureOrientation

object LineEditor {
    val GUTTER_WIDTH = 64.dp
}

@Composable
fun editorBackground(): Color =
    JewelTheme.colorPalette.gray.let { if (JewelTheme.isDark) it.first() else it.last() }

@Composable
fun editorTextStyle() =
    JewelTheme.editorTextStyle.copy(
        color = JewelTheme.globalColors.text.normal,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    )

@Composable
fun labelTextStyle() =
    JewelTheme.typography.small.copy(color = JewelTheme.globalColors.text.info)

@Composable
fun LineEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    saved: String,
    layout: () -> TextLayoutResult?,
    shownLine: (Int) -> Int,
    textRow: (Int) -> Int?,
    modifier: Modifier = Modifier,
    content: @Composable (viewport: Constraints, scrollTo: (Rect) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val style = editorTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    val rows = value.text.count { it == '\n' } + 1
    val caretRow = value.text.take(value.selection.end)
        .count { it == '\n' }
    val hunks = remember(saved, value.text) { lineHunks(saved, value.text) }
    val changed = hunks.flatMap { it.new }
        .toSet()
    val vertical = rememberScrollState()
    val horizontal = rememberScrollState()
    fun scrollTo(area: Rect) {
        fun delta(state: ScrollState, start: Float, end: Float) =
            when {
                start < state.value -> start - state.value
                end > state.value + state.viewportSize -> minOf(start, end - state.viewportSize) - state.value
                else -> 0f
            }
        vertical.dispatchRawDelta(delta(vertical, area.top, area.bottom))
        horizontal.dispatchRawDelta(delta(horizontal, area.left, area.right))
    }

    val density = LocalDensity.current
    val numbersWidth = (maxOf(2, rows.toString().length) + 2) * charWidth
    val gutterWidth = maxOf(with(density) { GUTTER_WIDTH.toPx() }, numbersWidth + with(density) { 16.dp.toPx() })
    var markerMenu by remember { mutableStateOf<LineHunk?>(null) }
    val layoutNow by rememberUpdatedState(layout)
    val markerClick = Modifier.pointerInput(hunks) {
        awaitPointerEventScope {
            while (true) {
                val press = awaitPointerEvent()
                val at = press.changes.first().position
                val y = at.y + vertical.value
                val onMarker = press.type == PointerEventType.Press && press.buttons.isPrimaryPressed &&
                    at.x >= size.width - 1.dp.toPx() - 8.dp.toPx()
                val lines = layoutNow()?.takeIf { onMarker && y >= 0 && y <= it.size.height }
                val row = lines?.let { textRow(it.getLineForVerticalPosition(y)) } ?: continue
                hunks.firstOrNull { row in it.new }?.let { markerMenu = it }
            }
        }
    }
    val colors = JewelTheme.globalColors
    val caretRowColor = colors.panelBackground
    val separator = JewelTheme.menuStyle.colors.itemColors.separator
    val gutter = Modifier.width(with(density) { gutterWidth.toDp() })
        .fillMaxHeight()
        .clipToBounds()
        .scrollable(vertical, GestureOrientation.Vertical, reverseDirection = true)
        .then(markerClick)
        .background(editorBackground())
        .drawBehind {
            val lines = layout() ?: return@drawBehind
            val caretLine = shownLine(caretRow)
            if (caretLine < lines.lineCount) {
                val top = -vertical.value + lines.getLineTop(caretLine)
                drawRect(
                    caretRowColor,
                    Offset(0f, top),
                    Size(size.width, lines.getLineBottom(caretLine) - lines.getLineTop(caretLine))
                )
            }
            val marker = 8.dp.roundToPx()
                .toFloat()
            for (line in changed.map(shownLine)) {
                if (line >= lines.lineCount) continue
                val top = -vertical.value + lines.getLineTop(line)
                drawRect(
                    colors.outlines.focused,
                    Offset(size.width - 1.dp.roundToPx() - marker, top),
                    Size(marker, lines.getLineBottom(line) - lines.getLineTop(line))
                )
            }
            var numbered = 0
            for (row in 0 until rows) {
                val line = shownLine(row)
                if (textRow(line) != row) continue
                numbered++
                if (line < lines.lineCount) {
                    val color = if (row == caretRow) colors.text.normal else colors.text.disabled
                    val number = measurer.measure("$numbered", style.copy(color = color))
                    val top = -vertical.value + lines.getLineTop(line)
                    drawText(number, topLeft = Offset(numbersWidth - charWidth - number.size.width, top))
                }
            }
            val line = 1.dp.roundToPx()
                .toFloat()
            val x = size.width - line / 2
            drawLine(separator, Offset(x, 0f), Offset(x, size.height), line)
        }
    Box(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            Box(gutter) {
                markerMenu?.let { hunk ->
                    key(hunk) {
                        PopupMenu(
                            onDismissRequest = { markerMenu = null; true },
                            popupPositionProvider = rememberCursorPositionProvider()
                        ) {
                            selectableItem(false, BaronIcons.Rollback, onClick = {
                                markerMenu = null
                                val text = rollbackHunk(saved, value.text, hunk)
                                onValueChange(
                                    TextFieldValue(
                                        text,
                                        TextRange(value.selection.start.coerceAtMost(text.length))
                                    )
                                )
                            }) { Text(strings.message("rollback.lines")) }
                        }
                    }
                }
            }
            BoxWithConstraints(
                Modifier.weight(1f)
                    .fillMaxHeight()
            ) {
                val viewport = constraints
                Box(
                    Modifier.fillMaxSize()
                        .verticalScroll(vertical)
                        .horizontalScroll(horizontal)
                ) {
                    content(
                        viewport,
                        ::scrollTo
                    )
                }
            }
        }
        VerticalScrollbar(
            vertical,
            Modifier.align(Alignment.TopEnd)
                .fillMaxHeight()
        )
        HorizontalScrollbar(
            horizontal,
            Modifier.align(Alignment.BottomStart)
                .padding(start = with(density) { gutterWidth.toDp() })
                .fillMaxWidth()
        )
    }
}
