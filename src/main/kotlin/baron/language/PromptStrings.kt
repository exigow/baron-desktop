package baron.language

class PromptStrings(
    private val strings: Strings
) {
    fun rollbackHint(count: Int, number: String?) =
        strings.counted(count, "rollback.prompt.invoices.one", "rollback.prompt.invoices.many", "number" to number)

    fun rollbackClientHint(count: Int, name: String?) =
        strings.counted(count, "rollback.prompt.client", "rollback.prompt.clients.many", "name" to name)

    fun rollbackProductHint(count: Int, name: String?) =
        strings.counted(count, "rollback.prompt.product", "rollback.prompt.products.many", "name" to name)

    fun sendConflict(number: String) =
        strings.message("send.conflict", "number" to number)

    fun sendDeleted(number: String) =
        strings.message("send.deleted", "number" to number)

    fun syncDeleted(names: List<String>) =
        strings.counted(names.size, "sync.deleted.one", "sync.deleted.many", "names" to names.joinToString(", "))

    fun sendUnresolvedClient(number: String) =
        strings.message("send.unresolved.client", "number" to number)

    fun sendUnknownTaxRate(number: String, service: String) =
        strings.message("send.unknown.tax.rate", "number" to number, "service" to service)

    fun sendRejected(number: String, reason: String) =
        strings.message("send.rejected", "number" to number, "reason" to reason)

    fun sendRejectedRow(name: String, reason: String) =
        strings.message("send.rejected.row", "name" to name, "reason" to reason)

    fun apiFailed(status: Int) =
        strings.message("api.error.status", "status" to status)
}
