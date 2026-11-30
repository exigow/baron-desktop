package baron.sync.cache

data class RowIds(
    val invoices: Set<Long> = emptySet(),
    val products: Set<Long> = emptySet(),
    val clients: Set<Long> = emptySet()
) {
    operator fun minus(other: RowIds): RowIds =
        RowIds(invoices - other.invoices, products - other.products, clients - other.clients)
}
