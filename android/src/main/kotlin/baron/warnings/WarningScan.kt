package baron.warnings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import baron.AppModel
import baron.client.ClientDetails.clientText
import baron.client.ClientTab
import baron.edits.Edit
import baron.invoice.InvoiceText.detailsText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WarningScan(
    private val model: AppModel,
    private val scope: CoroutineScope
) {
    var warnings by mutableStateOf<Map<Any, List<Warning>>>(emptyMap())
        private set

    fun start() {
        scope.launch { inspect() }
    }

    // important detail: the state is read here, on the thread of the UI, and only its values go to the background.
    private suspend fun inspect() {
        snapshotFlow { Triple(model.inspection, model.invoices, model.clientsById) }
            .collectLatest { (inspection, invoices, clients) ->
                val saved = withContext(Dispatchers.Default) {
                    val texts = invoices.associate { it.id to detailsText(it) } +
                        clients.values.associate { ClientTab(it.id) to clientText(it) }
                    texts.mapValues { (tab, text) -> inspection.warningsOf(tab, text, null) }
                        .filterValues { it.isNotEmpty() }
                }
                val invoiceIds = invoices.map { it.id }
                    .toSet()
                var computed = false
                val edited = snapshotFlow { model.edits.all() to model.clientEdits.all() }
                edited.collectLatest { (invoiceEdits, clientTexts) ->
                    if (computed) delay(SETTLE_DELAY_MILLIS)
                    computed = true
                    warnings = withContext(Dispatchers.Default) {
                        val texts: Map<Any, Edit> = invoiceEdits.filterKeys { it in invoiceIds } +
                            clientTexts.filterKeys { it in clients }
                                .mapKeys { ClientTab(it.key) }
                        (saved + texts.mapValues { (tab, edit) -> inspection.warningsOf(tab, edit.text, edit.client) })
                            .filterValues { it.isNotEmpty() }
                    }
                }
            }
    }

    companion object {
        const val SETTLE_DELAY_MILLIS = 300L
    }
}
