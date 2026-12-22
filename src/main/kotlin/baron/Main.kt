package baron

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import baron.Main.AUTO_SYNC_GAP
import baron.Main.AUTO_SYNC_INTERVAL
import baron.Main.FRAMES_UNTIL_LAID_OUT
import baron.TabNames.tabKey
import baron.TabNames.tabName
import baron.actions.EntityActions
import baron.actions.SendShortcut
import baron.actions.Shortcuts.isRecentFiles
import baron.actions.Shortcuts.isSave
import baron.actions.menu.IconTitle
import baron.actions.menu.MainMenu
import baron.actions.menu.MenuEntry
import baron.client.ClientDetails.clientText
import baron.client.ClientDetails.editedClient
import baron.client.ClientEdits
import baron.client.ClientIcon
import baron.client.ClientName
import baron.client.ClientRow
import baron.client.ClientTab
import baron.completion.CompletionFilter.matchedChars
import baron.cost.CostIcon
import baron.cost.CostTab
import baron.cost.price.Goods
import baron.cost.price.PriceSummary
import baron.cost.price.PriceTarget
import baron.cost.price.Purchase
import baron.cost.sync.CostSync
import baron.editor.EditorReference
import baron.editor.Settled.SETTLE_DELAY_MILLIS
import baron.editor.rememberSettled
import baron.editor.tabs.EditorTabs
import baron.editor.tabs.EditorTabs.Companion.TAB_TITLE_WIDTH
import baron.editor.tabs.TabActionsButton
import baron.edits.ClientBinding
import baron.edits.Edit
import baron.edits.NewRows
import baron.infakt.InfaktKeys.loadedApiKey
import baron.infakt.error.BlamesKey.blamesKey
import baron.invoice.ClientReference
import baron.invoice.CollectiveInvoicePrompt
import baron.invoice.InvoiceCaret.clientLineStart
import baron.invoice.InvoiceCaret.serviceLineStart
import baron.invoice.InvoiceEdits
import baron.invoice.InvoiceField
import baron.invoice.InvoiceField.Companion.editedDate
import baron.invoice.InvoiceIcon
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.CLIENT_ROW
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.invoice.InvoiceText.NUMBER_ROW
import baron.invoice.InvoiceText.detailsText
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.issueDateOf
import baron.invoice.InvoiceText.money
import baron.invoice.InvoiceText.numberOf
import baron.invoice.InvoiceText.quantity
import baron.invoice.PaymentMethodMigration.withPaymentMethod
import baron.invoice.PaymentMethods
import baron.invoice.PaymentTerm
import baron.invoice.ShoppingList
import baron.invoice.ShoppingListXlsx
import baron.invoice.VatColumnMigration.migrated
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.invoice.service.Shops
import baron.invoice.service.VatRates
import baron.language.Strings.Companion.LocalStrings
import baron.notifications.NotificationAction
import baron.notifications.NotificationBalloons
import baron.notifications.Notifications
import baron.product.ProductDetails.editedProduct
import baron.product.ProductEdits
import baron.product.ProductIcon
import baron.product.ProductRow
import baron.product.ProductTab
import baron.projectView.FileTree.revealRows
import baron.projectView.FileTree.treeRowName
import baron.projectView.CostTree
import baron.projectView.EntityTree
import baron.projectView.FileTreeActions
import baron.projectView.GoodsTree
import baron.projectView.InvoiceTree
import baron.projectView.TreeAction
import baron.projectView.model.FileNode
import baron.projectView.model.FileNode.Companion.calendarNodes
import baron.projectView.model.FileNode.Companion.clientNodes
import baron.projectView.model.FileNode.Companion.costNodes
import baron.projectView.model.FileNode.Companion.goodNodes
import baron.projectView.model.FileNode.Companion.productNodes
import baron.projectView.model.FileNode.Companion.usageNodes
import baron.projectView.model.FileNode.Companion.warningNodes
import baron.projectView.model.FileNodes.treeRows
import baron.projectView.model.TreeItem.CalendarFolder
import baron.projectView.model.TreeItem.ClientLeaf
import baron.projectView.model.TreeItem.ClientsFolder
import baron.projectView.model.TreeItem.InvoiceLeaf
import baron.projectView.model.TreeItem.ProductLeaf
import baron.projectView.model.TreeItem.ProductsFolder
import baron.recentFiles.RecentFiles
import baron.recentFiles.RecentFilesLookup
import baron.settings.InvoiceEditorPrompt
import baron.settings.Settings
import baron.settings.Settings.Companion.SAVE_DELAY_MILLIS
import baron.settings.Settings.Companion.toggled
import baron.settings.SettingsState
import baron.settings.apiKey.ApiKeyPrompt
import baron.settings.apiKey.ApiKeyPromptState
import baron.statistics.IncomeSeries.Companion.clientIncome
import baron.statistics.IncomeSeries.Companion.productIncome
import baron.statistics.IncomeSeries.Companion.seriesGroups
import baron.statistics.ChartSource
import baron.statistics.IncomeStatistics
import baron.statistics.PriceStatistics
import baron.statistics.SeriesMark
import baron.statistics.StatisticsTabs
import baron.sync.Drafts
import baron.sync.InvoiceCommit
import baron.sync.Sync
import baron.sync.SyncSavePrompt
import baron.sync.SyncStatusBar
import baron.sync.cache.RowIds
import baron.sync.conflict.InvoiceConflict
import baron.sync.error.SyncFailure.failure
import baron.toolWindow.FocusTargets
import baron.toolWindow.ToolWindow
import baron.toolWindow.ToolWindowArea
import baron.toolWindow.ToolWindowLayout
import baron.toolWindow.ToolWindowTab
import baron.toolWindow.dock.DockAction
import baron.toolWindow.dock.DockMenuButton
import baron.toolWindow.dock.DockSeparator
import baron.ui.BaronIcons
import baron.ui.Confirmation
import baron.ui.Prompt
import baron.updates.Updates
import baron.usages.ServiceUsage.Companion.serviceUsages
import baron.usages.UsageTabs
import baron.usages.UsagesTree
import baron.util.PolishOrder
import baron.util.SaveDialog
import baron.warnings.Severity
import baron.warnings.Warning
import baron.warnings.WarningContributor
import baron.warnings.WarningContributor.Companion.clientWarnings
import baron.warnings.WarningContributor.Companion.invoiceWarnings
import baron.warnings.WarningsPrompt
import baron.warnings.WarningsTab
import baron.warnings.WarningsTree
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.jewel.foundation.lazy.tree.rememberTreeState
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Orientation
import org.jetbrains.jewel.ui.component.Divider
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator
import org.jetbrains.skia.PixelGeometry
import org.jetbrains.skiko.SkiaLayer
import org.slf4j.LoggerFactory
import java.awt.Component
import java.awt.Container
import java.awt.event.KeyEvent
import java.io.PrintStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.writeBytes
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

object Main {
    val AUTO_SYNC_INTERVAL = 5.minutes
    val AUTO_SYNC_GAP = 1.minutes
    const val FRAMES_UNTIL_LAID_OUT = 2
    private val LOG = LoggerFactory.getLogger(Main::class.java)

    @JvmStatic
    fun main(args: Array<String>) {
        LOG.info("Application {} started", AppVersion.VALUE)
        quietForeignClipboardTypes()
        var savedSettings = Settings.load()
        Runtime.getRuntime()
            .addShutdownHook(Thread { savedSettings.flush() })

        application {
            val scope = rememberCoroutineScope()
            var state by remember { mutableStateOf(AppState.load(savedSettings, scope)) }
            val focus = state.focus
            Window(
                onCloseRequest = ::exitApplication,
                title = "inFakt invoices",
                state = rememberWindowState(width = 1200.dp, height = 800.dp),
                onPreviewKeyEvent = { previewKey(it, state) },
                onKeyEvent = {
                    val hit = it.type == KeyEventType.KeyDown && it.key == Key.Escape
                    if (hit) focus.editor.requestFocus()
                    hit
                }
            ) {
                remember { subpixelText(window) }
                key(state) {
                    state.Content(onReset = {
                        scope.launch {
                            val erased = runCatching { withContext(Dispatchers.IO) { state.erase() } }
                            savedSettings = Settings.load()
                            state = AppState.load(savedSettings, scope)
                            erased.onFailure { e ->
                                state.notifications.error({ message("settings.reset.failed") }) {
                                    failure(
                                        e
                                    )
                                }
                            }
                        }
                    })
                }
            }
        }
    }

