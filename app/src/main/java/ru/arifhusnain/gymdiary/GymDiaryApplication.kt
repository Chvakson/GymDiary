package ru.arifhusnain.gymdiary

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.importing.NotesImporter
import ru.arifhusnain.gymdiary.data.local.AppDatabase
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class AppContainer(application: Application) {
    private val database = AppDatabase.get(application)
    val settings = SettingsStore(application)
    val repository = GymRepository(database)

    init {
        CoroutineScope(Dispatchers.IO).launch {
            database.seedIfNeeded()
            NotesImporter(database, settings).importOnce()
        }
    }
}

class GymDiaryApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
