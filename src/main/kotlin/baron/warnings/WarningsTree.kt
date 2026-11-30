package baron.warnings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings
import baron.projectView.FileTree
import baron.projectView.FileTree.treeRowText
import baron.projectView.model.FileNode
import baron.projectView.model.FileNodes.folderRows
import baron.projectView.model.TreeItem.WarningLeaf
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text

@Composable
fun WarningsTree(
    nodes: List<FileNode>,
    warnings: Map<Any, List<Warning>>,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    expandAll: Boolean,
    counts: Boolean,
    focusRequester: FocusRequester,
    edited: Set<Any>,
    empty: String,
    titleOf: (Any) -> String?,
    onOpen: (Any, Warning) -> Unit,
    modifier: Modifier = Modifier,
    errors: Set<Any> = emptySet()
) {
    val strings = LocalStrings.current
    val expanded = remember(treeState) { mutableSetOf<Any>() }
    LaunchedEffect(nodes) {
        val folders = if (expandAll) folderRows(nodes) else nodes.map { it.id }
        treeState.openNodes = treeState.openNodes + (folders - expanded)
        expanded.addAll(folders)
    }
    val warningCounts = remember(nodes) {
        buildMap {
            fun visit(node: FileNode): Int {
                if (node.item is WarningLeaf) return 1
                return node.children.orEmpty()
                    .sumOf(::visit)
                    .also { put(node.item, it) }
            }
            nodes.forEach(::visit)
        }
    }
    if (nodes.all { warningCounts[it.item] == 0 }) {
        Box(
            modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .focusable(), contentAlignment = Alignment.Center
        ) {
            Text(
                empty,
                Modifier.padding(16.dp),
                color = JewelTheme.globalColors.text.info,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    FileTree(
        nodes, listState, treeState, focusRequester,
        text = { treeRowText(it, strings, titleOf) },
        deepFilter = deepFilter,
        modifier = modifier,
        onOpen = { rows ->
            val key = rows.singleOrNull() as? WarningKey
            val warning = key?.let { warnings[it.tab]?.getOrNull(it.index) }
            if (key != null && warning != null) onOpen(key.tab, warning)
            warning != null
        },
        edited = edited,
        errors = errors,
        hint = { item ->
            warningCounts[item]?.takeIf { counts }
                ?.toString()
        }
    )
}
