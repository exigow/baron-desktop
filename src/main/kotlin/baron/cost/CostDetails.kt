package baron.cost

import androidx.compose.foundation.ContextMenuDataProvider
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import baron.actions.Shortcuts.PRICE_STATISTICS_KEYS
import baron.actions.Shortcuts.isPlainKeyDown
import baron.actions.Shortcuts.isPriceStatistics
import baron.actions.menu.ShortcutMenuItem
import baron.cost.CostText.COST_LINES
import baron.cost.CostText.columns
import baron.cost.CostText.costText
import baron.cost.price.PriceTarget
import baron.cost.price.Purchases
import baron.editor.EditingKeys.editingKey
import baron.editor.EditorTextField
import baron.editor.LineEditor
import baron.editor.SelectionSteps
import baron.editor.editorTextStyle
import baron.editor.fields.FieldLabels.drawLabels
import baron.editor.fields.FieldsValue
import baron.editor.fields.LabelLines.Companion.labeledLine
import baron.editor.fields.LabelLines.Companion.labeledRow
import baron.editor.labelTextStyle
import baron.editor.tabs.EditorTabs
import baron.language.Strings.Companion.LocalStrings
import baron.text.CellText.cellAround
import baron.text.CellText.cellRanges
import baron.ui.BaronIcons
import kotlin.math.ceil
import kotlin.math.floor
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.theme.menuStyle

