package baron.product

import baron.edits.Edit
import baron.edits.RowEdits
import baron.language.Strings

class ProductEdits(
    restored: Map<Long, Edit> = emptyMap()
) : RowEdits<ProductRow>(restored, ProductRow::id, ProductDetails::productText) {
    fun title(product: ProductRow, strings: Strings) =
        (editedName(product) ?: product.line.name).trim()
            .ifEmpty { if (product.id < 0) strings.titles.newProductName((-product.id).toInt()) else "" }
}
