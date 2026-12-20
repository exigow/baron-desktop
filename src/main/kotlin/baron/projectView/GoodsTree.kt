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
import baron.actions.Shortcuts.PRICE_STATISTICS_KEYS
import baron.actions.Shortcuts.isCopy
import baron.actions.Shortcuts.isPriceStatistics
import baron.cost.price.Good
import baron.cost.price.PriceTarget
import baron.language.Strings.Companion.LocalStrings
import baron.projectView.FileTree.treeRowText
import baron.projectView.model.FileNode
import baron.projectView.model.TreeItem.GoodLeaf
import baron.projectView.model.TreeItem.SellerItem
import baron.ui.BaronIcons
import baron.util.SystemClipboard.copyToClipboard
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Text

@Composable
fun GoodsTree(
    goods: List<Good>?,
    nodes: List<FileNode>,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    counts: Boolean,
    focusRequester: FocusRequester,
    onShowStatistics: (List<PriceTarget>) -> Unit,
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
                strings.message(if (goods == null) "cost.items.loading" else "goods.empty"),
                Modifier.padding(16.dp),
                color = JewelTheme.globalColors.text.info,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    LaunchedEffect(nodes) {
        if (treeState.selectedKeys.isEmpty()) treeState.selectedKeys = setOf(nodes.first().id)
    }
    val byProduct = remember(goods) { goods.orEmpty().associateBy<Good, Any> { it.product } }
    fun selected(rows: Set<Any> = treeState.selectedKeys) =
        rows.mapNotNull(byProduct::get)

    fun copy(): Boolean {
        val copied = selected().ifEmpty { return false }
        copyToClipboard(copied.joinToString("\n") { it.name })
        return true
    }

    fun show(rows: Set<Any> = treeState.selectedKeys): Boolean {
        val shown = selected(rows).ifEmpty { return false }
        onShowStatistics(shown.map { it.target })
        return true
    }
    FileTree(
        nodes, listState, treeState, focusRequester,
        text = { treeRowText(it, strings) { null } },
        deepFilter = deepFilter,
        onOpen = ::show,
        modifier = modifier,
        count = { item ->
            when (item) {
                is GoodLeaf -> item.good.purchases
                is SellerItem -> item.purchases
                else -> null
            }?.takeIf { counts }
                ?.toString()
        },
        onPreviewKey = { isCopy(it) && copy() || isPriceStatistics(it) && show() }
    ) { close ->
        selectableItem(
            false,
            BaronIcons.ShowStatistics,
            PRICE_STATISTICS_KEYS,
            enabled = selected().isNotEmpty(),
            onClick = { close(); show() }) {
            Text(strings.message("statistics.show"))
        }
        selectableItem(
            false,
            BaronIcons.Copy,
            COPY_KEYS,
            enabled = selected().isNotEmpty(),
            onClick = { close(); copy() }) {
            Text(strings.message("tree.copy"))
        }
    }
}
