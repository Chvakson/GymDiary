package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import java.util.UUID

data class ParsedSet(
    val weightKg: Double,
    val loadKind: LoadKind,
    val reps: Int,
    val extraReps: Int? = null,
    val addedWeightKg: Double? = null,
    val note: String? = null,
)

object SetLineParser {
    fun parse(raw: String): List<ParsedSet> {
        var line = raw.trim()
        if (line.isEmpty()) return emptyList()
        line = line.replace("Пг ", "По ", ignoreCase = true)
            .replace("пг ", "По ")
        val note = extractTrailingNote(line)
        if (note != null) {
            line = line.substring(0, line.length - note.length).trim().trimEnd(',')
        }
        val chunks = splitCompounds(line)
        val out = mutableListOf<ParsedSet>()
        for (chunk in chunks) {
            out += parseChunk(chunk)
        }
        if (note != null && out.isNotEmpty()) {
            val last = out.last()
            out[out.lastIndex] = last.copy(note = listOfNotNull(last.note, note).joinToString(" "))
        }
        return out
    }

    fun toEntities(workoutExerciseId: String, raw: String): List<SetEntity> =
        parse(raw).mapIndexed { index, p ->
            SetEntity(
                id = UUID.randomUUID().toString(),
                workoutExerciseId = workoutExerciseId,
                orderIndex = index,
                weightKg = p.weightKg,
                loadKind = p.loadKind,
                reps = p.reps,
                extraReps = p.extraReps,
                addedWeightKg = p.addedWeightKg,
                note = p.note,
            )
        }

    private fun extractTrailingNote(line: String): String? {
        val m = Regex("""(?:,\s*)?([A-Za-zА-Яа-яЁё][A-Za-zА-Яа-яЁё\s]{1,20})$""").find(line)
            ?: return null
        val word = m.groupValues[1].trim()
        if (word.equals("кг", ignoreCase = true) || word.equals("на", ignoreCase = true)) return null
        if (word.any { it.isDigit() }) return null
        return word
    }

    private fun splitCompounds(line: String): List<String> {
        val parts = line.split(Regex("""\s+и\s+"""))
        if (parts.size == 1) return parts
        // "гриф на 12" after и — keep as own chunk
        return parts.filter { it.isNotBlank() }
    }

    private fun parseChunk(chunk: String): List<ParsedSet> {
        val tokens = chunk.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<ParsedSet>()
        var kind = LoadKind.BAR
        var weight = 0.0
        var added: Double? = null
        for (token in tokens) {
            val t = token.trim()
            val pair = Regex(
                """^([\d.]+)\s*[xхX]\s*2\s*(?:кг)?\s*(?:на\s+)?(.+)$""",
                RegexOption.IGNORE_CASE,
            ).find(t)
            val po = Regex(
                """^(?:по|По)\s*([\d.]+)\s*(?:кг)?\s*(?:на\s+)?(.+)$""",
            ).find(t)
            val addedTok = Regex(
                """^\+([\d.]+)\s*кг\s*(?:на|-|—)\s*(.+)$""",
                RegexOption.IGNORE_CASE,
            ).find(t)
            val barKg = Regex(
                """^([\d.]+)\s*кг\s*(?:на|-|—)\s*(.+)$""",
                RegexOption.IGNORE_CASE,
            ).find(t)
            val barNa = Regex(
                """^([\d.]+)\s+на\s+(.+)$""",
                RegexOption.IGNORE_CASE,
            ).find(t)
            val grif = Regex("""^гриф\s+на\s+(\d+.*)$""", RegexOption.IGNORE_CASE).find(t)
            val extraOnly = Regex("""^(\d+)\+(\d+)$""").find(t)
            val repsOnly = Regex("""^(\d+)$""").find(t)

            when {
                pair != null -> {
                    kind = LoadKind.PAIR_DUMBBELLS
                    weight = pair.groupValues[1].toDouble()
                    added = null
                    result += repsToken(pair.groupValues[2], weight, kind, added)
                }
                po != null -> {
                    kind = LoadKind.SINGLE_DUMBBELL
                    weight = po.groupValues[1].toDouble()
                    added = null
                    result += repsToken(po.groupValues[2], weight, kind, added)
                }
                addedTok != null -> {
                    kind = LoadKind.ADDED_WEIGHT
                    weight = 0.0
                    added = addedTok.groupValues[1].toDouble()
                    result += repsToken(addedTok.groupValues[2], weight, kind, added)
                }
                grif != null -> {
                    kind = LoadKind.BAR
                    weight = 20.0
                    added = null
                    result += repsToken(grif.groupValues[1], weight, kind, added).map {
                        it.copy(note = listOfNotNull(it.note, "гриф").joinToString(" "))
                    }
                }
                barKg != null -> {
                    kind = LoadKind.BAR
                    weight = barKg.groupValues[1].toDouble()
                    added = null
                    result += repsToken(barKg.groupValues[2], weight, kind, added)
                }
                barNa != null -> {
                    if (kind == LoadKind.PAIR_DUMBBELLS || kind == LoadKind.SINGLE_DUMBBELL) {
                        // "10х2 на 20" already handled; "по 35 на 15" handled.
                        // "30 на 20" after pair still bar-like.
                    }
                    kind = if (kind == LoadKind.SINGLE_DUMBBELL && t.startsWith("по", ignoreCase = true)) {
                        LoadKind.SINGLE_DUMBBELL
                    } else {
                        LoadKind.BAR
                    }
                    weight = barNa.groupValues[1].toDouble()
                    added = null
                    result += repsToken(barNa.groupValues[2], weight, kind, added)
                }
                extraOnly != null -> {
                    val reps = extraOnly.groupValues[1].toInt()
                    val extra = extraOnly.groupValues[2].toInt()
                    if (result.isEmpty() && weight == 0.0 && kind == LoadKind.BAR) {
                        kind = LoadKind.BODYWEIGHT
                    }
                    result += ParsedSet(weight, kind, reps, extra, added)
                }
                repsOnly != null -> {
                    val reps = repsOnly.groupValues[1].toInt()
                    if (result.isEmpty() && weight == 0.0) {
                        kind = LoadKind.BODYWEIGHT
                    }
                    result += ParsedSet(weight, kind, reps, null, added)
                }
                else -> {
                    // ignore unparsed token
                }
            }
        }
        return result
    }

    private fun repsToken(
        tail: String,
        weight: Double,
        kind: LoadKind,
        added: Double?,
    ): List<ParsedSet> {
        val extra = Regex("""^(\d+)\+(\d+)$""").find(tail.trim())
        return if (extra != null) {
            listOf(
                ParsedSet(
                    weightKg = weight,
                    loadKind = kind,
                    reps = extra.groupValues[1].toInt(),
                    extraReps = extra.groupValues[2].toInt(),
                    addedWeightKg = added,
                ),
            )
        } else {
            val reps = tail.trim().toIntOrNull() ?: 0
            listOf(ParsedSet(weight, kind, reps, null, added))
        }
    }
}
