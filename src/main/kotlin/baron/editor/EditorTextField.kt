package baron.editor

import androidx.compose.foundation.ContextMenuDataProvider
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import baron.actions.Shortcuts.CONTEXT_ACTIONS_KEYS
import baron.actions.Shortcuts.GO_TO_REFERENCE_KEYS
import baron.actions.Shortcuts.isContextActions
import baron.actions.Shortcuts.isFindUsages
import baron.actions.Shortcuts.isGoToReference
import baron.actions.Shortcuts.isPlainKeyDown
import baron.actions.menu.ShortcutMenuItem
import baron.completion.lookup.CompletionLookup
import baron.completion.lookup.LookupElement
import baron.completion.lookup.LookupPosition
import baron.editor.EditorText.ADDITIONAL_LINES
import baron.editor.EditorText.CARET_BLINK_MILLIS
import baron.editor.EditorText.TOOLTIP_DELAY_MILLIS
import baron.editor.EditorText.drawWave
import baron.editor.undo.UndoHistory
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import baron.warnings.QuickFix
import baron.warnings.Severity
import baron.warnings.Warning
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.ContextMenuDivider
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.theme.linkStyle
import org.jetbrains.jewel.ui.theme.popupContainerStyle
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun EditorTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    layout: () -> TextLayoutResult?,
    onTextLayout: (TextLayoutResult) -> Unit,
    transformation: VisualTransformation,
    shownLine: (Int) -> Int,
    textRow: (Int) -> Int?,
    focusRequester: FocusRequester,
    history: UndoHistory,
    onRestore: (TextFieldValue) -> Unit,
    reveal: (caret: Rect, line: Int) -> Rect,
    scrollTo: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    padRow: (text: String, row: Int, x: Float) -> String? = { _, _, _ -> null },
    links: List<EditorLink> = emptyList(),
    warnings: List<Warning> = emptyList(),
    onContextActions: () -> Unit = {},
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() }
) {
    var focused by remember { mutableStateOf(false) }
    var caretOn by remember { mutableStateOf(true) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused, windowFocused, value.selection, value.text) {
        caretOn = true
        while (focused && windowFocused) {
            delay(CARET_BLINK_MILLIS)
            caretOn = !caretOn
        }
    }
    val caretRow = value.text.take(value.selection.end)
        .count { it == '\n' }
    val shown = remember(transformation, value.text) { transformation.filter(AnnotatedString(value.text)) }
    val ctrl = LocalWindowInfo.current.keyboardModifiers.isCtrlPressed
    var hover by remember { mutableStateOf<Offset?>(null) }
    val shownNow by rememberUpdatedState(shown)
    val layoutNow by rememberUpdatedState(layout)
    val revealNow by rememberUpdatedState(reveal)
    val scrollToNow by rememberUpdatedState(scrollTo)
    val linksNow by rememberUpdatedState(links)
    val iconSize = with(LocalDensity.current) { EditorLink.ICON_SIZE.toPx() }
    val strings = LocalStrings.current
    val style = editorTextStyle()
    val measurer = rememberTextMeasurer()
    val glyph = remember(measurer, style) { measurer.measure("0", style) }
    val charWidth = glyph.getHorizontalPosition(1, usePrimaryDirection = true)
    val additionalLines = with(LocalDensity.current) { (ADDITIONAL_LINES * glyph.size.height).toDp() }

    fun linkAt(at: Int) =
        linksNow.firstOrNull { at in it.range.start..it.range.end }

    fun linkSpan(lines: TextLayoutResult, range: TextRange): Rect {
        val shown = shownNow
        val from = shown.offsetMapping.originalToTransformed(range.start)
        val line = lines.getLineForOffset(from)
        return Rect(
            lines.getHorizontalPosition(from, usePrimaryDirection = true),
            lines.getLineTop(line),
            lines.getHorizontalPosition(
                shown.offsetMapping.originalToTransformed(range.end),
                usePrimaryDirection = true
            ),
            lines.getLineBottom(line)
        )
    }

    fun linkUnder(at: Offset): EditorLink? {
        val shown = shownNow
        val lines = layoutNow()?.takeIf { it.layoutInput.text.text == shown.text.text } ?: return null
        return linkAt(shown.offsetMapping.transformedToOriginal(lines.getOffsetForPosition(at)))
            ?.takeIf { linkSpan(lines, it.range).contains(at) }
    }

    fun iconBounds(lines: TextLayoutResult, link: EditorLink): Rect {
        val span = linkSpan(lines, link.range)
        val centered = if (link.inlay) (EditorLink.INLAY_CHARS * charWidth - iconSize) / 2 else 0f
        return Rect(Offset(span.right + centered, span.center.y - iconSize / 2), Size(iconSize, iconSize))
    }

    fun iconUnder(at: Offset): EditorLink? {
        val lines = layoutNow()?.takeIf { it.layoutInput.text.text == shownNow.text.text } ?: return null
        return linksNow.firstOrNull { iconBounds(lines, it).contains(at) }
    }

    fun iconAt(link: EditorLink): Offset? {
        val lines = layoutNow()?.takeIf { it.layoutInput.text.text == shownNow.text.text } ?: return null
        return iconBounds(lines, link).topLeft
    }

    fun warningSpans(lines: TextLayoutResult): List<Pair<Warning, Rect>> {
        if (lines.layoutInput.text.text != shown.text.text) return emptyList()
        return warnings.filter { it.range.end <= value.text.length }
            .map { warning ->
                val span = linkSpan(lines, warning.range)
                warning to span.copy(right = maxOf(span.right, span.left + charWidth))
            }
    }

    val hovered = hover?.let { at ->
        layout()?.let { lines ->
            warningSpans(lines).filter { it.second.contains(at) }
                .map { it.first }
        }
    }
        .orEmpty()
    val contextMenu = remember { EditorContextMenu() }
    var tooltip by remember { mutableStateOf<List<Warning>>(emptyList()) }
    LaunchedEffect(hovered.map { it.row to it.range }, value.text, contextMenu.open) {
        tooltip = emptyList()
        if (hovered.isEmpty() || contextMenu.open) return@LaunchedEffect
        delay(TOOLTIP_DELAY_MILLIS)
        tooltip = hovered
    }
    val hoverIcon = hover?.let(::iconUnder)
    val hoverLink = if (ctrl) hoverIcon ?: hover?.let(::linkUnder) else null
    val underlined = listOfNotNull(hoverLink?.range)
    val hinted = (hoverIcon ?: hover?.let(::linkUnder))?.range.takeUnless { ctrl }
    var iconHint by remember { mutableStateOf<TextRange?>(null) }
    LaunchedEffect(hinted, value.text, contextMenu.open) {
        iconHint = null
        if (hinted == null || contextMenu.open) return@LaunchedEffect
        delay(TOOLTIP_DELAY_MILLIS)
        iconHint = hinted
    }
    val linkColor = JewelTheme.linkStyle.colors.content
    val linked = remember(transformation, underlined, linkColor) {
        if (underlined.isEmpty()) transformation else VisualTransformation { text ->
            val plain = transformation.filter(text)
            val length = plain.text.length
            val colored = AnnotatedString.Builder(plain.text)
            for (range in underlined) {
                val from =
                    plain.offsetMapping.originalToTransformed(range.start.coerceAtMost(text.length))
                        .coerceIn(0, length)
                val to = plain.offsetMapping.originalToTransformed(range.end.coerceAtMost(text.length))
                    .coerceIn(from, length)
                colored.addStyle(SpanStyle(color = linkColor), from, to)
            }
            TransformedText(colored.toAnnotatedString(), plain.offsetMapping)
        }
    }
    val linkClicks = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val at = event.changes.first().position
                hover = if (event.type == PointerEventType.Exit) null else at
                val pressed = event.type == PointerEventType.Press && event.buttons.isPrimaryPressed
                val link = (iconUnder(at) ?: linkUnder(at)).takeIf { event.keyboardModifiers.isCtrlPressed }
                if (!pressed || link == null) continue
                event.changes.forEach { it.consume() }
                link.reference.open()
            }
        }
    }
    var menuAt by remember { mutableStateOf<Offset?>(null) }
    val menuClicks = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) menuAt =
                    event.changes.first().position
            }
        }
    }
    val quickFixes = remember { QuickFixLookup() }
    LaunchedEffect(value.text, value.selection) {
        if (quickFixes.shown(value)
                .isEmpty()
        ) quickFixes.close()
    }
    LaunchedEffect(focused) { if (!focused) quickFixes.close() }
    fun showFixes(fixes: List<QuickFix>, at: TextRange) {
        if (fixes.isEmpty()) return
        val moved = value.copy(selection = at)
        onContextActions()
        if (moved.selection != value.selection) onValueChange(moved)
        quickFixes.open(moved, QuickFix.withFixAll(fixes, warnings))
    }

    fun fixableAt(at: Int) =
        if (readOnly) emptyList() else warnings.filter { it.fixes.isNotEmpty() && at in it.range.start..it.range.end }

    val showBulbFixes by rememberUpdatedState {
        showFixes(fixableAt(value.selection.end).flatMap { it.fixes }, value.selection)
    }
    val bulbClicks = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type != PointerEventType.Press || !event.buttons.isPrimaryPressed) continue
                event.changes.forEach { it.consume() }
                showBulbFixes()
            }
        }
    }

    fun applyFix(fix: QuickFix) {
        quickFixes.close()
        onValueChange(fix.applyFix(value.text))
    }

    val goToReference = strings.message("reference.open")
    val showContextActions = strings.message("intention.show")
    fun menuItems(): List<ContextMenuItem> {
        val at = menuAt ?: return emptyList()
        val fixable = layoutNow()?.takeUnless { readOnly }
            ?.let { lines ->
                warningSpans(lines).filter { it.second.contains(at) && it.first.fixes.isNotEmpty() }
                    .map { it.first }
            }
            .orEmpty()
        val actions = fixable.firstOrNull()
            ?.let { warning ->
                listOf(
                    ShortcutMenuItem(
                        BaronIcons.QuickFix, CONTEXT_ACTIONS_KEYS, showContextActions,
                        onClick = {
                            focusRequester.requestFocus()
                            showFixes(fixable.flatMap { it.fixes }, TextRange(warning.range.end))
                        },
                        top = true
                    )
                )
            }
            .orEmpty()
        val references = (iconUnder(at) ?: linkUnder(at))?.let { link ->
            listOf(
                ContextMenuDivider,
                ShortcutMenuItem(null, GO_TO_REFERENCE_KEYS, goToReference, link.reference.open)
            ) + link.reference.actions?.menuItems(strings)
                .orEmpty()
        }
            .orEmpty()
        return actions + references
    }

    val hand = if (hoverLink == null) Modifier else Modifier.pointerHoverIcon(
        PointerIcon.Hand,
        overrideDescendants = true
    )
    val selectionBackground = LocalTextSelectionColors.current.backgroundColor
    val colors = JewelTheme.globalColors
    val caretRowColor = colors.panelBackground
    val caret = Modifier.drawBehind {
        val lines = layout() ?: return@drawBehind
        val caretLine = shownLine(caretRow)
        if (caretLine >= lines.lineCount) return@drawBehind
        val top = lines.getLineTop(caretLine)
        drawRect(caretRowColor, Offset(0f, top), Size(size.width, lines.getLineBottom(caretLine) - top))
    }
        .drawBehind {
            val lines = layout() ?: return@drawBehind
            val text = shown.text.text
            if (value.selection.collapsed || lines.layoutInput.text.text != text) return@drawBehind
            val from = shown.offsetMapping.originalToTransformed(value.selection.min)
            val to = shown.offsetMapping.originalToTransformed(value.selection.max)
            for (at in from until to) {
                if (text[at] != '\n') continue
                val line = lines.getLineForOffset(at)
                val left = lines.getHorizontalPosition(at, usePrimaryDirection = true)
                val top = lines.getLineTop(line)
                drawRect(
                    selectionBackground,
                    Offset(left, top),
                    Size(size.width - left, lines.getLineBottom(line) - top)
                )
            }
        }
        .onFocusChanged { focused = it.hasFocus }
        .drawWithContent {
            drawContent()
            val lines = layout() ?: return@drawWithContent
            if (lines.layoutInput.text.text != shown.text.text) return@drawWithContent
            val thickness = 1.dp.roundToPx()
                .toFloat()
            for ((warning, span) in warningSpans(lines).sortedByDescending { it.first.severity }) {
                val error = warning.severity == Severity.Error
                val color = if (error) colors.text.error else colors.outlines.focusedWarning
                val y = span.bottom - 3.dp.toPx()
                drawWave(span.left, span.right, y, color, thickness)
            }
            for (range in underlined) {
                val span = linkSpan(lines, range)
                val y = floor(span.bottom - 3.dp.toPx()) + thickness / 2
                drawLine(linkColor, Offset(span.left, y), Offset(span.right, y), thickness)
            }
            if (!focused || !caretOn) return@drawWithContent
            val at = lines.getCursorRect(shown.offsetMapping.originalToTransformed(value.selection.end))
            drawRect(
                colors.text.normal,
                Offset(floor(at.left), at.top),
                Size(
                    2.dp.roundToPx()
                        .toFloat(), at.height
                )
            )
        }
    LaunchedEffect(value.selection, shown) {
        val lines = snapshotFlow { layoutNow() }.filterNotNull()
            .first { it.layoutInput.text.text == shown.text.text }
        val offset = shown.offsetMapping.originalToTransformed(value.selection.end)
        scrollToNow(revealNow(lines.getCursorRect(offset), lines.getLineForOffset(offset)))
    }
    val goal = remember { VerticalGoal() }
    val lineKeys = Modifier.onPreviewKeyEvent {
        if (!isPlainKeyDown(it)) {
            return@onPreviewKeyEvent false
        }
        if (it.key != Key.DirectionUp && it.key != Key.DirectionDown) return@onPreviewKeyEvent false
        val lines = layout() ?: return@onPreviewKeyEvent false
        val selection = value.selection
        val shown = transformation.filter(AnnotatedString(value.text))
        if (lines.layoutInput.text.text != shown.text.text) return@onPreviewKeyEvent false
        val caret = shown.offsetMapping.originalToTransformed(selection.end)
        val step = if (it.key == Key.DirectionUp) -1 else 1
        val line = (lines.getLineForOffset(caret) + step).let { l -> if (textRow(l) == null) l + step else l }
        if (line !in 0 until lines.lineCount) return@onPreviewKeyEvent true
        val x = if (goal.after == selection) goal.x else lines.getCursorRect(caret).left
        val y = (lines.getLineTop(line) + lines.getLineBottom(line)) / 2
        val padded = textRow(line)?.let { row -> padRow(value.text, row, x)?.let { text -> row to text } }
        val to = padded?.let { (row, text) ->
            text.split('\n')
                .take(row + 1)
                .sumOf { l -> l.length + 1 } - 1
        }
            ?: shown.offsetMapping.transformedToOriginal(lines.getOffsetForPosition(Offset(x, y)))
        val moved = if (it.isShiftPressed) TextRange(selection.start, to) else TextRange(to)
        onValueChange(TextFieldValue(padded?.second ?: value.text, moved))
        goal.after = moved
        goal.x = x
        true
    }
    val edgeKeys = Modifier.onPreviewKeyEvent {
        if (!isPlainKeyDown(it)) {
            return@onPreviewKeyEvent false
        }
        if (it.key != Key.MoveHome && it.key != Key.MoveEnd) return@onPreviewKeyEvent false
        val selection = value.selection
        if (selection.collapsed && it.key == Key.MoveHome) return@onPreviewKeyEvent false
        val lines = layout() ?: return@onPreviewKeyEvent false
        val shown = transformation.filter(AnnotatedString(value.text))
        if (lines.layoutInput.text.text != shown.text.text) return@onPreviewKeyEvent false
        val line = lines.getLineForOffset(shown.offsetMapping.originalToTransformed(selection.end))
        val edge = if (it.key == Key.MoveHome) lines.getLineStart(line) else lines.getLineEnd(line, visibleEnd = true)
        val shownEnd = shown.offsetMapping.transformedToOriginal(edge)
        // important detail: trailing empty cells are shown as spaces, which the visible end of a line leaves out.
        val rowEnd = value.text.indexOf('\n', shownEnd)
            .takeIf { at -> at >= 0 } ?: value.text.length
        val emptyTail = it.key == Key.MoveEnd && (shownEnd until rowEnd).all { at -> value.text[at] == '\t' }
        val to = if (emptyTail) rowEnd else shownEnd
        onValueChange(value.copy(selection = if (it.isShiftPressed) TextRange(selection.start, to) else TextRange(to)))
        true
    }
    val linkKeys = Modifier.onPreviewKeyEvent {
        if (!isGoToReference(it) || it.isMetaPressed) return@onPreviewKeyEvent false
        val link = linkAt(value.selection.end) ?: return@onPreviewKeyEvent false
        link.reference.open()
        true
    }
    val usageKeys = Modifier.onPreviewKeyEvent {
        if (!isFindUsages(it)) return@onPreviewKeyEvent false
        linkAt(value.selection.end)?.reference?.actions?.findUsages() == true
    }
    val fixKeys = Modifier.onPreviewKeyEvent {
        if (!isContextActions(it)) return@onPreviewKeyEvent quickFixes.onKey(it, value, ::applyFix)
        if (quickFixes.shown(value)
                .isEmpty()
        ) {
            showFixes(fixableAt(value.selection.end).flatMap { w -> w.fixes }, value.selection)
        }
        true
    }
    val undoKeys = Modifier.onPreviewKeyEvent {
        val undo =
            it.key == Key.Z && it.isCtrlPressed && !it.isShiftPressed ||
                it.key == Key.Backspace && it.isAltPressed && !it.isCtrlPressed
        val redo = it.isCtrlPressed && (it.key == Key.Z && it.isShiftPressed || it.key == Key.Y && !it.isShiftPressed)
        val conflicting = it.isMetaPressed || it.isCtrlPressed && it.isAltPressed
        if (!undo && !redo || conflicting) return@onPreviewKeyEvent false
        if (it.type == KeyEventType.KeyDown && !readOnly) (if (undo) history.undo(value) else history.redo(value))?.let(
            onRestore
        )
        true
    }
    val noHandles = TextSelectionColors(
        handleColor = Color.Transparent,
        backgroundColor = selectionBackground
    )
    CompositionLocalProvider(
        LocalTextSelectionColors provides noHandles,
        LocalContextMenuRepresentation provides contextMenu
    ) {
        ContextMenuDataProvider({ menuItems() }) {
            BasicTextField(
                value,
                onValueChange,
                IgnoreBringIntoView.then(undoKeys)
                    .then(fixKeys)
                    .then(caret)
                    .then(linkClicks)
                    .then(menuClicks)
                    .then(hand)
                    .then(modifier)
                    .then(lineKeys)
                    .then(edgeKeys)
                    .then(linkKeys)
                    .then(usageKeys)
                    .focusRequester(focusRequester),
                readOnly = readOnly,
                textStyle = editorTextStyle(),
                visualTransformation = linked,
                onTextLayout = onTextLayout,
                cursorBrush = SolidColor(Color.Transparent),
                decorationBox = { inner ->
                    decorationBox {
                        Box(Modifier.padding(bottom = additionalLines)) {
                            inner()
                            repeat(links.size) { index ->
                                val placed = remember(index, iconSize) {
                                    fun at() =
                                        linksNow.getOrNull(index)
                                            ?.let(::iconAt)
                                    Modifier.offset {
                                        val at = at() ?: Offset.Zero
                                        IntOffset(at.x.roundToInt(), at.y.roundToInt())
                                    }
                                        .drawWithContent { if (at() != null) drawContent() }
                                        .size(EditorLink.ICON_SIZE)
                                }
                                Icon(BaronIcons.Valid, null, placed)
                            }
                            val lines = layout()
                            val fixable = if (focused) fixableAt(value.selection.end).firstOrNull() else null
                            if (fixable != null && lines != null && lines.layoutInput.text.text == shown.text.text) {
                                val span = linkSpan(lines, fixable.range)
                                val bulbSize = with(LocalDensity.current) { EditorLink.BULB_SIZE.toPx() }
                                Icon(
                                    BaronIcons.QuickFix,
                                    showContextActions,
                                    Modifier.offset {
                                        IntOffset(
                                            (maxOf(span.right, span.left + charWidth) + charWidth / 2).roundToInt(),
                                            (span.center.y - bulbSize / 2).roundToInt()
                                        )
                                    }
                                        .size(EditorLink.BULB_SIZE)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .then(bulbClicks)
                                )
                            }
                            val offered = quickFixes.shown(value)
                            if (offered.isNotEmpty() && lines != null &&
                                lines.layoutInput.text.text == shown.text.text
                            ) {
                                val at =
                                    lines.getCursorRect(shown.offsetMapping.originalToTransformed(value.selection.end))
                                CompletionLookup(
                                    offered.map { LookupElement(it.text(strings), target = it) },
                                    "",
                                    quickFixes.selected.coerceIn(0, offered.lastIndex),
                                    quickFixes.list,
                                    LookupPosition(at.left.toInt(), at.top.toInt(), at.bottom.toInt()),
                                    style,
                                    charWidth,
                                    onPick = { applyFix(it.target as QuickFix) },
                                    onDismiss = quickFixes::close
                                )
                            }
                            val hintLine = iconHint?.takeIf { range -> links.any { it.range == range } }
                                ?.takeIf { lines != null && lines.layoutInput.text.text == shown.text.text }
                                ?.let { lines?.getLineForOffset(shown.offsetMapping.originalToTransformed(it.start)) }
                            val line = tooltip.firstOrNull()
                                ?.let { shownLine(it.row) }
                                ?: hintLine
                            if (lines != null && line != null && line < lines.lineCount) {
                                Popup(
                                    popupPositionProvider = LookupPosition(
                                        (hover?.x ?: 0f).toInt(),
                                        lines.getLineTop(line)
                                            .toInt(),
                                        lines.getLineBottom(line)
                                            .toInt()
                                    ),
                                    properties = PopupProperties(focusable = false)
                                ) {
                                    Column(
                                        Modifier.background(JewelTheme.popupContainerStyle.colors.background)
                                            .border(1.dp, JewelTheme.popupContainerStyle.colors.border)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        tooltip.forEach {
                                            Text(it.message(strings))
                                            it.fixes.firstOrNull()
                                                ?.takeUnless { readOnly }
                                                ?.let { fix ->
                                                    Text(
                                                        "${fix.text(strings)}  " +
                                                            CONTEXT_ACTIONS_KEYS.joinToString("+"),
                                                        color = JewelTheme.globalColors.text.info
                                                    )
                                                }
                                        }
                                        if (hintLine != null) {
                                            Text(strings.message("reference.link.hint"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}
