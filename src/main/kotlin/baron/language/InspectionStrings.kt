package baron.language

import java.time.LocalDate
import java.time.temporal.ChronoUnit

class InspectionStrings(
    private val strings: Strings
) {
    fun similarToProduct(product: String) =
        strings.message("warning.unknown.product.similar", "product" to product)

    fun similarToClient(client: String) =
        strings.message("warning.unknown.client.similar", "client" to client)

    fun fixAll(fix: String, count: Int, total: Int) =
        strings.message("quickfix.fix.all", "fix" to fix, "count" to count, "total" to total)

    fun setPrice(price: String, iso: String, today: LocalDate): String {
        val days = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(iso), today)
                .toInt()
        }.getOrDefault(0)
        if (days < 1) return strings.message("quickfix.set.price.today", "price" to price)
        return strings.counted(days, "quickfix.set.price.one", "quickfix.set.price.many", "price" to price)
    }

    fun setVat(rate: String) =
        strings.message("quickfix.set.vat", "rate" to rate)

    fun setVatAs(rate: String, product: String) =
        strings.message("quickfix.set.vat.similar", "rate" to rate, "product" to product)

    fun lowerThanLatest(price: String) =
        strings.message("warning.lower.price.message", "price" to price)

    fun unchangedFor(years: Int, over: Boolean) =
        if (over) strings.counted(
            years,
            "warning.unchanged.price.message.over.one",
            "warning.unchanged.price.message.over.many"
        )
        else strings.counted(years, "warning.unchanged.price.message.one", "warning.unchanged.price.message.many")

    fun differentFromPaymentTerm(date: String) =
        strings.message("warning.payment.term.message", "date" to date)
}
