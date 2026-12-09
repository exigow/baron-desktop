package baron.invoice.service

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.serviceLines
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.util.JsonFile
import baron.util.PathManager
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

object Shops {
    private val file by lazy {
        JsonFile(
            PathManager.shopsFile,
            MapSerializer(Long.serializer(), MapSerializer(String.serializer(), ListSerializer(String.serializer()))),
            emptyMap()
        )
    }

    fun joined(invoice: Long, services: List<ServiceLine>): List<ServiceLine> =
        withShops(services, file.state[invoice].orEmpty())

    fun keep(invoice: Long, text: String) {
        val shops = shopsOf(text)
        file.update { if (shops.isEmpty()) it - invoice else it + (invoice to shops) }
        file.save()
    }

    fun erase() {
        file.update { emptyMap() }
        file.save()
    }

    fun sentText(text: String): String {
        val lines = text.split('\n')
        return lines.mapIndexed { row, line ->
            if (row < FIELD_LINES || row == lines.lastIndex) line
            else line.split('\t')
                .take(SHOP_COLUMN)
                .joinToString("\t")
        }
            .joinToString("\n")
    }

    fun shopsOf(text: String): Map<String, List<String>> =
        serviceLines(text).map { it.split('\t') }
            .groupBy({ serviceKey(it.first()) }, { cells -> cells.getOrElse(SHOP_COLUMN) { "" }.trim() })
            .filterValues { shops -> shops.any { it.isNotEmpty() } }

    fun withShops(services: List<ServiceLine>, shops: Map<String, List<String>>): List<ServiceLine> {
        val seen = mutableMapOf<String, Int>()
        return services.map { line ->
            val key = serviceKey(line.name)
            val nth = seen.getOrDefault(key, 0)
            seen[key] = nth + 1
            line.copy(shop = shops[key]?.getOrNull(nth).orEmpty())
        }
    }
}
