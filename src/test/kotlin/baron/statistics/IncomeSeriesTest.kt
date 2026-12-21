package baron.statistics

import baron.client.ClientRow
import baron.invoice.InvoiceRow
import baron.invoice.service.ServiceLine
import baron.statistics.IncomeSeries.Companion.clientIncome
import baron.statistics.IncomeSeries.Companion.productIncome
import baron.statistics.IncomeSeries.Companion.seriesGroups
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

class IncomeSeriesTest {
    @Test
    fun `sums net income per month and fills the months without invoices`() {
        val series = clientIncome(
            listOf(invoice(1, "2026-01-05", 100), invoice(2, "2026-01-20", 250), invoice(3, "2026-03-01", 40)),
            listOf(setOf(1)),
            YearMonth.of(2026, 4)
        ).single()
        assertEquals("PLN", series.currency)
        assertEquals(listOf(350L, 0L, 40L, 0L), series.months.map { it.net })
        assertEquals(YearMonth.of(2026, 1), series.months.first().month)
        assertEquals(
            listOf(setOf(1L, 2L), emptySet(), setOf(3L), emptySet()),
            series.months.map { it.invoices.single() }
        )
    }

    @Test
    fun `skips proformas and unsaved invoices`() {
        val series = clientIncome(
            listOf(
                invoice(1, "2026-02-01", 100),
                invoice(2, "2026-02-02", 500, kind = "proforma"),
                invoice(-1, "2026-02-03", 900)
            ),
            listOf(setOf(1)),
            YearMonth.of(2026, 2)
        )
        assertEquals(listOf(100L), series.single().months.map { it.net })
    }

    @Test
    fun `keeps every currency apart`() {
        val series = clientIncome(
            listOf(
                invoice(1, "2026-02-01", 100),
                invoice(2, "2026-02-02", 200),
                invoice(3, "2026-02-03", 50, currency = "EUR")
            ),
            listOf(setOf(1)),
            YearMonth.of(2026, 2)
        )
        assertEquals(listOf("PLN", "EUR"), series.map { it.currency })
        assertEquals(listOf(300L, 50L), series.map { it.months.single().net })
    }

    @Test
    fun `splits every month between the selected clients`() {
        val series = clientIncome(
            listOf(
                invoice(1, "2026-01-05", 100, client = 1),
                invoice(2, "2026-01-06", 30, client = 2),
                invoice(3, "2026-02-01", 70, client = 2),
                invoice(4, "2026-02-02", 999, client = 3)
            ),
            listOf(setOf(2), setOf(1)),
            YearMonth.of(2026, 2)
        ).single()
        assertEquals(listOf(listOf(30L, 100L), listOf(70L, 0L)), series.months.map { it.parts })
    }

    @Test
    fun `sums the lines of the selected products`() {
        val bread = ServiceLine("Chleb", 3.0, "szt.", 250, 0, "8")
        val rolls = ServiceLine("Bułka", 1.5, "kg", 1001, 0, "8")
        val series = productIncome(
            listOf(
                invoice(1, "2026-01-05", 5_000).copy(services = listOf(bread, rolls, bread)),
                invoice(2, "2026-02-01", 9_000).copy(services = listOf(rolls))
            ),
            listOf(setOf("Chleb"), setOf("Bułka")),
            YearMonth.of(2026, 2)
        ).single()
        assertEquals(listOf(listOf(1_500L, 1_502L), listOf(0L, 1_502L)), series.months.map { it.parts })
    }

    @Test
    fun `folds the targets beyond the palette into one group`() {
        assertEquals(listOf(listOf(1), listOf(2)), seriesGroups(listOf(1, 2)))
        val groups = seriesGroups((1..10).toList())
        assertEquals(SeriesColors.SIZE, groups.size)
        assertEquals(listOf(8, 9, 10), groups.last())
    }

    private fun invoice(
        id: Long, date: String, net: Long, kind: String = "vat", currency: String = "PLN", client: Long = 1
    ) =
        InvoiceRow.draft(id, date, "Nowak", kind, currency, clientData = ClientRow(client, "Nowak"))
            .copy(status = "sent", net = net)
}
