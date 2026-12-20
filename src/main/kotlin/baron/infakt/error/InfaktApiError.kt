package baron.infakt.error

import java.time.Duration

class InfaktApiError(
    val status: Int,
    val reason: String,
    val retryAfter: Duration? = null,
    val details: List<String> = emptyList()
) : Exception("HTTP $status: $reason") {
    val rejectsKey get() = status == 401 || status == 403
    val rateLimited
        get() = status == TOO_MANY_REQUESTS ||
            status == UNPROCESSABLE && RATE_LIMITS.any { reason.contains(it, ignoreCase = true) }
    val invalid get() = status == UNPROCESSABLE

    companion object {
        const val TOO_MANY_REQUESTS = 429
        const val UNPROCESSABLE = 422
        private val RATE_LIMITS = listOf("rate limit", "too_many_requests")
    }
}
