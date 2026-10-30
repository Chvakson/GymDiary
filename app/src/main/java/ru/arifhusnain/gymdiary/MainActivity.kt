package ru.arifhusnain.gymdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.model.ThemeMode
import ru.arifhusnain.gymdiary.ui.GymDiaryApp
import ru.arifhusnain.gymdiary.ui.theme.GymDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = (application as GymDiaryApplication).container.settings
            val themeMode by settings.themeMode.collectAsStateWithLifecycle(ThemeMode.SYSTEM)
            GymDiaryTheme(themeMode = themeMode) {
                GymDiaryApp()
            }
        }
    }
}
