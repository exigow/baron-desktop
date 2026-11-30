package baron.infakt

import baron.infakt.InfaktHttp.apiError
import baron.infakt.InfaktHttp.apiGet
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection.HTTP_OK

object InfaktAccounts {
    private val LOG = LoggerFactory.getLogger(InfaktAccounts::class.java)

    fun accountOf(key: String): String? =
        runCatching { fetchAccount(key) }.onFailure { LOG.warn("The account of the key is not known", it) }
            .getOrNull()

    private fun fetchAccount(key: String): String? {
        val (status, body) = apiGet("account/details.json", key)
        if (status != HTTP_OK) throw apiError(status, body)
        return InfaktApi.JSON.parseToJsonElement(body).jsonObject["account_data"]?.jsonObject
            ?.get("uuid")?.jsonPrimitive?.contentOrNull
    }
}
