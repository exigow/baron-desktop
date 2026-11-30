package baron.sync.cache

import org.slf4j.LoggerFactory

class CacheReconcile(
    private val cache: Cache
) {
    fun deleteMissing(table: String, unsent: Set<Long>, remoteIds: () -> Set<Long>?): Set<Long>? {
        val missing = missing(table, remoteIds)
        // important detail: listed again, as a row can slip between the pages of a list that changes while it is read.
        val deleted = if (missing.isNullOrEmpty()) missing else missing(table, remoteIds)?.intersect(missing)
        return deleted?.let { delete(table, it, unsent) }
    }

    private fun delete(table: String, deleted: Set<Long>, unsent: Set<Long>): Set<Long> {
        val kept = deleted intersect unsent
        cache.writer.delete(table, deleted - kept)
        if (deleted.isNotEmpty()) {
            LOG.info("{} {} deleted in inFakt, {} kept for their unsent changes", deleted.size, table, kept.size)
        }
        return kept
    }

    private fun missing(table: String, remoteIds: () -> Set<Long>?): Set<Long>? {
        val remote = remoteIds()
        if (remote == null) LOG.warn("The list of {} changed while it was read, deletions not checked", table)
        return remote?.let { cache.ids(table) - it }
    }

    companion object {
        private val LOG = LoggerFactory.getLogger(CacheReconcile::class.java)
    }
}
