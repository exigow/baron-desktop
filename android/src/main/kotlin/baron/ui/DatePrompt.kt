package baron.ui

import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import baron.language.Strings.Companion.LocalStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePrompt(
    initial: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
    )
    val picked = state.selectedDateMillis?.let {
        Instant.ofEpochMilli(it)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
    }
    Prompt(
        strings.message("phone.date.pick"),
        null,
        strings.message("button.save"),
        picked != null,
        { picked?.let(onPick) },
        onCancel,
        modifier
    ) {
        DatePicker(state, title = null, headline = null, showModeToggle = false)
    }
}
