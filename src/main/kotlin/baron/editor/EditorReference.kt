package baron.editor

class EditorReference(
    val open: () -> Unit,
    val findUsages: (() -> Unit)? = null
)
