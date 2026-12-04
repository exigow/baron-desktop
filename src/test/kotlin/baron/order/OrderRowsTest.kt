package baron.order

import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.money
import baron.invoice.price.PastPrice
import baron.invoice.service.ServiceLine
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class OrderRowsTest {
    private val products = listOf(
        product("Przegrzebki mrożone", "op."),
        product("Okoń patroszony"),
        product("Okoń filet"),
        product("Wątróbka drobiowa"),
        product("Policzki wołowe"),
        product("Polędwica wołowa"),
        product("Mielone wołowo-wieprzowe 60/40"),
        product("Kaczka cała", "szt.")
    )
    private val bought = listOf(
        PastPrice(product("Okoń patroszony", price = 4200), "2026-03-01", "Bistro", BISTRO, frozen = true),
        PastPrice(product("Okoń patroszony", "szt.", 900), "2026-02-01", "Bistro", BISTRO, frozen = true),
        PastPrice(product("Ozory wołowe", price = 3100), "2026-01-01", "Bistro", BISTRO, frozen = true),
        PastPrice(product("Przegrzebki mrożone", "op.", 12000), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Wątróbka drobiowa", price = 1500), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Policzki wołowe", price = 3900), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Mielone wołowo-wieprzowe 60/40", price = 2500), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Kaczka cała", "szt.", 5000), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Flaki wolowe", price = 800), "2026-01-01", "Bistro", BISTRO),
        PastPrice(product("Golonka", price = 700), "2025-06-01", "Bistro", BISTRO, frozen = true)
    )

    @Test
    fun `reads the order from the user's example`() {
        val order = "Przegrzebki 2op\nOkoń patroszony 10 sztuk\nWatróbka drobiowa 3kg\nPoliki wołowe 20 kg"
        assertEquals(
            listOf(
                "Przegrzebki mrożone\t2\top.\t${money(12000)}\t5",
                "Okoń patroszony\t10\tszt.\t${money(900)}\t5",
                "Wątróbka drobiowa\t3\tkg\t${money(1500)}\t5",
                "Policzki wołowe\t20\tkg\t${money(3900)}\t5"
            ),
            rows(order).map { it.text }
        )
    }

    @Test
    fun `reads the quantity before or after the name`() {
        assertEquals("Kaczka cała\t2\tszt.\t${money(5000)}\t5", rows("2 kaczki").single().text)
        assertEquals("Kaczka cała\t2\tszt.\t${money(5000)}\t5", rows("- kaczka x2").single().text)
        assertEquals("Wątróbka drobiowa\t1.5\tkg\t${money(1500)}\t5", rows("1,5 kg wątróbki drobiowej").single().text)
        assertEquals("Mielone wołowo-wieprzowe 60/40\t\tkg\t${money(2500)}\t5", rows("mielone 60/40").single().text)
        assertEquals("Mielone wołowo-wieprzowe 60/40\t4\tkg\t${money(2500)}\t5", rows("mielone 60/40: 4").single().text)
    }

    @Test
    fun `prefers what the client bought and the latest price paid for the unit`() {
        assertEquals("Okoń patroszony\t3\tkg\t${money(4200)}\t5", rows("okonie 3").single().text)
        assertEquals("okoń filet\t3\t\t\t", rows("okoń filet 3").single().text)
        assertEquals("Ozory wołowe\t1\tkg\t${money(3100)}\t5", rows("ozory 1kg").single().text)
        assertEquals(listOf("2026-03-01", null), rows("okonie 3 szt\nokoń filet").map { it.boughtOn })
    }

    @Test
    fun `keeps a line it does not recognize and fills the defaults`() {
        val rows = OrderRows(products, emptyList(), TODAY, defaultQuantity = 1.0, defaultPrice = 1)
            .of("Homar 2 szt\n\nOkoń")
        assertEquals(listOf("Homar\t2\tszt.\t${money(1)}\t", "Okoń\t1\t\t${money(1)}\t"), rows.map { it.text })
        assertEquals(listOf(false, false), rows.map { it.known })
    }

    @Test
    fun `matches only what the client bought, and only when it is close`() {
        assertEquals("polędwica\t2\tkg\t\t", rows("polędwica 2 kg").single().text)
        assertEquals("polędwica wołowa\t2\tkg\t\t", rows("polędwica wołowa 2 kg").single().text)
        assertEquals("polik woł\t1\tkg\t\t", rows("polik woł 1kg").single().text)
        assertEquals("flaki\t1\tkg\t\t", rows("flaki 1kg").single().text)
        assertEquals("golonka\t1\tkg\t\t", rows("golonka 1kg").single().text)
        assertEquals(
            listOf(false, false, false, true),
            rows("polędwica\npolędwica wołowa\nozory\nkaczka").map { it.known }
        )
    }

    @Test
    fun `reads pasted columns as one line`() {
        assertEquals("Kaczka cała\t2\tszt.\t${money(5000)}\t5", rows("Kaczka\tcała\t\t2\tszt.\r\n").single().text)
        assertEquals("a b c d e f g\t\t\t\t", rows("a\tb\tc\td\te\tf\tg").single().text)
        assertEquals("kg\t2\t\t\t", rows("2 kg").single().text)
    }

    @Test
    fun `reads any text as rows of five cells`() {
        val pieces = listOf(
            "\t", " ", "\n", "\r", "\u00a0", "\u0000", "2", "0,5", "1.", "x", "kg", "szt.", "Okoń", "😀", "-", ":", "%",
            "9".repeat(400), "ż".repeat(5000), "/", "\\", "\"", "x2", "2x", "..", ",,"
        )
        val random = Random(SEED)
        repeat(FUZZ_ROUNDS) {
            val order = (1..random.nextInt(1, MAX_PIECES)).joinToString("") { pieces.random(random) }
            rows(order).forEach { row ->
                assertEquals(SERVICE_COLUMNS.size, row.cells.size, order)
                assertFalse(row.text.contains('\n') || row.text.contains('\r'), order)
            }
        }
    }

    private fun rows(order: String): List<OrderRow> =
        OrderRows(products, bought, TODAY, defaultQuantity = null, defaultPrice = null).of(order)

    private fun product(name: String, unit: String = "kg", price: Long = 0): ServiceLine =
        ServiceLine(name, 0.0, unit, price, 0, "5")

    companion object {
        private const val BISTRO = 1L
        private val TODAY = LocalDate.parse("2026-06-01")
        private const val SEED = 7
        private const val FUZZ_ROUNDS = 2000
        private const val MAX_PIECES = 40
    }
}
