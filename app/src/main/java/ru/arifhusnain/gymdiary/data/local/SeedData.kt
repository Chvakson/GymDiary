package ru.arifhusnain.gymdiary.data.local

import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity

object SeedIds {
    const val TEMPLATE_CHEST = "template-chest-triceps"
    const val TEMPLATE_BACK = "template-back-biceps"
    const val TEMPLATE_SHOULDERS = "template-shoulders-legs"
}

object ExerciseIds {
    const val BENCH = "ex-bench-press"
    const val DB_PRESS = "ex-db-press"
    const val PRESS_45 = "ex-press-45"
    const val CROSSOVER = "ex-crossover"
    const val PEC_DECK = "ex-pec-deck"
    const val CLOSE_GRIP = "ex-close-grip"
    const val PUSHDOWN = "ex-pushdown"
    const val HYPER = "ex-hyperextension"
    const val DIPS_ABS = "ex-dips-abs"

    const val BLACK_YELLOW = "ex-black-yellow"
    const val BLACK_YELLOW_VERT = "ex-black-yellow-vert"
    const val T_ROW = "ex-t-row"
    const val BARBELL_ROW = "ex-barbell-row"
    const val VERT_CRAB = "ex-vert-crab"
    const val SKIER = "ex-skier"
    const val BICEP_PREACHER = "ex-bicep-preacher"
    const val BICEP_EZ = "ex-bicep-ez"
    const val HAMMER = "ex-hammer-curl"
    const val PULLUPS = "ex-pullups"

    const val UPRIGHT_DB = "ex-upright-db"
    const val MACHINE_PRESS_BAR = "ex-machine-press-bar"
    const val LEG_PRESS = "ex-leg-press"
    const val DB_SHOULDER = "ex-db-shoulder-press"
    const val CABLE_PEC = "ex-cable-pec"
    const val LEG_CURL_EXT = "ex-leg-curl-ext"
    const val ABS = "ex-abs"
}

object SeedData {
    val templates = listOf(
        TemplateEntity(
            id = SeedIds.TEMPLATE_CHEST,
            name = "Грудь трицепс",
            sortOrder = 0,
            typicalWeekdaysHint = "обычно сб",
        ),
        TemplateEntity(
            id = SeedIds.TEMPLATE_BACK,
            name = "Спина бицепс",
            sortOrder = 1,
            typicalWeekdaysHint = "обычно вт",
        ),
        TemplateEntity(
            id = SeedIds.TEMPLATE_SHOULDERS,
            name = "Плечи ноги",
            sortOrder = 2,
            typicalWeekdaysHint = "обычно чт",
        ),
    )

    val chestExercises = listOf(
        ExerciseIds.BENCH to "Жим лежа",
        ExerciseIds.DB_PRESS to "Жим гантелей",
        ExerciseIds.PRESS_45 to "Жим 45 тренажер",
        ExerciseIds.CROSSOVER to "Кроссовер",
        ExerciseIds.PEC_DECK to "Бабочка",
        ExerciseIds.CLOSE_GRIP to "Узким хватом",
        ExerciseIds.PUSHDOWN to "Блок",
        ExerciseIds.HYPER to "Гиперэкстензия",
        ExerciseIds.DIPS_ABS to "Пресс на брусьях",
    )

    val backExercises = listOf(
        ExerciseIds.BLACK_YELLOW to "Черно желтый",
        ExerciseIds.T_ROW to "Тяга Т",
        ExerciseIds.BARBELL_ROW to "Тяга штанги",
        ExerciseIds.VERT_CRAB to "Тяга вертикальная краб",
        ExerciseIds.BLACK_YELLOW_VERT to "Черно-желтый верт",
        ExerciseIds.SKIER to "Лыжник",
        ExerciseIds.BICEP_PREACHER to "Бицепс парта",
        ExerciseIds.BICEP_EZ to "Бицепс кр. гриф",
        ExerciseIds.HAMMER to "Молотки",
        ExerciseIds.HYPER to "Гиперэкстензия",
        ExerciseIds.DIPS_ABS to "Пресс на брусьях",
        ExerciseIds.PULLUPS to "Подтягивания",
    )

