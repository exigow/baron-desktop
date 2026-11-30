package baron.editor.fields

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import baron.actions.Shortcuts.isPlainKeyDown
import baron.editor.EditingKeys.editingKey
import baron.editor.EditingKeys.skipSeparator
import baron.editor.EditingKeys.withSeparators
import baron.editor.EditorTextField
import baron.editor.LineEditor
import baron.editor.SelectionSteps
import baron.editor.editorTextStyle
import baron.editor.fields.FieldLabels.drawLabels
import baron.editor.fields.LabelLines.Companion.labeledLine
import baron.editor.fields.LabelLines.Companion.labeledRow
import baron.editor.labelTextStyle
import baron.editor.tabs.EditorTabs
import baron.text.CellText.cellAround
import baron.text.CellText.cellRanges
import baron.text.CellText.cellSeparators
import baron.text.NoteLines.editsNote
import baron.text.NoteLines.noteRange
import baron.warnings.Warning
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.theme.menuStyle
import kotlin.math.ceil

@Composable
fun FieldsEditor(
    key: Any,
    fields: List<List<String>>,
    text: () -> String,
    saved: String,
    onChange: (String) -> Unit,
    warningsOf: (Any, String) -> List<Warning>,
    tabs: EditorTabs,
    focusRequester: FocusRequester,
    tag: String,
    modifier: Modifier = Modifier,
    noteTitle: String? = null,
    hasNote: Boolean = noteTitle != null
) {
    val tab = rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text(), tabs.carets[key] ?: TextRange.Zero))
    }
    LaunchedEffect(tab) { snapshotFlow { tab.value.selection }.collect { tabs.carets[key] = it } }
    val history = tabs.undoHistory(key)
    val restorable = FieldsValue(text, onChange, tab, history)
    var value by restorable
    LaunchedEffect(value.text) { history.track(value) }
    val warnings = remember(key, value.text, warningsOf) { warningsOf(key, value.text) }
    LaunchedEffect(tabs.jump) {
        val (id, range) = tabs.jump ?: return@LaunchedEffect
        if (id != key) return@LaunchedEffect
        tabs.jump = null
        val length = value.text.length
        value = value.copy(selection = TextRange(range.start.coerceAtMost(length), range.end.coerceAtMost(length)))
    }
    val style = editorTextStyle()
    val headerStyle = labelTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    val titles = remember(measurer, fields, headerStyle) {
        fields.map { line -> line.map { measurer.measure(it, headerStyle, softWrap = false) } }
    }
    val noteHeader = remember(measurer, noteTitle, headerStyle) {
        noteTitle?.let { measurer.measure(it, headerStyle, softWrap = false) }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val rows = value.text.split('\n')
        .map { it.split('\t') }
    val notes = if (!hasNote) 0 else rows.size - fields.size
    val widths = titles.mapIndexed { row, line ->
        line.mapIndexed { c, title ->
            maxOf(
                ceil(title.size.width / charWidth).toInt(),
                rows.getOrNull(row)
                    ?.getOrNull(c)?.length ?: 0
            )
        }
    }
    val header = noteTitle != null
    val transformation = remember(widths, header) { LabelLines(widths, header) }
    fun note() =
        if (hasNote) noteRange(value.text, fields.size) else null

    fun shownLine(row: Int) =
        labeledLine(row, fields.size, notes, header)

    fun textRow(line: Int) =
        labeledRow(line, fields.size, notes, header)

    val steps = remember(key) { SelectionSteps() }
    fun intact(text: String): Boolean {
        val lines = text.split('\n')
        val counted = if (!hasNote) lines.size == fields.size else lines.size > fields.size
        if (!counted || fields.indices.any { lines[it].count { c -> c == '\t' } != fields[it].size - 1 }) return false
        val note = noteRange(text, fields.size)
        return '\t' !in text.substring(note.start, note.end)
    }

    fun structural(before: String): (Int) -> Boolean {
        val fieldsEnd = before.split('\n')
            .take(fields.size)
            .sumOf { it.length + 1 }
        return { at -> at < fieldsEnd }
    }

    fun change(edited: TextFieldValue) {
        val repaired = withSeparators(value.text, edited, structural(value.text), ::intact)
        if (repaired.text != edited.text) {
            value = repaired
            return
        }
        val inFields = cellSeparators(edited.text) == cellSeparators(value.text) &&
            edited.text.split('\n')
                .drop(fields.size) == value.text.split('\n')
            .drop(fields.size)
        val inNote = note()?.let { editsNote(value.text, edited.text, it) } == true
        if (inFields || inNote) value = edited
    }

    val separator = JewelTheme.menuStyle.colors.itemColors.separator
    val keys = Modifier.onPreviewKeyEvent {
        val note = note()
        fun cellAt(text: String, at: Int) =
            note?.takeIf { at in it.start..it.end } ?: cellAround(text, at)
        editingKey(it, value, steps, ::cellAt, ::skipSeparator)?.let { edited ->
            change(edited)
            return@onPreviewKeyEvent true
        }
        if (!isPlainKeyDown(it)) {
            return@onPreviewKeyEvent false
        }
        val inNote = note != null && value.selection.min >= note.start && value.selection.max <= note.end
        val cells = cellRanges(value.text).let { cells ->
            if (note == null) cells
            else (cells.filterNot { c -> c.start >= note.start && c.end <= note.end } + note).sortedBy { c -> c.start }
        }
        val cell = cells.indexOfFirst { range -> value.selection.max <= range.end }
        when (it.key) {
            Key.Tab -> {
                val to = if (it.isShiftPressed) cell - 1 else cell + 1
                if (to in cells.indices) value = value.copy(selection = cells[to])
            }

            Key.Enter, Key.NumPadEnter -> {
                if (inNote) return@onPreviewKeyEvent false
                if (cell + 1 < cells.size) value = value.copy(selection = TextRange(cells[cell + 1].end))
            }

            Key.Backspace, Key.Delete -> {
                if (!value.selection.collapsed) return@onPreviewKeyEvent false
                val backward = it.key == Key.Backspace
                val at = value.selection.end
                fun inside(range: TextRange?) =
                    range != null &&
                        if (backward) at in range.start + 1..range.end else at in range.start until range.end
                if (inside(note)) return@onPreviewKeyEvent false
                change(skipSeparator(value, backward) ?: return@onPreviewKeyEvent false)
            }

            else -> return@onPreviewKeyEvent false
        }
        true
    }
    LineEditor(value, { value = it }, saved, { layout }, ::shownLine, ::textRow, modifier) { viewport, scrollTo ->
        val density = LocalDensity.current
        EditorTextField(
            value,
            ::change,
            { layout },
            { layout = it },
            transformation,
            ::shownLine,
            ::textRow,
            modifier = Modifier.drawBehind {
                val lines = layout ?: return@drawBehind
                drawLabels(titles, widths, lines, charWidth, separator)
                fun drawHeader(header: TextLayoutResult, line: Int) {
                    if (line >= lines.lineCount) return
                    val top = lines.getLineTop(line) +
                        (lines.getLineBottom(line) - lines.getLineTop(line) - header.size.height) / 2f
                    drawText(header, topLeft = Offset(charWidth, top))
                }
                noteHeader?.let { drawHeader(it, 2 * fields.size) }
            }
                .widthIn(min = with(density) { viewport.maxWidth.toDp() })
                .heightIn(min = with(density) { viewport.maxHeight.toDp() })
                .padding(end = with(density) { (2 * charWidth).toDp() })
                .then(keys)
                .testTag(tag),
            focusRequester = focusRequester,
            history = history,
            onRestore = restorable::restore,
            scrollTo = scrollTo,
            reveal = { caret, _ ->
                Rect(caret.left - 2 * charWidth, caret.top - caret.height, caret.right + 2 * charWidth, caret.bottom)
            },
            warnings = warnings
        )
    }
}
