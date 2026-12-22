package baron.projectView

import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import baron.actions.Shortcuts.isFind
import baron.actions.Shortcuts.isSelectAll
import baron.actions.menu.ShortcutContextMenuArea
import baron.client.ClientIcon
import baron.client.ClientName
import baron.client.ClientTab
import baron.completion.CompletionFilter.searchMatcher
import baron.cost.CostIcon
import baron.cost.CostTab
import baron.cost.price.CostProduct
import baron.invoice.InvoiceIcon
import baron.language.Strings
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductIcon
import baron.product.ProductTab
import baron.projectView.FileTree.DOUBLE_CLICK_MILLIS
import baron.projectView.FileTree.collapseAll
import baron.projectView.FileTree.expandSelected
import baron.projectView.model.CostFolder
import baron.projectView.model.SellerFolder
import baron.projectView.model.FileNode
import baron.projectView.model.FileNodes.folderRows
import baron.projectView.model.FileNodes.matchingFolders
import baron.projectView.model.FileNodes.matchingNodes
import baron.projectView.model.FileNodes.matchingRows
import baron.projectView.model.FileNodes.parentRows
import baron.projectView.model.FileNodes.tree
import baron.projectView.model.FileNodes.treeRows
import baron.projectView.model.FileNodes.visibleRows
import baron.projectView.model.TreeItem
import baron.projectView.model.TreeItem.CalendarFolder
import baron.projectView.model.TreeItem.ClientFolder
import baron.projectView.model.TreeItem.ClientLeaf
import baron.projectView.model.TreeItem.ClientsFolder
import baron.projectView.model.TreeItem.CostLeaf
import baron.projectView.model.TreeItem.GoodLeaf
import baron.projectView.model.TreeItem.SellerItem
import baron.projectView.model.TreeItem.DayFolder
import baron.projectView.model.TreeItem.InvoiceLeaf
import baron.projectView.model.TreeItem.MonthFolder
import baron.projectView.model.TreeItem.ProductLeaf
import baron.projectView.model.TreeItem.ProductsFolder
import baron.projectView.model.TreeItem.WarningLeaf
import baron.projectView.model.TreeItem.YearFolder
import baron.toolWindow.dock.DockAction
import baron.toolWindow.dock.DockMenuButton
import baron.toolWindow.dock.DockSeparator
import baron.editor.EditorText.drawWave
import baron.ui.BaronIcons
import baron.ui.BaronIcons.Edited
import baron.ui.Placed
import baron.warnings.Severity
import kotlinx.coroutines.flow.first
import org.jetbrains.jewel.foundation.lazy.tree.Tree
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.foundation.search.SpeedSearchMatcher
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.HorizontallyScrollableContainer
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.LocalNodeSearchMatchState
import org.jetbrains.jewel.ui.component.MenuScope
import org.jetbrains.jewel.ui.component.SpeedSearchArea
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.VerticallyScrollableContainer
import org.jetbrains.jewel.ui.component.search.SpeedSearchableTree
import org.jetbrains.jewel.ui.component.search.highlightSpeedSearchMatches
import org.jetbrains.jewel.ui.component.search.highlightTextSearch
import org.jetbrains.jewel.ui.component.separator
import org.jetbrains.jewel.ui.component.styling.LazyTreeStyle
import org.jetbrains.jewel.ui.component.styling.SimpleListItemColors
import org.jetbrains.jewel.ui.theme.linkStyle
import org.jetbrains.jewel.ui.theme.menuStyle
import org.jetbrains.jewel.ui.theme.treeStyle
import kotlin.math.ceil

object FileTree {
    const val DOUBLE_CLICK_MILLIS: Long = 500
    private val FOLDER_NAMES: Map<Any, String> = mapOf(
        CalendarFolder to "calendar",
        ClientsFolder to "clients",
        ProductsFolder to "products"
    )
    private val FOLDER_TITLES: Map<TreeItem, String> = mapOf(
        CalendarFolder to "invoices.title",
        ClientsFolder to "clients.title",
        ProductsFolder to "products.title"
    )

    fun treeRowName(row: Any): String =
        FOLDER_NAMES[row] ?: when (row) {
            is Long -> "invoice:$row"
            is ClientTab -> "client:${row.id}"
            is ProductTab -> "product:${row.id}"
            is CostTab -> "cost:${row.uuid}"
            is CostFolder -> "costs:${row.date}"
            is SellerFolder -> "seller:${row.taxCode}"
            is CostProduct -> "good:${row.seller}:${row.code}:${row.unit}:${row.currency}"
            else -> row.toString()
        }

