package baron.projectView

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import baron.actions.EntityActions
import baron.actions.menu.IconTitle
import baron.actions.Shortcuts.DUPLICATE_KEYS
import baron.actions.Shortcuts.isDuplicate
import baron.invoice.InvoiceRow
import baron.invoice.service.Shops
import baron.language.Strings.Companion.LocalStrings
import baron.projectView.FileTree.revealRows
import baron.projectView.model.FileNode
import baron.projectView.model.FileNode.Companion.MONTH_LENGTH
import baron.projectView.model.FileNode.Companion.YEAR_LENGTH
import baron.projectView.model.FileNodes.treeItems
import baron.projectView.model.TreeItem.DayFolder
import baron.projectView.model.TreeItem.MonthFolder
import baron.projectView.model.TreeItem.YearFolder
import baron.ui.BaronIcons
import org.jetbrains.jewel.foundation.lazy.tree.TreeState
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun InvoiceTree(
    invoices: List<InvoiceRow>,
    nodes: List<FileNode>,
    listState: LazyListState,
    treeState: TreeState,
    deepFilter: Boolean,
    counts: Boolean,
    selection: Set<Long>,
    onSelect: (Set<Long>) -> Unit,
    onOpen: (Set<Any>) -> Boolean,
    focusRequester: FocusRequester,
    edited: Set<Any>,
    onRollback: (List<Any>) -> Unit,
    actions: EntityActions,
    onNewInvoice: (date: String, proforma: Boolean) -> Unit,
    onDuplicateInvoice: (InvoiceRow) -> Unit,
    onCreateCollectiveInvoice: (ClosedRange<LocalDate>) -> Unit,
    onCreateShoppingList: (day: LocalDate, invoices: Set<Long>?) -> Unit,
    titleOf: (Any) -> String?,
    modifier: Modifier = Modifier,
    errors: Set<Any> = emptySet()
) {
    LaunchedEffect(selection, nodes) {
        if (treeState.selectedKeys.filterIsInstance<Long>()
                .toSet() == selection
        ) return@LaunchedEffect
        if (invoices.none { it.id in selection }) return@LaunchedEffect
        revealRows(selection, nodes, treeState, listState)
    }
    val strings = LocalStrings.current
    val folderCounts = remember(invoices) {
        listOf(InvoiceRow::year, InvoiceRow::month, InvoiceRow::date).flatMap { key ->
            invoices.groupingBy(key)
                .eachCount()
                .toList()
        }
            .toMap()
    }
    val items = remember(nodes) { treeItems(nodes) }
    fun newDate(row: Any): String {
        val folder = when (row) {
            is Long -> invoices.firstOrNull { it.id == row }?.date
            else -> row as? String
        }
        val today = LocalDate.now()
            .toString()
        return when {
            folder == null || today.startsWith(folder) -> today
            folder.length == YEAR_LENGTH -> "$folder-01-01"
            folder.length == MONTH_LENGTH -> "$folder-01"
            else -> folder
        }
    }

    fun duplicable() =
        (treeState.selectedKeys.singleOrNull() as? Long)?.let { id -> invoices.firstOrNull { it.id == id } }

    EntityTree(
        nodes,
        count = { item ->
            when (item) {
                is YearFolder -> folderCounts[item.year]
                is MonthFolder -> folderCounts[item.month]
                is DayFolder -> folderCounts[item.date]
                else -> null
            }?.takeIf { counts }
                ?.toString()
        },
        listState, treeState, deepFilter, focusRequester, edited, titleOf, onOpen, actions, onRollback,
        onSelect = { rows ->
            onSelect(
                rows.filterIsInstance<Long>()
                    .toSet()
            )
        },
        modifier = modifier,
        errors = errors,
        onPreviewKey = { isDuplicate(it) && duplicable()?.let(onDuplicateInvoice) != null }
    ) { close ->
        val row = treeState.selectedKeys.singleOrNull()
        val date = row?.let(::newDate) ?: LocalDate.now()
            .toString()
        selectableItem(
            false,
            BaronIcons.Invoice,
            onClick = { close(); onNewInvoice(date, false) }) { Text(strings.message("invoices.new")) }
        selectableItem(false, onClick = { close(); onNewInvoice(date, true) }) {
            IconTitle(BaronIcons.ProformaFile) {
                Text(strings.message("invoices.new.proforma"), Modifier.testTag("invoices.new.proforma"))
            }
        }
        separator()
        val folder = row?.let(items::get)
        val collectivePeriod = when (folder) {
            is MonthFolder -> runCatching { YearMonth.parse(folder.month) }.getOrNull()
                ?.takeIf { invoices.any { it.proforma && it.month == folder.month } }
                ?.let { it.atDay(1)..it.atEndOfMonth() }

            is DayFolder -> runCatching { LocalDate.parse(folder.date) }.getOrNull()
                ?.takeIf { invoices.any { it.proforma && it.date == folder.date } }
                ?.let { it..it }

            else -> null
        }
        collectivePeriod?.let { period ->
            selectableItem(
                false,
                onClick = {
                    close()
                    onCreateCollectiveInvoice(period)
                }) { Text(strings.message("collective.invoice.create")) }
        }
        val picked = treeState.selectedKeys.filterIsInstance<Long>()
            .toSet()
            .takeIf { it.size == treeState.selectedKeys.size }
        val pickedDate = invoices.filter { it.id in picked.orEmpty() }
            .map { it.date }
            .distinct()
            .singleOrNull()
        val shoppingDay = ((folder as? DayFolder)?.date ?: pickedDate)
            ?.takeIf { Shops.enabled }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        shoppingDay?.let { day ->
            selectableItem(
                false,
                onClick = {
                    close()
                    onCreateShoppingList(day, picked)
                }) { Text(strings.message("shopping.list.create")) }
        }
        if (collectivePeriod != null || shoppingDay != null) separator()
        duplicable()?.let { source ->
            selectableItem(
                false,
                keybinding = DUPLICATE_KEYS,
                onClick = { close(); onDuplicateInvoice(source) }) {
                Text(strings.message("invoice.duplicate"), Modifier.testTag("invoice.duplicate"))
            }
            separator()
        }
    }
}
