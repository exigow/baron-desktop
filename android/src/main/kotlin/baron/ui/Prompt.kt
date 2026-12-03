package baron.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings

object Prompt {
    const val SCRIM_ALPHA = 0.5f
}

@Composable
fun Prompt(
    title: String,
    description: String?,
    confirm: String,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val strings = LocalStrings.current
    val swallowTaps = Modifier.pointerInput(Unit) { detectTapGestures { } }
    BackHandler(onBack = onCancel)
    Box(
        modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = Prompt.SCRIM_ALPHA))
            .then(swallowTaps)
            .safeDrawingPadding()
            .imePadding()
            .padding(24.dp)
            .testTag("prompt"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            Modifier.widthIn(max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                description?.let {
                    Spacer(Modifier.height(16.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
                Column(
                    Modifier.weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) { content() }
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onCancel, Modifier.testTag("prompt.cancel")) { Text(strings.message("button.cancel")) }
                    TextButton(onConfirm, Modifier.testTag("prompt.confirm"), enabled = enabled) { Text(confirm) }
                }
            }
        }
    }
}
