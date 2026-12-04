package baron.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings
import baron.ui.Wizard.MIN_RESULT_HEIGHT
import baron.ui.Wizard.WIDTH

object Wizard {
    val WIDTH = 640.dp
    val MIN_RESULT_HEIGHT = 108.dp
}

@Composable
fun Wizard(
    title: String,
    canCreate: Boolean,
    onCreate: () -> Unit,
    onCancel: () -> Unit,
    result: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    initialFocus: FocusRequester? = null,
    status: String? = null,
    options: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Prompt(
        title,
        null,
        LocalStrings.current.message("button.create"),
        canCreate,
        onCreate,
        onCancel,
        modifier,
        initialFocus,
        WIDTH,
        status,
        MIN_RESULT_HEIGHT,
        options,
        result,
        content
    )
}
