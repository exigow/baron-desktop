package baron.product

import baron.invoice.service.ServiceLine
import baron.product.ProductDetails.editedProduct
import baron.product.ProductDetails.productText
import kotlin.test.Test
import kotlin.test.assertEquals

class ProductDetailsTest {
    private val new = ProductRow(-1, ServiceLine("", 0.0, "", 0, 0, ""))

    @Test
    fun `reads back the text of a product`() {
        val product = ProductRow(7, ServiceLine("Sandacz filet", 1.0, "kg", 6200, 6510, "5"))
        assertEquals(product, editedProduct(product, productText(product)))
    }

    @Test
    fun `reads the fields typed into a new product`() {
        val typed = editedProduct(new, " Sandacz filet \nkg\n62,5\n5")
        assertEquals(ServiceLine("Sandacz filet", 0.0, "kg", 6250, 0, "5"), typed.line)
    }

    @Test
    fun `keeps the price when the typed one is not a number`() {
        assertEquals(0, editedProduct(new, "Sandacz filet\nkg\ndrogo\n5").line.unitNet)
    }
}
