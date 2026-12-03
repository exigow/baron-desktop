package baron.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import baron.AppModel
import baron.client.ClientList
import baron.client.ClientTab
import baron.infakt.error.BlamesKey.blamesKey
import baron.invoice.CollectivePrompt
import baron.invoice.InvoiceList
import baron.language.Strings
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.HomeTab
import baron.navigation.Screen
import baron.product.ProductList
import baron.product.ProductTab
import baron.sync.SyncStatus
import baron.sync.error.SyncFailure.failure
import baron.ui.ActionSheet
import baron.ui.EmptyState
import baron.ui.RollbackPrompt
import baron.ui.SearchField
import baron.ui.SheetAction
import baron.warnings.ProblemList

object HomeScreen {
    fun title(tab: HomeTab, strings: Strings): String =
        when (tab) {
            HomeTab.Invoices -> strings.message("invoices.title")
            HomeTab.Clients -> strings.message("clients.title")
            HomeTab.Products -> strings.message("products.title")
            HomeTab.Problems -> strings.message("warnings.title")
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: AppModel, onSend: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    val tab = navigation.tab
    var search by remember(tab) { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var collective by remember { mutableStateOf(false) }
    var actionsOf by remember { mutableStateOf<Any?>(null) }
    var rollingBack by remember { mutableStateOf<Any?>(null) }
    val problems = model.warnings.values.sumOf { it.size }
    Box(modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text(HomeScreen.title(tab, strings)) },
                        actions = {
                            if (model.edited.isNotEmpty()) {
                                IconButton(onSend, Modifier.testTag("home.send"), enabled = model.canSend) {
                                    Icon(Icons.AutoMirrored.Filled.Send, strings.message("send.action"))
                                }
                            }
                            IconButton({ menu = true }, Modifier.testTag("home.more")) {
                                Icon(Icons.Filled.MoreVert, strings.message("phone.more"))
                            }
                        }
                    )
                    SyncStatus(model.sync, onSetApiKey = { navigation.open(Screen.ApiKey) })
                }
            },
            bottomBar = {
                NavigationBar {
                    for (entry in HomeTab.entries) {
                        NavigationBarItem(
                            entry == tab,
                            { navigation.tab = entry },
                            {
                                when (entry) {
                                    HomeTab.Invoices -> Icon(Icons.AutoMirrored.Filled.List, null)
                                    HomeTab.Clients -> Icon(Icons.Filled.Person, null)
                                    HomeTab.Products -> Icon(Icons.Filled.ShoppingCart, null)
                                    HomeTab.Problems -> BadgedBox({ if (problems > 0) Badge { Text("$problems") } }) {
                                        Icon(Icons.Filled.Warning, null)
                                    }
                                }
                            },
                            Modifier.testTag("tab.${entry.name}"),
                            label = { Text(HomeScreen.title(entry, strings), maxLines = 1) }
                        )
                    }
                }
            },
            floatingActionButton = {
                val create = when (tab) {
                    HomeTab.Invoices -> "invoices.new" to { creating = true }
                    HomeTab.Clients -> "clients.new" to { model.creation.createClient() }
                    HomeTab.Products -> "products.new" to { model.creation.createProduct() }
                    HomeTab.Problems -> null
                }
                create?.let { (label, action) ->
                    FloatingActionButton(action, Modifier.testTag("home.new")) {
                        Icon(Icons.Filled.Add, strings.message(label))
                    }
                }
            }
        ) { padding ->
            Column(Modifier.padding(padding)) {
                SearchField(search, { search = it })
                val keyFailure = model.sync.failure?.takeIf { it.blamesKey() }
                when (tab) {
                    HomeTab.Invoices -> when {
                        model.invoices.isNotEmpty() -> InvoiceList(model, model.invoices, search, { actionsOf = it.id })
                        keyFailure != null -> EmptyState(
                            strings.failure(keyFailure), action = strings.message("api.key.set"),
                            onAction = { navigation.open(Screen.ApiKey) }
                        )

                        else -> EmptyState(strings.message("statistics.income.empty"))
                    }

                    HomeTab.Clients -> ClientList(model, model.clientRows, search, { actionsOf = ClientTab(it.id) })
                    HomeTab.Products -> ProductList(model, model.productRows, search, { actionsOf = ProductTab(it.id) })
                    HomeTab.Problems -> ProblemList(model, search)
                }
            }
        }
        if (menu) {
            ActionSheet(
                listOf(
                    SheetAction(strings.message("sync.now"), "menu.sync", !model.sync.running, model.sync::syncNow),
                    SheetAction(strings.settingsMenu.text, "menu.settings") { navigation.open(Screen.Settings) }
                ),
                onDismiss = { menu = false }
            )
        }
        if (creating) {
            ActionSheet(
                listOf(
                    SheetAction(strings.message("invoices.new"), "new.invoice") {
                        model.creation.createInvoice(proforma = false)
                    },
                    SheetAction(strings.message("invoices.new.proforma"), "new.proforma") {
                        model.creation.createInvoice(proforma = true)
                    },
                    SheetAction(strings.message("collective.invoice.create"), "new.collective") { collective = true }
                ),
                onDismiss = { creating = false }
            )
        }
        actionsOf?.let { target ->
            val rollback = SheetAction(strings.message("rollback.action"), "row.rollback", model.isEdited(target)) {
                rollingBack = target
            }
            val actions = if (target is Long) {
                listOf(
                    SheetAction(strings.message("invoice.duplicate"), "row.duplicate") {
                        model.invoicesById[target]?.let(model.creation::duplicateInvoice)
                    },
                    rollback
                )
            } else {
                listOf(
                    SheetAction(strings.message("usages.find"), "row.usages") {
                        navigation.open(Screen.Usages(target))
                    },
                    SheetAction(strings.message("statistics.show"), "row.statistics") {
                        navigation.open(Screen.Statistics(target))
                    },
                    rollback
                )
            }
            ActionSheet(actions, onDismiss = { actionsOf = null })
        }
        rollingBack?.let { target -> RollbackPrompt(model, target, onClose = { rollingBack = null }) }
        if (collective) {
            CollectivePrompt(
                model.creation.proformas(),
                onCreate = { from, to, clients ->
                    collective = false
                    model.creation.createCollectiveInvoices(from, to, clients)
                },
                onCancel = { collective = false }
            )
        }
    }
}
