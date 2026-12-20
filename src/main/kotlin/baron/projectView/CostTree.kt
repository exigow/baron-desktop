package baron.projectView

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
import baron.actions.Shortcuts.COPY_KEYS
import baron.actions.Shortcuts.isCopy
import baron.cost.CostRow
import baron.cost.CostTab
import baron.language.Strings.Companion.LocalStrings
import baron.projectView.FileTree.treeRowText
import baron.projectView.model.FileNode
import baron.projectView.model.TreeItem.DayFolder
import baron.projectView.model.TreeItem.MonthFolder
import baron.projectView.model.TreeItem.YearFolder
import baron.ui.BaronIcons
import baron.util.SystemClipboard.copyToClipboard
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text

@Composable
fun CostTree(
    costs: List<CostRow>,
    nodes: List<FileNode>,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    counts: Boolean,
    focusRequester: FocusRequester,
    onOpen: (Set<Any>) -> Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    if (nodes.isEmpty()) {
        Box(
            modifier.fillMaxSize()
                .focusRequester(focusRequester)
                .focusable(), contentAlignment = Alignment.Center
        ) {
            Text(
                strings.message("costs.empty"),
                Modifier.padding(16.dp),
                color = JewelTheme.globalColors.text.info,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    val folderCounts = remember(costs) {
        listOf(CostRow::year, CostRow::month, CostRow::date).flatMap { key ->
            costs.groupingBy(key)
                .eachCount()
                .toList()
        }
            .toMap()
    }
    LaunchedEffect(nodes) {
        if (treeState.selectedKeys.isEmpty()) treeState.selectedKeys = setOf(nodes.first().id)
    }
    val titles = remember(costs) { costs.associate { CostTab(it.uuid) to it.title } }
    fun names() =
        treeState.selectedKeys.mapNotNull(titles::get)

    fun copy(): Boolean {
        val copied = names().ifEmpty { return false }
        copyToClipboard(copied.joinToString("\n"))
        return true
    }
    FileTree(
        nodes, listState, treeState, focusRequester,
        text = { treeRowText(it, strings) { null } },
        deepFilter = deepFilter,
        onOpen = onOpen,
        modifier = modifier,
        count = { item ->
            when (item) {
                is YearFolder -> folderCounts[item.year]
                is MonthFolder -> folderCounts[item.month]
                is DayFolder -> folderCounts[item.date]
                else -> null
            }?.takeIf { counts }
                ?.toString()
        },
        onPreviewKey = { isCopy(it) && copy() }
    ) { close ->
        selectableItem(
            false,
            BaronIcons.Copy,
            COPY_KEYS,
            enabled = names().isNotEmpty(),
            onClick = { close(); copy() }) {
            Text(strings.message("tree.copy"))
        }
    }
}