    fun treeRowText(item: TreeItem, strings: Strings, titleOf: (Any) -> String?): String =
        when (item) {
            is YearFolder -> item.year
            is MonthFolder -> strings.dates.monthName(item.month)
            is DayFolder -> strings.dates.dayName(item.date)
            is InvoiceLeaf -> title(titleOf, item.invoice.id, item.invoice.number)
            is ClientLeaf -> ClientName.stem(title(titleOf, ClientTab(item.client.id), item.client.name))
            is ClientFolder -> ClientName.stem(title(titleOf, ClientTab(item.client.id), item.client.name))
            is ProductLeaf -> title(titleOf, ProductTab(item.product.id), item.product.line.name)
            is CostLeaf -> item.cost.title
            is SellerItem -> item.name
            is GoodLeaf -> item.good.name
            is WarningLeaf -> item.warning.message(strings)
            CalendarFolder, ClientsFolder, ProductsFolder ->
                strings.message(FOLDER_TITLES.getValue(item))
        }

    fun expandSelected(treeState: TreeState, nodes: List<FileNode>) {
        fun folders(nodes: List<FileNode>, inside: Boolean): List<Any> =
            nodes.filter { it.children != null }
                .flatMap {
                    val expanded = inside || it.id in treeState.selectedKeys
                    (if (expanded) listOf(it.id) else emptyList()) + folders(it.children.orEmpty(), expanded)
                }
        treeState.openNodes(folders(nodes, false))
    }

    fun collapseAll(treeState: TreeState, nodes: List<FileNode>) {
        val parents = parentRows(nodes)
        treeState.selectedKeys = treeState.selectedKeys.map { generateSequence(it, parents::get).last() }
            .toSet()
        treeState.openNodes = emptySet()
    }

    suspend fun revealRows(rows: Set<Any>, nodes: List<FileNode>, treeState: TreeState, listState: LazyListState) {
        val parents = parentRows(nodes)
        treeState.openNodes(rows.flatMap { generateSequence(parents[it], parents::get) }
            .distinct())
        treeState.selectedKeys = rows
        val visible = visibleRows(nodes, treeState.openNodes)
        snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it == visible.size }
        val index = visible.indexOfFirst { it in rows }
            .takeIf { it >= 0 } ?: return
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) listState.animateScrollToItem(index)
    }

    private fun title(titleOf: (Any) -> String?, row: Any, fallback: String): String =
        titleOf(row) ?: fallback
}

@Composable
fun FileTreeActions(
    treeState: TreeState, nodes: List<FileNode>, deepFilter: Pair<Boolean, () -> Unit>,
    counts: Pair<Boolean, () -> Unit>?, countsTitle: String, modifier: Modifier = Modifier,
    opened: Any? = null,
    sortByCount: Pair<Boolean, (Boolean) -> Unit>? = null, sortByCountTitle: String = "",
    hiddenActions: Set<TreeAction> = emptySet(), onToggleAction: (TreeAction) -> Unit = {},
    onSelectOpenedFile: ((Any) -> Unit)? = null
) {
    val strings = LocalStrings.current
    val folders = remember(nodes) { folderRows(nodes).toSet() }
    val actions = TreeAction.entries.filter { it != TreeAction.SelectOpened || onSelectOpenedFile != null }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (onSelectOpenedFile != null && TreeAction.SelectOpened !in hiddenActions) {
            DockAction(
                BaronIcons.Locate,
                strings.message("tree.select.opened"),
                { opened?.let(onSelectOpenedFile) },
                enabled = opened != null
            )
        }
        if (TreeAction.ExpandSelected !in hiddenActions) {
            DockAction(
                BaronIcons.ExpandAll,
                strings.message("tree.expand.selected"),
                { expandSelected(treeState, nodes) },
                enabled = treeState.selectedKeys.any { it in folders }
            )
        }
        if (TreeAction.CollapseAll !in hiddenActions) {
            DockAction(
                BaronIcons.CollapseAll,
                strings.message("tree.collapse.all"),
                { collapseAll(treeState, nodes) },
                enabled = treeState.openNodes.isNotEmpty()
            )
        }
        if (actions.any { it !in hiddenActions }) DockSeparator()
        DockMenuButton(BaronIcons.Options, strings.message("tree.options.title")) { close ->
            selectableItem(
                selected = false,
                iconKey = BaronIcons.Checked.takeIf { deepFilter.first },
                onClick = { close(); deepFilter.second() }
            ) { Text(strings.message("tree.options.filter")) }
            if (counts != null) selectableItem(
                selected = false,
                iconKey = BaronIcons.Checked.takeIf { counts.first },
                onClick = { close(); counts.second() }
            ) { Text(countsTitle) }
            if (sortByCount != null) {
                separator()
                passiveItem { MenuHeader(strings.message("tree.options.sort.title")) }
                selectableItem(
                    selected = false,
                    iconKey = BaronIcons.Checked.takeIf { !sortByCount.first },
                    onClick = { close(); sortByCount.second(false) }
                ) { Text(strings.message("tree.options.sort.name")) }
                selectableItem(
                    selected = false,
                    iconKey = BaronIcons.Checked.takeIf { sortByCount.first },
                    onClick = { close(); sortByCount.second(true) }
                ) { Text(sortByCountTitle) }
            }
            separator()
            passiveItem { MenuHeader(strings.message("tree.options.buttons.title")) }
            actions.forEach { action ->
                selectableItem(
                    selected = false,
                    iconKey = BaronIcons.Checked.takeIf { action !in hiddenActions },
                    onClick = { close(); onToggleAction(action) }
                ) { Text(strings.titles.showButton(action.title(strings))) }
            }
        }
    }
}

