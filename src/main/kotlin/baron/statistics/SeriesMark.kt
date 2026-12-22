package baron.statistics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill

enum class SeriesMark {
    Circle,
    Square,
    Diamond;

    fun draw(scope: DrawScope, color: Color, radius: Float, center: Offset, style: DrawStyle = Fill): Unit =
        when (this) {
            Circle -> scope.drawCircle(color, radius, center, style = style)
            Square -> {
                val half = radius * SQUARE
                scope.drawRect(color, center - Offset(half, half), Size(2 * half, 2 * half), style = style)
            }
            Diamond -> {
                val half = radius * DIAMOND
                val outline = Path().apply {
                    moveTo(center.x, center.y - half)
                    lineTo(center.x + half, center.y)
                    lineTo(center.x, center.y + half)
                    lineTo(center.x - half, center.y)
                    close()
                }
                scope.drawPath(outline, color, style = style)
            }
        }

    // important detail: the widest shape sets the size, so all of them fit the area and look alike in weight
    fun drawInside(scope: DrawScope, color: Color, area: Rect): Unit =
        draw(scope, color, area.minDimension / 2 / DIAMOND, area.center)

    companion object {
        const val LIMIT = 20
        private const val SQUARE = 0.9f
        private const val DIAMOND = 1.25f

        // important detail: the palette has too few colors to tell that many series apart,
        // important detail: so the series past it reuse its colors under another shape
        fun of(index: Int): SeriesMark =
            entries[index / SeriesColors.SIZE]

        fun color(index: Int, dark: Boolean): Color =
            SeriesColors.of(index % SeriesColors.SIZE, dark)
    }
}
