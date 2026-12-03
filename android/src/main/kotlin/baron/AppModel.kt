package baron

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import baron.client.ClientDetails.editedClient
import baron.client.ClientEdits
import baron.client.ClientRow
import baron.client.ClientTab
import baron.edits.NewRows
import baron.infakt.InfaktKeys.clearApiKey
import baron.invoice.ClientReference
import baron.invoice.InvoiceCompletion
import baron.invoice.InvoiceEdits
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.detailsText
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.issueDateOf
import baron.invoice.InvoiceText.numberOf
import baron.invoice.VatColumnMigration.migrated
import baron.invoice.completion.ColumnLookups
import baron.actions.Creation
import baron.edits.EditsKeeper
import baron.edits.Rollback
import baron.invoice.price.PriceHistory
import baron.sync.Sending
import baron.warnings.WarningScan
import baron.invoice.service.ServiceLine
import baron.invoice.service.VatRates
import baron.language.Strings
import baron.navigation.Navigation
import baron.navigation.Screen
import baron.notifications.Notifications
import baron.product.ProductDetails.editedProduct
import baron.product.ProductEdits
import baron.product.ProductRow
import baron.product.ProductTab
import baron.settings.Settings
import baron.sync.Sync
import baron.sync.cache.Cache
import baron.sync.cache.CacheContents
import baron.sync.cache.RowIds
import baron.usages.ServiceUsage.Companion.serviceUsages
import baron.util.PathManager
import baron.util.PolishOrder
import baron.warnings.Inspection
import baron.warnings.Severity
import baron.warnings.Warning
import baron.warnings.WarningContributor
import kotlinx.coroutines.CoroutineScope
import java.nio.file.Files
import java.nio.file.Path

