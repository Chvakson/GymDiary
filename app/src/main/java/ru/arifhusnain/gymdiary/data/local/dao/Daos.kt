package ru.arifhusnain.gymdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity

@Dao
interface ExerciseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: ExerciseEntity): Long

    /**
     * True upsert without DELETE — safe under workout_exercises RESTRICT FK.
     * Null weight/platform fields = keep existing on conflict (template sync).
     */
    @Query(
        """
        INSERT INTO exercises (
            id, name, muscleGroup, defaultEquipmentId,
            weightMode, doubleForVolume, platformKg
        )
        VALUES (
            :id, :name, :muscleGroup, :defaultEquipmentId,
            COALESCE(:weightMode, 'STACK'),
            COALESCE(:doubleForVolume, 0),
            COALESCE(:platformKg, 0)
        )
        ON CONFLICT(id) DO UPDATE SET
            name = excluded.name,
            muscleGroup = excluded.muscleGroup,
            defaultEquipmentId = COALESCE(
                excluded.defaultEquipmentId,
                exercises.defaultEquipmentId
            ),
            weightMode = COALESCE(:weightMode, exercises.weightMode),
            doubleForVolume = COALESCE(:doubleForVolume, exercises.doubleForVolume),
            platformKg = COALESCE(:platformKg, exercises.platformKg)
        """,
    )
    suspend fun upsertPreserveFk(
        id: String,
        name: String,
        muscleGroup: String?,
        defaultEquipmentId: String? = null,
        weightMode: String? = null,
        doubleForVolume: Int? = null,
        platformKg: Double? = null,
    )

    @Transaction
    suspend fun upsertAllPreserveFk(items: List<ExerciseEntity>) {
        items.forEach {
            upsertPreserveFk(
                id = it.id,
                name = it.name,
                muscleGroup = it.muscleGroup,
                defaultEquipmentId = it.defaultEquipmentId,
                weightMode = it.weightMode.name,
                doubleForVolume = if (it.doubleForVolume) 1 else 0,
                platformKg = it.platformKg,
            )
        }
    }

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun get(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): ExerciseEntity?

    @Update
    suspend fun update(item: ExerciseEntity)

    @Query("SELECT * FROM exercises")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()
}

@Dao
interface TemplateDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<TemplateEntity>)

    @Query("SELECT * FROM templates ORDER BY sortOrder")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates ORDER BY sortOrder")
    suspend fun getAll(): List<TemplateEntity>

    @Query("SELECT * FROM templates WHERE id = :id")
    suspend fun get(id: String): TemplateEntity?

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TemplateEntity>)

    @Update
    suspend fun update(item: TemplateEntity)

    @Query("SELECT MAX(sortOrder) FROM templates")
    suspend fun maxSortOrder(): Int?

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM templates")
    suspend fun deleteAll()
}

@Dao
interface TemplateExerciseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<TemplateExerciseEntity>)

    @Query(
        "SELECT * FROM template_exercises WHERE templateId = :templateId ORDER BY orderIndex",
    )
    suspend fun forTemplate(templateId: String): List<TemplateExerciseEntity>

    @Query(
        "SELECT * FROM template_exercises WHERE templateId = :templateId ORDER BY orderIndex",
    )
    fun observeForTemplate(templateId: String): Flow<List<TemplateExerciseEntity>>

    @Update
    suspend fun update(item: TemplateExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TemplateExerciseEntity>)

    @Query("DELETE FROM template_exercises WHERE templateId = :templateId")
    suspend fun deleteForTemplate(templateId: String)

    @Query("DELETE FROM template_exercises")
    suspend fun deleteAll()

    @Query("SELECT * FROM template_exercises")
    suspend fun getAll(): List<TemplateExerciseEntity>

    @Query("SELECT COUNT(*) FROM template_exercises WHERE exerciseId = :exerciseId")
    suspend fun countByExercise(exerciseId: String): Int

    @Query(
        """
        SELECT * FROM template_exercises
        WHERE exerciseId = :exerciseId AND isSuperset = 1
        LIMIT 1
        """,
    )
    suspend fun findSupersetByExerciseId(exerciseId: String): TemplateExerciseEntity?

    @Query(
        """
        UPDATE template_exercises
        SET nameSnapshot = :name, muscleGroup = :muscleGroup
        WHERE exerciseId = :exerciseId
        """,
    )
    suspend fun syncExerciseMeta(exerciseId: String, name: String, muscleGroup: String?)
}

