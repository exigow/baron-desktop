package baron.sync

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import baron.infakt.error.BlamesKey.blamesKey
import baron.language.Strings.Companion.LocalStrings
import baron.sync.SyncStatusBar.ELAPSED_TICK
import baron.sync.SyncStatusBar.STATUS_BAR
import baron.sync.error.SyncFailure.failure
import baron.updates.Updates
import kotlinx.coroutines.delay
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.CircularProgressIndicator
import org.jetbrains.jewel.ui.component.Link
import org.jetbrains.jewel.ui.component.Text
import kotlin.time.Duration.Companion.seconds

object SyncStatusBar {
    val STATUS_BAR = 24.dp
    val ELAPSED_TICK = 30.seconds
}

@Composable
fun SyncStatusBar(sync: Sync, updates: Updates, onSetApiKey: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val failure = sync.failure
    val syncedAt = sync.syncedAt
    val elapsed = produceState(syncedAt?.elapsedNow(), syncedAt) {
        while (syncedAt != null) {
            value = syncedAt.elapsedNow()
            delay(ELAPSED_TICK)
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
    Row(
        modifier.fillMaxWidth()
            .height(STATUS_BAR)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (sync.running) {
                CircularProgressIndicator(
                    Modifier.size(14.dp)
                        .testTag("sync.running")
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                status,
                Modifier.weight(1f, fill = false),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (failure?.blamesKey() == true) {
                Spacer(Modifier.width(8.dp))
                Link(
                    strings.message("api.key.set"),
                    onSetApiKey,
                    textStyle = JewelTheme.defaultTextStyle.copy(fontSize = 12.sp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        val update = updates.available?.version
        if (update == null) {
            Text(updates.current, color = JewelTheme.globalColors.text.info, fontSize = 12.sp, maxLines = 1)
        } else {
            Link(
                "${updates.current} → $update",
                updates::download,
                Modifier.testTag("update.download"),
                textStyle = JewelTheme.defaultTextStyle.copy(fontSize = 12.sp)
            )
        }
    }
}
