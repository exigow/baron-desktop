package baron.ui

import androidx.compose.ui.graphics.ColorMatrix
import org.jetbrains.jewel.foundation.DisabledAppearanceValues
import kotlin.test.Test
import kotlin.test.assertEquals

class DisabledFilterTest {
    @Test
    fun `grays out like the dark IntelliJ theme`() {
        val matrix = DisabledFilter.matrix(DisabledAppearanceValues(brightness = -70, contrast = -70, alpha = 100))
        assertEquals(0.35f, gray(matrix, white = 0f), TOLERANCE)
        assertEquals(0.3585f, gray(matrix, white = 1f), TOLERANCE)
        assertEquals(1f, matrix[3, 3])
    }

    @Test
    fun `grays out like the light IntelliJ theme`() {
        val matrix = DisabledFilter.matrix(DisabledAppearanceValues(brightness = 33, contrast = -35, alpha = 50))
        assertEquals(0.6836f, gray(matrix, white = 0f), TOLERANCE)
        assertEquals(0.825f, gray(matrix, white = 1f), TOLERANCE)
        assertEquals(0.5f, matrix[3, 3])
    }

    private fun gray(matrix: ColorMatrix, white: Float): Float =
        (0..2).sumOf { (matrix[0, it] * white).toDouble() }.toFloat() + matrix[0, 4] / 255f

    private companion object {
        const val TOLERANCE = 0.001f
    }
}
