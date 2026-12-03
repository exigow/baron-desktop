package baron.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

object ActionSheet {
    const val DISABLED_ALPHA = 0.38f
}

@Composable
fun ActionSheet(actions: List<SheetAction>, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val dismissOnTap = Modifier.pointerInput(Unit) { detectTapGestures { onDismiss() } }
    BackHandler(onBack = onDismiss)
    Box(
        modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = Prompt.SCRIM_ALPHA))
            .then(dismissOnTap)
            .testTag("sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge.copy(
                bottomStart = CornerSize(0.dp),
                bottomEnd = CornerSize(0.dp)
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                Modifier.navigationBarsPadding()
                    .padding(vertical = 12.dp)
            ) {
                for (action in actions) {
                    Text(
                        action.label,
                        Modifier.fillMaxWidth()
                            .clickable(enabled = action.enabled) {
                                onDismiss()
                                action.onClick()
                            }
                            .alpha(if (action.enabled) 1f else ActionSheet.DISABLED_ALPHA)
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .testTag(action.tag),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
