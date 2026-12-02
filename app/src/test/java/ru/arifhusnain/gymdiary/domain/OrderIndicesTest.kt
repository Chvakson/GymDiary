package ru.arifhusnain.gymdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class OrderIndicesTest {

    @Test
    fun afterExplicitOrder_assignsIndicesAndAppendsMissingTail() {
        val ordered = listOf("c", "a")
        val all = listOf("a", "b", "c", "d")
        val indices = OrderIndices.afterExplicitOrder(ordered, all)
        assertEquals(0, indices["c"])
        assertEquals(1, indices["a"])
        assertEquals(2, indices["b"])
        assertEquals(3, indices["d"])
    }

    @Test
    fun afterExplicitOrder_emptyOrderedKeepsAllRelativeOrder() {
        val all = listOf("x", "y", "z")
        val indices = OrderIndices.afterExplicitOrder(emptyList(), all)
        assertEquals(mapOf("x" to 0, "y" to 1, "z" to 2), indices)
    }

    @Test
    fun afterRemove_compactsTemplateOrder() {
        val ids = listOf("t0", "t1", "t2")
        assertEquals(
            mapOf("t0" to 0, "t2" to 1),
            OrderIndices.afterRemove(ids, "t1"),
        )
    }

    @Test
    fun linear_and_afterMove_matchTemplateDraftReorder() {
        val ids = listOf("a", "b", "c")
        val moved = OrderIndices.afterMove(ids, from = 0, to = 2)
        assertEquals(listOf("b", "c", "a"), moved)
        assertEquals(mapOf("b" to 0, "c" to 1, "a" to 2), OrderIndices.linear(moved))
    }

    @Test
    fun afterMove_noOpOnBadIndex() {
        assertEquals(listOf("a", "b"), OrderIndices.afterMove(listOf("a", "b"), 5, 0))
    }
}