class AppModel(
    val settings: Settings,
    private val cacheFile: Path,
    cached: CacheContents,
    private val scope: CoroutineScope
) {
    val notifications = Notifications()
    val navigation = Navigation()
    val sync = Sync(cacheFile, cached, scope, notifications, onMissingKey = { navigation.open(Screen.ApiKey) })
    val newInvoices = NewRows(settings.workspace.newInvoices, InvoiceRow::id)
    val newClients = NewRows(settings.workspace.newClients, ClientRow::id)
    val newProducts = NewRows(settings.workspace.newProducts, ProductRow::id)
    val clientEdits = ClientEdits(settings.workspace.clientEdits)
    val productEdits = ProductEdits(settings.workspace.productEdits)
    val strings: Strings get() = settings.language.strings
    val invoices: List<InvoiceRow> by derivedStateOf {
        (newInvoices.rows.reversed() + sync.invoices).sortedByDescending { it.date }
    }
    val invoicesById: Map<Long, InvoiceRow> by derivedStateOf { invoices.associateBy { it.id } }
    val edits = InvoiceEdits(
        invoices.mapNotNull { inv ->
            settings.workspace.invoiceEdits[inv.id]?.let { migrated(it, inv) }
                ?.takeIf { it.text != detailsText(inv) }
                ?.let { inv.id to it }
        }
            .toMap()
    )
    val clientsById: Map<Long, ClientRow> by derivedStateOf {
        val synced = sync.clients.associateBy { it.id }
        val invoiced = invoices.filter { it.id >= 0 }
            .mapNotNull { it.clientData }
            .distinctBy { it.id }
            .filter { synced[it.id]?.name.isNullOrBlank() }
            .associate { it.id to it.copy(note = synced[it.id]?.note.orEmpty()) }
        synced.filterValues { it.name.isNotBlank() } + invoiced + newClients.rows.associateBy { it.id }
    }
    val productsById: Map<Long, ProductRow> by derivedStateOf {
        sync.products.distinctBy { it.line.name }
            .associateBy { it.id } + newProducts.rows.associateBy { it.id }
    }
    val knownClients: Map<Long, ClientRow> by derivedStateOf {
        clientsById + newClients.rows.map { editedClient(it, clientEdits.text(it)) }
            .filter { it.id in clientsById }
            .associateBy { it.id }
    }
    val clientReference: ClientReference by derivedStateOf { ClientReference(knownClients.values) }
    val clientCounts: Map<Long, Int> by derivedStateOf {
        invoices.mapNotNull { it.clientData?.id }
            .groupingBy { it }
            .eachCount()
    }
    val productCounts: Map<String, Int> by derivedStateOf { serviceUsages(invoices).associate { it.name to it.count } }
    val clientRows: List<ClientRow> by derivedStateOf {
        clientsById.values.sortedWith(
            compareBy<ClientRow> { minOf(it.id, 0) }
                .thenByDescending { clientCounts[it.id] ?: 0 }
                .thenBy(PolishOrder) { it.name }
        )
    }
    val productRows: List<ProductRow> by derivedStateOf {
        productsById.values.sortedWith(
            compareBy<ProductRow> { minOf(it.id, 0) }
                .thenByDescending { productCounts[it.line.name] ?: 0 }
                .thenBy(PolishOrder) { it.line.name }
        )
    }
    val edited: List<InvoiceRow> by derivedStateOf {
        val ids = edits.editedIds()
        invoices.filter { it.id in ids || it.id < 0 }
    }
    val canSend: Boolean get() = sync.hasApiKey && !sync.running && edited.isNotEmpty()
    val creation = Creation(this)
    val rollback = Rollback(this)
    val sending = Sending(this)
    val warnings: Map<Any, List<Warning>> get() = scan.warnings
    val knownProducts: Map<Long, ProductRow> by derivedStateOf {
        productsById + newProducts.rows.map { editedProduct(it, productEdits.text(it)) }
            .filter { it.id in productsById }
            .associateBy { it.id }
    }
    val productLines: List<ServiceLine> by derivedStateOf {
        sync.products.map { it.line } + knownProducts.values.filter { it.id < 0 && it.line.name.isNotBlank() }
            .map { it.line }
    }
    val numberOwners: Map<Pair<String, String>, List<Long>> by derivedStateOf {
        val numbers = edits.all()
            .mapValues { numberOf(it.value.text) }
        invoices.groupBy({ it.kind to (numbers[it.id] ?: it.number) }, { it.id })
    }
    val inspection: Inspection by derivedStateOf {
        val preferences = settings.preferences
        val reference = clientReference
        Inspection(
            knownProducts.values.map { it.line.name }
                .filter { it.isNotBlank() },
            VatRates.of(invoices, productLines),
            WarningContributor.ALL.filter { it.name !in preferences.disabledWarnings }
                .associateWith { preferences.warningSeverities[it.name] ?: it.severity },
            invoices.groupBy { reference.resolve(it) },
            knownClients,
            reference,
            invoicesById,
            numberOwners,
            preferences.defaultQuantity,
            settings.defaultPrice
        )
    }
    private val lookups by derivedStateOf { ColumnLookups.of(invoices, productLines, knownClients.values) }
    private val scan = WarningScan(this, scope)

    init {
        sync.unsent = {
            RowIds(
                invoices = edits.editedIds(),
                products = productEdits.editedIds(),
                clients = clientEdits.editedIds()
            )
        }
        EditsKeeper(this, scope).start()
        scan.start()
    }

    fun title(inv: InvoiceRow): String =
        edits.title(inv, strings)

    fun titleOf(tab: Any): String =
        when (tab) {
            is ClientTab -> clientsById[tab.id]?.let { clientEdits.title(it, strings) }
            is ProductTab -> productsById[tab.id]?.let { productEdits.title(it, strings) }
            else -> invoicesById[tab]?.let(::title)
        }.orEmpty()

    fun isEdited(tab: Any): Boolean =
        when (tab) {
            is ClientTab -> clientEdits.isEdited(tab.id)
            is ProductTab -> productEdits.isEdited(tab.id)
            else -> edits.isEdited(tab as Long)
        }

    fun hasErrors(tab: Any): Boolean =
        warnings[tab].orEmpty()
            .any { it.severity == Severity.Error }

    fun warningsOf(tab: Any, text: String): List<Warning> =
        inspection.warningsOf(tab, text, (tab as? Long)?.let(edits::client))

    fun completion(inv: InvoiceRow, text: String): InvoiceCompletion {
        val history = PriceHistory.of(invoices, inv, issueDateOf(text, inv), clientReference)
        val preferences = settings.preferences
        return InvoiceCompletion(
            inv, productLines, history, lookups, clientReference, { edits.client(inv.id) },
            preferences.defaultQuantity, settings.defaultPrice, preferences.defaultNotes, strings
        )
    }

    fun client(inv: InvoiceRow, text: String): ClientRow? =
        clientReference.resolve(inv, invoiceClientOf(text), edits.client(inv.id))
            ?.let(knownClients::get)

    fun product(name: String): ProductRow? =
        knownProducts.values.firstOrNull { it.line.name.isNotBlank() && it.line.name.trim() == name.trim() }

    fun usages(target: Any): List<InvoiceRow> =
        when (target) {
            is ClientTab -> invoices.filter { it.clientData?.id == target.id }
            is ProductTab -> productsById[target.id]?.line?.name.let { name ->
                invoices.filter { inv -> inv.services.any { it.name == name } }
            }
            else -> emptyList()
        }

    fun erase() {
        settings.delete()
        Files.deleteIfExists(cacheFile)
        clearApiKey()
    }

    companion object {
        const val SETTLE_DELAY_MILLIS = 300L

        fun load(settings: Settings, scope: CoroutineScope): AppModel {
            val cacheFile = PathManager.cacheFile
            val cached = Cache.open(cacheFile)
                .use { it.contents() }
            return AppModel(settings, cacheFile, cached, scope)
        }
    }
}