@Composable
fun MenuHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(JewelTheme.menuStyle.metrics.itemMetrics.contentPadding),
        color = JewelTheme.globalColors.text.info
    )
}

@Composable
fun FileTreeIcon(item: TreeItem, edited: Boolean, modifier: Modifier = Modifier) =
    when (item) {
        is InvoiceLeaf -> InvoiceIcon(item.invoice, edited, modifier)
        is ClientLeaf -> ClientIcon(edited, modifier)
        is ProductLeaf -> ProductIcon(edited, modifier)
        is CostLeaf -> CostIcon(item.cost, modifier)
        is GoodLeaf -> Icon(BaronIcons.Invoice, null, modifier)
        is WarningLeaf -> Icon(
            if (item.warning.severity == Severity.Error) BaronIcons.Error else BaronIcons.Warning,
            null,
            modifier
        )
        else -> Icon(BaronIcons.Folder, null, modifier, hints = if (edited) arrayOf(Edited) else emptyArray())
    }

@Composable
fun FileTree(
    nodes: List<FileNode>, listState: LazyListState, treeState: TreeState, focusRequester: FocusRequester,
    text: (TreeItem) -> String, deepFilter: Boolean, onOpen: (Set<Any>) -> Boolean, modifier: Modifier = Modifier,
    edited: Set<Any> = emptySet(), errors: Set<Any> = emptySet(),
    count: (TreeItem) -> String? = { null }, hint: (TreeItem) -> String? = { null },
    onSelect: (Set<Any>) -> Unit = {}, onEnter: () -> Unit = {}, onPreviewKey: (KeyEvent) -> Boolean = { false },
    menu: (MenuScope.(close: () -> Unit) -> Unit)? = null
) {
    val rowEnds = remember { mutableStateMapOf<Any, Int>() }
    val treeLayout = remember { Placed() }
    val rowEndPadding = with(LocalDensity.current) {
        JewelTheme.treeStyle.metrics.simpleListItemMetrics.innerPadding
            .calculateEndPadding(LayoutDirection.Ltr)
            .roundToPx()
    }
    val countGapPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val countMeasurer = rememberTextMeasurer()
    val countStyle = JewelTheme.defaultTextStyle
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val treeStyle = JewelTheme.treeStyle.let {
        if (windowFocused) it
        else with(it.colors) {
            LazyTreeStyle(
                SimpleListItemColors(
                    background,
                    background,
                    backgroundSelected,
                    backgroundSelected,
                    content,
                    content,
                    contentSelected,
                    contentSelected
                ),
                it.metrics, it.icons
            )
        }
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    var rightClickFrom by remember { mutableStateOf<Set<Any>?>(null) }
    val keepSelectionOnRightClick = Modifier.pointerInput(treeState) {
        awaitPointerEventScope {
            while (true) {
                val press = awaitPointerEvent(PointerEventPass.Initial)
                if (press.type != PointerEventType.Press || !press.buttons.isSecondaryPressed) continue
                rightClickFrom = treeState.selectedKeys
                awaitPointerEvent(PointerEventPass.Final)
                val before = rightClickFrom!!
                rightClickFrom = null
                val pressed = treeState.selectedKeys.singleOrNull()
                if (pressed != null && pressed in before) treeState.selectedKeys = before
                else currentOnSelect(treeState.selectedKeys)
            }
        }
    }
    val currentOnOpen by rememberUpdatedState(onOpen)
    val folders by rememberUpdatedState(remember(nodes) { folderRows(nodes).toSet() })
    // important detail: Jewel misses double clicks on a row's padding and indent, so they are counted here instead
    val openOnDoubleClick = Modifier.pointerInput(treeState, listState) {
        awaitPointerEventScope {
            var clicks = 0
            var lastRow: Any? = null
            var lastPress = 0L
            while (true) {
                val press = awaitPointerEvent(PointerEventPass.Final)
                if (press.type != PointerEventType.Press || !press.buttons.isPrimaryPressed) continue
                val change = press.changes.first()
                val y = change.position.y.toInt()
                val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { y in it.offset until it.offset + it.size }
                    ?.key
                val repeated = row != null && row == lastRow && change.uptimeMillis - lastPress <= DOUBLE_CLICK_MILLIS
                clicks = if (repeated) clicks + 1 else 1
                lastRow = row
                lastPress = change.uptimeMillis
                if (row != null && clicks % 2 == 0) {
                    val wasOpen = row in treeState.openNodes
                    do {
                        val release = awaitPointerEvent(PointerEventPass.Final)
                    } while (release.type != PointerEventType.Release)
                    if (row in folders && (row in treeState.openNodes) == wasOpen) treeState.toggleNode(row)
                    currentOnOpen(setOf(row))
                }
            }
        }
    }
    val content = @Composable {
        // important detail: the filter outlives a click on a row, or the rows it found could not be selected together
        SpeedSearchArea(Modifier.fillMaxSize(), matcherBuilder = ::searchMatcher, dismissOnLoseFocus = false) {
            val treeFocused by interactionSource.collectIsFocusedAsState()
            LaunchedEffect(treeFocused) { if (!treeFocused) speedSearchState.hideSearch() }
            val matcher = speedSearchState.currentMatcher
            val query = speedSearchState.searchText
            val matches = { item: TreeItem -> matcher.matches(text(item)) is SpeedSearchMatcher.MatchResult.Match }
            val searched = if (deepFilter) null else treeState.openNodes
            val shown = remember(nodes, matcher, query, searched) {
                if (query.isEmpty()) nodes else matchingNodes(nodes, searched, matches)
            }
            var openBefore by remember { mutableStateOf<Set<Any>?>(null) }
            LaunchedEffect(shown, query.isEmpty(), deepFilter) {
                if (query.isNotEmpty()) {
                    if (!deepFilter) return@LaunchedEffect
                    if (openBefore == null) openBefore = treeState.openNodes
                    treeState.openNodes = matchingFolders(nodes, matches).toSet()
                } else openBefore?.let { before ->
                    val parents = parentRows(nodes)
                    treeState.openNodes =
                        before + treeState.selectedKeys.flatMap { generateSequence(parents[it], parents::get) }
                    openBefore = null
                }
            }
            val visible = remember(shown, treeState.openNodes) { visibleRows(shown, treeState.openNodes) }
            val tree = remember(shown) { tree(shown) }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val viewport = maxWidth
                val sideways = rememberScrollState()
                VerticallyScrollableContainer(listState, Modifier.fillMaxSize()) {
                    HorizontallyScrollableContainer(Modifier.fillMaxSize(), scrollState = sideways) {
                        val width =
                            with(LocalDensity.current) {
                                visible.maxOfOrNull { rowEnds[it] ?: 0 }
                                    ?.toDp() ?: 0.dp
                            }
                        this@SpeedSearchArea.SpeedSearchableTree(
                            tree,
                            nodeText = { text(it.data.item) },
                            modifier = Modifier.width(maxOf(viewport, width))
                                .fillMaxHeight()
                                .onPlaced { treeLayout.coordinates = it }
                                .then(keepSelectionOnRightClick)
                                .then(openOnDoubleClick)
                                .onPreviewKeyEvent(onPreviewKey)
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent {
                                    if (isFind(it)) {
                                        this@SpeedSearchArea.speedSearchState.isVisible = true
                                        return@onPreviewKeyEvent true
                                    }
                                    // important detail: Jewel ignores Select All while the filter is shown
                                    if (isSelectAll(it) && this@SpeedSearchArea.speedSearchState.isVisible) {
                                        treeState.selectedKeys =
                                            if (query.isEmpty()) visible.toSet()
                                            else matchingRows(shown, treeState.openNodes, matches).toSet()
                                        onSelect(treeState.selectedKeys)
                                        return@onPreviewKeyEvent true
                                    }
                                    val enter = it.key == Key.Enter || it.key == Key.NumPadEnter
                                    if (it.type != KeyEventType.KeyDown || !enter) return@onPreviewKeyEvent false
                                    this@SpeedSearchArea.speedSearchState.hideSearch()
                                    if (onOpen(treeState.selectedKeys)) onEnter()
                                    else treeState.selectedKeys.singleOrNull()
                                        ?.let(treeState::toggleNode)
                                    false
                                },
                            treeState = treeState,
                            style = treeStyle,
                            onSelectionChange = { selected ->
                                if (rightClickFrom == null) onSelect(selected.map { it.id }
                                    .toSet())
                            }
                        ) { element ->
                            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                            var nameLeft by remember { mutableFloatStateOf(0f) }
                            var rowRight by remember { mutableFloatStateOf(0f) }
                            val match = LocalNodeSearchMatchState.current
                            val node = element.data
                            val leaf = element is Tree.Element.Leaf
                            val item = node.item
                            val rowEdited = element.id in edited
                            val rowCount = count(item)
                            val rowHint = hint(item)
                            val countWidth =
                                rowCount?.let { countMeasurer.measure(it, countStyle).size.width + countGapPx } ?: 0
                            val focused = isSelected && isActive && windowFocused
                            Box(
                                Modifier.fillMaxWidth()
                                    .onPlaced { row ->
                                        val tree = treeLayout.coordinates ?: return@onPlaced
                                        rowRight = tree.localPositionOf(row, Offset.Zero).x + row.size.width
                                    }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FileTreeIcon(item, rowEdited, Modifier.padding(end = 6.dp))
                                    val measured = Modifier.drawWithContent {
                                        if (rowCount == null) return@drawWithContent drawContent()
                                        val pinned = rowRight - countWidth + sideways.value - sideways.maxValue
                                        clipRect(right = (pinned - nameLeft).coerceAtLeast(0f)) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                        .wrapContentWidth(Alignment.Start, unbounded = true)
                                        .onPlaced { text ->
                                            val tree = treeLayout.coordinates ?: return@onPlaced
                                            val left = tree.localPositionOf(text, Offset.Zero).x
                                            nameLeft = left
                                            val end = ceil(left + text.size.width).toInt() + countWidth + rowEndPadding
                                            if (rowEnds[element.id] != end) rowEnds[element.id] = end
                                        }
                                    val hintColor =
                                        if (focused) JewelTheme.globalColors.text.selected.copy(alpha = 0.7f)
                                        else JewelTheme.globalColors.text.info
                                    val entity =
                                        leaf || item is InvoiceLeaf || item is ClientLeaf || item is ProductLeaf
                                    val name = text(item)
                                    val errorColor = JewelTheme.globalColors.text.error
                                    val underlined = if (element.id !in errors) Modifier else Modifier.drawWithContent {
                                        drawContent()
                                        val right = layout?.takeIf { name.length <= it.layoutInput.text.length }
                                            ?.getHorizontalPosition(name.length, usePrimaryDirection = true)
                                            ?: size.width
                                        val y = size.height - 2.dp.toPx()
                                        val thickness = 1.dp.roundToPx()
                                            .toFloat()
                                        drawWave(0f, right, y, errorColor, thickness)
                                    }
                                    Text(
                                        buildAnnotatedString {
                                            append(name.highlightTextSearch(match))
                                            if (rowHint != null) {
                                                withStyle(SpanStyle(color = hintColor)) { append("  $rowHint") }
                                            }
                                        },
                                        measured.highlightSpeedSearchMatches(layout, match)
                                            .then(underlined),
                                        color = if (focused) Color.Unspecified
                                        else if (rowEdited && entity) JewelTheme.linkStyle.colors.content
                                        else Color.Unspecified,
                                        softWrap = false,
                                        onTextLayout = { layout = it }
                                    )
                                }
                                if (rowCount != null) {
                                    Text(
                                        rowCount,
                                        Modifier.align(Alignment.CenterEnd)
                                            .graphicsLayer {
                                                translationX = (sideways.value - sideways.maxValue).toFloat()
                                            },
                                        color = if (focused) JewelTheme.globalColors.text.selected.copy(alpha = 0.7f)
                                        else JewelTheme.globalColors.text.info,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        if (menu == null) content() else ShortcutContextMenuArea(menu, content = content)
    }
}
