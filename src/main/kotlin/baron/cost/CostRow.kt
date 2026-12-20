package baron.cost

import baron.client.ClientName

data class CostRow(
    val uuid: String,
    val number: String,
    val date: String,
    val seller: String,
    val sellerTaxCode: String,
    val category: String,
    val source: String,
    val receivedDate: String = "",
    val dueDate: String = "",
    val loaded: Boolean = false,
    val missing: Boolean = false
) {
    val ksef get() = source == KSEF
    val pending get() = ksef && !loaded && !missing
    val month get() = date.take(7)
    val year get() = date.take(4)
    val name
        get() = ClientName.stem(seller)
            .ifBlank { category }
            .ifBlank { number }
    val title get() = number.ifBlank { name }

    companion object {
        const val KSEF = "ksef"
    }
}
