package baron.projectView

import baron.language.Strings

enum class TreeAction {
    SelectOpened,
    ExpandSelected,
    CollapseAll;

    fun title(strings: Strings) =
        when (this) {
            SelectOpened -> strings.message("tree.select.opened")
            ExpandSelected -> strings.message("tree.expand.selected")
            CollapseAll -> strings.message("tree.collapse.all")
        }
}
