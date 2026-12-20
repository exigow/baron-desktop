package baron.util

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WaitTest {
    private val now = Instant.parse("2026-12-20T12:00:00Z")

    @Test
    fun `rounds the wait up to whole minutes`() {
        assertEquals("1 min", Wait.text(now.plusSeconds(1), now))
        assertEquals("26 min", Wait.text(now.plusSeconds(25 * 60 + 41), now))
        assertEquals("1 h 5 min", Wait.text(now.plusSeconds(65 * 60), now))
    }

    @Test
    fun `has nothing to wait for once the time has come`() {
        assertNull(Wait.text(now, now))
        assertNull(Wait.text(now.minusSeconds(5), now))
        assertNull(Wait.text(null, now))
    }
}
