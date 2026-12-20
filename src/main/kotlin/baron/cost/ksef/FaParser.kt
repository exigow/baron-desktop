package baron.cost.ksef

import baron.cost.CostLine
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

object FaParser {
    private const val NO_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl"

    fun parse(xml: String): KsefInvoice {
        val factory = DocumentBuilderFactory.newInstance()
            .apply {
                isNamespaceAware = true
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature(NO_DOCTYPE, true)
            }
        val root = factory.newDocumentBuilder()
            .parse(InputSource(StringReader(xml))).documentElement
        val invoice = children(root, "Fa").firstOrNull() ?: return KsefInvoice(emptyList())
        val lines = children(invoice, "FaWiersz").map(::line)
        return KsefInvoice(lines, text(invoice, "KodWaluty").ifEmpty { "PLN" })
    }

    private fun line(row: Element) =
        CostLine(
            name = text(row, "P_7"),
            index = text(row, "Indeks"),
            gtin = text(row, "GTIN"),
            unit = text(row, "P_8A"),
            quantity = number(row, "P_8B"),
            unitNet = number(row, "P_9A"),
            unitGross = number(row, "P_9B"),
            discount = number(row, "P_10"),
            net = number(row, "P_11"),
            gross = number(row, "P_11A"),
            vat = text(row, "P_12"),
            before = text(row, "StanPrzed") == "1"
        )

    private fun children(parent: Element, name: String): List<Element> {
        val nodes = parent.childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
            .filter { it.localName == name }
    }

    private fun text(parent: Element, name: String) =
        children(parent, name).firstOrNull()
            ?.textContent
            ?.trim()
            .orEmpty()

    private fun number(parent: Element, name: String) =
        text(parent, name).toBigDecimalOrNull()
}
