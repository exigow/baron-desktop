package baron.invoice.paste

import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.paste.SmartPaste.rows
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SmartPasteTest {
    @Test
    fun `reads the shopping list from the user's example`() {
        assertEquals(
            listOf("Schab\t2\tkg\t\t", "ziemniaki\t5\t\t\t", "Homar\t1\tszt.\t\t"),
            rows("Schab 2kg\nziemniaki 5\nHomar 1 szt", UNITS)
        )
    }

    @Test
    fun `reads the quantity before or after the name`() {
        assertEquals(listOf("kaczki\t2\t\t\t"), rows("2 kaczki", UNITS))
        assertEquals(listOf("kaczka\t2\t\t\t"), rows("- kaczka x2", UNITS))
        assertEquals(listOf("wątróbki drobiowej\t1.5\tkg\t\t"), rows("1,5 kg wątróbki drobiowej", UNITS))
        assertEquals(listOf("mielone 60/40\t4\t\t\t"), rows("mielone 60/40: 4", UNITS))
        assertEquals(listOf("Okoń patroszony\t10\tszt.\t\t"), rows("Okoń patroszony 10 sztuk\r\n", UNITS))
    }

    @Test
    fun `keeps the name as written and spells the unit as the products do`() {
        assertEquals(listOf("schab bez kosci\t2\tkg\t\t"), rows("schab bez kosci 2 KG", UNITS))
        assertEquals(listOf("Przegrzebki\t2\top.\t\t"), rows("Przegrzebki 2op", UNITS))
        assertEquals(listOf("Homar\t2\tszt\t\t"), rows("Homar 2 szt.", listOf("szt")))
        assertEquals(listOf("Sok\t3\tkart.\t\t"), rows("Sok 3 kart", UNITS))
    }

    @Test
    fun `puts a line it cannot read into the name`() {
        assertEquals(listOf("mielone 60/40\t\t\t\t"), rows("mielone 60/40", UNITS))
        assertEquals(listOf("Mleko 2 duże\t\t\t\t"), rows("Mleko 2 duże", UNITS))
        assertEquals(listOf("coś na obiad\t\t\t\t", "2\t\t\t\t"), rows("coś na obiad\n\n2", UNITS))
        assertEquals(listOf("a b c\t\t\t\t"), rows("a\tb\tc", UNITS))
    }

    @Test
    fun `reads any text as rows of the table`() {
        val pieces = listOf(
            "\t", " ", "\n", "\r", " ", "\u0000", "2", "0,5", "1.", "x", "kg", "szt.", "Okoń", "😀", "-", ":", "%",
            "9".repeat(400), "ż".repeat(5000), "/", "\\", "\"", "x2", "2x", "..", ",,"
        )
        val random = Random(SEED)
        repeat(FUZZ_ROUNDS) {
            val list = (1..random.nextInt(1, MAX_PIECES)).joinToString("") { pieces.random(random) }
            rows(list, UNITS).forEach { row ->
                assertEquals(SERVICE_COLUMNS.size, row.split('\t').size, list)
                assertFalse(row.contains('\n') || row.contains('\r'), list)
            }
        }
    }

    private companion object {
        const val SEED = 7
        const val FUZZ_ROUNDS = 2000
        const val MAX_PIECES = 40
        val UNITS = listOf("kg", "szt.", "kart.")
    }
}
