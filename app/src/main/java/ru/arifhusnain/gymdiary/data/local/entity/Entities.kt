package ru.arifhusnain.gymdiary.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** [ru.arifhusnain.gymdiary.domain.MuscleGroup] name, or null = unknown / heuristic. */
    val muscleGroup: String? = null,
    /** Optional default equipment preset id from settings catalog. */
    val defaultEquipmentId: String? = null,
    /** How set weight is entered and how tonnage is derived. */
    val weightMode: WeightMode = WeightMode.STACK,
    /**
     * ×2 mark: PER_SIDE tonnage, or TOTAL plates-per-side on non-bar equipment.
     * Default false keeps legacy behaviour stable.
     */
    val doubleForVolume: Boolean = false,
    /**
     * Optional platform/carriage weight for [WeightMode.TOTAL] on plate-loaded
     * machines (not used when default equipment is a BAR). Default 0.
     */
    val platformKg: Double = 0.0,
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val typicalWeekdaysHint: String?,
)

@Entity(
    tableName = "template_exercises",
    foreignKeys = [
        ForeignKey(
            entity = TemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("templateId"), Index("exerciseId")],
)
data class TemplateExerciseEntity(
    @PrimaryKey val id: String,
    val templateId: String,
    val exerciseId: String,
    val nameSnapshot: String,
    val orderIndex: Int,
    val isSuperset: Boolean = false,
    val partA: String? = null,
    val partB: String? = null,
    val muscleGroup: String? = null,
)

@Entity(
    tableName = "workouts",
    foreignKeys = [
        ForeignKey(
            entity = TemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("templateId"), Index("epochDay")],
)
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val epochDay: Long,
    val templateId: String?,
    val templateNameSnapshot: String,
    val status: WorkoutStatus,
    val notes: String?,
    val startedAtMillis: Long,
    val finishedAtMillis: Long?,
    /** Free-form warm-up note for this workout. */
    val warmupNote: String? = null,
    /** Free-form cool-down note for this workout. */
    val cooldownNote: String? = null,
    /** Accumulated warm-up timer (paused or last stop), milliseconds. */
    val warmupElapsedMs: Long = 0L,
    /** Accumulated cool-down timer (paused or last stop), milliseconds. */
    val cooldownElapsedMs: Long = 0L,
    /** Wall-clock millis of the first warm-up Play press (null = never started). */
    val warmupFirstPlayAtMillis: Long? = null,
    /** Wall-clock millis of the last warm-up Stop press. */
    val warmupLastStopAtMillis: Long? = null,
    /** Wall-clock millis of the first cool-down Play press (null = never started). */
    val cooldownFirstPlayAtMillis: Long? = null,
    /** Wall-clock millis of the last cool-down Stop press. */
    val cooldownLastStopAtMillis: Long? = null,
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseId: String,
    val nameSnapshot: String,
    val orderIndex: Int,
    val isDone: Boolean,
    val notes: String?,
    val isSuperset: Boolean = false,
    val partA: String? = null,
    val partB: String? = null,
    val muscleGroup: String? = null,
)

@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutExerciseId")],
)
data class SetEntity(
    @PrimaryKey val id: String,
    val workoutExerciseId: String,
    val orderIndex: Int,
    val weightKg: Double,
    val loadKind: LoadKind,
    val reps: Int,
    val extraReps: Int?,
    val addedWeightKg: Double?,
    val note: String?,
    val barKg: Double? = null,
    val equipmentId: String? = null,
    val bWeightKg: Double? = null,
    val bLoadKind: LoadKind? = null,
    val bReps: Int? = null,
    val bBarKg: Double? = null,
    val bEquipmentId: String? = null,
)
