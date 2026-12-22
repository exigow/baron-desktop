package baron

import baron.toolWindow.ToolWindow
import kotlin.test.Test
import kotlin.test.assertEquals

class ComparePricesUiTest : BaseUiTest() {
    @Test
    fun `charts the goods found by a filter across their sellers`() {
        buysGoods(seller = MAKRO, taxCode = "5260001234", date = "2026-12-01", FILLET, WINGS)
        buysGoods(seller = FARM, taxCode = "1132853869", date = "2026-12-15", FRESH_FILLET, WINGS)
        tutorial {
            showToolWindow(ToolWindow.Goods)
            clickRow(ToolWindow.Goods, MAKRO)
            filterRows("filet kur")
            assertEquals(listOf(1, 1, 0), listOf(FILLET, FRESH_FILLET, WINGS).map { shownRows(ToolWindow.Goods, it) })

            clickRow(ToolWindow.Goods, FRESH_FILLET)
            assertEquals(listOf(1, 1, 0), listOf(FILLET, FRESH_FILLET, WINGS).map { shownRows(ToolWindow.Goods, it) })

            selectAllRows()
            openSelectedRows()
            assertEquals(setOf(FILLET, MAKRO, FRESH_FILLET, FARM), chartLegend().toSet())
        }
    }

    private companion object {
        const val MAKRO = "Makro"
        const val FARM = "Farma Drobiu"
        const val FILLET = "Filet z kurczaka"
        const val FRESH_FILLET = "Filet z kurczaka świeży"
        const val WINGS = "Skrzydełka"
    }
}
