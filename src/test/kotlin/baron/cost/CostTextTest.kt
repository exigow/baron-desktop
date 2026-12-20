package baron.cost

import baron.cost.CostText.amount
import baron.cost.CostText.columns
import baron.cost.CostText.costBanners
import baron.infakt.error.InfaktApiError
import baron.cost.CostText.costText
import baron.cost.CostText.itemLines
import baron.cost.CostText.quantity
import baron.cost.ksef.KsefInvoice
import baron.language.Language
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class CostTextTest {
    private val strings = Language.English.strings
    private val now = Instant.parse("2026-12-20T12:00:00Z")
    private val cost = CostRow(
        "c1", "FV 7/2026", "2026-12-19", "Hurtownia \"Ryba\"\nsp. z o.o.", "1234567890",
        "Zakup towarów", CostRow.KSEF
    )

    @Test
    fun `shows the fields of a cost above its items`() {
        val lines = costText(cost.copy(dueDate = "2027-01-02"), CostItems.Loading, strings).split('\n')
        assertEquals("FV 7/2026", lines[0])
        assertEquals("19.12.2026\t\t02.01.2027", lines[1])
        assertEquals("Hurtownia \"Ryba\" sp. z o.o.", lines[2])
        assertEquals(3, lines.size)
        val frozen = "Can't be edited. Received from KSeF."
        assertEquals(listOf(frozen, "Loading…"), costBanners(cost, CostItems.Loading, strings, now))
        assertEquals(
            listOf(frozen, "Items aren't available. inFakt has no KSeF invoice for this cost."),
            costBanners(cost, CostItems.Unavailable, strings, now)
        )
        val scan = cost.copy(source = "infakt")
        val scanned = costBanners(scan, CostItems.Unavailable, strings, now)
        assertEquals(listOf("Can't be edited. Items aren't available."), scanned)
        val limited = InfaktApiError(422, "API rate limit exceeded. Try again in 3600 seconds.")
        assertEquals(
            listOf(frozen, "Items not loaded. KSeF limits downloads to 64 an hour, try again later."),
            costBanners(cost, CostItems.Failed(limited), strings, now)
        )
        val later = CostItems.Failed(limited, now.plusSeconds(25 * 60 + 41))
        assertEquals(
            "Items not loaded. KSeF limits downloads to 64 an hour, try again in 26 min.",
            costBanners(cost, later, strings, now).last()
        )
        assertEquals(
            "Items not loaded. KSeF limits downloads to 64 an hour, try again now.",
            costBanners(cost, later, strings, now.plusSeconds(3600)).last()
        )
    }

    @Test
    fun `puts the items into the columns that have values`() {
        val lines = listOf(
            CostLine("Dorsz", unit = "kg", quantity = BigDecimal("1.500"), unitNet = BigDecimal("40"), vat = "5"),
            CostLine("Sandacz filet", unit = "kg", quantity = BigDecimal("12.000"), unitNet = BigDecimal("6.459"))
        )
        val items = CostItems.Loaded(KsefInvoice(lines))
        assertEquals(
            listOf(CostColumn.Name, CostColumn.Quantity, CostColumn.Unit, CostColumn.UnitNet, CostColumn.Vat),
            columns(items)
        )
        assertEquals(
            listOf(
                "Dorsz\t${quantity(BigDecimal("1.5"))}\tkg\t${amount(BigDecimal("40.00"))}\t5",
                "Sandacz filet\t12\tkg\t${amount(BigDecimal("6.459"))}\t"
            ),
            itemLines(items, strings)
        )
    }

    @Test
    fun `tells the lines from before and after a correction apart`() {
        val items = CostItems.Loaded(KsefInvoice(listOf(CostLine("Dorsz", before = true), CostLine("Dorsz"))))
        assertEquals(listOf(CostColumn.Name, CostColumn.Correction), columns(items))
        assertEquals(listOf("Dorsz\tBefore", "Dorsz\tAfter"), itemLines(items, strings))
    }

    @Test
    fun `explains why a cost has no items`() {
        assertEquals(emptyList(), itemLines(CostItems.Unavailable, strings))
        val empty = CostItems.Loaded(KsefInvoice(emptyList()))
        assertEquals(listOf("No items"), itemLines(empty, strings))
        assertEquals(emptyList(), columns(empty))
    }
}
