package baron.statistics

import kotlin.test.Test
import kotlin.test.assertEquals

class SeriesMarkTest {
    @Test
    fun `tells every charted series apart by its color and shape`() {
        val looks = (0 until SeriesMark.LIMIT).map { SeriesMark.of(it) to SeriesMark.color(it, dark = false) }
        assertEquals(SeriesMark.LIMIT, looks.distinct().size)
        assertEquals(SeriesMark.Circle, SeriesMark.of(SeriesColors.SIZE - 1))
        assertEquals(SeriesMark.Square, SeriesMark.of(SeriesColors.SIZE))
    }
}
