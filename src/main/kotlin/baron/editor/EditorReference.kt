package baron.editor

import baron.actions.EntityActions

class EditorReference(
    val open: () -> Unit,
    val actions: EntityActions? = null
)
