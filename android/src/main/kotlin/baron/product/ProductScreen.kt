package baron.product

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings
import baron.product.ProductDetails.PRODUCT_LINES
import baron.ui.EntityFields
import baron.ui.EntityScreen

@Composable
fun ProductScreen(model: AppModel, product: ProductRow, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val tab = ProductTab(product.id)
    val text = model.productEdits.text(product)
    EntityScreen(
        model,
        tab,
        strings.message(if (product.id < 0) "product.new.hint" else "phone.product.local"),
        "product.editor",
        modifier
    ) {
        EntityFields(
            PRODUCT_LINES.map { line -> line.map { it.title(strings) } },
            text,
            { model.productEdits.change(product, it) },
            model.warningsOf(tab, text),
            "product",
            setOf(ProductField.UnitNet.title(strings), ProductField.Vat.title(strings))
        )
    }
}
