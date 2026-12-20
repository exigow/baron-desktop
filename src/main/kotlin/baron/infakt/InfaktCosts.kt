package baron.infakt

import baron.infakt.InfaktHttp.apiError
import baron.infakt.InfaktHttp.apiGet
import baron.infakt.error.InfaktApiError.Companion.UNPROCESSABLE
import baron.infakt.model.InfaktCost
import baron.infakt.model.InfaktPage
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_OK
import java.time.LocalDate
import kotlin.time.TimeSource

object InfaktCosts {
    const val PAGE_SIZE = 100
    const val NEWEST = "order=created_at%20desc"
    private val LOG = LoggerFactory.getLogger(InfaktCosts::class.java)

    fun issuedSince(date: LocalDate): String =
        "q%5Bissue_date_gteq%5D=$date&$NEWEST"

    // important detail: the list of costs ignores page and per_page, and its total_count counts rows it never returns
    fun fetchCosts(query: String, offset: Int): List<InfaktCost> {
        val started = TimeSource.Monotonic.markNow()
        val (status, body) = apiGet("documents/costs.json?$query&limit=$PAGE_SIZE&offset=$offset")
        if (status != HTTP_OK) throw apiError(status, body)
        val page = InfaktApi.JSON.decodeFromString(InfaktPage.serializer(InfaktCost.serializer()), body).entities
        LOG.info("Fetched {} costs from {} in {} ms", page.size, offset, started.elapsedNow().inWholeMilliseconds)
        return page
    }

    fun fetchCost(uuid: String): InfaktCost? {
        val (status, body) = apiGet("documents/costs/$uuid.json")
        if (status == HTTP_NOT_FOUND) return null
        if (status != HTTP_OK) throw apiError(status, body)
        return InfaktApi.JSON.decodeFromString<InfaktCost>(body)
    }

    fun fetchKsefXml(ksefNumber: String): String? {
        val (status, body) = apiGet("ksef2/import/$ksefNumber.json?file_format=xml")
        if (status == HTTP_OK) return body
        val error = apiError(status, body)
        if (error.rateLimited || status != HTTP_NOT_FOUND && status != UNPROCESSABLE) throw error
        return null
    }
}
