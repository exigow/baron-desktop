package baron.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.completion.lookup.LookupElement

object SuggestionList {
    const val MAX_SUGGESTIONS = 6
}

@Composable
fun SuggestionList(suggestions: List<LookupElement>, onPick: (LookupElement) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth()
            .padding(top = 4.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column {
            for (suggestion in suggestions.take(SuggestionList.MAX_SUGGESTIONS)) {
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { onPick(suggestion) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("suggestion"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        suggestion.lookupString + suggestion.tailText.orEmpty(),
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val hint = listOfNotNull(suggestion.infoText?.text, suggestion.typeText).joinToString("  ")
                    if (hint.isNotEmpty()) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            hint,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
