package baron.ui

import androidx.compose.ui.graphics.ColorMatrix
import org.jetbrains.jewel.foundation.DisabledAppearanceValues
import kotlin.math.pow

object DisabledFilter {
    private const val RED = 0.30f
    private const val GREEN = 0.59f
    private const val BLUE = 0.11f
    private const val PERCENT = 100f
    private const val MID_GRAY = 0.5f
    private const val CHANNEL_MAX = 255f

    fun matrix(values: DisabledAppearanceValues): ColorMatrix {
        val brightness = values.brightness.toFloat().pow(3) / (PERCENT * PERCENT)
        val contrast = values.contrast / PERCENT + 1
        val brightened = if (brightness >= 0) 1 / (1 + brightness) else 1 / (1 - brightness)
        val lift = if (brightness >= 0) brightness / (1 + brightness) else 0f
        val scale = brightened * contrast
        val offset = (lift * contrast + MID_GRAY * (1 - contrast)) * CHANNEL_MAX
        val gray = listOf(RED * scale, GREEN * scale, BLUE * scale, 0f, offset)
        return ColorMatrix((gray + gray + gray + listOf(0f, 0f, 0f, values.alpha / PERCENT, 0f)).toFloatArray())
    }
}
