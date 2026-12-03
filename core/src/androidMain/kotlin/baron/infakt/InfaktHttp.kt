package baron.infakt

import baron.infakt.InfaktKeys.apiKey
import baron.infakt.error.InfaktApiError
import baron.infakt.error.InfaktApiError.Companion.TOO_MANY_REQUESTS
import baron.infakt.model.InfaktError
import java.net.HttpURLConnection
import java.net.URI
import java.time.Duration

object InfaktHttp {
    private val API_URL = System.getenv("BARON_INFAKT_URL") ?: "https://api.infakt.pl/api/v3"
    private const val CONNECT_TIMEOUT_MILLIS = 10_000
    private const val READ_TIMEOUT_MILLIS = 60_000

    fun apiError(status: Int, body: String): InfaktApiError {
        val error = runCatching { InfaktApi.JSON.decodeFromString<InfaktError>(body) }.getOrNull()
        return InfaktApiError(status, error?.error ?: body, details = error?.details.orEmpty())
    }

    fun apiGet(path: String, key: String = apiKey()) =
        apiCall("GET", path, null, key)

    fun apiPut(path: String, body: String) =
        apiCall("PUT", path, body, apiKey())

    fun apiPost(path: String, body: String) =
        apiCall("POST", path, body, apiKey())

    // important detail: no Accept-Encoding, as Android compresses the responses by itself only when it is not set.
    private fun apiCall(method: String, path: String, body: String?, key: String): Pair<Int, String> {
        val connection = URI("$API_URL/$path").toURL()
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = CONNECT_TIMEOUT_MILLIS
            connection.readTimeout = READ_TIMEOUT_MILLIS
            connection.setRequestProperty("X-inFakt-ApiKey", key)
            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            val text = (connection.errorStream ?: connection.inputStream).bufferedReader()
                .use { it.readText() }
            if (status == TOO_MANY_REQUESTS) {
                val retryAfter = connection.getHeaderField("Retry-After")
                    ?.trim()
                    ?.toLongOrNull()
                    ?.let(Duration::ofSeconds)
                throw InfaktApiError(TOO_MANY_REQUESTS, text, retryAfter)
            }
            return status to text
        } finally {
            connection.disconnect()
        }
    }
}
