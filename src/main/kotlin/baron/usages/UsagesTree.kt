package baron.usages

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import baron.invoice.InvoiceRow
import baron.language.Strings.Companion.LocalStrings
import baron.projectView.FileTree
import baron.projectView.FileTree.treeRowText
import baron.projectView.model.FileNode
import baron.projectView.model.FileNodes.parentRows
import baron.projectView.model.TreeItem.ClientFolder
import baron.projectView.model.TreeItem.InvoiceLeaf
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text
import java.time.LocalDate

@Composable
fun UsagesTree(
    nodes: List<FileNode>,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    focusRequester: FocusRequester,
    edited: Set<Any>,
    titleOf: (Any) -> String?,
    onOpen: (List<Pair<InvoiceRow, Any>>) -> Unit,
    modifier: Modifier = Modifier,
    errors: Set<Any> = emptySet()
) {
    val strings = LocalStrings.current
    if (nodes.isEmpty()) {
        Box(
            modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .focusable(), contentAlignment = Alignment.Center
        ) {
            Text(
                strings.message("usages.empty"),
                Modifier.padding(16.dp),
                color = JewelTheme.globalColors.text.info,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    val today = remember { LocalDate.now() }
    val invoices = remember(nodes) {
        fun leaves(nodes: List<FileNode>): List<FileNode> =
            nodes.flatMap { it.children?.let(::leaves) ?: listOf(it) }
        leaves(nodes).mapNotNull { (it.item as? InvoiceLeaf)?.invoice }
            .associateBy { it.id }
    }
    val parents = remember(nodes) { parentRows(nodes) }
    FileTree(
        nodes, listState, treeState, focusRequester,
        text = { treeRowText(it, strings, titleOf) },
        deepFilter = deepFilter,
        modifier = modifier,
        onOpen = { rows ->
            rows.mapNotNull { row -> invoices[row]?.let { it to generateSequence(row, parents::get).last() } }
                .also { if (it.isNotEmpty()) onOpen(it) }
                .isNotEmpty()
        },
        edited = edited,
        errors = errors,
        hint = { item ->
            when (item) {
                is InvoiceLeaf -> strings.dates.elapsed(item.invoice.date, today)
                is ClientFolder -> strings.dates.elapsed(item.lastUsage, today)
                else -> null
            }
        }
    )
}
