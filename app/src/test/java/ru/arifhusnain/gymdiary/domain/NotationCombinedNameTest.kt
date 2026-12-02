package ru.arifhusnain.gymdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotationCombinedNameTest {

    @Test
    fun splitCombinedCatalogName_dotAndI() {
        assertEquals("A" to "B", Notation.splitCombinedCatalogName("A · B"))
        assertEquals("Жим" to "Разводка", Notation.splitCombinedCatalogName("Жим и Разводка"))
    }

    @Test
    fun isCombinedCatalogName_and_splitNullForPlain() {
        assertTrue(Notation.isCombinedCatalogName("A · B"))
        assertFalse(Notation.isCombinedCatalogName("Присед"))
        assertNull(Notation.splitCombinedCatalogName("Присед"))
    }
}
