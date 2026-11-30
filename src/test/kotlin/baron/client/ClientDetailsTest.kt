package baron.client

import baron.client.ClientDetails.clientText
import baron.client.ClientDetails.editedClient
import kotlin.test.Test
import kotlin.test.assertEquals

class ClientDetailsTest {
    private val client = ClientRow(
        id = -1, name = "Bar Mleczny", taxCode = "5842731965", street = "Długa", streetNumber = "12",
        flatNumber = "3", postCode = "80-827", city = "Gdańsk", country = "PL", note = "Dostawy rano\nod zaplecza",
        email = "bar@example.com", phoneNumber = "500100200", daysToPayment = "14"
    )

    @Test
    fun `reads back the text of a client`() {
        assertEquals(client, editedClient(ClientRow(-1, ""), clientText(client)))
    }

    @Test
    fun `reads the fields typed into a new client`() {
        val typed = editedClient(ClientRow(-1, ""), " Bar Mleczny \n\n\t\t\t\tGdańsk\t\n\n\n\n")
        assertEquals(ClientRow(-1, "Bar Mleczny", city = "Gdańsk"), typed)
    }
}
