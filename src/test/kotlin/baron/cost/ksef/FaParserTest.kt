package baron.cost.ksef

import baron.cost.CostLine
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FaParserTest {
    @Test
    fun `reads the lines of an invoice`() {
        val invoice = FaParser.parse(
            invoice(
                "VAT",
                """
                <ns0:FaWiersz><ns0:NrWierszaFa>1</ns0:NrWierszaFa><ns0:P_7>FILET Z KURCZAKA</ns0:P_7>
                <ns0:Indeks>382667</ns0:Indeks><ns0:GTIN>2800000012345</ns0:GTIN><ns0:P_8A>KG</ns0:P_8A>
                <ns0:P_8B>1.250</ns0:P_8B><ns0:P_9A>21.99</ns0:P_9A><ns0:P_10>-1.37</ns0:P_10>
                <ns0:P_11>26.12</ns0:P_11><ns0:P_12>5</ns0:P_12></ns0:FaWiersz>
                <ns0:FaWiersz><ns0:P_7>ON</ns0:P_7><ns0:P_8A>l</ns0:P_8A><ns0:P_8B>40</ns0:P_8B>
                <ns0:P_9B>6.459</ns0:P_9B><ns0:P_11A>258.36</ns0:P_11A><ns0:P_12>23</ns0:P_12></ns0:FaWiersz>
                """
            )
        )
        assertEquals(
            listOf(
                CostLine(
                    "FILET Z KURCZAKA", "382667", "2800000012345", "KG", BigDecimal("1.250"), BigDecimal("21.99"),
                    discount = BigDecimal("-1.37"), net = BigDecimal("26.12"), vat = "5"
                ),
                CostLine(
                    "ON", unit = "l", quantity = BigDecimal("40"), unitGross = BigDecimal("6.459"),
                    gross = BigDecimal("258.36"), vat = "23"
                )
            ),
            invoice.lines
        )
    }

    @Test
    fun `marks the lines from before a correction`() {
        val invoice = FaParser.parse(
            invoice(
                "KOR",
                "<ns0:FaWiersz><ns0:P_7>Dorsz</ns0:P_7><ns0:StanPrzed>1</ns0:StanPrzed></ns0:FaWiersz>" +
                    "<ns0:FaWiersz><ns0:P_7>Dorsz</ns0:P_7></ns0:FaWiersz>"
            )
        )
        assertEquals(listOf(true, false), invoice.lines.map { it.before })
    }

    @Test
    fun `reads the currency of an invoice`() {
        val euro = invoice("VAT", "").replace("<ns0:P_2>", "<ns0:KodWaluty>EUR</ns0:KodWaluty><ns0:P_2>")
        assertEquals("EUR", FaParser.parse(euro).currency)
        assertEquals("PLN", FaParser.parse(invoice("VAT", "")).currency)
    }

    @Test
    fun `refuses a document type declaration`() {
        assertFailsWith<Exception> {
            val entity = "<!ENTITY name SYSTEM \"file:///etc/hostname\">"
            FaParser.parse("<!DOCTYPE Faktura [$entity]><Faktura>&name;</Faktura>")
        }
    }

    private fun invoice(kind: String, lines: String) =
        """
        <ns0:Faktura xmlns:ns0="http://crd.gov.pl/wzor/2025/06/25/13775/"><ns0:Naglowek/>
        <ns0:Fa><ns0:P_2>FV 1/2026</ns0:P_2><ns0:RodzajFaktury>$kind</ns0:RodzajFaktury>$lines</ns0:Fa>
        </ns0:Faktura>
        """.trimIndent()
}
