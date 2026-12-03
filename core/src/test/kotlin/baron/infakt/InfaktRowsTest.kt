package baron.infakt

import baron.client.ClientRow
import baron.infakt.InfaktRows.clientRequest
import baron.infakt.InfaktRows.productRequest
import baron.infakt.model.InfaktClientRequest
import baron.infakt.model.InfaktProductRequest
import baron.invoice.service.ServiceLine
import baron.product.ProductRow
import kotlin.test.Test
import kotlin.test.assertEquals

class InfaktRowsTest {
    @Test
    fun `sends only the filled fields of a client`() {
        val client = ClientRow(-1, " Bar Mleczny ", taxCode = "5842731965", city = "Gdańsk", daysToPayment = "14")
        assertEquals(
            InfaktClientRequest("Bar Mleczny", nip = "5842731965", city = "Gdańsk", daysToPayment = 14),
            clientRequest(client)
        )
    }

    @Test
    fun `sends the prices of a product with its tax`() {
        val product = ProductRow(-1, ServiceLine("Sandacz filet", 0.0, "kg", 6250, 0, "5"))
        assertEquals(
            InfaktProductRequest(
                "Sandacz filet", "kg", taxSymbol = "5", unitNetPrice = 6250, netPrice = 6250, taxPrice = 313,
                grossPrice = 6563
            ),
            productRequest(product)
        )
    }

    @Test
    fun `sends no tax for a rate that is not a percentage`() {
        val request = productRequest(ProductRow(-1, ServiceLine("Szkolenie", 0.0, "", 10000, 0, "zw")))
        assertEquals(0, request.taxPrice)
        assertEquals(10000, request.grossPrice)
    }
}
