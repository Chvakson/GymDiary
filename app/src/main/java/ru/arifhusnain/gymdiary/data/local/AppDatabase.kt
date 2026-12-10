package ru.arifhusnain.gymdiary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.arifhusnain.gymdiary.data.local.dao.ExerciseDao
import ru.arifhusnain.gymdiary.data.local.dao.SetDao
import ru.arifhusnain.gymdiary.data.local.dao.TemplateDao
import ru.arifhusnain.gymdiary.data.local.dao.TemplateExerciseDao
import ru.arifhusnain.gymdiary.data.local.dao.WorkoutDao
import ru.arifhusnain.gymdiary.data.local.dao.WorkoutExerciseDao
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity

@Database(
    entities = [
        ExerciseEntity::class,
        TemplateEntity::class,
        TemplateExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        SetEntity::class,
    ],
    version = 11,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun templateDao(): TemplateDao
    abstract fun templateExerciseDao(): TemplateExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutExerciseDao(): WorkoutExerciseDao
    abstract fun setDao(): SetDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "gymdiary.db")
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                )
                .build()
    }
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sets ADD COLUMN barKg REAL")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE template_exercises ADD COLUMN isSuperset INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE template_exercises ADD COLUMN partA TEXT")
        db.execSQL("ALTER TABLE template_exercises ADD COLUMN partB TEXT")
        db.execSQL("ALTER TABLE workout_exercises ADD COLUMN isSuperset INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE workout_exercises ADD COLUMN partA TEXT")
        db.execSQL("ALTER TABLE workout_exercises ADD COLUMN partB TEXT")
        db.execSQL("ALTER TABLE sets ADD COLUMN bWeightKg REAL")
        db.execSQL("ALTER TABLE sets ADD COLUMN bLoadKind TEXT")
        db.execSQL("ALTER TABLE sets ADD COLUMN bReps INTEGER")
        db.execSQL("ALTER TABLE sets ADD COLUMN bBarKg REAL")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sets ADD COLUMN equipmentId TEXT")
        db.execSQL("ALTER TABLE sets ADD COLUMN bEquipmentId TEXT")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workouts_new` (
                `id` TEXT NOT NULL,
                `epochDay` INTEGER NOT NULL,
                `templateId` TEXT,
                `templateNameSnapshot` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `notes` TEXT,
                `startedAtMillis` INTEGER NOT NULL,
                `finishedAtMillis` INTEGER,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`templateId`) REFERENCES `templates`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO `workouts_new` (
                `id`, `epochDay`, `templateId`, `templateNameSnapshot`,
                `status`, `notes`, `startedAtMillis`, `finishedAtMillis`
            )
            SELECT
                `id`, `epochDay`, `templateId`, `templateNameSnapshot`,
                `status`, `notes`, `startedAtMillis`, `finishedAtMillis`
            FROM `workouts`
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE `workouts`")
        db.execSQL("ALTER TABLE `workouts_new` RENAME TO `workouts`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_workouts_templateId` ON `workouts` (`templateId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_workouts_epochDay` ON `workouts` (`epochDay`)",
        )
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercises ADD COLUMN muscleGroup TEXT")
        db.execSQL("ALTER TABLE template_exercises ADD COLUMN muscleGroup TEXT")
        db.execSQL("ALTER TABLE workout_exercises ADD COLUMN muscleGroup TEXT")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercises ADD COLUMN defaultEquipmentId TEXT")
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workouts ADD COLUMN warmupNote TEXT")
        db.execSQL("ALTER TABLE workouts ADD COLUMN cooldownNote TEXT")
        db.execSQL("ALTER TABLE workouts ADD COLUMN warmupElapsedMs INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE workouts ADD COLUMN cooldownElapsedMs INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workouts ADD COLUMN warmupFirstPlayAtMillis INTEGER")
        db.execSQL("ALTER TABLE workouts ADD COLUMN warmupLastStopAtMillis INTEGER")
        db.execSQL("ALTER TABLE workouts ADD COLUMN cooldownFirstPlayAtMillis INTEGER")
        db.execSQL("ALTER TABLE workouts ADD COLUMN cooldownLastStopAtMillis INTEGER")
    }
}

/** Weight mode on catalog exercises. Defaults keep legacy tonnage (no ×2). */
private val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE exercises ADD COLUMN weightMode TEXT NOT NULL DEFAULT 'STACK'",
        )
        db.execSQL(
            "ALTER TABLE exercises ADD COLUMN doubleForVolume INTEGER NOT NULL DEFAULT 0",
        )
    }
}

/** Per-exercise platform/carriage kg for TOTAL plate-loaded machines. */
private val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE exercises ADD COLUMN platformKg REAL NOT NULL DEFAULT 0",
        )
    }
}
