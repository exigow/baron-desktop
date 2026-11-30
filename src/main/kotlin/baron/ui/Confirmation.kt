package baron.ui

import androidx.compose.ui.focus.FocusRequester

class Confirmation(
    val title: String,
    val description: String,
    val confirm: String,
    val returnFocus: FocusRequester,
    val enabled: () -> Boolean = { true },
    val action: () -> Unit
)
