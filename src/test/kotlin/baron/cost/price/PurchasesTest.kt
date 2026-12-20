package baron.cost.price

import baron.cost.CostLine
import baron.cost.CostRow
import baron.cost.ksef.KsefInvoice
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class PurchasesTest {
    private val fillet = CostLine(
        "FILET Z KURCZAKA", "382667", "2800000012345", "KG", BigDecimal("2.5"), BigDecimal("21.99"),
        net = BigDecimal("50.00")
    )

    @Test
    fun `tells the products of a seller apart by their index`() {
        val renamed = fillet.copy(name = "Filet z kurczaka świeży", unit = "kg ")
        val purchases = Purchases.of(" 5260001234 ", "2026-12-07", KsefInvoice(listOf(fillet, renamed)))
        val product = CostProduct("5260001234", "index:382667", "kg", "PLN")
        assertEquals(listOf(product, product), purchases.map { it.product })
        assertEquals(0, BigDecimal("20").compareTo(purchases.first().price))
    }

    @Test
    fun `falls back to the barcode and then the name of a product`() {
        val lines = listOf(fillet.copy(index = ""), fillet.copy(index = "", gtin = "", name = " Dorsz "))
        val purchases = Purchases.of("1", "2026-12-07", KsefInvoice(lines, "EUR"))
        assertEquals(listOf("gtin:2800000012345", "name:dorsz"), purchases.map { it.product.code })
        assertEquals(listOf("EUR", "EUR"), purchases.map { it.product.currency })
    }

    @Test
    fun `works the net value out of what a line has`() {
        val priced = CostLine("ON", unit = "l", quantity = BigDecimal("40"), unitNet = BigDecimal("5"))
        val gross = CostLine("ON", unit = "l", quantity = BigDecimal("40"), gross = BigDecimal("246"), vat = "23")
        val unknown = CostLine("ON", unit = "l", quantity = BigDecimal("40"), gross = BigDecimal("246"), vat = "zw")
        val empty = CostLine("Transport", net = BigDecimal("10"))
        val purchases = Purchases.of("1", "2026-12-07", KsefInvoice(listOf(priced, gross, unknown, empty)))
        assertEquals(listOf("200", "200"), purchases.map { it.net.stripTrailingZeros().toPlainString() })
    }

    @Test
    fun `takes back the lines from before a correction`() {
        val after = fillet.copy(quantity = BigDecimal("2"), net = BigDecimal("40.00"))
        val purchases = Purchases.of("1", "2026-12-09", KsefInvoice(listOf(fillet.copy(before = true), after)))
        assertEquals(listOf(BigDecimal("-2.5"), BigDecimal("2")), purchases.map { it.quantity })
        assertEquals(listOf(BigDecimal("-50.00"), BigDecimal("40.00")), purchases.map { it.net })
        assertEquals(listOf(false, true), purchases.map { it.bought })
    }

    @Test
    fun `names the product of a line of a cost`() {
        val cost = CostRow("c1", "FV 7", "2026-12-07", "MAKRO", "5260001234", "", CostRow.KSEF)
        val target = Purchases.target(cost, KsefInvoice(listOf(fillet)), fillet)
        assertEquals(PriceTarget(CostProduct("5260001234", "index:382667", "kg", "PLN"), "FILET Z KURCZAKA"), target)
    }
}
