package baron.actions

import baron.actions.Shortcuts.FIND_USAGES_KEYS
import baron.actions.menu.ShortcutMenuItem
import baron.client.ClientTab
import baron.language.Strings
import baron.product.ProductTab
import baron.ui.BaronIcons

class EntityActions(
    private val onFindUsages: (List<Any>) -> Unit,
    private val onShowStatistics: (List<Any>) -> Unit,
    private val usable: List<Any> = emptyList(),
    private val measurable: List<Any> = emptyList()
) {
    fun of(usable: List<Any>, measurable: List<Any> = usable): EntityActions =
        EntityActions(
            onFindUsages,
            onShowStatistics,
            usable.filter(::isEntity)
                .distinct(),
            measurable.filter(::isEntity)
                .takeIf { rows -> rows.all { it is ClientTab } || rows.all { it is ProductTab } }
                .orEmpty()
        )

    fun findUsages(): Boolean {
        onFindUsages(usable.ifEmpty { return false })
        return true
    }

    fun menuItems(strings: Strings): List<ShortcutMenuItem> =
        listOf(
            ShortcutMenuItem(
                BaronIcons.FindUsages, FIND_USAGES_KEYS, strings.message("usages.find"),
                onClick = { onFindUsages(usable) },
                enabled = usable.isNotEmpty()
            ),
            ShortcutMenuItem(
                BaronIcons.ShowStatistics, null, strings.message("statistics.show"),
                onClick = { onShowStatistics(measurable) },
                enabled = measurable.isNotEmpty()
            )
        )

    private fun isEntity(target: Any): Boolean =
        target is ClientTab || target is ProductTab
}
