package baron.projectView

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEvent
import baron.actions.Shortcuts.COPY_KEYS
import baron.actions.Shortcuts.FIND_USAGES_KEYS
import baron.actions.Shortcuts.isCopy
import baron.actions.Shortcuts.isFindUsages
import baron.client.ClientTab
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductTab
import baron.projectView.FileTree.treeRowText
import baron.projectView.model.FileNode
import baron.projectView.model.TreeItem
import baron.projectView.model.TreeItem.InvoiceLeaf
import baron.ui.BaronIcons
import baron.util.SystemClipboard.copyToClipboard
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.ui.component.MenuScope
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator

@Composable
fun EntityTree(
    nodes: List<FileNode>,
    count: (TreeItem) -> String?,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    focusRequester: FocusRequester,
    edited: Set<Any>,
    titleOf: (Any) -> String?,
    onOpen: (Set<Any>) -> Boolean,
    onFindUsages: (List<Any>) -> Unit,
    onRollback: (List<Any>) -> Unit,
    onShowStatistics: (List<Any>) -> Unit,
    modifier: Modifier = Modifier,
    onSelect: (Set<Any>) -> Unit = {},
    onPreviewKey: (KeyEvent) -> Boolean = { false },
    errors: Set<Any> = emptySet(),
    menu: MenuScope.(close: () -> Unit) -> Unit = {}
) {
    val strings = LocalStrings.current
    fun leaves(nodes: List<FileNode>): List<FileNode> =
        nodes.flatMap { it.children?.let(::leaves) ?: listOf(it) }

    fun selected() =
        leaves(nodes).filter { it.id in treeState.selectedKeys }

    fun names() =
        selected().map { (it.id as? ClientTab)?.let(titleOf) ?: treeRowText(it.item, strings, titleOf) }

    fun usable() =
        selected().mapNotNull { node ->
            (node.item as? InvoiceLeaf)?.invoice?.clientData?.let { ClientTab(it.id) }
                ?: node.id.takeIf { it is ClientTab || it is ProductTab }
        }
            .distinct()

    fun measurable() =
        selected().map { it.id }
            .filter { it is ClientTab || it is ProductTab }
            .takeIf { rows -> rows.all { it is ClientTab } || rows.all { it is ProductTab } }
            .orEmpty()

    fun covered(nodes: List<FileNode>): List<Any> =
        nodes.flatMap {
            if (it.id in treeState.selectedKeys) leaves(listOf(it)).map { leaf -> leaf.id }
            else covered(it.children.orEmpty())
        }
            .filter { it in edited }

    fun run(rows: List<Any>, action: (List<Any>) -> Unit): Boolean {
        action(rows.ifEmpty { return false })
        return true
    }
    FileTree(
        nodes, listState, treeState, focusRequester,
        text = { treeRowText(it, strings, titleOf) },
        deepFilter = deepFilter,
        onOpen = onOpen,
        modifier = modifier,
        onPreviewKey = {
            onPreviewKey(it) || when {
                isFindUsages(it) -> run(usable(), onFindUsages)
                isCopy(it) -> run(names()) { copied -> copyToClipboard(copied.joinToString("\n")) }
                else -> false
            }
        },
        edited = edited,
        errors = errors,
        count = count,
        onSelect = onSelect
    ) { close ->
        val rows = usable()
        val copied = names()
        val toRollBack = covered(nodes)
        val shown = measurable()
        menu(close)
        selectableItem(
            false,
            BaronIcons.Copy,
            COPY_KEYS,
            enabled = copied.isNotEmpty(),
            onClick = { close(); copyToClipboard(copied.joinToString("\n")) }) {
            Text(strings.message("tree.copy"))
        }
        selectableItem(
            false,
            BaronIcons.FindUsages,
            FIND_USAGES_KEYS,
            enabled = rows.isNotEmpty(),
            onClick = { close(); onFindUsages(rows) }) {
            Text(strings.message("usages.find"))
        }
        selectableItem(
            false,
            BaronIcons.ShowStatistics,
            enabled = shown.isNotEmpty(),
            onClick = { close(); onShowStatistics(shown) }) {
            Text(strings.message("statistics.show"))
        }
        separator()
        selectableItem(
            false,
            BaronIcons.Rollback,
            enabled = toRollBack.isNotEmpty(),
            onClick = { close(); onRollback(toRollBack) }) {
            Text(strings.message("rollback.action"))
        }
    }
}
