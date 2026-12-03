package baron.edits

import androidx.compose.runtime.snapshotFlow
import baron.AppModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class EditsKeeper(
    private val model: AppModel,
    private val scope: CoroutineScope
) {
    fun start() {
        val settings = model.settings
        keep({ model.newInvoices.rows }) { rows -> settings.keep { it.copy(newInvoices = rows) } }
        keep({ model.newClients.rows }) { rows -> settings.keep { it.copy(newClients = rows) } }
        keep({ model.newProducts.rows }) { rows -> settings.keep { it.copy(newProducts = rows) } }
        keep({ model.edits.all() }) { all -> settings.keepLater { it.copy(invoiceEdits = all) } }
        keep({ model.clientEdits.all() }) { all -> settings.keepLater { it.copy(clientEdits = all) } }
        keep({ model.productEdits.all() }) { all -> settings.keepLater { it.copy(productEdits = all) } }
        keep({ model.invoices }) { model.edits.settle(it) }
        keep({ model.clientsById }) { model.clientEdits.settle(it.values) }
        keep({ model.productsById }) { model.productEdits.settle(it.values) }
    }

    private fun <T> keep(read: () -> T, write: suspend (T) -> Unit) {
        scope.launch { snapshotFlow(read).collectLatest { write(it) } }
    }
}
