package baron.invoice

import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.unit.dp
import baron.actions.Shortcuts.isPlainKeyDown
import baron.client.ClientRow
import baron.completion.Completion
import baron.completion.CompletionFilter.completionMatches
import baron.completion.CompletionResult
import baron.completion.InsertionContext
import baron.completion.Offered
import baron.completion.lookup.CompletionLookup
import baron.completion.lookup.CompletionLookup.LOOKUP_PADDING
import baron.completion.lookup.LookupElement
import baron.completion.lookup.LookupPosition
import baron.editor.EditingKeys.editingKey
import baron.editor.EditorLink
import baron.editor.EditorReference
import baron.editor.EditorText.typedChar
import baron.editor.EditorTextField
import baron.editor.LineEditor
import baron.editor.SelectionSteps
import baron.editor.ShownText.Companion.CELL_GAP
import baron.editor.editorTextStyle
import baron.editor.fields.FieldLabels.drawLabels
import baron.editor.fields.FieldsValue
import baron.editor.fields.LabelLines.Companion.labeledLine
import baron.editor.fields.LabelLines.Companion.labeledRow
import baron.editor.labelTextStyle
import baron.editor.tabs.EditorTabs
import baron.invoice.InvoiceCaret.columnAt
import baron.invoice.InvoiceCaret.initialCaret
import baron.invoice.InvoiceCaret.isNumeric
import baron.invoice.InvoiceCaret.rowAt
import baron.invoice.InvoiceEditing.cellAfterRow
import baron.invoice.InvoiceEditing.deleteBetweenCells
import baron.invoice.InvoiceEditing.endsRow
import baron.invoice.InvoiceEditing.nextCell
import baron.invoice.InvoiceEditing.padRow
import baron.invoice.InvoiceEditing.prefilledRow
import baron.invoice.InvoicePaste.pasted
import baron.invoice.InvoiceEditing.withFieldSeparators
import baron.invoice.InvoiceText.CLIENT_ROW
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.HEADER_LINE
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.NEW_ROW
import baron.invoice.InvoiceText.NOTES_COLUMN
import baron.invoice.InvoiceText.PAYMENT_METHOD_COLUMN
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.issueDateOf
import baron.invoice.InvoiceText.noteWords
import baron.invoice.completion.CompletionContributor
import baron.invoice.completion.CompletionContributor.CompletionContext
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.language.Strings.Companion.LocalStrings
import baron.text.CellText.cellAround
import baron.warnings.Warning
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.theme.menuStyle
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun InvoiceDetails(
    inv: InvoiceRow,
    invoices: List<InvoiceRow>,
    products: List<ServiceLine>,
    edits: InvoiceEdits,
    completions: Map<Int, List<LookupElement>>,
    tabs: EditorTabs,
    warningsOf: (Any, String) -> List<Warning>,
    defaultQuantity: Double?,
    defaultPrice: Long?,
    defaultNotes: String,
    clientReference: ClientReference,
    clientLink: (InvoiceRow, String) -> EditorReference?,
    productLink: (String) -> EditorReference?,
    invoiceLink: (InvoiceRow, String) -> EditorReference?,
    textFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val carets = tabs.carets
    val tab = rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(edits.text(inv), carets[inv.id] ?: TextRange(initialCaret(edits.text(inv)))))
    }
    LaunchedEffect(tab) { snapshotFlow { tab.value.selection }.collect { carets[inv.id] = it } }
    val undoHistory = tabs.undoHistory(inv.id)
    val readOnly = inv.frozen
    val details = remember(edits, inv, tab, undoHistory) {
        FieldsValue({ edits.text(inv) }, { edits.change(inv, it) }, tab, undoHistory, readOnly) {
            withFieldSeparators(
                edits.text(inv),
                it
            )
        }
    }
    var value by details
    LaunchedEffect(value.text) { undoHistory.track(value) }
    val warnings = remember(inv, value.text, edits.client(inv.id), warningsOf) { warningsOf(inv.id, value.text) }
    LaunchedEffect(tabs.jump) {
        val (id, range) = tabs.jump ?: return@LaunchedEffect
        if (id != inv.id) return@LaunchedEffect
        tabs.jump = null
        val length = value.text.length
        value = value.copy(selection = TextRange(range.start.coerceAtMost(length), range.end.coerceAtMost(length)))
    }
    val steps = remember(inv) { SelectionSteps() }
    val completion = remember(inv) { Completion() }
    val newRow = NEW_ROW
    val issueDate = issueDateOf(value.text, inv)
    val history =
        remember(invoices, inv, issueDate, clientReference) {
            PriceHistory.of(
                invoices,
                inv,
                issueDate,
                clientReference
            )
        }
    val productVat = remember(products) {
        products.filter { it.taxSymbol.isNotBlank() }
            .associate { serviceKey(it.name) to it.taxSymbol.trim() }
    }
    val style = editorTextStyle()
    val headerStyle = labelTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    val rows = value.text.split('\n')
        .map { it.split('\t') }
    val notesRow = rows.lastIndex
    val serviceRows = rows.drop(FIELD_LINES)
        .dropLast(1)

    fun shownLine(row: Int) =
        labeledLine(row, FIELD_LINES, notesRow - FIELD_LINES)

    fun textRow(line: Int) =
        labeledRow(line, FIELD_LINES, notesRow - FIELD_LINES)

    val fieldTitles = remember(measurer, strings, headerStyle) {
        INVOICE_LINES.map { line -> line.map { measurer.measure(it.title(strings), headerStyle, softWrap = false) } }
    }
    val fieldWidths = fieldTitles.mapIndexed { row, line ->
        line.mapIndexed { c, title ->
            maxOf(
                ceil(title.size.width / charWidth).toInt(),
                rows.getOrNull(row)
                    ?.getOrNull(c)?.length ?: 0
            )
        }
    }
    val columns = SERVICE_COLUMNS
    val titles = remember(measurer, strings, headerStyle, columns) {
        columns.map {
            measurer.measure(
                it.title(strings),
                headerStyle,
                softWrap = false
            )
        }
    }
    val notesTitle = remember(measurer, strings, headerStyle) {
        measurer.measure(InvoiceField.Notes.title(strings), headerStyle, softWrap = false)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val ctrlKeys = Modifier.onPreviewKeyEvent {
        val edited =
            editingKey(it, value, steps, ::cellAround) { v, backward -> deleteBetweenCells(v, backward, newRow) }
        if (edited != null) value = edited
        edited != null
    }
    val lineStarts = rows.runningFold(0) { start, cells -> start + cells.sumOf { it.length + 1 } }
    val rowLinks = rows.indices.mapNotNull { row ->
        val name = rows[row].first()
        val reference = when {
            row == CLIENT_ROW -> clientLink(inv, name)
            row in FIELD_LINES until notesRow -> productLink(name.trim())
            else -> null
        } ?: return@mapNotNull null
        EditorLink(TextRange(lineStarts[row], lineStarts[row] + name.length), reference)
    }
    val noteLinks = noteWords(value.text).mapNotNull { word ->
        invoiceLink(inv, value.text.substring(word))?.let {
            EditorLink(TextRange(word.first, word.last + 1), it, inlay = true)
        }
    }
    val links = rowLinks + noteLinks
    val inlays = noteLinks.map { it.range.end }
        .toSet()
    val caretCell = cellAround(value.text, value.selection.end)
    val caretColumn = columnAt(value.text, value.selection.end)
    val completedColumns = if (readOnly) emptySet() else completions.keys + PRICE_COLUMN + NOTES_COLUMN
    val typed = value.text.substring(caretCell.start, value.selection.end)
    val completing = completion.isLive(value)
    fun matches(text: String, caret: Int, explicit: Boolean): Offered {
        val cell = cellAround(text, caret)
        val typed = text.substring(cell.start, cell.end)
        val beforeCaret = text.substring(cell.start, caret)
        val cells = text.split('\n')[text.take(cell.start)
            .count { it == '\n' }].split('\t')
        val column = columnAt(text, caret)
        val context = CompletionContext(
            products,
            history,
            cells.first(),
            cells.getOrNull(UNIT_COLUMN)
                .orEmpty(),
            clientReference.resolve(inv, invoiceClientOf(text), edits.client(inv.id)),
            strings,
            issueDateOf(text, inv)
        )
        val emptyNotes =
            column == NOTES_COLUMN && defaultNotes.isNotEmpty() && typed.isBlank()
        val result =
            CompletionResult(if (emptyNotes) listOf(LookupElement(defaultNotes)) else completions[column].orEmpty())
        CompletionContributor.forColumn(column)
            ?.complete(context, result)
        val offered = result.elements.filterNot { column == SHOP_COLUMN && it.lookupString == typed.trim() }
        val query = if (completionMatches(offered, typed).isEmpty()) beforeCaret else typed
        val found = completionMatches(offered, query)
            .takeUnless { !explicit && it.singleOrNull()?.lookupString == query }
            .orEmpty()
        return Offered(cell.start, typed, query, found)
    }

    LaunchedEffect(
        completing,
        caretCell.start,
        value.text,
        completion.explicit,
        completions,
        products,
        history,
        defaultNotes
    ) {
        completion.compute(value, ::matches)
    }
    val shown = completion.shown(value)
    val offered = shown?.suggestions.orEmpty()
    val selectedSuggestion = completion.selected.coerceIn(0, (offered.size - 1).coerceAtLeast(0))
    LaunchedEffect(caretCell.start, value.selection.collapsed) { if (!completing) completion.close() }
    fun moveTo(next: TextFieldValue) {
        value = next
        val at = next.selection.start
        val offered = completedColumns - PAYMENT_METHOD_COLUMN
        if (next.selection.collapsed && columnAt(next.text, at) in offered) completion.open(at, explicit = true)
        else completion.close()
    }

    fun complete(element: LookupElement) {
        val caretCell = cellAround(value.text, value.selection.end)
        val caretColumn = columnAt(value.text, value.selection.end)
        var text = value.text.replaceRange(caretCell.start, caretCell.end, element.lookupString)
        val product = products.firstOrNull { it.name.equals(element.lookupString.trim(), ignoreCase = true) }
            ?: history.forService(element.lookupString, null)
                .firstOrNull()?.line
        if (caretColumn == 0 && rowAt(text, caretCell.start) >= FIELD_LINES && product != null) {
            val lineStart = text.lastIndexOf('\n', caretCell.start - 1) + 1
            val lineEnd = text.indexOf('\n', caretCell.start)
                .takeIf { it >= 0 } ?: text.length
            val past = history.latestByService(
                clientReference.resolve(
                    inv,
                    invoiceClientOf(text),
                    edits.client(inv.id)
                )
            )[serviceKey(product.name)]?.line
            text = text.replaceRange(
                lineStart,
                lineEnd,
                prefilledRow(text.substring(lineStart, lineEnd), product, past, defaultQuantity, defaultPrice)
            )
        }
        val insertion = InsertionContext(text, caretCell.start + element.lookupString.length)
        element.insertHandler?.handleInsert(insertion)
        val client = element.target as? ClientRow
        val completed = client?.let { PaymentTerm.applied(insertion.text, it) } ?: insertion.text
        value = TextFieldValue(completed, TextRange(insertion.caret + completed.length - insertion.text.length))
        completion.close()
        client?.let { edits.bind(inv, it) }
    }

    val completionKeys = Modifier.onPreviewKeyEvent {
        completion.onKey(
            it,
            value,
            caretColumn in completedColumns,
            ::matches,
            { changed -> value = changed },
            ::complete
        )
    }
    val density = LocalDensity.current
    val saved = if (inv.id < 0) value.text else edits.savedText(inv)
    LineEditor(value, details::rollback, saved, { layout }, ::shownLine, ::textRow, modifier) { viewport, scrollTo ->
        val widths = MutableList(maxOf(titles.size, serviceRows.maxOfOrNull { it.size } ?: 0)) { c ->
            val title = titles.getOrNull(c)
                ?.let { ceil(it.size.width / charWidth).toInt() } ?: 0
            maxOf(
                title,
                serviceRows.maxOfOrNull { it.getOrNull(c)?.length ?: 0 }
                    ?: 0) + if (c == 0) EditorLink.ICON_CHARS else 0
        }
        val viewHeight = with(density) { viewport.maxHeight.toDp() }
        val tableWidth =
            with(density) { maxOf(viewport.maxWidth.toFloat(), widths.sumOf { it + 2 } * charWidth).toDp() }
        val separator = JewelTheme.menuStyle.colors.itemColors.separator
        val grid = Modifier.drawBehind {
            val lines = layout ?: return@drawBehind
            fun titleTop(at: Int, title: TextLayoutResult) =
                lines.getLineTop(at) + (lines.getLineBottom(at) - lines.getLineTop(at) - title.size.height) / 2f
            drawLabels(fieldTitles, fieldWidths, lines, charWidth, separator)
            val notesLine = shownLine(notesRow) - 1
            if (notesLine < lines.lineCount) drawText(
                notesTitle,
                topLeft = Offset(charWidth, titleTop(notesLine, notesTitle))
            )
            if (HEADER_LINE >= lines.lineCount) return@drawBehind
            val edges = widths.runningFold(0f) { x, w -> x + (w + 2) * charWidth }
            val top = lines.getLineTop(HEADER_LINE)
            val bottom = lines.getLineBottom(shownLine(notesRow - 1).coerceIn(HEADER_LINE, lines.lineCount - 1))
            for (c in 1 until widths.size) {
                val x = floor(edges[c]) + 0.5f
                drawLine(separator, Offset(x, top), Offset(x, bottom), 1f)
            }
            titles.forEachIndexed { c, title ->
                val x = edges[c] + charWidth + if (isNumeric(c)) widths[c] * charWidth - title.size.width else 0f
                drawText(title, topLeft = Offset(x, titleTop(HEADER_LINE, title)))
            }
        }
        val transformation = AlignedCells(
            fieldWidths,
            widths,
            inlays,
            defaultQuantity,
            defaultPrice,
            productVat,
            JewelTheme.globalColors.text.info
        )
        val closeCompletion = Modifier.onFocusChanged { if (!it.hasFocus) completion.close() }
        val rowKeys = Modifier.onPreviewKeyEvent {
            if (!isPlainKeyDown(it)) {
                return@onPreviewKeyEvent false
            }
            val text = value.text
            val selection = value.selection
            fun select(range: TextRange) {
                value = value.copy(selection = range)
            }

            fun advance() {
                val cell = cellAround(text, selection.max)
                val next = nextCell(text, cell) ?: return
                if (!readOnly || next.text == text) moveTo(next)
                else if (cell.end < text.length) select(cellAround(text, cell.end + 1))
            }
            when (it.key) {
                Key.Tab -> if (it.isShiftPressed) {
                    val cell = cellAround(text, selection.min)
                    if (cell.start > 0) select(cellAround(text, cell.start - 1))
                } else advance()

                Key.DirectionRight -> {
                    if (it.isShiftPressed || !selection.collapsed || readOnly) return@onPreviewKeyEvent false
                    value = cellAfterRow(text, selection.end) ?: return@onPreviewKeyEvent false
                }

                Key.Backspace, Key.Delete -> {
                    if (!selection.collapsed || readOnly) return@onPreviewKeyEvent false
                    value =
                        deleteBetweenCells(value, backward = it.key == Key.Backspace, newRow)
                            ?: return@onPreviewKeyEvent false
                }

                Key.Enter, Key.NumPadEnter -> when {
                    readOnly -> Unit
                    !endsRow(text, selection.max) -> advance()
                    else -> {
                        val lineEnd = text.indexOf('\n', selection.max)
                            .takeIf { at -> at >= 0 } ?: text.length
                        val row = "\n" + newRow
                        moveTo(TextFieldValue(text.replaceRange(lineEnd, lineEnd, row), TextRange(lineEnd + 1)))
                    }
                }

                else -> return@onPreviewKeyEvent false
            }
            true
        }
        EditorTextField(
            value,
            { changed ->
                val units = completions[UNIT_COLUMN].orEmpty()
                    .map { it.lookupString }
                val pasted = pasted(value, changed, units)
                if (pasted != null) {
                    completion.close()
                } else if (typedChar(value, changed) && columnAt(
                        changed.text,
                        changed.selection.end
                    ) in completedColumns
                ) {
                    completion.open(cellAround(changed.text, changed.selection.end).start, explicit = false)
                } else if (changed.text == value.text && changed.selection != value.selection) completion.close()
                value = pasted ?: changed
            },
            { layout },
            { layout = it },
            transformation,
            ::shownLine,
            ::textRow,
            modifier = grid.then(closeCompletion)
                .widthIn(min = tableWidth)
                .heightIn(min = viewHeight)
                .padding(end = with(density) { (2 * charWidth).toDp() })
                .then(completionKeys)
                .then(ctrlKeys)
                .then(rowKeys)
                .testTag("invoice.editor"),
            focusRequester = textFocus,
            history = undoHistory,
            onRestore = { details.restore(it); completion.close() },
            readOnly = readOnly,
            padRow = { text, row, x ->
                val ends = widths.runningFold(0) { sum, w -> sum + w + 2 }
                    .drop(1)
                val column = ends.count { end -> end * charWidth <= x }
                    .coerceAtMost(SERVICE_COLUMNS.size - 1)
                padRow(text, row, column).takeUnless { readOnly }
            },
            scrollTo = scrollTo,
            reveal = { caret, line ->
                val firstColumnEnd = (widths[0] + 2) * charWidth
                val lastColumnStart = widths.dropLast(1)
                    .sumOf { it + 2 } * charWidth
                Rect(
                    left = if (caret.left < firstColumnEnd) 0f else caret.left - 2 * charWidth,
                    top = if (line <= HEADER_LINE + 1) 0f else caret.top,
                    right = if (line > HEADER_LINE && line < shownLine(notesRow) && caret.left > lastColumnStart) {
                        widths.sumOf { it + 2 } * charWidth
                    } else {
                        caret.right + 2 * charWidth
                    },
                    bottom = caret.bottom
                )
            },
            links = links,
            warnings = warnings,
            onContextActions = completion::close,
            decorationBox = { text ->
                Box {
                    text()
                    val lines = layout
                    val caretRow = value.text.take(caretCell.start)
                        .count { c -> c == '\n' }
                    val row = shownLine(caretRow)
                    if (offered.isNotEmpty() && lines != null && row < lines.lineCount) {
                        val field = (lineStarts[caretRow] until caretCell.start).count { at -> value.text[at] == '\t' }
                        val chars = if (caretColumn < 0) fieldWidths.getOrNull(caretRow)
                            .orEmpty()
                            .take(field)
                            .sumOf { w -> w + CELL_GAP } + 1
                        else widths.take(caretColumn)
                            .sumOf { w -> w + 2 } + 1
                        val x = chars * charWidth - with(
                            density
                        ) { (LOOKUP_PADDING + 2.dp).toPx() }
                        val at = LookupPosition(
                            x.toInt(),
                            lines.getLineTop(row)
                                .toInt(),
                            lines.getLineBottom(row)
                                .toInt()
                        )
                        CompletionLookup(
                            offered, shown?.query.orEmpty(), selectedSuggestion, completion.list, at, style, charWidth,
                            onPick = ::complete, onDismiss = completion::close
                        )
                    }
                }
            }
        )
    }
}
