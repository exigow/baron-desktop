package baron.invoice

import baron.invoice.ShoppingListPrompt.listText
import kotlin.test.Test
import kotlin.test.assertEquals

class ShoppingListPromptTest {
    @Test
    fun `groups rows by shop without merging the same products`() {
        val first = "1\n\t\t\nJan\nSchab\t12\tkg\t28.90\t5\tmięsny na górczej\nReklamówki\t100\tszt\t0.10\t23\t\n"
        val second =
            "2\n\t\t\nEwa\nZiemniaki\t20\tkg\t2.00\t5\twarzywniak\nSchab\t3\tkg\t28.90\t5\tmięsny na górczej\n\t\t\t\t\t\n"
        val list = listOf(
            "1. mięsny na górczej\nSchab 12 kg\nSchab 3 kg",
            "2. warzywniak\nZiemniaki 20 kg",
            "3. bez sklepu\nReklamówki 100 szt"
        )
        assertEquals(list.joinToString("\n\n"), listText(listOf(first, second), "bez sklepu"))
    }

    @Test
    fun `is empty without rows`() {
        assertEquals("", listText(listOf("1\n\t\t\nJan\n\n"), "bez sklepu"))
    }
}
