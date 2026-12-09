package baron.invoice.completion

import baron.completion.CompletionResult
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.price.PriceHistory
import baron.invoice.service.ServiceLine
import baron.language.Strings
import java.time.LocalDate

interface CompletionContributor {
    fun complete(context: CompletionContext, result: CompletionResult)

    companion object {
        private val BY_COLUMN = mapOf(
            0 to ProductContributor,
            UNIT_COLUMN to UnitContributor,
            PRICE_COLUMN to PriceContributor,
            SHOP_COLUMN to ShopContributor
        )

        fun forColumn(column: Int) =
            BY_COLUMN[column]
    }

    class CompletionContext(
        val products: List<ServiceLine>,
        val history: PriceHistory,
        val service: String,
        val unit: String,
        val client: Long?,
        val strings: Strings,
        val today: LocalDate
    )
}
