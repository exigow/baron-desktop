package baron.sync

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.infakt.error.BlamesKey.blamesKey
import baron.language.Strings.Companion.LocalStrings
import baron.sync.error.SyncFailure.failure
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

object SyncStatus {
    val ELAPSED_TICK = 30.seconds
}

@Composable
fun SyncStatus(sync: Sync, onSetApiKey: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val failure = sync.failure
    val syncedAt = sync.syncedAt
    val elapsed = produceState(syncedAt?.elapsedNow(), syncedAt) {
        while (syncedAt != null) {
            value = syncedAt.elapsedNow()
            delay(SyncStatus.ELAPSED_TICK)
        }
    }.value
    val percent = sync.percent
    val status = when {
        sync.running && percent != null -> strings.message("sync.running.percent", "percent" to percent)
        sync.running -> strings.message("sync.running")
        failure != null -> "${strings.message("sync.failed")}: ${strings.failure(failure)}"
        elapsed != null -> strings.dates.syncedAgo(elapsed)
        else -> ""
    }
    Column(modifier.fillMaxWidth()) {
        if (sync.running) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth()
                    .height(2.dp)
                    .testTag("sync.running")
            )
        }
        if (status.isEmpty()) return@Column
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                status,
                Modifier.weight(1f)
                    .padding(vertical = 4.dp)
                    .testTag("sync.status"),
                color = MaterialTheme.colorScheme.run { if (failure != null) error else onSurfaceVariant },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
            if (failure?.blamesKey() == true) {
                TextButton(onSetApiKey, Modifier.testTag("sync.setKey")) { Text(strings.message("api.key.set")) }
            }
        }
    }
}
