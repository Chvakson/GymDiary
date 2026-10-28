package ru.arifhusnain.gymdiary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
    version = 1,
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
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                get(context).seedIfNeeded()
                            }
                        }
                    },
                )
                .build()
                .also { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        database.seedIfNeeded()
                    }
                }
    }

    suspend fun seedIfNeeded() {
        if (templateDao().count() > 0) return
        exerciseDao().insertAll(SeedData.exercises)
        templateDao().insertAll(SeedData.templates)
        templateExerciseDao().insertAll(SeedData.templateExercises)
    }
}
