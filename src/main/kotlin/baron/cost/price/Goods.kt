package baron.cost.price

object Goods {
    // important detail: a good is called the way its last purchase called it, sellers rename what they sell
    fun of(purchases: List<Purchase>): List<Good> {
        val goods = purchases.filter { it.bought }
            .groupBy { it.product }
            .map { (product, bought) -> Good(product, bought.maxBy { it.date }.name, bought.size) }
        val repeated = goods.groupingBy { it.product.seller to it.name }
            .eachCount()
            .filterValues { it > 1 }.keys
        return goods.map { good ->
            val unit = good.product.unit.takeIf { it.isNotEmpty() && (good.product.seller to good.name) in repeated }
            if (unit == null) good else good.copy(name = "${good.name} ($unit)")
        }
    }
}
