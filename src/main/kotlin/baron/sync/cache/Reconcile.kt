package baron.sync.cache

class Reconcile(
    val unsent: RowIds,
    val forced: Boolean,
    val onKept: (RowIds) -> Unit
)