@Dao
interface WorkoutDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WorkoutEntity>)

    @Update
    suspend fun update(item: WorkoutEntity)

    @Query("SELECT * FROM workouts ORDER BY epochDay DESC, startedAtMillis DESC")
    fun observeAll(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts")
    suspend fun getAll(): List<WorkoutEntity>

    @Query("DELETE FROM workouts")
    suspend fun deleteAll()

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observe(id: String): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun get(id: String): WorkoutEntity?

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM workouts WHERE id LIKE 'import-%'")
    suspend fun deleteImported()

    @Query("SELECT * FROM workouts WHERE epochDay = :epochDay AND templateId = :templateId LIMIT 1")
    suspend fun getByDateAndTemplate(epochDay: Long, templateId: String): WorkoutEntity?

    @Query("UPDATE workouts SET templateId = NULL WHERE templateId = :templateId")
    suspend fun unlinkTemplate(templateId: String)

    @Query(
        """
        SELECT * FROM workouts
        WHERE epochDay BETWEEN :fromDay AND :toDay
        ORDER BY epochDay ASC, startedAtMillis ASC
        """,
    )
    suspend fun getInPeriod(fromDay: Long, toDay: Long): List<WorkoutEntity>
}

@Dao
interface WorkoutExerciseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<WorkoutExerciseEntity>)

    @Update
    suspend fun update(item: WorkoutExerciseEntity)

    @Query(
        "SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY orderIndex",
    )
    fun observeForWorkout(workoutId: String): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises")
    fun observeAll(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises")
    suspend fun getAll(): List<WorkoutExerciseEntity>

    @Query("DELETE FROM workout_exercises")
    suspend fun deleteAll()

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        "SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY orderIndex",
    )
    suspend fun forWorkout(workoutId: String): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_exercises WHERE id = :id")
    suspend fun get(id: String): WorkoutExerciseEntity?

    @Query(
        """
        SELECT * FROM workout_exercises
        WHERE exerciseId = :exerciseId AND isSuperset = 1
        LIMIT 1
        """,
    )
    suspend fun findSupersetByExerciseId(exerciseId: String): WorkoutExerciseEntity?

    @Query(
        "SELECT * FROM workout_exercises WHERE workoutId IN (:workoutIds) ORDER BY orderIndex",
    )
    suspend fun forWorkouts(workoutIds: List<String>): List<WorkoutExerciseEntity>

    @Query(
        """
        UPDATE workout_exercises
        SET isSuperset = :isSuperset, partA = :partA, partB = :partB, nameSnapshot = :name
        WHERE exerciseId = :exerciseId
        """,
    )
    suspend fun applySuperset(
        exerciseId: String,
        isSuperset: Boolean,
        partA: String?,
        partB: String?,
        name: String,
    )

    @Query(
        """
        UPDATE workout_exercises
        SET muscleGroup = :muscleGroup
        WHERE exerciseId = :exerciseId
        """,
    )
    suspend fun updateMuscleGroupForExercise(exerciseId: String, muscleGroup: String?)

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE exerciseId = :exerciseId")
    suspend fun countByExercise(exerciseId: String): Int

    @Query(
        """
        UPDATE workout_exercises
        SET nameSnapshot = :name, muscleGroup = :muscleGroup
        WHERE exerciseId = :exerciseId
        """,
    )
    suspend fun syncExerciseMeta(exerciseId: String, name: String, muscleGroup: String?)

    @Query(
        """
        SELECT we.* FROM workout_exercises we
        INNER JOIN workouts w ON w.id = we.workoutId
        WHERE we.exerciseId = :exerciseId
        ORDER BY w.epochDay ASC, w.startedAtMillis ASC
        """,
    )
    suspend fun historyForExercise(exerciseId: String): List<WorkoutExerciseEntity>
}

@Dao
interface SetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SetEntity>)

    @Query("DELETE FROM sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun deleteForWorkoutExercise(workoutExerciseId: String)

    @Query(
        "SELECT * FROM sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY orderIndex",
    )
    suspend fun forWorkoutExercise(workoutExerciseId: String): List<SetEntity>

    @Query("SELECT * FROM sets")
    fun observeAll(): Flow<List<SetEntity>>

    @Query("SELECT * FROM sets")
    suspend fun getAll(): List<SetEntity>

    @Query("DELETE FROM sets")
    suspend fun deleteAll()

    @Query(
        """
        SELECT s.* FROM sets s
        INNER JOIN workout_exercises we ON we.id = s.workoutExerciseId
        WHERE we.workoutId = :workoutId
        ORDER BY we.orderIndex, s.orderIndex
        """,
    )
    fun observeForWorkout(workoutId: String): Flow<List<SetEntity>>

    @Query(
        "SELECT * FROM sets WHERE workoutExerciseId IN (:ids) ORDER BY orderIndex",
    )
    suspend fun forWorkoutExercises(ids: List<String>): List<SetEntity>

    @Transaction
    suspend fun replaceForWorkoutExercise(workoutExerciseId: String, sets: List<SetEntity>) {
        deleteForWorkoutExercise(workoutExerciseId)
        if (sets.isNotEmpty()) insertAll(sets)
    }
}
