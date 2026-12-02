package ru.arifhusnain.gymdiary.domain

/**
 * Pure helpers for reindexing workout / template exercise rows after drag-reorder or delete.
 */
object OrderIndices {
    /**
     * Builds id → new orderIndex after an explicit ordered list of ids.
     * Rows present in [allIdsInCurrentOrder] but missing from [orderedIds] keep relative
     * order and are appended after the explicit set (same as workout reorder persistence).
     */
    fun afterExplicitOrder(
        orderedIds: List<String>,
        allIdsInCurrentOrder: List<String>,
    ): Map<String, Int> {
        if (orderedIds.isEmpty() && allIdsInCurrentOrder.isEmpty()) return emptyMap()
        val known = orderedIds.toSet()
        val result = LinkedHashMap<String, Int>()
        orderedIds.forEachIndexed { index, id -> result[id] = index }
        var next = orderedIds.size
        allIdsInCurrentOrder
            .filter { it !in known }
            .forEach { id ->
                result[id] = next
                next++
            }
        return result
    }

    /** Compact 0..n-1 order after removing one id (template draft remove / linear remap). */
    fun afterRemove(idsInOrder: List<String>, removedId: String): Map<String, Int> =
        idsInOrder
            .filter { it != removedId }
            .mapIndexed { index, id -> id to index }
            .toMap()

    /** Compact 0..n-1 for the given sequence (template move / save). */
    fun linear(idsInOrder: List<String>): Map<String, Int> =
        idsInOrder.mapIndexed { index, id -> id to index }.toMap()

    /** Move item from [from] to [to] within [ids], then linearize. */
    fun afterMove(ids: List<String>, from: Int, to: Int): List<String> {
        if (from == to) return ids
        if (from !in ids.indices || to !in ids.indices) return ids
        val next = ids.toMutableList()
        val item = next.removeAt(from)
        next.add(to, item)
        return next
    }
}