@Composable
fun CostDetails(
    cost: CostRow,
    items: CostItems,
    tabs: EditorTabs,
    focusRequester: FocusRequester,
    onShowPrices: (PriceTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val key = CostTab(cost.uuid)
    val text = costText(cost, items, strings)
    val columns = remember(items) { columns(items) }
    val tab = rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text, tabs.carets[key] ?: TextRange.Zero))
    }
    LaunchedEffect(tab) { snapshotFlow { tab.value.selection }.collect { tabs.carets[key] = it } }
    val history = tabs.undoHistory(key)
    val details = FieldsValue({ text }, {}, tab, history, readOnly = true)
    var value by details
    val steps = remember(key) { SelectionSteps() }
    val style = editorTextStyle()
    val headerStyle = labelTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    val rows = text.split('\n')
        .map { it.split('\t') }
    val fields = COST_LINES.size
    val itemRows = rows.drop(fields)
    val headerLine = 2 * fields

    fun shownLine(row: Int) =
        labeledLine(row, fields, itemRows.size)

    fun textRow(line: Int) =
        labeledRow(line, fields, itemRows.size)

    val fieldTitles = remember(measurer, strings, headerStyle) {
        COST_LINES.map { line -> line.map { measurer.measure(it.title(strings), headerStyle, softWrap = false) } }
    }
    val fieldWidths = fieldTitles.mapIndexed { row, line ->
        line.mapIndexed { c, title ->
            maxOf(ceil(title.size.width / charWidth).toInt(), rows[row].getOrNull(c)?.length ?: 0)
        }
    }
    val titles = remember(measurer, strings, headerStyle, columns) {
        columns.map { measurer.measure(it.title(strings), headerStyle, softWrap = false) }
    }
    val itemsTitle = remember(measurer, strings, headerStyle) {
        measurer.measure(strings.message("cost.field.items"), headerStyle, softWrap = false)
    }
    val widths = List(maxOf(titles.size, 1)) { c ->
        val title = titles.getOrNull(c)
            ?.let { ceil(it.size.width / charWidth).toInt() } ?: 0
        maxOf(title, itemRows.maxOfOrNull { it.getOrNull(c)?.length ?: 0 } ?: 0)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val separator = JewelTheme.menuStyle.colors.itemColors.separator
    val grid = Modifier.drawBehind {
        val lines = layout ?: return@drawBehind
        drawLabels(fieldTitles, fieldWidths, lines, charWidth, separator)
        if (headerLine >= lines.lineCount) return@drawBehind
        fun titleTop(title: TextLayoutResult) =
            lines.getLineTop(headerLine) +
                (lines.getLineBottom(headerLine) - lines.getLineTop(headerLine) - title.size.height) / 2f
        if (titles.isEmpty()) return@drawBehind drawText(itemsTitle, topLeft = Offset(charWidth, titleTop(itemsTitle)))
        val edges = widths.runningFold(0f) { x, w -> x + (w + 2) * charWidth }
        val bottom = lines.getLineBottom(shownLine(rows.lastIndex).coerceIn(headerLine, lines.lineCount - 1))
        for (c in 1 until widths.size) {
            val x = floor(edges[c]) + 0.5f
            drawLine(separator, Offset(x, lines.getLineTop(headerLine)), Offset(x, bottom), 1f)
        }
        titles.forEachIndexed { c, title ->
            val x = edges[c] + charWidth + if (columns[c].numeric) widths[c] * charWidth - title.size.width else 0f
            drawText(title, topLeft = Offset(x, titleTop(title)))
        }
    }
    val transformation = remember(fieldWidths, widths, columns) {
        CostCells(fieldWidths, widths, columns.map { it.numeric })
    }
    fun targetAt(row: Int?): PriceTarget? {
        val invoice = (items as? CostItems.Loaded)?.invoice
        return invoice?.lines?.getOrNull((row ?: -1) - fields)
            ?.let { Purchases.target(cost, invoice, it) }
    }

    var menuRow by remember { mutableStateOf<Int?>(null) }
    val rowAt by rememberUpdatedState { y: Float -> layout?.let { textRow(it.getLineForVerticalPosition(y)) } }
    val menuClicks = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type != PointerEventType.Press || !event.buttons.isSecondaryPressed) continue
                menuRow = rowAt(event.changes.first().position.y)
            }
        }
    }
    val showPrices = strings.message("statistics.show")
    fun menuItems(): List<ContextMenuItem> =
        targetAt(menuRow)?.let { target ->
            val show = { onShowPrices(target) }
            listOf(ShortcutMenuItem(BaronIcons.ShowStatistics, PRICE_STATISTICS_KEYS, showPrices, show))
        }
            .orEmpty()

    val keys = Modifier.onPreviewKeyEvent {
        if (isPriceStatistics(it)) {
            val row = value.text.take(value.selection.end)
                .count { c -> c == '\n' }
            return@onPreviewKeyEvent targetAt(row)?.let(onShowPrices) != null
        }
        editingKey(it, value, steps, ::cellAround) { _, _ -> null }?.let { moved ->
            value = moved
            return@onPreviewKeyEvent true
        }
        if (!isPlainKeyDown(it) || it.key != Key.Tab) return@onPreviewKeyEvent false
        val cells = cellRanges(value.text)
        val cell = cells.indexOfFirst { range -> value.selection.max <= range.end }
        cells.getOrNull(if (it.isShiftPressed) cell - 1 else cell + 1)
            ?.let { range -> value = value.copy(selection = range) }
        true
    }
    LineEditor(value, { value = it }, text, { layout }, ::shownLine, ::textRow, modifier) { viewport, scrollTo ->
        val density = LocalDensity.current
        val tableWidth =
            with(density) { maxOf(viewport.maxWidth.toFloat(), widths.sumOf { it + 2 } * charWidth).toDp() }
        ContextMenuDataProvider({ menuItems() }) {
            EditorTextField(
                value,
                { value = it },
                { layout },
                { layout = it },
                transformation,
                ::shownLine,
                ::textRow,
                modifier = grid.widthIn(min = tableWidth)
                    .heightIn(min = with(density) { viewport.maxHeight.toDp() })
                    .padding(end = with(density) { (2 * charWidth).toDp() })
                    .then(keys)
                    .then(menuClicks)
                    .testTag("cost.editor"),
                focusRequester = focusRequester,
                history = history,
                onRestore = details::restore,
                scrollTo = scrollTo,
                reveal = { caret, _ ->
                    val margin = 2 * charWidth
                    Rect(caret.left - margin, caret.top - caret.height, caret.right + margin, caret.bottom)
                },
                readOnly = true
            )
        }
    }
}
