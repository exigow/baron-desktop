package baron.order

import baron.invoice.InvoiceEditing.prefilledRow
import baron.invoice.InvoiceText.NEW_ROW
import baron.invoice.InvoiceText.quantity
import baron.invoice.price.PastPrice
import baron.invoice.service.ServiceLine
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.util.PolishOrder
import baron.warnings.UnchangedPriceWarning.YEARS
import java.time.LocalDate
import java.time.Period
import java.util.concurrent.ConcurrentHashMap

class OrderRows(
    private val products: List<ServiceLine>,
    purchases: List<PastPrice>,
    today: LocalDate,
    private val defaultQuantity: Double?,
    private val defaultPrice: Long?
) {
    private val bought = purchases.filter { past ->
        runCatching { Period.between(LocalDate.parse(past.date), today).years < YEARS }.getOrDefault(false)
    }
    private val counts = bought.groupingBy { serviceKey(it.line.name) }
        .eachCount()
    private val units = (bought.map { it.line.unit } + products.map { it.unit }).filterNot { it.isBlank() }
        .groupingBy { it }
        .eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy(PolishOrder) { it.key })
        .map { it.key }
    private val families = units.map(OrderUnits::family)
        .toSet()
    private val listed = products.filter { it.name.isNotBlank() }
        .associateBy { serviceKey(it.name) }
    private val matcher = ProductMatcher(
        bought.filter { it.frozen || serviceKey(it.line.name) in listed }
            .map { it.line.name }
    )
    private val read = ConcurrentHashMap<OrderLine, OrderRow>()

    fun of(text: String): List<OrderRow> =
        OrderParser.parse(text) { OrderUnits.isUnit(it, families) }
            .map { read.getOrPut(it) { row(it) } }

    private fun row(line: OrderLine): OrderRow {
        val name = matcher.match(line.name) { counts[serviceKey(it)] ?: 0 }
        val key = name?.let(::serviceKey)
        val purchases = bought.filter { serviceKey(it.line.name) == key }
        val paid = purchases.map { it.line }
        val catalog = listed[key]
        val product = catalog ?: paid.firstOrNull()
        val unit = line.unit.takeIf { it.isNotBlank() }
            ?.let { OrderUnits.spelled(it, paid.map(ServiceLine::unit) + product?.unit.orEmpty() + units) }
        val past = paid.firstOrNull { unit == null || OrderUnits.family(it.unit) == OrderUnits.family(unit) }
        val typed = (name ?: line.name).replace('\t', ' ') + "\t" + line.quantity?.let(::quantity)
            .orEmpty() + NEW_ROW.drop(1)
        val filled = product ?: ServiceLine(line.name, 0.0, "", 0, 0, "")
        return OrderRow(
            prefilledRow(typed, filled.copy(unit = unit ?: filled.unit), past, defaultQuantity, defaultPrice),
            known = catalog != null,
            boughtOn = purchases.firstOrNull()?.date
        )
    }
}
