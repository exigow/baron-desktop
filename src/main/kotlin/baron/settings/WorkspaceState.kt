package baron.settings

import baron.client.ClientRow
import baron.edits.Edit
import baron.invoice.InvoiceRow
import baron.product.ProductRow
import baron.toolWindow.ToolWindowLayoutState
import baron.warnings.WarningsTab
import kotlinx.serialization.Serializable

@Serializable
data class WorkspaceState(
    val toolWindows: ToolWindowLayoutState? = null,
    val warningsTab: WarningsTab = WarningsTab.CurrentTab,
    val openFolders: List<String> = emptyList(),
    val openTabs: List<String> = emptyList(),
    val activeTab: String? = null,
    val recentTabs: List<String> = emptyList(),
    val carets: Map<String, List<Int>> = emptyMap(),
    val editorFocused: Boolean = false,
    val selectedRows: List<String> = emptyList(),
    val newInvoices: List<InvoiceRow> = emptyList(),
    val newClients: List<ClientRow> = emptyList(),
    val newProducts: List<ProductRow> = emptyList(),
    val invoiceEdits: Map<Long, Edit> = emptyMap(),
    val clientEdits: Map<Long, Edit> = emptyMap(),
    val productEdits: Map<Long, Edit> = emptyMap()
)
