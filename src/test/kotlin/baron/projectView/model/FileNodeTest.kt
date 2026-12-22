package baron.projectView.model

import baron.cost.CostRow
import baron.cost.CostTab
import baron.cost.price.CostProduct
import baron.cost.price.Good
import baron.projectView.model.FileNode.Companion.costNodes
import baron.projectView.model.FileNode.Companion.goodNodes
import baron.projectView.model.FileNodes.treeRows
import kotlin.test.Test
import kotlin.test.assertEquals

class FileNodeTest {
    @Test
    fun `groups the costs by day from the newest and by number within a day`() {
        val costs = listOf(
            cost("a", "2026-11-30", "Ryby"),
            cost("b", "2026-12-19", "Warzywa"),
            cost("c", "2026-12-19", "Makro")
        )
        val nodes = costNodes(costs)
        assertEquals(
            listOf(
                CostFolder("2026"), CostFolder("2026-12"), CostFolder("2026-12-19"), CostTab("c"), CostTab("b"),
                CostFolder("2026-11"), CostFolder("2026-11-30"), CostTab("a")
            ),
            treeRows(nodes)
        )
    }

    @Test
    fun `groups the goods by their seller from the most bought from`() {
        val makro = CostProduct("5260001234", "index:1", "kg", "PLN")
        val bakery = CostProduct("1", "index:1", "szt", "PLN")
        val unknown = CostProduct("2", "index:1", "szt", "PLN")
        val goods = listOf(
            Good(makro, "Żeberka", 2), Good(bakery, "Chleb", 4), Good(makro.copy(code = "index:2"), "Filet", 1),
            Good(unknown, "Sól", 1)
        )
        val nodes = goodNodes(goods, mapOf("5260001234" to "Makro", "1" to "Łucja Piekarnia"))
        assertEquals(
            listOf(
                SellerFolder("1"), bakery, SellerFolder("5260001234"), makro, makro.copy(code = "index:2"),
                SellerFolder("2"), unknown
            ),
            treeRows(nodes)
        )
        assertEquals(
            listOf("Łucja Piekarnia" to 4, "Makro" to 3, "2" to 1),
            nodes.map { (it.item as TreeItem.SellerItem).let { seller -> seller.name to seller.purchases } }
        )
    }

    @Test
    fun `finds the matching rows of the open folders only`() {
        val makro = CostProduct("1", "index:1", "kg", "PLN")
        val farm = CostProduct("2", "index:1", "kg", "PLN")
        val wings = makro.copy(code = "index:2")
        val goods = listOf(Good(makro, "Filet z kurczaka", 2), Good(wings, "Skrzydełka", 1), Good(farm, "Filet", 1))
        val nodes = goodNodes(goods, emptyMap())
        val fillets = { item: TreeItem -> item is TreeItem.GoodLeaf && item.good.name.startsWith("Filet") }
        assertEquals(
            listOf<Any>(makro, farm),
            FileNodes.matchingRows(nodes, setOf(SellerFolder("1"), SellerFolder("2")), fillets)
        )
        assertEquals(listOf<Any>(makro), FileNodes.matchingRows(nodes, setOf(SellerFolder("1")), fillets))
    }

    private fun cost(uuid: String, date: String, seller: String) =
        CostRow(uuid, "FV $uuid", date, seller, "", "", "infakt")
}
