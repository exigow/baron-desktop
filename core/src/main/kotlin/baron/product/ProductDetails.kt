package baron.product

import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import kotlin.math.roundToLong

object ProductDetails {
    val PRODUCT_LINES = listOf(
        listOf(ProductField.Name),
        listOf(ProductField.MeasureUnit),
        listOf(ProductField.UnitNet),
        listOf(ProductField.Vat)
    )

    fun productText(product: ProductRow) =
        PRODUCT_LINES.joinToString("\n") { line -> line.joinToString("\t") { it.text(product.line) } }

    fun editedProduct(product: ProductRow, text: String): ProductRow {
        val lines = text.split('\n')
        fun cell(field: ProductField) =
            lines.getOrElse(PRODUCT_LINES.indexOfFirst { field in it }) { "" }
                .trim()

        val unitNet = cell(ProductField.UnitNet).replace(',', '.')
            .toDoubleOrNull()
            ?.let { (it * GROSZE_PER_ZLOTY).roundToLong() }
        return ProductRow(
            product.id,
            product.line.copy(
                name = cell(ProductField.Name),
                unit = cell(ProductField.MeasureUnit),
                unitNet = unitNet ?: product.line.unitNet,
                taxSymbol = cell(ProductField.Vat)
            )
        )
    }
}
