package baron.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun EditedDot(edited: Boolean, error: Boolean, modifier: Modifier = Modifier) {
    val color = when {
        error -> MaterialTheme.colorScheme.error
        edited -> MaterialTheme.colorScheme.primary
        else -> return
    }
    Box(
        modifier.size(8.dp)
            .background(color, CircleShape)
            .testTag(if (edited) "row.edited" else "row.error")
    )
}