    fun quietForeignClipboardTypes() {
        System.setErr(object : PrintStream(System.err, true) {
            override fun println(x: String?) {
                if (x?.contains("\"while constructing DataFlavor for: ") != true) super.println(x)
            }
        })
    }

    fun subpixelText(window: Container) {
        fun find(c: Component): SkiaLayer? =
            c as? SkiaLayer ?: (c as? Container)?.components?.firstNotNullOfOrNull(::find)

        val layer = find(window) ?: return
        SkiaLayer::class.java.getDeclaredField("pixelGeometry")
            .apply { isAccessible = true }
            .set(layer, PixelGeometry.RGB_H)
    }

    private fun previewKey(event: ComposeKeyEvent, state: AppState): Boolean {
        val typed = event.awtEventOrNull?.takeIf { e -> e.id == KeyEvent.KEY_TYPED }
        return when {
            typed != null -> typed.isAltDown && !typed.isControlDown && !typed.isAltGraphDown
            event.type != KeyEventType.KeyDown -> false
            else -> keyDown(event, state)
        }
    }

    private fun keyDown(event: ComposeKeyEvent, state: AppState): Boolean {
        val alt = event.isAltPressed && !event.isCtrlPressed && !event.isShiftPressed
        val window = ToolWindow.entries.find { w -> alt && w.key == event.key }
        return when {
            isSave(event) -> {
                state.send.action()
                true
            }

            event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed && event.key == Key.Escape ->
                hideFocused(state)

            window != null -> {
                toggle(window, state)
                true
            }

            alt -> openMenu(event, state)
            else -> false
        }
    }

    private fun hideFocused(state: AppState): Boolean {
        val active = state.toolWindows.focused ?: return false
        state.toolWindows.hide(active)
        state.focus.editor.requestFocus()
        return true
    }

    private fun toggle(window: ToolWindow, state: AppState) {
        if (state.toolWindows.focused == window) {
            state.toolWindows.hide(window)
            state.focus.editor.requestFocus()
        } else state.toolWindows.activate(window)
    }

    private fun openMenu(event: ComposeKeyEvent, state: AppState): Boolean {
        val strings = state.settings.language.strings
        state.menu.open = MenuEntry.entries.find { entry ->
            entry.title(strings)
                .matches(event.key)
        }
            ?: return false
        return true
    }
}

