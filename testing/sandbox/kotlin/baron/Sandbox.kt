package baron

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection
import java.net.URI
import kotlin.time.Duration.Companion.seconds

object Sandbox {
    val token = System.getenv("INFAKT_SANDBOX_KEY")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    private const val RETRIES = 5
    private const val TOO_MANY_REQUESTS = 429
    private val LOG = LoggerFactory.getLogger(Sandbox::class.java)
    private val url = System.getenv("BARON_INFAKT_URL")
    private val seeded by lazy {
        val clients =
            ensure(
                "clients",
                "company_name",
                json("clients.json").map { it.str("company_name") to wrap("client", it) })
        ensure("products", "name", json("products.json").map { it.str("name") to product(it) })
        ensure("invoices", "number", invoices(clients))
    }
    private val JsonObject.id get() = getValue("id").jsonPrimitive.long

    fun seed() =
        seeded

    fun invoices(number: String): List<InfaktInvoice> =
        entities("invoices").filter { it.str("number") == number }
            .map { InfaktApi.JSON.decodeFromJsonElement(InfaktInvoice.serializer(), it) }

    fun changeNotes(id: Long, notes: String) {
        val invoice = JsonObject(mapOf("notes" to JsonPrimitive(notes)))
        request("PUT", "invoices/$id.json", wrap("invoice", invoice))
    }

    fun invoicesOf(client: String): List<InfaktInvoice> =
        entities("invoices").filter { it.str("client_company_name") == client }
            .map { InfaktApi.JSON.decodeFromJsonElement(InfaktInvoice.serializer(), it) }

    fun clients(name: String): List<InfaktClient> =
        entities("clients").filter { it.str("company_name") == name }
            .map { InfaktApi.JSON.decodeFromJsonElement(InfaktClient.serializer(), it) }

    fun products(name: String): List<InfaktProduct> =
        entities("products").filter { it.str("name") == name }
            .map { InfaktApi.JSON.decodeFromJsonElement(InfaktProduct.serializer(), it) }

    fun deleteInvoice(number: String) =
        invoices(number).forEach { delete("invoices", it.id) }

    fun deleteClient(name: String) {
        invoicesOf(name).forEach { delete("invoices", it.id) }
        clients(name).forEach { delete("clients", it.id) }
    }

    fun deleteProduct(name: String) =
        products(name).forEach { delete("products", it.id) }

    private fun delete(resource: String, id: Long) =
        request("DELETE", "$resource/$id.json")

    private fun ensure(
        resource: String,
        nameField: String,
        wanted: List<Pair<String, JsonObject>>
    ): Map<String, Long> {
        val ids = entities(resource).associate { it.str(nameField) to it.id }
            .toMutableMap()
        val missing = wanted.filter { (name) -> name !in ids }
        missing.forEach { (name, body) -> ids[name] = request("POST", "$resource.json", body).id }
        LOG.info("Sandbox {}: {} present, {} created", resource, wanted.size - missing.size, missing.size)
        return ids
    }

    private fun wrap(key: String, entity: JsonObject) =
        JsonObject(mapOf(key to entity))

    private fun product(product: JsonObject): JsonObject {
        val net = product.getValue("unit_net_price").jsonPrimitive.long
        val tax = Math.round(
            net * product.str("tax_symbol")
                .toInt() / 100.0
        )
        val prices =
            mapOf(
                "net_price" to net,
                "tax_price" to tax,
                "gross_price" to net + tax
            ).mapValues { JsonPrimitive(it.value) }
        return wrap("product", JsonObject(product + prices))
    }

    private fun invoices(clients: Map<String, Long>) =
        json("invoices.json").map { invoice ->
            val clientId = JsonPrimitive(clients.getValue(invoice.str("client")))
            invoice.str("number") to wrap("invoice", JsonObject(invoice - "client" + ("client_id" to clientId)))
        }

    private fun entities(resource: String): List<JsonObject> =
        buildList {
            var offset = 0
            do {
                val page = request("GET", "$resource.json?limit=100&offset=$offset")
                    .getValue("entities").jsonArray.map { it.jsonObject }
                addAll(page)
                offset += 100
            } while (page.size == 100)
        }

    private fun request(method: String, path: String, body: JsonObject? = null): JsonObject {
        repeat(RETRIES) {
            val connection = URI("$url/$path").toURL()
                .openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.setRequestProperty("X-inFakt-ApiKey", token!!)
                connection.setRequestProperty("Content-Type", "application/json")
                if (body != null) {
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toString().toByteArray()) }
                }
                val status = connection.responseCode
                val text = (connection.errorStream ?: connection.inputStream).bufferedReader()
                    .use { it.readText() }
                when (status) {
                    in 200..299 -> return text.ifBlank { "{}" }
                        .let { Json.parseToJsonElement(it).jsonObject }

                    TOO_MANY_REQUESTS -> Thread.sleep(
                        (connection.getHeaderField("Retry-After") ?: "60").toLong().seconds.inWholeMilliseconds
                    )

                    else -> error("$method $path: HTTP $status $text")
                }
            } finally {
                connection.disconnect()
            }
        }
        error("$method $path: still rate limited")
    }

    private fun JsonObject.str(key: String) =
        get(key)?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun json(name: String) =
        Json.parseToJsonElement(
            javaClass.getResource("/sandbox/$name")!!
                .readText()
        ).jsonArray.map { it.jsonObject }
}