    val shouldersLegsExercises = listOf(
        ExerciseIds.UPRIGHT_DB to "Протяжка и гантели",
        ExerciseIds.MACHINE_PRESS_BAR to "Жим в тренажере сидя и гриф",
        ExerciseIds.LEG_PRESS to "Жим ногами в трен.",
        ExerciseIds.DB_SHOULDER to "Жим гантелей сидя",
        ExerciseIds.CABLE_PEC to "Тяга каната и бабочка",
        ExerciseIds.LEG_CURL_EXT to "Сгибание и разгибание ног",
        ExerciseIds.ABS to "Пресс",
    )

    val exercises: List<ExerciseEntity> =
        (chestExercises + backExercises + shouldersLegsExercises)
            .distinctBy { it.first }
            .map { (id, name) -> ExerciseEntity(id = id, name = name) }

    val templateExercises: List<TemplateExerciseEntity> =
        link(SeedIds.TEMPLATE_CHEST, chestExercises) +
            link(SeedIds.TEMPLATE_BACK, backExercises) +
            link(SeedIds.TEMPLATE_SHOULDERS, shouldersLegsExercises)

    fun exerciseIdForName(raw: String): String? {
        val name = raw.trim().trimStart { it == '[' || it == 'x' || it == 'X' || it == ']' }
            .replace(Regex("^\\d+\\.\\s*"), "")
            .trim()
        return when {
            name.startsWith("Жим лежа") -> ExerciseIds.BENCH
            name.startsWith("Жим гантелей сидя") -> ExerciseIds.DB_SHOULDER
            name.startsWith("Жим гантелей") -> ExerciseIds.DB_PRESS
            name.startsWith("Жим 45") -> ExerciseIds.PRESS_45
            name.startsWith("Кроссовер") -> ExerciseIds.CROSSOVER
            name.startsWith("Бабочка") -> ExerciseIds.PEC_DECK
            name.startsWith("Узким") -> ExerciseIds.CLOSE_GRIP
            name.startsWith("Блок") -> ExerciseIds.PUSHDOWN
            name.startsWith("Гипер") -> ExerciseIds.HYPER
            name.startsWith("Пресс на брусьях") -> ExerciseIds.DIPS_ABS
            name.equals("Пресс", ignoreCase = true) -> ExerciseIds.ABS
            name.startsWith("Черно-желтый верт") || name.startsWith("Черно желтый верт") ->
                ExerciseIds.BLACK_YELLOW_VERT
            name.startsWith("Черно") -> ExerciseIds.BLACK_YELLOW
            name.startsWith("Тяга Т") -> ExerciseIds.T_ROW
            name.startsWith("Тяга штанги") -> ExerciseIds.BARBELL_ROW
            name.startsWith("Тяга вертикальная") -> ExerciseIds.VERT_CRAB
            name.startsWith("Лыжник") -> ExerciseIds.SKIER
            name.startsWith("Бицепс парта") -> ExerciseIds.BICEP_PREACHER
            name.startsWith("Бицепс") -> ExerciseIds.BICEP_EZ
            name.startsWith("Молот") -> ExerciseIds.HAMMER
            name.startsWith("Подтягивания") -> ExerciseIds.PULLUPS
            name.startsWith("Протяжка") -> ExerciseIds.UPRIGHT_DB
            name.startsWith("Жим в тренажере") -> ExerciseIds.MACHINE_PRESS_BAR
            name.startsWith("Жим ногами") -> ExerciseIds.LEG_PRESS
            name.startsWith("Тяга каната") -> ExerciseIds.CABLE_PEC
            name.startsWith("Сгибание") -> ExerciseIds.LEG_CURL_EXT
            else -> null
        }
    }

    private fun link(
        templateId: String,
        items: List<Pair<String, String>>,
    ): List<TemplateExerciseEntity> =
        items.mapIndexed { index, (exerciseId, name) ->
            TemplateExerciseEntity(
                id = "te-$templateId-$exerciseId",
                templateId = templateId,
                exerciseId = exerciseId,
                nameSnapshot = name,
                orderIndex = index,
            )
        }
}
