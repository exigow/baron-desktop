package baron.cost.price

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class GoodsTest {
    private val fillet = CostProduct("5260001234", "index:382667", "kg", "PLN")

    @Test
    fun `lists each bought product once under its latest name`() {
        val purchases = listOf(
            purchase(fillet, "2026-10-03", "Filet z kurczaka"),
            purchase(fillet, "2026-12-07", "FILET Z KURCZAKA ŚWIEŻY"),
            purchase(fillet, "2026-11-01", "Filet"),
            purchase(fillet.copy(code = "index:1"), "2026-11-01", "Skrzydełka")
        )
        assertEquals(
            listOf(Good(fillet, "FILET Z KURCZAKA ŚWIEŻY", 3), Good(fillet.copy(code = "index:1"), "Skrzydełka", 1)),
            Goods.of(purchases)
        )
    }

    @Test
    fun `leaves out what was only taken back`() {
        val returned = Purchase(fillet, "2026-10-03", BigDecimal("-1"), BigDecimal("-20"), "Filet")
        assertEquals(emptyList(), Goods.of(listOf(returned)))
    }

    @Test
    fun `tells the goods of one name apart by their unit`() {
        val boxed = fillet.copy(unit = "szt")
        val elsewhere = fillet.copy(seller = "1")
        val purchases = listOf(
            purchase(fillet, "2026-10-03", "Filet"),
            purchase(boxed, "2026-10-03", "Filet"),
            purchase(elsewhere, "2026-10-03", "Filet")
        )
        assertEquals(listOf("Filet (kg)", "Filet (szt)", "Filet"), Goods.of(purchases).map { it.name })
    }

    @Test
    fun `keeps the most bought goods in their order when there are too many to chart`() {
        val goods = listOf(1, 5, 3, 4).mapIndexed { at, purchases ->
            Good(fillet.copy(code = "index:$at"), "Filet $at", purchases)
        }
        val targets = goods.map { it.target }
        assertEquals(targets, Goods.mostBought(targets, goods, limit = 4))
        assertEquals(listOf("Filet 1", "Filet 3"), Goods.mostBought(targets, goods, limit = 2).map { it.name })
    }

    private fun purchase(product: CostProduct, date: String, name: String) =
        Purchase(product, date, BigDecimal.ONE, BigDecimal.TEN, name)
}
