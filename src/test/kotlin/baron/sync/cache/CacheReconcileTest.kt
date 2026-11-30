package baron.sync.cache

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktInvoice
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CacheReconcileTest {
    private val file = createTempDirectory("cache").resolve("infakt-cache.db")

    @Test
    fun `deletes the invoices that are gone from inFakt`() {
        assertEquals(emptySet(), reconciled { setOf(1, 3) })
        assertEquals(setOf(1L, 3L), cached())
    }

    @Test
    fun `keeps a deleted invoice with unsent changes`() {
        assertEquals(setOf(2L), reconciled(unsent = setOf(2, 3)) { setOf(3) })
        assertEquals(setOf(2L, 3L), cached())
    }

    @Test
    fun `deletes nothing when the list of inFakt is incomplete`() {
        assertNull(reconciled { null })
        assertEquals(setOf(1L, 2L, 3L), cached())
    }

    @Test
    fun `deletes nothing when the second list of inFakt is incomplete`() {
        val lists = ArrayDeque(listOf(setOf(1L), null))
        assertNull(reconciled { lists.removeFirst() })
        assertEquals(setOf(1L, 2L, 3L), cached())
    }

    @Test
    fun `deletes only the invoices missing from both lists`() {
        val lists = ArrayDeque(listOf(setOf(1L), setOf(1L, 2L)))
        assertEquals(emptySet(), reconciled { lists.removeFirst() })
        assertEquals(setOf(1L, 2L), cached())
    }

    private fun reconciled(unsent: Set<Long> = emptySet(), remoteIds: () -> Set<Long>?): Set<Long>? =
        Cache.open(file)
            .use { cache ->
                cache.writer.upsert(listOf(invoice(1), invoice(2), invoice(3)))
                CacheReconcile(cache).deleteMissing(Cache.INVOICES, unsent, remoteIds)
            }

    private fun cached(): Set<Long> =
        Cache.open(file)
            .use { it.ids(Cache.INVOICES) }

    private fun invoice(id: Long) =
        InfaktApi.JSON.decodeFromString<InfaktInvoice>("""{"id":$id}""")
}
