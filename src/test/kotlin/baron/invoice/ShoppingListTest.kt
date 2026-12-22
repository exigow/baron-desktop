package baron.invoice

import baron.invoice.ShoppingList.groups
import kotlin.test.Test
import kotlin.test.assertEquals

class ShoppingListTest {
    @Test
    fun `groups rows by shop without merging the same products`() {
        val first = "1\n\t\t\t\nJan\nSchab\t12\tkg\t28.90\t5\tmięsny na górczej\nReklamówki\t100\tszt\t0.10\t23\t\n"
        val second =
            "2\n\t\t\t\nEwa\nZiemniaki\t20\tkg\t2.00\t5\twarzywniak\nSchab\t3\tkg\t28.90\t5\tmięsny na górczej\n\t\t\t\t\t\n"
        val list = listOf(
            ShoppingGroup(
                "mięsny na górczej",
                listOf(ShoppingItem("Schab", "12 kg", "Jan"), ShoppingItem("Schab", "3 kg", "Ewa"))
            ),
            ShoppingGroup("warzywniak", listOf(ShoppingItem("Ziemniaki", "20 kg", "Ewa"))),
            ShoppingGroup("bez sklepu", listOf(ShoppingItem("Reklamówki", "100 szt", "Jan")))
        )
        assertEquals(list, groups(listOf(first, second), "bez sklepu"))
    }

    @Test
    fun `is empty without rows`() {
        assertEquals(emptyList(), groups(listOf("1\n\t\t\t\nJan\n\n"), "bez sklepu"))
    }
}
