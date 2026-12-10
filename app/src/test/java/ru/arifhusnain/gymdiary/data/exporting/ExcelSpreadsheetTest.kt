package ru.arifhusnain.gymdiary.data.exporting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.domain.WeightMath

class ExcelSpreadsheetTest {

    @Test
    fun workbook_isWellFormedSpreadsheetMl() {
        val xml = ExcelSpreadsheet.workbook(
            sheetName = "Тренировки",
            headers = listOf("Дата", "Упражнение", "Запись"),
            rows = listOf(
                listOf("01.01.2026", "Жим & разводка", "70кг на 8"),
                listOf("01.01.2026", "Гакк <присед>", "55кг на 10"),
            ),
        )
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))
        assertTrue(xml.contains("<?mso-application progid=\"Excel.Sheet\"?>"))
        assertTrue(xml.contains("ss:Name=\"Тренировки\""))
        assertTrue(xml.contains("Жим &amp; разводка"))
        assertTrue(xml.contains("Гакк &lt;присед&gt;"))
        assertFalse(xml.contains("Жим & разводка"))
        assertTrue(xml.contains("</Workbook>"))
        // Every opened tag of interest is closed.
        assertEquals(xml.split("<Row>").size - 1, xml.split("</Row>").size - 1)
        assertEquals(1, xml.split("<Worksheet").size - 1)
        assertEquals(1, xml.split("</Worksheet>").size - 1)
    }

    @Test
    fun workbook_truncatesSheetNameTo31() {
        val longName = "А".repeat(40)
        val xml = ExcelSpreadsheet.workbook(longName, listOf("A"), emptyList())
        assertTrue(xml.contains("ss:Name=\"${"А".repeat(31)}\""))
        assertFalse(xml.contains("ss:Name=\"${"А".repeat(32)}"))
    }

    @Test
    fun excelSetLine_showsStoredWorkingTotal_forTotalMode() {
        // TOTAL bar: typed 25/side + 20 bar → stored 70.
        val storedBar = WeightMath.storedWorkingKg(
            typedKg = 25.0,
            baseKg = 20.0,
            useBasePlusPlates = true,
            platesPerSide = true,
        )
        val barLine = Notation.formatSetLine(
            SetEntity(
                id = "1",
                workoutExerciseId = "we",
                orderIndex = 0,
                weightKg = storedBar,
                loadKind = LoadKind.BAR,
                reps = 8,
                extraReps = null,
                addedWeightKg = null,
                note = null,
                barKg = 20.0,
            ),
        )
        assertEquals("70кг на 8", barLine)

        // TOTAL machine: platform 15 + plates total 40 → stored 55.
        val storedMachine = WeightMath.storedWorkingKg(
            typedKg = 40.0,
            baseKg = 15.0,
            useBasePlusPlates = true,
            platesPerSide = false,
        )
        val machineLine = Notation.formatSetLine(
            SetEntity(
                id = "2",
                workoutExerciseId = "we",
                orderIndex = 0,
                weightKg = storedMachine,
                loadKind = LoadKind.MACHINE,
                reps = 10,
                extraReps = null,
                addedWeightKg = null,
                note = null,
                barKg = 15.0,
            ),
        )
        assertEquals("55кг на 10", machineLine)
    }
}
