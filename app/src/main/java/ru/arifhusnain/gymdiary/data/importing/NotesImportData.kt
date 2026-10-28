package ru.arifhusnain.gymdiary.data.importing

import ru.arifhusnain.gymdiary.data.local.ExerciseIds
import ru.arifhusnain.gymdiary.data.local.SeedIds
import java.time.LocalDate

data class NoteExercise(
    val exerciseId: String,
    val name: String,
    val done: Boolean,
    val linesOldestFirst: List<String>,
)

data class NoteWorkout(
    val id: String,
    val date: LocalDate,
    val templateId: String,
    val templateName: String,
    val exercises: List<NoteExercise>,
)

object NotesImportData {
    val workouts: List<NoteWorkout> = listOf(
        chest0809(),
        back1109(),
        chest0910(),
        back1310(),
        chest1710(),
        back2010(),
        shoulders2210(),
        chest2410(),
        back2710(),
    )

    private fun chest0809() = NoteWorkout(
        id = "import-2026-09-08-chest",
        date = LocalDate.of(2026, 9, 8),
        templateId = SeedIds.TEMPLATE_CHEST,
        templateName = "Грудь трицепс",
        exercises = listOf(
            NoteExercise(ExerciseIds.BENCH, "Жим лежа", true, listOf("40кг на 15, 50кг на 12, 10, 10")),
            NoteExercise(ExerciseIds.DB_PRESS, "Жим гантелей", true, listOf("По 10кг на 15, 20, 15")),
            NoteExercise(
                ExerciseIds.PRESS_45, "Жим 45 тренажер", true,
                listOf(
                    "15х2 на 17, 16, 10х2 на 20",
                    "15х2 на 12 плечо",
                    "15х2 на 15, 15, 15",
                    "20х2 на 15, 12, 12",
                ),
            ),
            NoteExercise(ExerciseIds.CROSSOVER, "Кроссовер", true, listOf("По 15 на 20, 17, 20")),
            NoteExercise(ExerciseIds.PEC_DECK, "Бабочка", true, listOf("50 на 15, 12, 15")),
            NoteExercise(ExerciseIds.CLOSE_GRIP, "Узким хватом", false, listOf("7.5х2 на 15, 7.5х2 на 18")),
            NoteExercise(
                ExerciseIds.PUSHDOWN, "Блок", true,
                listOf("50 на 12, 12, 10", "30 на 25, 20, 12"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", false, listOf("15, 15, 13+2")),
            NoteExercise(
                ExerciseIds.DIPS_ABS, "Пресс на брусьях", true,
                listOf("20, 20, 20", "25, 25, 21+1", "25, 20, 25", "20, 20, 20"),
            ),
        ),
    )

    private fun back1109() = NoteWorkout(
        id = "import-2026-09-11-back",
        date = LocalDate.of(2026, 9, 11),
        templateId = SeedIds.TEMPLATE_BACK,
        templateName = "Спина бицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BLACK_YELLOW, "Черно желтый", true,
                listOf("По 25 на 20, по 35 на 13+2, 10, 15"),
            ),
            NoteExercise(ExerciseIds.T_ROW, "Тяга Т", true, listOf("15 на 15, 15, 15")),
            NoteExercise(ExerciseIds.BARBELL_ROW, "Тяга штанги", false, listOf("30 на 22")),
            NoteExercise(
                ExerciseIds.VERT_CRAB, "Тяга вертикальная краб", true,
                listOf("45 на 13, 12, 12", "25 на 25, 30 на 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.SKIER, "Лыжник", false,
                listOf("30 на 15, 25 на 18, 20", "30 на 22, 13", "30 на 20, 16, 15"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_PREACHER, "Бицепс парта", true,
                listOf("10кг на 20, 10, 7.5кг на 10"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_EZ, "Бицепс кр. гриф", false,
                listOf(
                    "По 10кг на 15, 15, 15",
                    "По 12.5 на 15, 12, по 10 на 15",
                    "По 10 на 15, 16, 15",
                    "По 10 на 15, 15, 15",
                ),
            ),
            NoteExercise(ExerciseIds.HAMMER, "Молотки", true, listOf("По 7.5 на 20, 12, 15")),
            NoteExercise(
                ExerciseIds.HYPER, "Гиперэкстензия", false,
                listOf("15, 15, 15", "+5кг на 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.DIPS_ABS, "Пресс", false,
                listOf("20, 20, 20", "22, 20, 20", "25, 25, 20"),
            ),
        ),
    )

    private fun chest0910() = NoteWorkout(
        id = "import-2026-10-09-chest",
        date = LocalDate.of(2026, 10, 9),
        templateId = SeedIds.TEMPLATE_CHEST,
        templateName = "Грудь трицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BENCH, "Жим лежа", true,
                listOf("40кг на 15, 50кг на 12, 10, 10", "40 на 15, 50 на 12, 12, 12"),
            ),
            NoteExercise(
                ExerciseIds.DB_PRESS, "Жим гантелей", true,
                listOf("По 10кг на 15, 20, 15", "По 10 на 12, 15, 20"),
            ),
            NoteExercise(
                ExerciseIds.PRESS_45, "Жим 45 тренажер", false,
                listOf(
                    "15х2 на 17, 16, 10х2 на 20",
                    "15х2 на 12 плечо",
                    "15х2 на 15, 15, 15",
                    "20х2 на 15, 12, 12",
                ),
            ),
            NoteExercise(ExerciseIds.CROSSOVER, "Кроссовер", false, listOf("По 15 на 20, 17, 20")),
            NoteExercise(
                ExerciseIds.PEC_DECK, "Бабочка", true,
                listOf("50 на 15, 12, 15", "40 на 15, 15, 16+1"),
            ),
            NoteExercise(ExerciseIds.CLOSE_GRIP, "Узким хватом", false, listOf("7.5х2 на 15, 7.5х2 на 18")),
            NoteExercise(
                ExerciseIds.PUSHDOWN, "Блок", true,
                listOf("50 на 12, 12, 10", "30 на 25, 20, 12", "30 на 25, 35 на 15, 15"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", false, listOf("15, 15, 13+2")),
            NoteExercise(
                ExerciseIds.DIPS_ABS, "Пресс на брусьях", true,
                listOf("20, 20, 20", "15, 15, 15"),
            ),
        ),
    )

    private fun back1310() = NoteWorkout(
        id = "import-2026-10-13-back",
        date = LocalDate.of(2026, 10, 13),
        templateId = SeedIds.TEMPLATE_BACK,
        templateName = "Спина бицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BLACK_YELLOW, "Черно желтый", true,
                listOf("По 25 на 20, по 35 на 13+2, 10, 15", "По 25 на 20, по 30 на 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.T_ROW, "Тяга Т", true,
                listOf("15 на 15, 15, 15", "15 на 15, 15, 15"),
            ),
            NoteExercise(ExerciseIds.BARBELL_ROW, "Тяга штанги", false, listOf("30 на 22")),
            NoteExercise(
                ExerciseIds.VERT_CRAB, "Тяга вертикальная краб", true,
                listOf("25 на 25, 30 на 15, 15", "30 на 20, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.SKIER, "Лыжник", false,
                listOf("30 на 15, 25 на 18, 20", "30 на 22, 13", "30 на 20, 16, 15"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_PREACHER, "Бицепс парта", true,
                listOf("10кг на 20, 10, 7.5кг на 10", "5кг на 20, 7.5кг на 15, 12"),
            ),
            NoteExercise(ExerciseIds.BICEP_EZ, "Бицепс кр. гриф", false, listOf("По 10 на 15, 15, 15")),
            NoteExercise(
                ExerciseIds.HAMMER, "Молотки", true,
                listOf("По 7.5 на 20, 12, 15", "По 8 на 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.HYPER, "Гиперэкстензия", false,
                listOf("15, 15, 15", "+5кг на 15, 15"),
            ),
            NoteExercise(ExerciseIds.DIPS_ABS, "Пресс", true, listOf("15, 15, 15")),
        ),
    )

    private fun chest1710() = NoteWorkout(
        id = "import-2026-10-17-chest",
        date = LocalDate.of(2026, 10, 17),
        templateId = SeedIds.TEMPLATE_CHEST,
        templateName = "Грудь трицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BENCH, "Жим лежа", true,
                listOf("40 на 15, 50 на 12, 12, 12", "40 на 15, 50 на 12, 55 на 12, 12"),
            ),
            NoteExercise(
                ExerciseIds.DB_PRESS, "Жим гантелей", true,
                listOf("По 10 на 12, 15, 20", "По 12.5 на 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.PRESS_45, "Жим 45 тренажер", false,
                listOf(
                    "15х2 на 17, 16, 10х2 на 20",
                    "15х2 на 12 плечо",
                    "15х2 на 15, 15, 15",
                    "20х2 на 15, 12, 12",
                ),
            ),
            NoteExercise(ExerciseIds.CROSSOVER, "Кроссовер", false, listOf("По 15 на 20, 17, 20")),
            NoteExercise(
                ExerciseIds.PEC_DECK, "Бабочка", true,
                listOf("40 на 15, 15, 16+1", "40 на 15, 15, 13"),
            ),
            NoteExercise(ExerciseIds.CLOSE_GRIP, "Узким хватом", false, listOf("7.5х2 на 15, 7.5х2 на 18")),
            NoteExercise(
                ExerciseIds.PUSHDOWN, "Блок", true,
                listOf("30 на 25, 35 на 15, 15", "35 на 20, 20, 20"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", false, listOf("15, 15")),
            NoteExercise(
                ExerciseIds.DIPS_ABS, "Пресс на брусьях", false,
                listOf("20, 20, 20", "15, 15, 15"),
            ),
        ),
    )

    private fun back2010() = NoteWorkout(
        id = "import-2026-10-20-back",
        date = LocalDate.of(2026, 10, 20),
        templateId = SeedIds.TEMPLATE_BACK,
        templateName = "Спина бицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BLACK_YELLOW, "Черно желтый", true,
                listOf(
                    "По 25 на 20, по 35 на 13+2, 10, 15",
                    "По 25 на 20, по 30 на 15, 15, 15",
                    "30 на 20, по 35 на 15, 15",
                ),
            ),
            NoteExercise(ExerciseIds.T_ROW, "Тяга Т", true, listOf("15 на 15, 15, 15")),
            NoteExercise(ExerciseIds.BARBELL_ROW, "Тяга штанги", false, listOf("30 на 22")),
            NoteExercise(
                ExerciseIds.VERT_CRAB, "Тяга вертикальная краб", true,
                listOf("30 на 20, 15, 15", "30 на 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.SKIER, "Лыжник", false,
                listOf("30 на 15, 25 на 18, 20", "30 на 22, 13", "30 на 20, 16, 15"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_PREACHER, "Бицепс парта", false,
                listOf("10кг на 20, 10, 7.5кг на 10", "5кг на 20, 7.5кг на 15, 12"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_EZ, "Бицепс кр. гриф", true,
                listOf("По 10 на 15, 15, 15", "По 10 на 15, 15, 10"),
            ),
            NoteExercise(
                ExerciseIds.HAMMER, "Молотки", true,
                listOf("По 7.5 на 20, 12, 15", "По 8 на 15, 15, 15", "По 8 на 20, 20, 15"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", true, listOf("15, 15")),
            NoteExercise(ExerciseIds.DIPS_ABS, "Пресс на брусьях", false, listOf("15, 15, 15")),
            NoteExercise(ExerciseIds.PULLUPS, "Подтягивания", true, listOf("4")),
        ),
    )

    private fun shoulders2210() = NoteWorkout(
        id = "import-2026-10-22-shoulders",
        date = LocalDate.of(2026, 10, 22),
        templateId = SeedIds.TEMPLATE_SHOULDERS,
        templateName = "Плечи ноги",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.UPRIGHT_DB, "Протяжка и гантели", true,
                listOf("20 на 16 и 5 на 15", "20 на 16 и 5 на 15", "20 на 15 и 5 на 10"),
            ),
            NoteExercise(
                ExerciseIds.MACHINE_PRESS_BAR, "Жим в тренажере сидя и гриф", true,
                listOf(
                    "15х2 на 20 и гриф на 12",
                    "15х2 на 15 и гриф на 12",
                    "15х2 на 12 и гриф на 12",
                    "10х2 на 20 и гриф на 12",
                    "10х2 на 12 и гриф на 12",
                    "10х2 на 15 и гриф на 12",
                ),
            ),
            NoteExercise(
                ExerciseIds.LEG_PRESS, "Жим ногами в трен.", true,
                listOf("50кг - 20, 70кг - 20, 20", "50кг на 20, 90кг на 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.DB_SHOULDER, "Жим гантелей сидя", false,
                listOf("По 7.5 на 20, 17, 16, 15"),
            ),
            NoteExercise(
                ExerciseIds.CABLE_PEC, "Тяга каната и бабочка", false,
                listOf("40 на 25 и 35 на 17", "45 на 25 и 35 на 20", "45 на 25 и 35 на 20"),
            ),
            NoteExercise(
                ExerciseIds.LEG_CURL_EXT, "Сгибание и разгибание ног", true,
                listOf("40 на 15 и 35 на 15", "40 на 15 и 35 на 12", "40 на 15 и 35 на 8"),
            ),
            NoteExercise(ExerciseIds.ABS, "Пресс", false, listOf("20, 20, 20")),
        ),
    )

    private fun chest2410() = NoteWorkout(
        id = "import-2026-10-24-chest",
        date = LocalDate.of(2026, 10, 24),
        templateId = SeedIds.TEMPLATE_CHEST,
        templateName = "Грудь трицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BENCH, "Жим лежа", true,
                listOf(
                    "40 на 15, 50 на 12, 12, 12",
                    "40 на 15, 50 на 12, 55 на 12, 12",
                    "50 на 15, 60 на 10, 10, 6",
                ),
            ),
            NoteExercise(
                ExerciseIds.DB_PRESS, "Жим гантелей", true,
                listOf("По 10 на 12, 15, 20", "По 12.5 на 15, 15, 15", "По 12.5 на 15, плечо"),
            ),
            NoteExercise(
                ExerciseIds.PRESS_45, "Жим 45 тренажер", false,
                listOf(
                    "15х2 на 17, 16, 10х2 на 20",
                    "15х2 на 12 плечо",
                    "15х2 на 15, 15, 15",
                    "20х2 на 15, 12, 12",
                ),
            ),
            NoteExercise(
                ExerciseIds.CROSSOVER, "Кроссовер", true,
                listOf("По 15 на 20, 17, 20", "По 15 на 20, по 20 на 20, 20"),
            ),
            NoteExercise(
                ExerciseIds.PEC_DECK, "Бабочка", true,
                listOf("40 на 15, 15, 16+1", "40 на 15, 15, 13"),
            ),
            NoteExercise(ExerciseIds.CLOSE_GRIP, "Узким хватом", false, listOf("7.5х2 на 15, 7.5х2 на 18")),
            NoteExercise(
                ExerciseIds.PUSHDOWN, "Блок", true,
                listOf("30 на 25, 35 на 15, 15", "35 на 20, 20, 20", "35 на 20, 40 на 15, 15"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", true, listOf("15, +5кг - 15, 15")),
            NoteExercise(
                ExerciseIds.DIPS_ABS, "Пресс на брусьях", false,
                listOf("20, 20, 20", "15, 15, 15"),
            ),
        ),
    )

    private fun back2710() = NoteWorkout(
        id = "import-2026-10-27-back",
        date = LocalDate.of(2026, 10, 27),
        templateId = SeedIds.TEMPLATE_BACK,
        templateName = "Спина бицепс",
        exercises = listOf(
            NoteExercise(
                ExerciseIds.BLACK_YELLOW, "Черно желтый гор", true,
                listOf(
                    "По 25 на 20, по 30 на 15, 15, 15",
                    "30 на 20, по 35 на 15, 15",
                    "30 на 20, 35 на 15, 13+2, 10",
                ),
            ),
            NoteExercise(
                ExerciseIds.T_ROW, "Тяга Т", true,
                listOf("15 на 15, 15, 15", "15 на 15, 15, 15"),
            ),
            NoteExercise(ExerciseIds.BARBELL_ROW, "Тяга штанги", false, listOf("30 на 22")),
            NoteExercise(
                ExerciseIds.VERT_CRAB, "Тяга вертикальная краб", false,
                listOf("30 на 20, 15, 15", "30 на 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.BLACK_YELLOW_VERT, "Черно-желтый верт", true,
                listOf("По 30 на 15, 15, 15, 15"),
            ),
            NoteExercise(
                ExerciseIds.SKIER, "Лыжник", false,
                listOf("30 на 15, 25 на 18, 20", "30 на 22, 13", "30 на 20, 16, 15"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_PREACHER, "Бицепс парта", false,
                listOf("10кг на 20, 10, 7.5кг на 10", "5кг на 20, 7.5кг на 15, 12"),
            ),
            NoteExercise(
                ExerciseIds.BICEP_EZ, "Бицепс кр. гриф", true,
                listOf("По 10 на 15, 15, 15", "По 10 на 15, 15, 10", "По 10 на 15, 12, 10, 10"),
            ),
            NoteExercise(
                ExerciseIds.HAMMER, "Молотки", true,
                listOf("По 8 на 15, 15, 15", "По 8 на 20, 20, 15", "По 10 на 15, 15, 15"),
            ),
            NoteExercise(ExerciseIds.HYPER, "Гиперэкстензия", true, listOf("15, 15")),
            NoteExercise(ExerciseIds.DIPS_ABS, "Пресс на брусьях", false, listOf("15, 15, 15")),
            NoteExercise(ExerciseIds.PULLUPS, "Подтягивания", true, listOf("4")),
        ),
    )
}
