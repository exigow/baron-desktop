package baron.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen

@Composable
fun EntityScreen(
    model: AppModel,
    tab: Any,
    banner: String,
    tag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    var menu by remember { mutableStateOf(false) }
    var rollingBack by remember { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                ScreenBar(model.titleOf(tab), onBack = { navigation.back() }) {
                    IconButton({ menu = true }, Modifier.testTag("screen.more")) {
                        Icon(Icons.Filled.MoreVert, strings.message("phone.more"))
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag(tag),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Banner(banner)
                content()
            }
        }
        if (menu) {
            ActionSheet(
                listOf(
                    SheetAction(strings.message("usages.find"), "entity.usages") {
                        navigation.open(Screen.Usages(tab))
                    },
                    SheetAction(strings.message("statistics.show"), "entity.statistics") {
                        navigation.open(Screen.Statistics(tab))
                    },
                    SheetAction(strings.message("rollback.action"), "entity.rollback", model.isEdited(tab)) {
                        rollingBack = true
                    }
                ),
                onDismiss = { menu = false }
            )
        }
        if (rollingBack) RollbackPrompt(model, tab, onClose = { rollingBack = false })
    }
}
