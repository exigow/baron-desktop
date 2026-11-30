package baron.editor

data class LineHunk(
    val old: IntRange,
    val new: IntRange
)
