package baron.settings.apiKey

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import baron.infakt.InfaktApi.testApiKey
import baron.language.Strings.Companion.LocalStrings
import baron.settings.apiKey.ApiKeyPromptState.Companion.KEY_CHECK_DELAY_MILLIS
import baron.sync.error.SyncFailure.failure
import baron.ui.BaronIcons
import baron.ui.Prompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.jewel.foundation.ExperimentalJewelApi
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.CircularProgressIndicator
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.SelectableIconActionButton
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.TextField

@OptIn(ExperimentalJewelApi::class)
@Composable
fun ApiKeyPrompt(
    current: String?,
    canSave: Boolean,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var key by remember { mutableStateOf(TextFieldValue(current.orEmpty(), TextRange(0, current.orEmpty().length))) }
    var shown by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val entered = key.text.trim()
    var check by remember { mutableStateOf<KeyCheck?>(null) }
    LaunchedEffect(entered) {
        if (entered.isEmpty()) {
            check = null
            return@LaunchedEffect
        }
        check = KeyCheck.Checking
        delay(KEY_CHECK_DELAY_MILLIS)
        check = runCatching { withContext(Dispatchers.IO) { testApiKey(entered) } }.fold(
            onSuccess = { KeyCheck.Works(entered) },
            onFailure = { e -> if (e is CancellationException) throw e else KeyCheck.Fails(entered, e) }
        )
    }
    val works = check == KeyCheck.Works(entered)
    Prompt(
        strings.message("api.key.prompt.title"),
        strings.message("api.key.prompt.hint"),
        strings.message("button.save"),
        canSave && (works || entered.isEmpty() && current != null),
        { onSave(entered) },
        onCancel,
        modifier,
        initialFocus = field
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                key,
                { key = it },
                Modifier.weight(1f)
                    .focusRequester(field)
                    .testTag("apiKey.field"),
                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation()
            )
            Spacer(Modifier.width(6.dp))
            SelectableIconActionButton(
                BaronIcons.Show,
                if (shown) strings.message("api.key.prompt.hide") else strings.message("api.key.prompt.show"),
                selected = shown,
                onClick = { shown = !shown },
                focusable = false
            )
        }
        val result = check ?: return@Prompt
        Spacer(Modifier.height(8.dp))
        Row(Modifier.heightIn(min = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            when (result) {
                KeyCheck.Checking -> {
                    CircularProgressIndicator(Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.message("api.key.check.running"), color = JewelTheme.globalColors.text.info)
                }

                is KeyCheck.Works -> {
                    Icon(BaronIcons.Valid, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.message("api.key.check.valid"))
                }

                is KeyCheck.Fails -> {
                    Icon(BaronIcons.Error, null)
                    Spacer(Modifier.width(8.dp))
                    SelectionContainer { Text(strings.failure(result.error)) }
                }
            }
        }
    }
}