@Composable
fun App(
    sync: Sync,
    costs: CostSync,
    settings: Settings,
    updates: Updates,
    focus: FocusTargets,
    menu: MainMenu,
    send: SendShortcut,
    notifications: Notifications,
    apiKeyPrompt: ApiKeyPromptState,
    toolWindows: ToolWindowLayout,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val preferences = settings.preferences
    val newInvoices = remember { NewRows(settings.workspace.newInvoices, InvoiceRow::id) }
    LaunchedEffect(newInvoices) {
        snapshotFlow { newInvoices.rows }.collect { rows ->
            settings.keep {
                it.copy(
                    newInvoices = rows
                )
            }
        }
    }
    val newClients = remember { NewRows(settings.workspace.newClients, ClientRow::id) }
    LaunchedEffect(newClients) {
        snapshotFlow { newClients.rows }.collect { rows -> settings.keep { it.copy(newClients = rows) } }
    }
    val newProducts = remember { NewRows(settings.workspace.newProducts, ProductRow::id) }
    LaunchedEffect(newProducts) {
        snapshotFlow { newProducts.rows }.collect { rows ->
            settings.keep {
                it.copy(
                    newProducts = rows
                )
            }
        }
    }
    LaunchedEffect(toolWindows) {
        snapshotFlow { toolWindows.encode() }.collectLatest { layout ->
            delay(SAVE_DELAY_MILLIS)
            settings.keep { it.copy(toolWindows = layout) }
        }
    }
    val invoices = remember(
        sync.invoices,
        newInvoices.rows
    ) { (newInvoices.rows.reversed() + sync.invoices).sortedByDescending { it.date } }
    val clientsById = remember(invoices, sync.clients, newClients.rows) {
        val synced = sync.clients.associateBy { it.id }
        val invoiced = invoices.filter { it.id >= 0 }
            .mapNotNull { it.clientData }
            .distinctBy { it.id }
            .filter { synced[it.id]?.name.isNullOrBlank() }
            .associate { it.id to it.copy(note = synced[it.id]?.note.orEmpty()) }
        synced.filterValues { it.name.isNotBlank() } + invoiced + newClients.rows.associateBy { it.id }
    }
    val productsById = remember(sync.products, newProducts.rows) {
        sync.products.distinctBy { it.line.name }
            .associateBy { it.id } + newProducts.rows.associateBy { it.id }
    }
    val clientEdits = remember { ClientEdits(settings.workspace.clientEdits) }
    LaunchedEffect(clientEdits) {
        snapshotFlow { clientEdits.all() }.collectLatest { all ->
            settings.keepLater {
                it.copy(
                    clientEdits = all
                )
            }
        }
    }
    LaunchedEffect(clientEdits, clientsById) { clientEdits.settle(clientsById.values) }
    val productEdits = remember { ProductEdits(settings.workspace.productEdits) }
    LaunchedEffect(productEdits) {
        snapshotFlow { productEdits.all() }.collectLatest { all ->
            settings.keepLater {
                it.copy(
                    productEdits = all
                )
            }
        }
    }
    LaunchedEffect(productEdits, productsById) { productEdits.settle(productsById.values) }
    val draftClients by rememberSettled(newClients.rows.map { editedClient(it, clientEdits.text(it)) })
    val knownClients = remember(clientsById, draftClients) {
        clientsById + draftClients.filter { it.id in clientsById }
            .associateBy { it.id }
    }
    val clientReference = remember(knownClients) { ClientReference(knownClients.values) }
    val draftProducts by rememberSettled(newProducts.rows.map { editedProduct(it, productEdits.text(it)) })
    val knownProducts = remember(productsById, draftProducts) {
        productsById + draftProducts.filter { it.id in productsById }
            .associateBy { it.id }
    }
    val productsByName = remember(knownProducts) {
        knownProducts.values.filter { it.line.name.isNotBlank() }
            .associateBy { it.line.name.trim() }
    }
    val costsById = remember(costs.costs) { costs.costs.associateBy { CostTab(it.uuid) } }
    val tabs = remember {
        val cached =
            invoices.map { it.id }
                .toSet() + clientsById.keys.map(::ClientTab) + productsById.keys.map(::ProductTab) + costsById.keys
        val saved = settings.workspace
        val ids = saved.openTabs.mapNotNull(::tabKey)
            .filter { it in cached }
        val carets = saved.carets.mapNotNull { (name, range) ->
            val (start, end) = range.takeIf { it.size == 2 } ?: return@mapNotNull null
            tabKey(name)?.takeIf { it in ids }
                ?.let { it to TextRange(start, end) }
        }
        EditorTabs(
            ids,
            saved.activeTab?.let(::tabKey)
                ?.takeIf { it in cached },
            carets.toMap(),
            saved.recentTabs.mapNotNull(::tabKey)
                .filter { it in cached }
        )
    }
    LaunchedEffect(tabs) {
        snapshotFlow { tabs.history }.collect { ids ->
            settings.keep {
                it.copy(
                    recentTabs = ids.map(
                        ::tabName
                    )
                )
            }
        }
    }
    LaunchedEffect(tabs) {
        snapshotFlow { tabs.ids to tabs.last }.collect { (ids, active) ->
            settings.keep { it.copy(openTabs = ids.map(::tabName), activeTab = active?.let(::tabName)) }
        }
    }
    LaunchedEffect(tabs) {
        snapshotFlow { tabs.carets.toMap() }.collectLatest { carets ->
            settings.keepLater {
                it.copy(carets = carets.entries.associate { (id, range) ->
                    tabName(id) to listOf(
                        range.start,
                        range.end
                    )
                })
            }
        }
    }
    val windowInfo = LocalWindowInfo.current
    LaunchedEffect(settings) { snapshotFlow { windowInfo.isWindowFocused }.collect { if (it) settings.reload() } }
    LaunchedEffect(updates) { if (settings.preferences.checkForUpdates) updates.check(manual = false) }
    LaunchedEffect(sync) {
        while (true) {
            sync.syncChanges()
            withTimeoutOrNull(AUTO_SYNC_INTERVAL) {
                delay(AUTO_SYNC_GAP)
                snapshotFlow { windowInfo.isWindowFocused }.first { !it }
                snapshotFlow { windowInfo.isWindowFocused }.first { it }
            }
        }
    }
    LaunchedEffect(costs, sync.syncedAt) { if (sync.syncedAt != null) costs.syncChanges() }
    LaunchedEffect(focus) {
        snapshotFlow { windowInfo.isWindowFocused }.first { it }
        repeat(FRAMES_UNTIL_LAID_OUT) { withFrameNanos {} }
        val editor =
            settings.workspace.editorFocused && tabs.ids.isNotEmpty() || ToolWindow.Invoices !in toolWindows.visible
        if (editor) focus.editor.requestFocus() else focus.tree.requestFocus()
    }
    val usages = remember(invoices) { serviceUsages(invoices) }
    val serviceCounts = remember(usages) { usages.associate { it.name to it.count } }
    val productLines = remember(sync.products, knownProducts) {
        sync.products.map { it.line } + knownProducts.values.filter { it.id < 0 && it.line.name.isNotBlank() }
            .map { it.line }
    }
    val vatRates = remember(invoices, productLines) { VatRates.of(invoices, productLines) }
    val products = remember(knownProducts) {
        knownProducts.values.map { it.line.name }
            .filter { it.isNotBlank() }
    }
    val productCounts = remember(products, serviceCounts) { products.associateWith { serviceCounts[it] ?: 0 } }
    val productsByCount = ToolWindow.Products in preferences.sortByCount
    val productRows = remember(productsById, productCounts, productsByCount) {
        productsById.values.sortedWith(
            compareBy<ProductRow> { minOf(it.id, 0) }
                .thenByDescending { if (productsByCount) productCounts[it.line.name] ?: 0 else 0 }
                .thenBy(PolishOrder) { it.line.name }
        )
    }
    val clientCounts = remember(invoices) {
        invoices.mapNotNull { it.clientData?.id }
            .groupingBy { it }
            .eachCount()
    }
    val clientsByCount = ToolWindow.Clients in preferences.sortByCount
    val clientRows = remember(clientsById, clientCounts, clientsByCount) {
        clientsById.values.sortedWith(
            compareBy<ClientRow> { minOf(it.id, 0) }
                .thenByDescending { if (clientsByCount) clientCounts[it.id] ?: 0 else 0 }
                .thenBy(PolishOrder) { it.name }
        )
    }
    val edits = remember {
        InvoiceEdits(invoices.mapNotNull { inv ->
            settings.workspace.invoiceEdits[inv.id]?.let { migrated(withPaymentMethod(it, inv), inv) }
                ?.takeIf { it.text != detailsText(inv) }
                ?.let { inv.id to it }
        }
            .toMap())
    }
    val editedNumbers by remember {
        derivedStateOf {
            edits.all()
                .mapValues { numberOf(it.value.text) }
        }
    }
    val settledNumbers by rememberSettled(editedNumbers)
    val invoiceTitles =
        remember(invoices, settledNumbers, strings) { invoices.associate { it.id to edits.title(it, strings) } }
    val calendarNodes =
        remember(invoices, invoiceTitles) { calendarNodes(invoices, { invoiceTitles[it.id] ?: it.number }) }
    val clientNodes = remember(clientRows) { clientNodes(clientRows) }
    val productNodes = remember(productRows) { productNodes(productRows) }
    val costNodes = remember(costs.costs) { costNodes(costs.costs) }
    val invoiceTreeRows = remember(calendarNodes) { treeRows(calendarNodes) }
    val clientTreeRows = remember(clientNodes) { treeRows(clientNodes) }
    val productTreeRows = remember(productNodes) { treeRows(productNodes) }
    val costTreeRows = remember(costNodes) { treeRows(costNodes) }
    val restoredRows = remember {
        val open = settings.workspace.openFolders.toSet()
        val selected = settings.workspace.selectedRows.toSet()
        listOf(invoiceTreeRows, clientTreeRows, productTreeRows, costTreeRows).map { rows ->
            rows.filter { treeRowName(it) in open }
                .toSet() to rows.filter { treeRowName(it) in selected }
                .toSet()
        }
    }
    var selection by remember {
        mutableStateOf(
            restoredRows.first().second.ifEmpty { setOfNotNull(invoices.firstOrNull()?.id) }
                .filterIsInstance<Long>()
                .toSet()
        )
    }
    val treeList = rememberLazyListState()
    val treeState = rememberTreeState(treeList)
    val clientsList = rememberLazyListState()
    val clientsTree = rememberTreeState(clientsList)
    val productsList = rememberLazyListState()
    val productsTree = rememberTreeState(productsList)
    val costsList = rememberLazyListState()
    val costsTree = rememberTreeState(costsList)
    val entityTrees = listOf(treeState, clientsTree, productsTree, costsTree)
    val usageTabs = remember { UsageTabs() }
    val statisticsTabs = remember { StatisticsTabs() }
    val statisticsGroups = remember(statisticsTabs.active) {
        statisticsTabs.active?.let(::seriesGroups)
    }
    val purchases by produceState<List<Purchase>?>(null, costs.costs) { value = costs.purchases() }
    val goods = remember(purchases) { purchases?.let(Goods::of) }
    val selectedPrices = statisticsTabs.active?.filterIsInstance<PriceTarget>()
        ?.takeIf { it.isNotEmpty() }
    val priceTargets = remember(selectedPrices, goods) {
        selectedPrices?.let { Goods.mostBought(it, goods.orEmpty(), SeriesMark.LIMIT) }
    }
    val sellerNames = remember(costs.costs) {
        costs.costs.asReversed()
            .associate { it.sellerTaxCode.trim() to ClientName.stem(it.seller) }
    }
    val goodNodes = remember(goods, sellerNames) { goodNodes(goods.orEmpty(), sellerNames) }
    val goodsList = rememberLazyListState()
    val goodsTree = rememberTreeState(goodsList)
    val prices = remember(purchases, priceTargets) {
        priceTargets?.let { targets -> purchases?.let { bought -> targets.mapNotNull { PriceSummary.of(bought, it) } } }
    }
    val income = remember(statisticsGroups, invoices, productsById) {
        statisticsGroups?.let { groups ->
            val clients = groups.map { group ->
                group.filterIsInstance<ClientTab>()
                    .map { it.id }
                    .toSet()
            }
            val products = groups.map { group ->
                group.filterIsInstance<ProductTab>()
                    .mapNotNull { productsById[it.id]?.line?.name }
                    .toSet()
            }
            if (clients.any { it.isNotEmpty() }) clientIncome(invoices, clients, YearMonth.now())
            else productIncome(invoices, products, YearMonth.now())
        }
    }
    val usagesList = rememberLazyListState()
    val usagesTree = rememberTreeState(usagesList)
    val usageNodes = remember(usageTabs.active, clientsById, productsById, invoices) {
        val ofClient = invoices.groupBy { it.clientData?.id }
        val ofProduct =
            invoices.flatMap { inv -> inv.services.map { it.name to inv } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, usedIn) -> usedIn.distinct() }
        usageNodes(
            usageTabs.active.orEmpty()
                .mapNotNull { target ->
                    when (target) {
                        is ClientTab -> clientsById[target.id]?.let {
                            Triple(
                                target,
                                ClientLeaf(it),
                                ofClient[it.id].orEmpty()
                            )
                        }

                        is ProductTab -> productsById[target.id]?.let {
                            Triple(
                                target,
                                ProductLeaf(it),
                                ofProduct[it.line.name].orEmpty()
                            )
                        }

                        else -> null
                    }
                })
    }
    val scope = rememberCoroutineScope()
    val warningsLists = remember { WarningsTab.entries.associateWith { LazyListState() } }
    val warningsTrees = WarningsTab.entries.associateWith { rememberTreeState(warningsLists.getValue(it)) }
    LaunchedEffect(treeState) {
        entityTrees.zip(restoredRows)
            .forEach { (tree, rows) ->
                tree.openNodes = rows.first
                tree.selectedKeys = rows.second
            }
        if (treeState.selectedKeys.isEmpty()) treeState.selectedKeys = selection
        launch {
            snapshotFlow { entityTrees.flatMap { it.openNodes } }.collect { open ->
                settings.keep {
                    it.copy(
                        openFolders = open.map(
                            ::treeRowName
                        )
                    )
                }
            }
        }
        launch {
            snapshotFlow { entityTrees.flatMap { it.selectedKeys } }.collect { rows ->
                settings.keep {
                    it.copy(
                        selectedRows = rows.map(
                            ::treeRowName
                        )
                    )
                }
            }
        }
        revealRows(treeState.selectedKeys, calendarNodes, treeState, treeList)
    }
    LaunchedEffect(invoices.isNotEmpty()) {
        if (selection.isEmpty() && treeState.selectedKeys.isEmpty()) selection =
            setOfNotNull(invoices.firstOrNull()?.id)
    }
    LaunchedEffect(edits) {
        snapshotFlow { edits.all() }.collectLatest { all ->
            settings.keepLater {
                it.copy(
                    invoiceEdits = all
                )
            }
        }
    }
    LaunchedEffect(edits, invoices) { edits.settle(invoices) }
    LaunchedEffect(edits, Shops.enabled, PaymentMethods.language) { edits.reshape(); edits.settle(invoices) }
    var saving by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<Confirmation?>(null) }
    var collectivePeriod by remember { mutableStateOf<ClosedRange<LocalDate>?>(null) }
    var revealing by remember { mutableStateOf<Any?>(null) }
    var promptFrom by remember { mutableStateOf(focus.editor) }
    var invoiceEditorPrompt by remember { mutableStateOf(false) }
    var warningsPrompt by remember { mutableStateOf(false) }
    val editedIds by remember { derivedStateOf { edits.editedIds() } }
    val edited = remember(invoices, editedIds) { invoices.filter { it.id in editedIds || it.id < 0 } }
    val canSave = sync.hasApiKey && !sync.running
    fun save() {
        val prompting = confirming != null || collectivePeriod != null || apiKeyPrompt.open
        if (prompting) return
        if (!canSave || edited.isEmpty()) return
        saving = true
    }
    SideEffect { send.action = ::save }
    SideEffect {
        sync.unsent = {
            RowIds(
                invoices = edits.editedIds(),
                products = productEdits.editedIds(),
                clients = clientEdits.editedIds()
            )
        }
    }
    fun exportShoppingList(day: LocalDate, picked: Set<Long>?) {
        val issued = invoices.filter { it.date == day.toString() }
        val texts = issued.filter { picked == null || it.id in picked }
            .map(edits::text)
        val groups = ShoppingList.groups(texts, strings.message("shopping.list.no.shop"))
        if (groups.isEmpty()) return notifications.info({ message("shopping.list.empty") })
        val header = strings.message("shopping.list.header", "date" to day.format(ShoppingList.TITLE_DATE))
        val partial = strings.message("shopping.list.partial", "count" to texts.size, "total" to issued.size)
        val title = if (texts.size < issued.size) "$header $partial" else header
        val file = SaveDialog.ask(strings.message("shopping.list.save.title"), ShoppingListXlsx.fileName(title))
        focus.tree.requestFocus()
        if (file == null) return
        runCatching { file.writeBytes(ShoppingListXlsx.bytes(title, groups)) }.onFailure { failure ->
            notifications.error({ message("shopping.list.save.failed") }) { failure.toString() }
        }
    }

    fun conflicted(conflict: InvoiceConflict) {
        val number = edits.title(conflict.invoice, strings)
        val remote =
            conflict.remoteText
                ?: return notifications.error({ message("send.failed") }) { prompts.sendDeleted(number) }
        val overwrite = NotificationAction({ message("send.overwrite") }) { edits.rebase(conflict.invoice.id, remote) }
        notifications.error({ message("send.failed") }, listOf(overwrite)) { prompts.sendConflict(number) }
    }

    fun sent(sending: Map<InvoiceRow, Edit>, saved: Map<Long, InvoiceRow>) {
        sending.forEach { (inv, edit) ->
            val row = saved[inv.id] ?: return@forEach
            edits.sent(inv.id, edit, row)
            if (row.id == inv.id) return@forEach
            tabs.replace(inv.id, row.id)
            if (inv.id in selection) selection = selection - inv.id + row.id
        }
        newInvoices.discard(saved.keys.filter { it < 0 })
    }

    fun created(commit: InvoiceCommit) {
        commit.clients.forEach { (draft, client) -> tabs.replace(ClientTab(draft), ClientTab(client.id)) }
        clientEdits.rollback(commit.clients.keys)
        newClients.discard(commit.clients.keys)
        commit.products.forEach { (draft, product) -> tabs.replace(ProductTab(draft), ProductTab(product.id)) }
        productEdits.rollback(commit.products.keys)
        newProducts.discard(commit.products.keys)
    }

    val editedClientIds by remember { derivedStateOf { clientEdits.editedIds() } }
    val editedClients = remember(clientRows, editedClientIds) {
        clientRows.filter { it.id in editedClientIds || it.id < 0 }
            .map { ClientTab(it.id) }
    }
    val editedProductIds by remember { derivedStateOf { productEdits.editedIds() } }
    val editedProducts = remember(productRows, editedProductIds) {
        productRows.filter { it.id in editedProductIds || it.id < 0 }
    }
    val editedRows = remember(edited, editedClients, editedProducts) {
        edited.flatMap { listOf(it.id, it.year, it.month, it.date) }
            .toSet() + editedClients +
            editedProducts.map { ProductTab(it.id) } +
            listOfNotNull(
                CalendarFolder.takeIf { edited.isNotEmpty() },
                ClientsFolder.takeIf { editedClients.isNotEmpty() },
                ProductsFolder.takeIf { editedProducts.isNotEmpty() }
            )
    }
    val enabledWarnings = WarningContributor.ALL.filter { it.name !in preferences.disabledWarnings }
        .associateWith { preferences.warningSeverities[it.name] ?: it.severity }
    val byClient = remember(invoices, clientReference) { invoices.groupBy { clientReference.resolve(it) } }
    val numberOwners = remember(invoices, settledNumbers) {
        invoices.groupBy({ it.kind to (settledNumbers[it.id] ?: it.number) }, { it.id })
    }
    val invoicesById = remember(invoices) { invoices.associateBy { it.id } }
    val defaultQuantity = preferences.defaultQuantity
    val defaultPrice = settings.defaultPrice
    val warningCache = remember(
        products,
        vatRates,
        enabledWarnings,
        byClient,
        knownClients,
        clientReference,
        invoicesById,
        defaultQuantity,
        defaultPrice
    ) {
        ConcurrentHashMap<Pair<Triple<Any, String, ClientBinding?>, Boolean>, List<Warning>>()
    }
    val numberOwnersNow by rememberUpdatedState(numberOwners)
    val warningsOf = remember(warningCache) {
        { tab: Any, text: String ->
            val binding = (tab as? Long)?.let(edits::client)
            val duplicate = invoicesById[tab]?.let { inv ->
                numberOwnersNow[inv.kind to numberOf(text)].orEmpty()
                    .any { it != inv.id }
            } == true
            warningCache.getOrPut(Triple(tab, text, binding) to duplicate) {
                when (tab) {
                    is ClientTab -> clientWarnings(text, enabledWarnings)
                    is ProductTab -> emptyList()
                    else -> invoicesById[tab]?.let { inv ->
                        val typed = invoiceClientOf(text)
                        val client = clientReference.resolve(inv, typed, binding)
                        val issueDate = issueDateOf(text, inv)
                        val history =
                            if (client == null) PriceHistory(emptyList()) else PriceHistory.of(
                                byClient[client].orEmpty(),
                                inv,
                                issueDate,
                                clientReference
                            )
                        val match = clientReference.match(inv, typed, binding)
                        invoiceWarnings(
                            text,
                            products,
                            clientReference.names,
                            match,
                            client?.let(knownClients::get),
                            history,
                            vatRates,
                            issueDate,
                            defaultQuantity,
                            defaultPrice,
                            { duplicate },
                            enabledWarnings
                        )
                    }
                        .orEmpty()
                }
            }
        }
    }
    val savedWarnings by produceState<Map<Any, List<Warning>>?>(
        null,
        invoices,
        clientsById,
        numberOwners,
        warningsOf
    ) {
        val previous = value.orEmpty()
        withContext(Dispatchers.Default) {
            val texts = invoices.associate { it.id to detailsText(it) } +
                clientsById.values.associate { ClientTab(it.id) to clientText(it) }
            val scanned = mutableMapOf<Any, List<Warning>>()
            var published = TimeSource.Monotonic.markNow()
            for ((tab, text) in texts) {
                ensureActive()
                scanned[tab] = warningsOf(tab, text)
                if (published.elapsedNow().inWholeMilliseconds < SETTLE_DELAY_MILLIS) continue
                value = (previous - scanned.keys) + scanned.filterValues { it.isNotEmpty() }
                published = TimeSource.Monotonic.markNow()
            }
            value = scanned.filterValues { it.isNotEmpty() }
        }
    }
    var allWarnings by remember { mutableStateOf<Map<Any, List<Warning>>>(emptyMap(), referentialEqualityPolicy()) }
    LaunchedEffect(savedWarnings) {
        val saved = savedWarnings ?: return@LaunchedEffect
        var computed = false
        snapshotFlow { edits.all() to clientEdits.all() }.collectLatest { (invoiceEdits, clientTexts) ->
            if (computed) delay(SETTLE_DELAY_MILLIS)
            computed = true
            allWarnings = withContext(Dispatchers.Default) {
                val texts = invoiceEdits.filterKeys { it in invoicesById } +
                    clientTexts.filterKeys { it in clientsById }
                        .mapKeys { ClientTab(it.key) }
                (saved + texts.mapValues { (tab, edit) -> warningsOf(tab, edit.text) }).filterValues { it.isNotEmpty() }
            }
        }
    }
    val tabKeys: Set<Any> = remember(invoicesById, clientsById, productsById, costsById) {
        invoicesById.keys + clientsById.keys.map(::ClientTab) + productsById.keys.map(::ProductTab) + costsById.keys
    }
    val activeTab = tabs.active(tabKeys)
    val errorRows = remember(allWarnings) {
        allWarnings.filterValues { found -> found.any { it.severity == Severity.Error } }
            .keys
    }
    val warningsTree = warningsTrees.getValue(settings.warningsTab)
    val warningTabs = remember(settings.warningsTab, activeTab, tabKeys, allWarnings) {
        if (settings.warningsTab == WarningsTab.CurrentTab) listOfNotNull(activeTab)
        else tabKeys.filter { it in allWarnings }
    }
    val warningNodes by produceState(
        emptyList(),
        warningTabs,
        allWarnings,
        invoicesById,
        invoiceTitles,
        clientsById,
        productsById
    ) {
        value = withContext(Dispatchers.Default) {
            warningNodes({ invoiceTitles[it.id] ?: it.number }, warningTabs.mapNotNull { tab ->
                when (tab) {
                    is ClientTab -> clientsById[tab.id]?.let(::ClientLeaf)
                    is ProductTab -> productsById[tab.id]?.let(::ProductLeaf)
                    else -> invoicesById[tab]?.let(::InvoiceLeaf)
                }?.let { tab to it }
            }, allWarnings)
        }
    }

    fun title(inv: InvoiceRow) =
        edits.title(inv, strings)

    fun rollback(rows: List<Any>) {
        val ids = rows.filterIsInstance<Long>()
        edits.rollback(ids)
        newInvoices.discard(ids)
        val clients = rows.filterIsInstance<ClientTab>()
            .map { it.id }
        clientEdits.rollback(clients)
        newClients.discard(clients)
        val products = rows.filterIsInstance<ProductTab>()
            .map { it.id }
        productEdits.rollback(products)
        newProducts.discard(products)
    }

    fun showInvoice(inv: InvoiceRow) {
        selection = setOf(inv.id)
        tabs.open(listOf(inv.id))
    }

    fun findUsages(targets: List<Any>) {
        usageTabs.find(targets)
        usagesTree.openNodes = usagesTree.openNodes + targets
        usagesTree.selectedKeys = targets.take(1)
            .toSet()
        toolWindows.activate(ToolWindow.Usages)
        scope.launch { usagesList.scrollToItem(0) }
    }

    fun showStatistics(targets: List<Any>) {
        statisticsTabs.show(targets)
        toolWindows.activate(ToolWindow.Statistics)
    }

    val invoicesByNumber = remember(invoices) {
        invoices.filter { it.number.isNotBlank() }
            .associateBy { it.number }
    }

    val entityActions = EntityActions(::findUsages, ::showStatistics)
    fun reference(tab: Any) =
        EditorReference({ tabs.open(listOf(tab)) }, entityActions.of(listOf(tab)))

    fun clientLink(inv: InvoiceRow, name: String) =
        clientReference.resolve(inv, name, edits.client(inv.id))
            ?.let { reference(ClientTab(it)) }

    fun productLink(name: String) =
        productsByName[name]?.let { reference(ProductTab(it.id)) }

    fun invoiceLink(inv: InvoiceRow, number: String) =
        invoicesByNumber[number]?.takeIf { it.id != inv.id }
            ?.let { EditorReference({ showInvoice(it) }) }

    val recentFiles = remember { RecentFiles() }
    val recentTabs = (listOfNotNull(activeTab) + tabs.history.asReversed()).distinct()
        .filter { it in tabKeys }

    fun titleOf(tab: Any) =
        when (tab) {
            is ClientTab -> clientsById[tab.id]?.let { clientEdits.title(it, strings) }
            is ProductTab -> productsById[tab.id]?.let { productEdits.title(it, strings) }
            is CostTab -> costsById[tab]?.title
            is PriceTarget -> tab.name
            else -> invoicesById[tab]?.let(::title)
        }

    fun tabTitle(tab: Any) =
        titleOf(tab).orEmpty()

    fun rollbackHint(rows: List<Any>): String {
        val title = rows.firstOrNull()
            ?.let(::tabTitle)
        return when (rows.firstOrNull()) {
            is ClientTab -> strings.prompts.rollbackClientHint(rows.size, title)
            is ProductTab -> strings.prompts.rollbackProductHint(rows.size, title)
            else -> strings.prompts.rollbackHint(rows.size, title)
        }
    }

    fun confirmRollback(rows: List<Any>, from: FocusRequester) {
        val asked = rows.filter { it in editedRows }
        confirming = Confirmation(
            strings.message("rollback.prompt.title"),
            rollbackHint(asked),
            strings.rollbackConfirm,
            from,
            { asked.isNotEmpty() }
        ) { rollback(asked) }
    }

    fun isTabEdited(tab: Any) =
        when (tab) {
            is ClientTab -> clientEdits.isEdited(tab.id)
            is ProductTab -> productEdits.isEdited(tab.id)
            is CostTab -> false
            else -> edits.isEdited(tab as Long)
        }

    val recentOffered = if (!recentFiles.shown) emptyList()
    else recentTabs.filter { matchedChars(tabTitle(it), recentFiles.typed) != null }

    fun openTab(tab: Any) {
        if (tab is Long) selection = setOf(tab)
        tabs.open(listOf(tab))
    }

    fun openRecent(tab: Any) {
        recentFiles.close()
        openTab(tab)
    }

    val tabIcon: @Composable (Any) -> Unit = { tab ->
        if (tab is ClientTab) ClientIcon(isTabEdited(tab))
        else if (tab is ProductTab) ProductIcon(isTabEdited(tab))
        else if (tab is CostTab) CostIcon(costsById[tab])
        else invoicesById[tab]?.let { InvoiceIcon(it, isTabEdited(tab)) }
    }
    val recentKeys = Modifier.onPreviewKeyEvent {
        val typed = it.awtEventOrNull?.takeIf { e -> e.id == KeyEvent.KEY_TYPED }
        if (typed != null) {
            if (!recentFiles.shown) return@onPreviewKeyEvent false
            if (!typed.isControlDown && !typed.isAltDown && !typed.keyChar.isISOControl()) {
                recentFiles.type(recentFiles.typed + typed.keyChar)
            }
            return@onPreviewKeyEvent true
        }
        if (isRecentFiles(it)) {
            if (recentFiles.shown) recentFiles.close()
            else if (recentTabs.isNotEmpty()) recentFiles.open(recentTabs.size, skipCurrent = activeTab != null)
            return@onPreviewKeyEvent true
        }
        if (!recentFiles.shown || it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent recentFiles.shown
        val size = recentOffered.size
        when (it.key) {
            Key.Escape -> recentFiles.close()
            Key.Backspace -> recentFiles.type(recentFiles.typed.dropLast(1))
            else -> if (size > 0) when (it.key) {
                Key.DirectionUp -> recentFiles.move(-1, size)
                Key.DirectionDown -> recentFiles.move(1, size)
                Key.PageUp -> recentFiles.page(down = false, size)
                Key.PageDown -> recentFiles.page(down = true, size)
                Key.Enter, Key.NumPadEnter -> openRecent(recentOffered[recentFiles.selected.coerceAtMost(size - 1)])
            }
        }
        true
    }

    fun createInvoice(date: String, proforma: Boolean = false) {
        val kind = if (proforma) InvoiceRow.PROFORMA else "vat"
        showInvoice(newInvoices.create { InvoiceRow.draft(it, date, kind = kind, notes = preferences.defaultNotes) })
    }

    fun createClient() {
        val tab = ClientTab(newClients.create { ClientRow(it, "") }.id)
        tabs.open(listOf(tab))
        revealing = tab
    }

    fun createProduct() {
        val tab = ProductTab(newProducts.create { ProductRow(it, ServiceLine("", 0.0, "", 0, 0, "")) }.id)
        tabs.open(listOf(tab))
        revealing = tab
    }

    LaunchedEffect(revealing, clientNodes, productNodes) {
        val row = revealing ?: return@LaunchedEffect
        when (row) {
            in clientTreeRows -> revealRows(setOf(row), clientNodes, clientsTree, clientsList)
            in productTreeRows -> revealRows(setOf(row), productNodes, productsTree, productsList)
            else -> return@LaunchedEffect
        }
        revealing = null
    }

    fun duplicateInvoice(source: InvoiceRow) {
        val lines = edits.text(source)
            .split('\n')
        val client = clientReference.resolve(source, lines.getOrElse(CLIENT_ROW) { "" }, edits.client(source.id))
            ?.let(knownClients::get)
        val copy = newInvoices.create {
            InvoiceRow.draft(
                it, source.date, client?.name?.trim() ?: source.client, source.kind, source.currency,
                source.paymentDate.ifEmpty { PaymentTerm.dueDate(source.date, client) }, client, lines.last()
            )
        }
        val number = edits.number(source)
            .takeIf { it.isNotBlank() }
            ?.let { original ->
                generateSequence(1) { it + 1 }.map { "$original ($it)" }
                    .first { numberOwners[source.kind to it].isNullOrEmpty() }
            }
        val text = lines.toMutableList()
            .apply {
                number?.let { set(NUMBER_ROW, it) }
                set(CLIENT_ROW, client?.name?.trim() ?: lines[CLIENT_ROW])
            }
        edits.change(copy, text.joinToString("\n"))
        showInvoice(copy)
    }

    fun proformas() =
        invoices.filter { it.proforma }

    fun createCollectiveInvoice(from: LocalDate, to: LocalDate, client: String): InvoiceRow {
        val sources = proformas().map { it to edits.text(it) }
            .filter { invoiceClientOf(it.second) == client }
        val texts = CollectiveInvoicePrompt.issued(sources.map { it.second }, from, to)
        val currency = sources.firstOrNull { it.second == texts.firstOrNull() }?.first?.currency ?: "PLN"
        val linked = sources.map { (inv, _) -> clientReference.resolve(inv, client, edits.client(inv.id)) }
            .distinct()
            .singleOrNull()
            ?.let(clientsById::get)
        val today = LocalDate.now()
            .toString()
        val copy = newInvoices.create {
            InvoiceRow.draft(
                it,
                today,
                client,
                currency = currency,
                paymentDate = PaymentTerm.dueDate(today, linked),
                clientData = linked
            )
        }
        val notes =
            strings.titles.collectiveInvoiceNotes(
                from.format(InvoiceField.EDITED_DATE),
                to.format(InvoiceField.EDITED_DATE),
                texts.map(::numberOf)
                    .filter { it.isNotBlank() }
            )
        val fields = detailsText(copy).split('\n')
            .take(FIELD_LINES)
        edits.change(copy, (fields + CollectiveInvoicePrompt.rows(texts) + notes).joinToString("\n"))
        return copy
    }

    fun createCollectiveInvoices(from: LocalDate, to: LocalDate, clients: List<String>) {
        val created = clients.map { createCollectiveInvoice(from, to, it).id }
        selection = created.toSet()
        tabs.open(created)
    }

    fun deepFilter(window: ToolWindow) =
        (window in preferences.deepFilter) to {
            settings.prefer { it.copy(deepFilter = it.deepFilter.toggled(window)) }
        }

    fun counts(window: ToolWindow) =
        (window !in preferences.hiddenCounts) to {
            settings.prefer {
                it.copy(
                    hiddenCounts = it.hiddenCounts.toggled(
                        window
                    )
                )
            }
        }

    fun hiddenActions(window: ToolWindow) =
        TreeAction.entries.filter { "${window.name}:${it.name}" in preferences.hiddenTreeActions }
            .toSet()

    fun toggleAction(window: ToolWindow, action: TreeAction) =
        settings.prefer { it.copy(hiddenTreeActions = it.hiddenTreeActions.toggled("${window.name}:${action.name}")) }

    fun sortByCount(window: ToolWindow) =
        (window in preferences.sortByCount) to { byCount: Boolean ->
            settings.prefer { it.copy(sortByCount = if (byCount) it.sortByCount + window else it.sortByCount - window) }
        }

    Box(
        modifier.fillMaxSize()
            .then(recentKeys)
    ) {
        Column(
            Modifier.fillMaxSize()
                .background(JewelTheme.globalColors.panelBackground)
        ) {
            AppMenuBar(
                sync,
                settings,
                updates,
                menu,
                canSaveAll = edited.isNotEmpty() && canSave,
                onSaveAll = ::save,
                onNewInvoice = { proforma ->
                    createInvoice(
                        LocalDate.now()
                            .toString(),
                        proforma = proforma
                    )
                },
                onCreateCollectiveInvoice = {
                    LocalDate.now()
                        .let { collectivePeriod = it.withDayOfMonth(1)..it }; promptFrom = focus.editor
                },
                onSetApiKey = { apiKeyPrompt.open = true },
                onSetWarnings = { warningsPrompt = true },
                onSetInvoiceEditor = { invoiceEditorPrompt = true },
                onResetLayout = {
                    toolWindows.reset()
                    settings.prefer {
                        val default = SettingsState()
                        it.copy(
                            deepFilter = default.deepFilter,
                            hiddenCounts = default.hiddenCounts,
                            sortByCount = default.sortByCount,
                            hiddenTreeActions = default.hiddenTreeActions
                        )
                    }
                },
                onReset = {
                    confirming = Confirmation(
                        strings.message("settings.reset.title"), strings.message("settings.reset.prompt"),
                        strings.message("button.delete"), focus.editor, { !sync.running }, onReset
                    )
                }
            )
            Divider(Orientation.Horizontal, Modifier.fillMaxWidth())
            ToolWindowArea(
                toolWindows, focusOf = focus::of, editorFocus = focus.editor,
                tabs = { window ->
                    if (window == ToolWindow.Usages && usageTabs.opened.isNotEmpty()) { active ->
                        usageTabs.opened.forEach { tab ->
                            ToolWindowTab(
                                tab == usageTabs.active,
                                active,
                                onClick = { usageTabs.active = tab; focus.usages.requestFocus() },
                                onClose = { usageTabs.close(tab) }) {
                                Text(
                                    tab.joinToString(", ", transform = ::tabTitle),
                                    Modifier.widthIn(max = TAB_TITLE_WIDTH),
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (window == ToolWindow.Statistics && statisticsTabs.opened.isNotEmpty()) { active ->
                        statisticsTabs.opened.forEach { tab ->
                            ToolWindowTab(
                                tab == statisticsTabs.active,
                                active,
                                onClick = { statisticsTabs.active = tab; focus.statistics.requestFocus() },
                                onClose = { statisticsTabs.close(tab) }) {
                                Text(
                                    tab.joinToString(", ", transform = ::tabTitle),
                                    Modifier.widthIn(max = TAB_TITLE_WIDTH),
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (window != ToolWindow.Warnings) null else { active ->
                        WarningsTab.entries.forEach { tab ->
                            val (title, count) = when (tab) {
                                WarningsTab.CurrentTab -> (activeTab?.let(::tabTitle)
                                    ?: strings.message("warnings.scope.current")) to
                                    allWarnings[activeTab].orEmpty().size

                                WarningsTab.All ->
                                    strings.message("warnings.scope.all") to allWarnings.values.sumOf { it.size }
                            }
                            ToolWindowTab(
                                tab == settings.warningsTab,
                                active,
                                onClick = {
                                    settings.keep { it.copy(warningsTab = tab) }
                                    focus.warnings.requestFocus()
                                }) {
                                Text(title, maxLines = 1)
                                if (count > 0) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(count.toString(), color = JewelTheme.globalColors.text.info, maxLines = 1)
                                }
                            }
                        }
                    }
                },
                actions = { window ->
                    when (window) {
                        ToolWindow.Invoices -> {
                            DockMenuButton(
                                BaronIcons.New,
                                strings.message("invoices.new"),
                                Modifier.testTag("invoices.new")
                            ) { close ->
                                fun create(proforma: Boolean) {
                                    close()
                                    createInvoice(
                                        LocalDate.now()
                                            .toString(),
                                        proforma = proforma
                                    )
                                }
                                selectableItem(false, BaronIcons.Invoice, onClick = { create(proforma = false) }) {
                                    Text(strings.message("invoices.new"), Modifier.testTag("dock.newInvoice"))
                                }
                                selectableItem(false, onClick = { create(proforma = true) }) {
                                    IconTitle(BaronIcons.ProformaFile) {
                                        Text(
                                            strings.message("invoices.new.proforma"),
                                            Modifier.testTag("dock.newProforma")
                                        )
                                    }
                                }
                            }
                            DockSeparator()
                            FileTreeActions(
                                treeState,
                                calendarNodes,
                                deepFilter(window),
                                counts(window),
                                strings.message("tree.options.counts.invoices"),
                                opened = activeTab?.takeIf { it is Long },
                                hiddenActions = hiddenActions(window),
                                onToggleAction = { toggleAction(window, it) }
                            ) { row ->
                                if (row is Long) selection = setOf(row)
                                scope.launch { revealRows(setOf(row), calendarNodes, treeState, treeList) }
                            }
                        }

                        ToolWindow.Clients, ToolWindow.Products -> {
                            val clients = window == ToolWindow.Clients
                            val nodes = if (clients) clientNodes else productNodes
                            val tree = if (clients) clientsTree else productsTree
                            val list = if (clients) clientsList else productsList
                            DockAction(
                                BaronIcons.New,
                                strings.message(if (clients) "clients.new" else "products.new"),
                                if (clients) ::createClient else ::createProduct,
                                Modifier.testTag(if (clients) "clients.new" else "products.new")
                            )
                            DockSeparator()
                            FileTreeActions(
                                tree,
                                nodes,
                                deepFilter(window),
                                counts(window),
                                strings.message("tree.options.counts.invoices"),
                                opened = activeTab?.takeIf { if (clients) it is ClientTab else it is ProductTab },
                                sortByCount = sortByCount(window),
                                sortByCountTitle = strings.message("tree.options.sort.invoices"),
                                hiddenActions = hiddenActions(window),
                                onToggleAction = { toggleAction(window, it) }
                            ) { row -> scope.launch { revealRows(setOf(row), nodes, tree, list) } }
                        }

                        ToolWindow.Costs -> FileTreeActions(
                            costsTree,
                            costNodes,
                            deepFilter(window),
                            counts(window),
                            strings.message("tree.options.counts.costs"),
                            opened = activeTab?.takeIf { it is CostTab },
                            hiddenActions = hiddenActions(window),
                            onToggleAction = { toggleAction(window, it) }
                        ) { row -> scope.launch { revealRows(setOf(row), costNodes, costsTree, costsList) } }

                        ToolWindow.Goods -> FileTreeActions(
                            goodsTree,
                            goodNodes,
                            deepFilter(window),
                            counts(window),
                            strings.message("tree.options.counts.purchases"),
                            hiddenActions = hiddenActions(window),
                            onToggleAction = { toggleAction(window, it) }
                        ) { row -> scope.launch { revealRows(setOf(row), goodNodes, goodsTree, goodsList) } }

                        ToolWindow.Usages -> FileTreeActions(
                            usagesTree, usageNodes, deepFilter(window), null, "",
                            hiddenActions = hiddenActions(window), onToggleAction = { toggleAction(window, it) }
                        )

                        ToolWindow.Statistics -> if (statisticsTabs.opened.isNotEmpty()) TabActionsButton(
                            onCloseAll = { statisticsTabs.closeAll(); focus.statistics.requestFocus() },
                            onCloseOthers = { statisticsTabs.closeOthers(); focus.statistics.requestFocus() },
                            tag = "statistics.tabs"
                        )

                        ToolWindow.Warnings -> FileTreeActions(
                            warningsTree,
                            warningNodes,
                            deepFilter(window),
                            counts(window),
                            strings.message("tree.options.counts.warnings"),
                            hiddenActions = hiddenActions(window),
                            onToggleAction = { toggleAction(window, it) }
                        )
                    }
                },
                content = { window ->
                    Box(
                        Modifier.fillMaxSize()
                            .testTag("toolWindow.${window.name}")
                            .onFocusChanged { if (it.hasFocus) settings.keep { w -> w.copy(editorFocused = false) } }) {
                        when (window) {
                            ToolWindow.Invoices -> InvoiceTree(
                                invoices,
                                calendarNodes,
                                treeList,
                                treeState,
                                window in preferences.deepFilter,
                                window !in preferences.hiddenCounts,
                                selection,
                                onSelect = { selection = it },
                                onOpen = { rows ->
                                    val opened = invoiceTreeRows.filter { it is Long && it in rows }
                                    tabs.open(opened)
                                    opened.isNotEmpty()
                                },
                                focusRequester = focus.tree,
                                edited = editedRows,
                                errors = errorRows,
                                onRollback = { confirmRollback(it, focus.tree) },
                                actions = entityActions,
                                onNewInvoice = { date, proforma -> createInvoice(date, proforma = proforma) },
                                onDuplicateInvoice = ::duplicateInvoice,
                                onCreateCollectiveInvoice = { period ->
                                    collectivePeriod = period; promptFrom = focus.tree
                                },
                                onExportShoppingList = ::exportShoppingList,
                                titleOf = ::titleOf
                            )

                            ToolWindow.Clients, ToolWindow.Products -> {
                                val clients = window == ToolWindow.Clients
                                val focusRequester = focus.of(window)
                                EntityTree(
                                    if (clients) clientNodes else productNodes,
                                    count = { item ->
                                        when (item) {
                                            is ClientLeaf -> clientCounts[item.client.id]
                                            is ProductLeaf -> productCounts[item.product.line.name]
                                            else -> null
                                        }?.takeIf { it > 0 && window !in preferences.hiddenCounts }
                                            ?.toString()
                                    },
                                    if (clients) clientsList else productsList,
                                    if (clients) clientsTree else productsTree,
                                    window in preferences.deepFilter,
                                    focusRequester,
                                    editedRows,
                                    ::titleOf,
                                    onOpen = { rows ->
                                        val opened = (if (clients) clientTreeRows else productTreeRows).filter {
                                            (it is ClientTab || it is ProductTab) && it in rows
                                        }
                                        tabs.open(opened)
                                        opened.isNotEmpty()
                                    },
                                    actions = entityActions,
                                    onRollback = { confirmRollback(it, focusRequester) },
                                    errors = errorRows
                                ) { close ->
                                    selectableItem(
                                        false,
                                        if (clients) BaronIcons.Client else BaronIcons.Product,
                                        onClick = { close(); if (clients) createClient() else createProduct() }) {
                                        Text(strings.message(if (clients) "clients.new" else "products.new"))
                                    }
                                    separator()
                                }
                            }

                            ToolWindow.Costs -> CostTree(
                                costs.costs,
                                costNodes,
                                costsList,
                                costsTree,
                                window in preferences.deepFilter,
                                window !in preferences.hiddenCounts,
                                focus.costs,
                                onOpen = { rows ->
                                    val opened = rows.filter { it in costsById }
                                    tabs.open(opened)
                                    opened.isNotEmpty()
                                }
                            )

                            ToolWindow.Goods -> GoodsTree(
                                goods,
                                goodNodes,
                                goodsList,
                                goodsTree,
                                window in preferences.deepFilter,
                                window !in preferences.hiddenCounts,
                                focus.goods,
                                onShowStatistics = ::showStatistics
                            )

                            ToolWindow.Usages -> UsagesTree(
                                usageNodes,
                                usagesList,
                                usagesTree,
                                ToolWindow.Usages in preferences.deepFilter,
                                focus.usages,
                                editedRows,
                                ::titleOf,
                                errors = errorRows,
                                onOpen = { opened ->
                                    selection = opened.map { it.first.id }
                                        .toSet()
                                    val (inv, target) = opened.singleOrNull()
                                        ?: return@UsagesTree tabs.open(opened.map { it.first.id })
                                    val text = edits.text(inv)
                                    val at = when (target) {
                                        is ProductTab -> productsById[target.id]?.let {
                                            serviceLineStart(
                                                text,
                                                it.line.name
                                            )
                                        }

                                        else -> clientLineStart(text)
                                    }
                                    if (at == null) tabs.open(listOf(inv.id)) else tabs.goTo(inv.id, TextRange(at))
                                }
                            )

                            ToolWindow.Statistics -> if (priceTargets != null) {
                                PriceStatistics(
                                    prices,
                                    sellerNames,
                                    loading = purchases == null,
                                    costs.costs.count { it.loaded },
                                    costs.costs.count { it.pending },
                                    selected = selectedPrices.orEmpty().size,
                                    costs.itemsPausedUntil,
                                    YearMonth.now(),
                                    focus.statistics,
                                    sources = { point ->
                                        point.costs.mapNotNull { costsById[CostTab(it)] }
                                            .sortedBy { it.date }
                                            .map { cost ->
                                                ChartSource("${cost.title} (${editedDate(cost.date)})") {
                                                    tabs.open(listOf(CostTab(cost.uuid)))
                                                }
                                            }
                                    }
                                )
                            } else IncomeStatistics(
                                income,
                                statisticsGroups.orEmpty()
                                    .map { group ->
                                        group.singleOrNull()
                                            ?.let(::tabTitle)
                                            ?: strings.message("statistics.other")
                                    },
                                focus.statistics,
                                products = statisticsGroups.orEmpty()
                                    .flatten()
                                    .none { it is ClientTab },
                                sources = { shown ->
                                    shown.mapNotNull(invoicesById::get)
                                        .sortedBy { it.date }
                                        .map { inv ->
                                            ChartSource("${tabTitle(inv.id)} (${editedDate(inv.date)})") {
                                                showInvoice(inv)
                                            }
                                        }
                                }
                            )

                            ToolWindow.Warnings -> WarningsTree(
                                warningNodes,
                                allWarnings,
                                warningsLists.getValue(settings.warningsTab),
                                warningsTree,
                                ToolWindow.Warnings in preferences.deepFilter,
                                settings.warningsTab == WarningsTab.CurrentTab,
                                ToolWindow.Warnings !in preferences.hiddenCounts,
                                focus.warnings,
                                editedRows,
                                empty = if (settings.warningsTab == WarningsTab.CurrentTab && activeTab == null) {
                                    strings.message("invoices.open.hint")
                                } else {
                                    strings.message("warnings.empty")
                                },
                                titleOf = ::titleOf,
                                errors = errorRows,
                                onOpen = { tab, warning ->
                                    if (tab is Long) selection = setOf(tab)
                                    tabs.goTo(tab, warning.range)
                                }
                            )
                        }
                    }
                },
                center = {
                    Box(
                        Modifier.fillMaxSize()
                            .onFocusChanged { if (it.hasFocus) settings.keep { w -> w.copy(editorFocused = true) } }) {
                        InvoiceEditor(
                            invoices,
                            productLines,
                            tabs,
                            focus,
                            edits,
                            warningsOf,
                            preferences.defaultQuantity,
                            settings.defaultPrice,
                            preferences.defaultNotes,
                            clientsById,
                            knownClients.values,
                            clientEdits,
                            productsById,
                            productEdits,
                            costsById,
                            costs::items,
                            { showStatistics(listOf(it)) },
                            clientReference,
                            ::isTabEdited,
                            ::tabTitle,
                            tabIcon,
                            clientLink = ::clientLink,
                            productLink = ::productLink,
                            invoiceLink = ::invoiceLink,
                            keyFailure = sync.failure?.takeIf { it.blamesKey() },
                            onSetApiKey = { apiKeyPrompt.open = true }
                        )
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Divider(Orientation.Horizontal, Modifier.fillMaxWidth())
            SyncStatusBar(sync, updates, onSetApiKey = { apiKeyPrompt.open = true })
            if (saving) {
                fun answered() {
                    saving = false
                }
                SyncSavePrompt(
                    edited, ::tabTitle, allWarnings, canSave,
                    onSave = { checked ->
                    val sending = edits.of(checked)
                    val drafts = Drafts(
                        newClients.rows.associate { it.id to editedClient(it, clientEdits.text(it)) },
                        newProducts.rows.map { editedProduct(it, productEdits.text(it)) }
                    )
                    sync.save(
                        sending,
                        clientReference,
                        drafts,
                        ::created,
                        { saved -> sent(sending, saved) },
                        { conflicts -> conflicts.forEach(::conflicted) })
                    answered()
                }, onCancel = ::answered)
            }
            confirming?.let { asked ->
                fun answered() {
                    confirming = null
                    asked.returnFocus.requestFocus()
                }
                Prompt(
                    asked.title,
                    asked.description,
                    asked.confirm,
                    asked.enabled(),
                    { asked.action(); answered() },
                    ::answered
                )
            }
            collectivePeriod?.let { period ->
                CollectiveInvoicePrompt(
                    proformas().map(edits::text),
                    period,
                    onCreate = { from, to, clients ->
                        collectivePeriod = null
                        createCollectiveInvoices(from, to, clients)
                    },
                    onCancel = { collectivePeriod = null; promptFrom.requestFocus() }
                )
            }
            if (warningsPrompt) {
                fun answered() {
                    warningsPrompt = false
                    focus.editor.requestFocus()
                }
                WarningsPrompt(
                    preferences.disabledWarnings,
                    preferences.warningSeverities,
                    onSave = { disabled, severities ->
                        settings.prefer { it.copy(disabledWarnings = disabled, warningSeverities = severities) }
                        answered()
                    },
                    onCancel = ::answered
                )
            }
            if (invoiceEditorPrompt) {
                fun answered() {
                    invoiceEditorPrompt = false
                    focus.editor.requestFocus()
                }
                InvoiceEditorPrompt(
                    preferences.defaultQuantity?.let(::quantity),
                    settings.defaultPrice?.let(::money),
                    preferences.defaultNotes,
                    shops = preferences.shops,
                    smartPaste = preferences.smartPaste,
                    checkForUpdates = preferences.checkForUpdates,
                    onSave = { quantity, price, notes, shops, smartPaste, checkForUpdates ->
                        settings.prefer {
                            it.copy(
                                defaultQuantity = quantity,
                                defaultPrice = price?.let { p ->
                                    (p * GROSZE_PER_ZLOTY).roundToLong().toDouble() / GROSZE_PER_ZLOTY
                                },
                                defaultNotes = notes,
                                shops = shops,
                                smartPaste = smartPaste,
                                checkForUpdates = checkForUpdates
                            )
                        }
                        answered()
                    },
                    onCancel = ::answered
                )
            }
            if (apiKeyPrompt.open) {
                fun answered() {
                    apiKeyPrompt.open = false
                    focus.editor.requestFocus()
                }
                ApiKeyPrompt(
                    current = loadedApiKey(),
                    canSave = !sync.running,
                    onSave = { key ->
                        sync.setApiKey(key)
                        answered()
                    },
                    onCancel = ::answered
                )
            }
        }
        NotificationBalloons(
            notifications,
            Modifier.align(Alignment.BottomEnd)
                .padding(12.dp)
        )
        RecentFilesLookup(
            recentFiles, recentOffered, ::tabTitle, ::isTabEdited, tabIcon,
            onPick = ::openRecent
        )
    }
}
