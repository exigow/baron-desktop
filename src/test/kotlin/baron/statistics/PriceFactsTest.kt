package baron.statistics

import baron.language.Language
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class PriceFactsTest {
    @Test
    fun `tells how much of the data the prices are based on`() {
        val now = Instant.parse("2026-12-20T12:00:00Z")
        val strings = Language.English.strings
        val based = "Based on 386 of 3189 KSeF costs. KSeF allows 64 downloads an hour, " +
            "so the rest needs at least about 44 h."
        assertEquals(based, PriceFacts.partial(386, 2803, null, now, strings))
        assertEquals(based, PriceFacts.partial(386, 2803, now.minusSeconds(60), now, strings))
        assertEquals(
            "$based Next download in 26 min.",
            PriceFacts.partial(386, 2803, now.plusSeconds(26 * 60), now, strings)
        )
    }
}
