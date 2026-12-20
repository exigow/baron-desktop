package baron.statistics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatisticsTabsTest {
    private val tabs = StatisticsTabs().apply {
        show(listOf("a"))
        show(listOf("b"))
        show(listOf("c"))
        active = listOf("b")
    }

    @Test
    fun `closes all the tabs`() {
        tabs.closeAll()
        assertEquals(emptyList(), tabs.opened)
        assertNull(tabs.active)
    }

    @Test
    fun `closes the tabs other than the active one`() {
        tabs.closeOthers()
        assertEquals(listOf(listOf("b")), tabs.opened)
        assertEquals(listOf("b"), tabs.active)
    }
}
