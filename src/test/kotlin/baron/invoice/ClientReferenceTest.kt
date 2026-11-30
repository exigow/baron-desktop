package baron.invoice

import baron.client.ClientMatch
import baron.client.ClientRow
import baron.edits.ClientBinding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClientReferenceTest {
    private val renamed = client(1, "Nowa Nazwa")
    private val first = client(2, "Kowalski")
    private val second = client(3, "Kowalski")
    private val reference = ClientReference(listOf(renamed, first, second, client(4, "Nowak")))

    @Test
    fun `keeps the link of a renamed client`() {
        val inv = invoice(10, "Stara Nazwa", renamed.copy(name = "Stara Nazwa"))
        assertEquals(1, reference.resolve(inv))
        assertEquals(ClientMatch.Resolved, reference.match(inv, "Stara Nazwa", null))
    }

    @Test
    fun `resolves a typed name with one client`() {
        assertEquals(4, reference.resolve(invoice(-1, ""), " Nowak ", null))
        assertEquals(4, reference.resolve(invoice(10, "Stara Nazwa", renamed), "Nowak", null))
    }

    @Test
    fun `does not guess between clients with the same name`() {
        val inv = invoice(-1, "")
        assertNull(reference.resolve(inv, "Kowalski", null))
        assertEquals(ClientMatch.Ambiguous, reference.match(inv, "Kowalski", null))
        assertEquals(3, reference.resolve(inv, "Kowalski", ClientBinding(3, "Kowalski")))
        assertEquals(2, reference.resolve(invoice(10, "Kowalski", first), "Kowalski", null))
    }

    @Test
    fun `ignores a binding once the name is retyped`() {
        val inv = invoice(-1, "")
        assertEquals(4, reference.resolve(inv, "Nowak", ClientBinding(3, "Kowalski")))
        assertNull(reference.resolve(inv, "Kowalski", ClientBinding(9, "Kowalski")))
    }

    @Test
    fun `reports an unknown name`() {
        val inv = invoice(-1, "")
        assertNull(reference.resolve(inv, "Wiśniewski", null))
        assertEquals(ClientMatch.Unknown, reference.match(inv, "Wiśniewski", null))
        assertNull(reference.resolve(inv, "", null))
    }

    private fun client(id: Long, name: String) =
        ClientRow(id, name, "", "", "", "", "", "", "", "")

    private fun invoice(id: Long, client: String, linked: ClientRow? = null) =
        InvoiceRow(id, "", "2026-01-01", "draft", "", 0, 0, 0, "PLN", client, emptyList(), "vat", linked)
}
