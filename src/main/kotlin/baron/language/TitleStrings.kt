package baron.language

class TitleStrings(
    private val strings: Strings
) {
    fun collectiveInvoiceNotes(from: String, to: String, numbers: List<String>) =
        if (numbers.isEmpty()) {
            strings.message("collective.invoice.notes", "from" to from, "to" to to)
        } else {
            strings.message(
                "collective.invoice.notes.numbers",
                "from" to from,
                "to" to to,
                "numbers" to numbers.joinToString(", ")
            )
        }

    fun showButton(name: String) =
        strings.message("tree.options.buttons.show", "name" to name)

    fun newInvoiceNumber(count: Int, proforma: Boolean = false) =
        strings.message(if (proforma) "invoice.title.new.proforma" else "invoice.title.new", "count" to count)

    fun newClientName(count: Int) =
        strings.message("client.title.new", "count" to count)

    fun newProductName(count: Int) =
        strings.message("product.title.new", "count" to count)
}
