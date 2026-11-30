package baron.product

import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import baron.editor.fields.FieldsEditor
import baron.editor.tabs.EditorTabs
import baron.invoice.InvoiceText.GROSZE_PER_ZLOTY
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductDetails.PRODUCT_LINES
import baron.product.ProductDetails.productText
import baron.warnings.Warning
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

@Composable
fun ProductDetails(
    product: ProductRow,
    edits: ProductEdits,
    warningsOf: (Any, String) -> List<Warning>,
    tabs: EditorTabs,
    focusRequester: FocusRequester
) {
    val strings = LocalStrings.current
    FieldsEditor(
        ProductTab(product.id), PRODUCT_LINES.map { line -> line.map { it.title(strings) } }, { edits.text(product) },
        productText(product), { edits.change(product, it) }, warningsOf, tabs, focusRequester, "product.editor"
    )
}
