package baron.infakt

import baron.infakt.InfaktHttp.apiError
import baron.infakt.InfaktHttp.apiGet
import baron.infakt.InfaktHttp.apiPost
import baron.infakt.InfaktHttp.apiPut
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktClientRequest
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktInvoiceRequest
import baron.infakt.model.InfaktPage
import baron.infakt.model.InfaktProduct
import baron.infakt.model.InfaktProductRequest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection.HTTP_CREATED
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_OK
import java.net.URLEncoder
import kotlin.time.TimeSource

object InfaktApi {
    val JSON = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }
    const val NEWEST_FIRST = "&order=id%20desc"
    private const val PAGE_SIZE = 100
    private val LOG = LoggerFactory.getLogger(InfaktApi::class.java)

    fun fetchInvoices(since: String?, onTotal: (Int) -> Unit = {}): Sequence<List<InfaktInvoice>> =
        fetchAll("invoices", updatedSince(since) + NEWEST_FIRST, InfaktInvoice.serializer(), onTotal = onTotal)

    fun fetchInvoice(id: Long): InfaktInvoice? {
        val (status, body) = apiGet("invoices/$id.json")
        if (status == HTTP_NOT_FOUND) return null
        if (status != HTTP_OK) throw apiError(status, body)
        return JSON.decodeFromString<InfaktInvoice>(body)
    }

    fun saveInvoice(id: Long?, invoice: InfaktInvoiceRequest): InfaktInvoice {
        val json = JSON.encodeToString(mapOf("invoice" to invoice))
        val (status, body) = if (id == null) apiPost("invoices.json", json) else apiPut("invoices/$id.json", json)
        if (status != if (id == null) HTTP_CREATED else HTTP_OK) throw apiError(status, body)
        return JSON.decodeFromString<InfaktInvoice>(body)
    }

    fun fetchProducts(since: String?): Sequence<List<InfaktProduct>> =
        fetchAll("products", updatedSince(since), InfaktProduct.serializer())

    fun fetchClients(since: String?): Sequence<List<InfaktClient>> =
        fetchAll("clients", updatedSince(since), InfaktClient.serializer())

    fun createProduct(product: InfaktProductRequest): InfaktProduct {
        val (status, body) = apiPost("products.json", JSON.encodeToString(mapOf("product" to product)))
        if (status != HTTP_CREATED) throw apiError(status, body)
        return JSON.decodeFromString<InfaktProduct>(body)
    }

    fun createClient(client: InfaktClientRequest): InfaktClient {
        val (status, body) = apiPost("clients.json", JSON.encodeToString(mapOf("client" to client)))
        if (status != HTTP_CREATED) throw apiError(status, body)
        return JSON.decodeFromString<InfaktClient>(body)
    }

    fun testApiKey(key: String) {
        val (status, body) = apiGet("invoices.json?limit=1", key)
        if (status != HTTP_OK) throw apiError(status, body)
    }

    fun <T> fetchAll(
        resource: String, query: String, serializer: KSerializer<T>, pageSize: Int = PAGE_SIZE,
        onTotal: (Int) -> Unit = {}
    ): Sequence<List<T>> =
        sequence {
            var offset = 0
            do {
                val started = TimeSource.Monotonic.markNow()
                val fetched = fetchPage(resource, query, offset, pageSize, serializer)
                onTotal(fetched.metainfo.totalCount)
                val page = fetched.entities
                LOG.info(
                    "Fetched {} {} from {} of {} in {} ms", page.size, resource, offset, fetched.metainfo.totalCount,
                    started.elapsedNow().inWholeMilliseconds
                )
                yield(page)
                offset += pageSize
            } while (page.size == pageSize)
        }

    private fun updatedSince(since: String?) =
        since?.let { "q%5Bupdated_at_gteq%5D=" + URLEncoder.encode(it, Charsets.UTF_8) }
            .orEmpty()

    private fun <T> fetchPage(
        resource: String, query: String, offset: Int, pageSize: Int, serializer: KSerializer<T>
    ): InfaktPage<T> {
        // important detail: limit is capped at 100 by inFakt, per_page is not.
        val (status, body) = apiGet("$resource.json?$query&per_page=$pageSize&page=${offset / pageSize + 1}")
        if (status != HTTP_OK) throw apiError(status, body)
        return JSON.decodeFromString(InfaktPage.serializer(serializer), body)
    }
}
