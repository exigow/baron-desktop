package baron.settings.apiKey

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ApiKeyPromptState {
    var open by mutableStateOf(false)

    companion object {
        const val KEY_CHECK_DELAY_MILLIS = 400L
    }
}
