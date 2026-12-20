package baron.infakt

import baron.infakt.InfaktKeys.apiKey
import baron.infakt.error.InfaktApiError
import baron.infakt.error.InfaktApiError.Companion.TOO_MANY_REQUESTS
import baron.infakt.error.RetryAfter
import baron.infakt.model.InfaktError
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.zip.GZIPInputStream

object InfaktHttp {
    private val API_URL = System.getenv("BARON_INFAKT_URL") ?: "https://api.infakt.pl/api/v3"
    private val REQUEST_TIMEOUT = Duration.ofSeconds(60)
    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    fun apiError(status: Int, body: String): InfaktApiError {
        val error = runCatching { InfaktApi.JSON.decodeFromString<InfaktError>(body) }.getOrNull()
        val reason = error?.error ?: body
        return InfaktApiError(status, reason, RetryAfter.of(reason), error?.details.orEmpty())
    }

    fun apiGet(path: String, key: String = apiKey()) =
        apiCall(HttpRequest.newBuilder(URI("$API_URL/$path")), key)

    fun apiPut(path: String, body: String) =
        apiCall(
            HttpRequest.newBuilder(URI("$API_URL/$path"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body)),
            apiKey()
        )

    fun apiPost(path: String, body: String) =
        apiCall(
            HttpRequest.newBuilder(URI("$API_URL/$path"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)),
            apiKey()
        )

    private fun apiCall(builder: HttpRequest.Builder, key: String): Pair<Int, String> {
        val request = builder
            .header("X-inFakt-ApiKey", key)
            .header("Accept-Encoding", "gzip")
            .timeout(REQUEST_TIMEOUT)
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofInputStream())
        val gzipped = response.headers()
            .firstValue("Content-Encoding")
            .orElse("") == "gzip"
        val body =
            (if (gzipped) GZIPInputStream(response.body()) else response.body()).bufferedReader()
                .use { it.readText() }
        if (response.statusCode() == TOO_MANY_REQUESTS) {
            val retryAfter =
                response.headers()
                    .firstValue("Retry-After")
                    .orElse(null)
                    ?.trim()
                    ?.toLongOrNull()
                    ?.let(Duration::ofSeconds)
            throw InfaktApiError(TOO_MANY_REQUESTS, body, retryAfter)
        }
        return response.statusCode() to body
    }
}
