package baron.updates

import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

object GithubReleases {
    const val REPOSITORY = "https://github.com/exigow/baron-desktop/"
    const val PAGE = "${REPOSITORY}releases/latest"
    private const val LATEST = "https://api.github.com/repos/exigow/baron-desktop/releases/latest"
    private const val OK = 200
    private val TIMEOUT = Duration.ofSeconds(10)
    private val JSON = Json { ignoreUnknownKeys = true }

    fun latest(): GithubRelease {
        val request = HttpRequest.newBuilder(URI(LATEST))
            .header("Accept", "application/vnd.github+json")
            .timeout(TIMEOUT)
            .build()
        val response = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build()
            .use { it.send(request, HttpResponse.BodyHandlers.ofString()) }
        if (response.statusCode() != OK) throw IOException("GitHub answered ${response.statusCode()}")
        return parse(response.body())
    }

    fun parse(body: String): GithubRelease =
        JSON.decodeFromString(body)
}
