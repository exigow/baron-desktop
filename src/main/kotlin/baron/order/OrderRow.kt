package baron.order

data class OrderRow(
    val text: String,
    val known: Boolean,
    val boughtOn: String? = null
) {
    val cells get() = text.split('\t')
}
