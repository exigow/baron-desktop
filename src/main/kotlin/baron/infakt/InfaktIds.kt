package baron.infakt

import baron.infakt.InfaktApi.NEWEST_FIRST
import baron.infakt.InfaktApi.fetchAll
import baron.infakt.InfaktHttp.apiError
import baron.infakt.InfaktHttp.apiGet
import baron.infakt.model.InfaktId
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_OK

object InfaktIds {
    private const val IDS_PAGE_SIZE = 1000

    fun fetchCount(resource: String): Int {
        var total = 0
        fetchAll(resource, "fields=id", InfaktId.serializer(), pageSize = 1) { total = it }.first()
        return total
    }

    fun fetchIds(resource: String): Set<Long>? {
        var total = -1
        val ids = fetchAll(resource, "fields=id$NEWEST_FIRST", InfaktId.serializer(), IDS_PAGE_SIZE) { total = it }
            .flatten()
            .mapTo(HashSet()) { it.id }
        return ids.takeIf { it.size == total }
    }

    fun exists(resource: String, id: Long): Boolean {
        val (status, body) = apiGet("$resource/$id.json?fields=id")
        if (status != HTTP_OK && status != HTTP_NOT_FOUND) throw apiError(status, body)
        return status == HTTP_OK
    }
}
