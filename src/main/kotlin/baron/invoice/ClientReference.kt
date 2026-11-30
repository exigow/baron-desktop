package baron.invoice

import baron.client.ClientMatch
import baron.client.ClientRow
import baron.edits.ClientBinding


class ClientReference(
    clients: Collection<ClientRow>
) {
    val names get() = byName.keys
    private val ids = clients.map { it.id }
        .toSet()
    private val byName = clients.filterNot { it.name.isBlank() }
        .groupBy { it.name.trim() }

    fun resolve(inv: InvoiceRow, name: String, binding: ClientBinding?): Long? {
        val typed = name.trim()
        val linked = inv.clientData?.id
        return when {
            typed.isEmpty() -> null
            binding != null && binding.name == typed && binding.id in ids -> binding.id
            linked != null && linked in ids && typed == inv.client.trim() -> linked
            else -> byName[typed]?.singleOrNull()?.id
        }
    }

    fun resolve(inv: InvoiceRow) =
        resolve(inv, inv.client, null)

    fun match(inv: InvoiceRow, name: String, binding: ClientBinding?) =
        when {
            resolve(inv, name, binding) != null -> ClientMatch.Resolved
            name.trim() in byName -> ClientMatch.Ambiguous
            else -> ClientMatch.Unknown
        }
}
