package baron.settings.apiKey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.infakt.InfaktApi.testApiKey
import baron.infakt.InfaktKeys.loadedApiKey
import baron.language.Strings.Companion.LocalStrings
import baron.settings.apiKey.ApiKeyPromptState.Companion.KEY_CHECK_DELAY_MILLIS
import baron.sync.error.SyncFailure.failure
import baron.ui.ScreenBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun ApiKeyScreen(model: AppModel, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    val current = remember { loadedApiKey() }
    var key by remember { mutableStateOf(current.orEmpty()) }
    var shown by remember { mutableStateOf(false) }
    var check by remember { mutableStateOf<KeyCheck?>(null) }
    val entered = key.trim()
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
    Scaffold(
        modifier,
        topBar = { ScreenBar(strings.message("api.key.prompt.title"), onBack = { navigation.back() }) }
    ) { padding ->
        Column(
            Modifier.padding(padding)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.message("api.key.prompt.hint"), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                key,
                { key = it },
                Modifier.fillMaxWidth()
                    .testTag("apiKey.field"),
                trailingIcon = {
                    IconButton({ shown = !shown }, Modifier.testTag("apiKey.show")) {
                        Icon(
                            Icons.Filled.Lock,
                            strings.message(if (shown) "api.key.prompt.hide" else "api.key.prompt.show")
                        )
                    }
                },
                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true
            )
            when (val result = check) {
                null -> Unit
                KeyCheck.Checking -> Text(
                    strings.message("api.key.check.running"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                is KeyCheck.Works -> Text(
                    strings.message("api.key.check.valid"),
                    Modifier.testTag("apiKey.valid"),
                    color = MaterialTheme.colorScheme.primary
                )

                is KeyCheck.Fails -> Text(strings.failure(result.error), color = MaterialTheme.colorScheme.error)
            }
            Button(
                {
                    model.sync.setApiKey(entered)
                    navigation.back()
                },
                Modifier.testTag("apiKey.save"),
                enabled = !model.sync.running && (works || entered.isEmpty() && current != null)
            ) { Text(strings.message("button.save")) }
        }
    }
}
