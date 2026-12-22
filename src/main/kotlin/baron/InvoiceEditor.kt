package baron

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.TabNames.tabName
import baron.client.ClientDetails
import baron.client.ClientEdits
import baron.client.ClientRow
import baron.client.ClientTab
import baron.cost.CostDetails
import baron.cost.CostItems
import baron.cost.CostRow
import baron.cost.CostTab
import baron.cost.CostText.costBanners
import baron.cost.costItems
import baron.cost.price.PriceTarget
import baron.cost.ksef.KsefInvoice
import baron.editor.EditorReference
import baron.editor.editorBackground
import baron.editor.tabs.EditorTabRow
import baron.editor.tabs.EditorTabs
import baron.invoice.ClientReference
import baron.invoice.InvoiceDetails
import baron.invoice.InvoiceEdits
import baron.invoice.InvoiceRow
import baron.invoice.completion.ColumnLookups
import baron.invoice.service.ServiceLine
import baron.invoice.service.Shops
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductDetails
import baron.product.ProductEdits
import baron.product.ProductRow
import baron.product.ProductTab
import baron.sync.error.SyncFailure.failure
import baron.toolWindow.FocusTargets
import baron.util.PolishOrder
import baron.ui.timeUntil
import baron.warnings.Warning
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.Orientation
import org.jetbrains.jewel.ui.component.DefaultInformationBanner
import org.jetbrains.jewel.ui.component.Divider
import org.jetbrains.jewel.ui.component.Link
import org.jetbrains.jewel.ui.component.Text

@Composable
fun InvoiceEditor(
    invoices: List<InvoiceRow>,
    products: List<ServiceLine>,
    tabs: EditorTabs,
    focus: FocusTargets,
    edits: InvoiceEdits,
    warningsOf: (Any, String) -> List<Warning>,
    defaultQuantity: Double?,
    defaultPrice: Long?,
    defaultNotes: String,
    clients: Map<Long, ClientRow>,
    knownClients: Collection<ClientRow>,
    clientEdits: ClientEdits,
    productRows: Map<Long, ProductRow>,
    productEdits: ProductEdits,
    costs: Map<CostTab, CostRow>,
    costItems: suspend (CostRow) -> KsefInvoice?,
    onShowPrices: (PriceTarget) -> Unit,
    clientReference: ClientReference,
    isEdited: (Any) -> Boolean,
    title: (Any) -> String,
    icon: @Composable (Any) -> Unit,
    clientLink: (InvoiceRow, String) -> EditorReference?,
    productLink: (String) -> EditorReference?,
    invoiceLink: (InvoiceRow, String) -> EditorReference?,
    keyFailure: Throwable?,
    onSetApiKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val byId = remember(invoices) { invoices.associateBy { it.id } }
    val savedSuggestions =
        remember(invoices, products, knownClients, strings) {
            ColumnLookups.of(invoices, products, knownClients)
        }
    val typedShops by remember(edits) {
        derivedStateOf {
            edits.all().values.flatMap { Shops.shopsOf(it.text).values.flatten() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sortedWith(PolishOrder)
        }
    }
    val suggestions = remember(savedSuggestions, typedShops) { ColumnLookups.withShops(savedSuggestions, typedShops) }
    val keys: Set<Any> =
        byId.keys + clients.keys.map(::ClientTab) + productRows.keys.map(::ProductTab) + costs.keys
    val opened = tabs.ids.filter { it in keys }
    val active = tabs.active(keys)
    val tabStates = rememberSaveableStateHolder()
    val shown = remember { mutableSetOf<Any>() }
    SideEffect {
        shown.filterNot { it in keys }
            .forEach { tabStates.removeState(tabName(it)) }
        shown.retainAll(keys)
        active?.let(shown::add)
    }
    val keepEsc = Modifier.onKeyEvent { it.type == KeyEventType.KeyDown && it.key == Key.Escape }
    LaunchedEffect(tabs.focusRequests) { if (tabs.focusRequests > 0) focus.editor.requestFocus() }
    var focused by remember { mutableStateOf(false) }
    val focusOnPress = Modifier.onFocusChanged { focused = it.hasFocus }
        .pointerInput(focus) {
            awaitPointerEventScope {
                while (true) {
                    val press = awaitPointerEvent(PointerEventPass.Initial)
                    if (press.type == PointerEventType.Press && !focused) focus.editor.requestFocus()
                }
            }
        }
    Column(
        modifier.fillMaxSize()
            .background(editorBackground())
            .then(keepEsc)
            .then(focusOnPress)
            .focusGroup()
    ) {
        if (opened.isEmpty()) {
            Box(
                Modifier.fillMaxSize()
                    .focusRequester(focus.editor)
                    .focusable(), contentAlignment = Alignment.Center
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (keyFailure != null) strings.failure(keyFailure) else strings.message("invoices.open.hint"),
                        color = JewelTheme.globalColors.text.info,
                        textAlign = TextAlign.Center
                    )
                    if (keyFailure != null) {
                        Spacer(Modifier.height(8.dp))
                        Link(strings.message("api.key.set"), onSetApiKey)
                    }
                }
            }
            return@Column
        }
        EditorTabRow(
            opened, active, tabs.activations, isEdited, title, icon,
            focused = focused && LocalWindowInfo.current.isWindowFocused,
            onActivate = { tabs.activate(it) }, onClose = { tabs.close(it); tabStates.removeState(tabName(it)) }
        )
        val shownItems = costItems(costs[active], costItems)
        val now = timeUntil((shownItems as? CostItems.Failed)?.retryAt)
        val banners = when (active) {
            is ClientTab -> listOf(strings.message(if (active.id < 0) "client.new.hint" else "client.local"))
            is ProductTab -> listOf(strings.message(if (active.id < 0) "product.new.hint" else "product.local"))
            is CostTab -> costs[active]?.let { costBanners(it, shownItems, strings, now) }
            else -> byId[active]?.takeIf { it.frozen }
                ?.let { listOf(strings.dates.frozenInvoice(it.ksefDate)) }
        }.orEmpty()
        if (banners.isEmpty()) Divider(Orientation.Horizontal, Modifier.fillMaxWidth())
        for (banner in banners) DefaultInformationBanner(
            Modifier.fillMaxWidth(),
            icon = null
        ) {
            SelectionContainer {
                Text(
                    banner,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        when (active) {
            is ClientTab -> clients[active.id]?.let { client ->
                tabStates.SaveableStateProvider(tabName(active)) {
                    ClientDetails(
                        client,
                        clientEdits,
                        warningsOf,
                        tabs,
                        focus.editor
                    )
                }
            }

            is ProductTab -> productRows[active.id]?.let { product ->
                tabStates.SaveableStateProvider(tabName(active)) {
                    ProductDetails(
                        product,
                        productEdits,
                        warningsOf,
                        tabs,
                        focus.editor
                    )
                }
            }

            is CostTab -> costs[active]?.let { cost ->
                tabStates.SaveableStateProvider(tabName(active)) {
                    CostDetails(cost, shownItems, tabs, focus.editor, onShowPrices)
                }
            }

            else -> byId[active]?.let { inv ->
                tabStates.SaveableStateProvider(tabName(inv.id)) {
                    InvoiceDetails(
                        inv,
                        invoices,
                        products,
                        edits,
                        suggestions,
                        tabs,
                        warningsOf,
                        defaultQuantity,
                        defaultPrice,
                        defaultNotes,
                        clientReference,
                        clientLink,
                        productLink,
                        invoiceLink,
                        focus.editor
                    )
                }
            }
        }
    }
}
