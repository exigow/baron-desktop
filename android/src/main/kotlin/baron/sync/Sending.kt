package baron.sync

import baron.AppModel
import baron.client.ClientDetails.editedClient
import baron.edits.Edit
import baron.invoice.InvoiceRow
import baron.navigation.Screen
import baron.notifications.NotificationAction
import baron.product.ProductDetails.editedProduct
import baron.sync.conflict.InvoiceConflict

class Sending(
    private val model: AppModel
) {
    private val navigation get() = model.navigation
    private val notifications get() = model.notifications
    private val edits get() = model.edits

    fun send(checked: List<InvoiceRow>) {
        val sending = edits.of(checked)
        val drafts = Drafts(
            model.newClients.rows.associate { it.id to editedClient(it, model.clientEdits.text(it)) },
            model.newProducts.rows.map { editedProduct(it, model.productEdits.text(it)) }
        )
        model.sync.save(
            sending,
            model.clientReference,
            drafts,
            ::created,
            { saved -> sent(sending, saved) },
            { conflicts -> conflicts.forEach(::conflicted) }
        )
    }

    private fun conflicted(conflict: InvoiceConflict) {
        val number = model.title(conflict.invoice)
        val remote = conflict.remoteText
            ?: return notifications.error({ message("send.failed") }) { prompts.sendDeleted(number) }
        val overwrite = NotificationAction({ message("send.overwrite") }) { edits.rebase(conflict.invoice.id, remote) }
        notifications.error({ message("send.failed") }, listOf(overwrite)) { prompts.sendConflict(number) }
    }

    private fun sent(sending: Map<InvoiceRow, Edit>, saved: Map<Long, InvoiceRow>) {
        sending.forEach { (inv, edit) ->
            val row = saved[inv.id] ?: return@forEach
            edits.sent(inv.id, edit, row)
            if (row.id != inv.id) navigation.replace(Screen.Invoice(inv.id), Screen.Invoice(row.id))
        }
        model.newInvoices.discard(saved.keys.filter { it < 0 })
    }

    private fun created(commit: InvoiceCommit) {
        commit.clients.forEach { (draft, client) -> navigation.replace(Screen.Client(draft), Screen.Client(client.id)) }
        model.clientEdits.rollback(commit.clients.keys)
        model.newClients.discard(commit.clients.keys)
        commit.products.forEach { (draft, product) ->
            navigation.replace(Screen.Product(draft), Screen.Product(product.id))
        }
        model.productEdits.rollback(commit.products.keys)
        model.newProducts.discard(commit.products.keys)
    }
}
