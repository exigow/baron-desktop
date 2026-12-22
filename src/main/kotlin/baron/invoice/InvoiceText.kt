package baron.invoice

import baron.invoice.InvoiceField.Companion.TYPED_DATE
import baron.invoice.service.ServiceColumn
import baron.invoice.service.Shops
import java.time.LocalDate

object InvoiceText {
    val INVOICE_LINES = listOf(
        listOf(InvoiceField.Number),
        listOf(InvoiceField.IssueDate, InvoiceField.SaleDate, InvoiceField.PaymentDate, InvoiceField.PaymentMethod),
        listOf(InvoiceField.Client)
    )
    val FIELD_LINES = INVOICE_LINES.size
    const val GROSZE_PER_ZLOTY = 100
    const val NUMBER_ROW = 0
    const val DATES_ROW = 1
    const val CLIENT_ROW = 2
    val SERVICE_COLUMNS get() = if (Shops.enabled) ALL_COLUMNS else SENT_COLUMNS
    const val QUANTITY_COLUMN = 1
    const val UNIT_COLUMN = 2
    const val PRICE_COLUMN = 3
    const val VAT_COLUMN = 4
    const val SHOP_COLUMN = 5
    const val NUMBER_COLUMN = -1
    const val PAYMENT_METHOD_COLUMN = -5
    const val CLIENT_COLUMN = -6
    const val NOTES_COLUMN = -7
    val HEADER_LINE = 2 * FIELD_LINES
    val NEW_ROW get() = "\t".repeat(SERVICE_COLUMNS.size - 1)
    private val ALL_COLUMNS = ServiceColumn.entries
    private val SENT_COLUMNS = ServiceColumn.entries - ServiceColumn.Shop
    private val NOTE_WORD = Regex("[^\\s,;]+")

    fun fieldsText(inv: InvoiceRow) =
        INVOICE_LINES.map { line -> line.joinToString("\t") { it.text(inv) } }

    fun detailsText(inv: InvoiceRow) =
        (fieldsText(inv) + inv.services.map { s ->
            SERVICE_COLUMNS.joinToString("\t") { it.text(s) }
        }
            .ifEmpty { listOf("") } + InvoiceField.Notes.text(inv)).joinToString("\n")

    fun serviceLines(text: String) =
        text.split('\n')
            .drop(FIELD_LINES)
            .dropLast(1)

    fun notesOf(text: String) =
        text.substringAfterLast('\n')

    fun noteWords(text: String): List<IntRange> =
        NOTE_WORD.findAll(text, text.length - notesOf(text).length)
            .map { it.range }
            .toList()

    fun notesRow(text: String) =
        text.count { it == '\n' }

    fun numberOf(text: String) =
        text.substringBefore('\n')
            .substringBefore('\t')
            .trim()

    fun issueDateOf(text: String, inv: InvoiceRow): LocalDate {
        val edited = text.split('\n')
            .getOrElse(DATES_ROW) { "" }
            .split('\t')[INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.IssueDate)]
        return runCatching { LocalDate.parse(edited.trim(), TYPED_DATE) }
            .recoverCatching { LocalDate.parse(inv.date) }
            .getOrElse { LocalDate.now() }
    }

    fun invoiceClientOf(text: String) =
        text.split('\n')
            .getOrElse(CLIENT_ROW) { "" }
            .trim()

    fun quantity(q: Double) =
        if (q % 1.0 == 0.0) q.toLong()
            .toString() else q.toString()

    fun money(grosze: Long) =
        "%.2f".format(grosze.toDouble() / GROSZE_PER_ZLOTY)
}
