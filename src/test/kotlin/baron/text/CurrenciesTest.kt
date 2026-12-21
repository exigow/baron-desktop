package baron.text

import kotlin.test.Test
import kotlin.test.assertEquals

class CurrenciesTest {
    @Test
    fun `calls the zloty the way people do and leaves the other currencies`() {
        assertEquals(listOf("zł", "zł", "EUR", ""), listOf("PLN", "pln", "EUR", "").map(Currencies::sign))
    }
}
