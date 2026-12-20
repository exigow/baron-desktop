package baron.cost.ksef

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KsefNumbersTest {
    @Test
    fun `reads the KSeF number from the name of an attachment`() {
        assertEquals(
            "1234567890-20261219-2FBBA2400011-9E",
            KsefNumbers.ofAttachment("ksef_1234567890-20261219-2FBBA2400011-9E20261219-72-pkigmz.pdf")
        )
    }

    @Test
    fun `reads the KSeF number that follows the name of the seller`() {
        assertEquals(
            "6991781489-20260325-38783FC0004D-02",
            KsefNumbers.ofAttachment("ksef_GOBARTOS.A._6991781489-20260325-38783FC0004D-0220260325-74-x2271k.pdf")
        )
    }

    @Test
    fun `finds no KSeF number in the name of a scan`() {
        assertNull(KsefNumbers.ofAttachment("lub materiałów_2025-12-31_07-39-3ac9b368619fcf78c1d5fd1f8894c2e7.pdf"))
    }
}
