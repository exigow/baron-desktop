package baron.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings

@Composable
fun RollbackPrompt(model: AppModel, tab: Any, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Prompt(
        strings.message("rollback.prompt.title"),
        model.rollback.hint(tab),
        strings.rollbackConfirm,
        enabled = true,
        onConfirm = {
            onClose()
            model.rollback.rollback(listOf(tab))
        },
        onCancel = onClose,
        modifier = modifier
    )
}
