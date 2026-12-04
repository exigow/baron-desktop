package baron.order

data class OrderLine(
    val name: String,
    val quantity: Double?,
    val unit: String
)
