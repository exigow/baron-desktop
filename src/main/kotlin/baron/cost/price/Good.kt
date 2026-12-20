package baron.cost.price

data class Good(
    val product: CostProduct,
    val name: String,
    val purchases: Int
) {
    val target get() = PriceTarget(product, name)
}
