package baron.actions.menu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainMenu {
    var open by mutableStateOf<MenuEntry?>(null)
}
