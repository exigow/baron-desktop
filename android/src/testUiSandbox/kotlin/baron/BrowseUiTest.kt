package baron

import androidx.compose.ui.test.ExperimentalTestApi
import baron.navigation.HomeTab
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BrowseUiTest : BaseUiTest() {
    @Test
    fun `shows the usages, the statistics, the problems and the settings`() =
        tutorial {
            enterApiKey()
            waitForInvoice("1/11/2026")

            showTab(HomeTab.Clients)
            type("search", "kormoran")
            longTap("client.row", CLIENT)
            tap("row.usages")
            shows("usages")
            tap(onRow("usage.row", "1/11/2026"))
            shows("invoice.editor")
            goBack()
            goBack()
            longTap("client.row", CLIENT)
            tap("row.statistics")
            shows("statistics.income.PLN")
            goBack()

            showTab(HomeTab.Products)
            type("search", "schab")
            longTap("product.row", "Schab wieprzowy b/k")
            tap("row.statistics")
            shows("statistics.income.PLN")
            goBack()

            showTab(HomeTab.Invoices)
            tap("home.new")
            tap("new.collective")
            shows("collective.from")
            tap("prompt.cancel")

            openSettings()
            tap("settings.warnings")
            tap("warning.UnknownProduct.Disabled")
            goBack()
            tap("settings.defaults")
            type("defaults.quantity", "2")
            tap("defaults.save")
            goBack()
            newInvoice()
            type("line.0.Name", "Cytr")
            pick("Cytryny")
            assertEquals(1, shownCount("2"))
            goBack()
            showTab(HomeTab.Problems)
        }

    private companion object {
        const val CLIENT = "PHU KORMORAN Marek Zawadzki"
    }
}
