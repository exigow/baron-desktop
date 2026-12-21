package baron.cost.price

import baron.cost.CostLine
import baron.cost.CostRow
import baron.cost.ksef.KsefInvoice
import java.math.BigDecimal
import java.math.MathContext

object Purchases {
    private val HUNDRED = BigDecimal(100)

    fun target(cost: CostRow, invoice: KsefInvoice, line: CostLine): PriceTarget =
        PriceTarget(product(cost.sellerTaxCode, invoice.currency, line), line.name.trim())

    // important detail: a correction takes back the lines from before it and adds the lines from after it
    fun of(seller: String, date: String, invoice: KsefInvoice, cost: String = ""): List<Purchase> =
        invoice.lines.mapNotNull { line ->
            val quantity = line.quantity?.takeIf { it.signum() != 0 }
            val net = quantity?.let { net(line, it) }
            if (quantity == null || net == null) return@mapNotNull null
            val product = product(seller, invoice.currency, line)
            val name = line.name.trim()
            if (line.before) Purchase(product, date, quantity.negate(), net.negate(), name, cost)
            else Purchase(product, date, quantity, net, name, cost)
        }

    private fun product(seller: String, currency: String, line: CostLine): CostProduct {
        val code = when {
            line.index.isNotBlank() -> "index:" + line.index.trim()
            line.gtin.isNotBlank() -> "gtin:" + line.gtin.trim()
            else -> "name:" + line.name.trim().lowercase()
        }
        return CostProduct(seller.trim(), code, line.unit.trim().lowercase(), currency)
    }

    private fun net(line: CostLine, quantity: BigDecimal): BigDecimal? =
        line.net ?: line.unitNet?.multiply(quantity) ?: line.gross?.let { gross ->
            line.vat.toBigDecimalOrNull()
                ?.let { gross.multiply(HUNDRED).divide(HUNDRED + it, MathContext.DECIMAL64) }
        }
}
