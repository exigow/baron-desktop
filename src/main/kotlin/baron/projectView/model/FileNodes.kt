package baron.projectView.model

import org.jetbrains.jewel.foundation.lazy.tree.Tree
import org.jetbrains.jewel.foundation.lazy.tree.TreeGeneratorScope
import org.jetbrains.jewel.foundation.lazy.tree.buildTree

object FileNodes {
    fun treeRows(nodes: List<FileNode>): List<Any> =
        nodes.flatMap { listOf(it.id) + treeRows(it.children.orEmpty()) }

    fun tree(nodes: List<FileNode>): Tree<FileNode> =
        buildTree { addNodes(nodes) }

    fun visibleRows(nodes: List<FileNode>, open: Set<Any>): List<Any> =
        nodes.flatMap {
            listOf(it.id) + if (it.id in open) visibleRows(
                it.children.orEmpty(),
                open
            ) else emptyList()
        }

    fun folderRows(nodes: List<FileNode>): List<Any> =
        nodes.filter { it.children != null }
            .flatMap { listOf(it.id) + folderRows(it.children.orEmpty()) }

    fun parentRows(nodes: List<FileNode>): Map<Any, Any> =
        buildMap {
            fun visit(node: FileNode) {
                node.children?.forEach { put(it.id, node.id); visit(it) }
            }
            nodes.forEach(::visit)
        }

    fun treeItems(nodes: List<FileNode>): Map<Any, TreeItem> =
        buildMap {
            fun visit(node: FileNode) {
                put(node.id, node.item)
                node.children?.forEach(::visit)
            }
            nodes.forEach(::visit)
        }

    fun matchingNodes(nodes: List<FileNode>, searched: Set<Any>?, matches: (TreeItem) -> Boolean): List<FileNode> =
        nodes.mapNotNull { node ->
            val inside = node.children != null && (searched == null || node.id in searched)
            val children = if (inside) matchingNodes(node.children.orEmpty(), searched, matches) else emptyList()
            when {
                children.isNotEmpty() -> FileNode(node.id, node.item, children)
                !matches(node.item) -> null
                inside && searched != null -> FileNode(node.id, node.item, emptyList())
                else -> node
            }
        }

    fun matchingRows(nodes: List<FileNode>, open: Set<Any>, matches: (TreeItem) -> Boolean): List<Any> =
        nodes.flatMap { node ->
            val inside = if (node.id in open) matchingRows(node.children.orEmpty(), open, matches) else emptyList()
            if (matches(node.item)) listOf(node.id) + inside else inside
        }

    fun matchingFolders(nodes: List<FileNode>, matches: (TreeItem) -> Boolean): List<Any> =
        nodes.flatMap { node ->
            val children = node.children ?: return@flatMap emptyList()
            val inner = matchingFolders(children, matches)
            if (inner.isNotEmpty() || children.any { matches(it.item) }) listOf(node.id) + inner else emptyList()
        }

    private fun TreeGeneratorScope<FileNode>.addNodes(nodes: List<FileNode>) {
        nodes.forEach { node ->
            val children = node.children
            if (children == null) addLeaf(node, node.id) else addNode(node, node.id) { addNodes(children) }
        }
    }
}
