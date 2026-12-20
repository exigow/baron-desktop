package baron.infakt.error

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RetryAfterTest {
    private val ksef = """["{code: 429, reason: \"too_many_requests\", \"details\" => [\"Przekroczono limit 64 """ +
        """żądań na godzinę. Spróbuj ponownie po 25 minutach i 41 sekundach.\"]}"]"""

    @Test
    fun `reads how long inFakt asks to wait`() {
        assertEquals(Duration.ofHours(1), RetryAfter.of("API rate limit exceeded. Try again in 3600 seconds."))
    }

    @Test
    fun `reads how long KSeF asks to wait`() {
        assertEquals(Duration.ofSeconds(25 * 60 + 41), RetryAfter.of(ksef))
        assertEquals(Duration.ofMinutes(1), RetryAfter.of("Spróbuj ponownie po 1 minucie."))
        assertEquals(Duration.ofSeconds(41), RetryAfter.of("Spróbuj ponownie po 41 sekundach."))
    }

    @Test
    fun `knows nothing when no time is given`() {
        assertNull(RetryAfter.of("Invoice not found"))
        assertNull(RetryAfter.of("po prostu"))
    }

    @Test
    fun `tells a limit from an invalid request`() {
        assertTrue(InfaktApiError(422, ksef).rateLimited)
        assertTrue(InfaktApiError(422, "API rate limit exceeded. Try again in 3600 seconds.").rateLimited)
        assertTrue(InfaktApiError(429, "").rateLimited)
        assertEquals(false, InfaktApiError(422, "Invoice not found").rateLimited)
    }
}
