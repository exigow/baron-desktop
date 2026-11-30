package baron.statistics

import androidx.compose.ui.graphics.Color

object SeriesColors {
    val SIZE get() = LIGHT.size
    private val LIGHT = listOf(
        Color(0xFF2A78D6), Color(0xFFEB6834), Color(0xFF1BAF7A), Color(0xFFEDA100),
        Color(0xFFE87BA4), Color(0xFF008300), Color(0xFF6250D6), Color(0xFFE34948)
    )
    private val DARK = listOf(
        Color(0xFF3987E5), Color(0xFFD95926), Color(0xFF199E70), Color(0xFFC98500),
        Color(0xFFD55181), Color(0xFF008300), Color(0xFF9085E9), Color(0xFFE66767)
    )

    fun of(index: Int, dark: Boolean): Color =
        (if (dark) DARK else LIGHT)[index]
}
