package ru.arifhusnain.gymdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.arifhusnain.gymdiary.ui.GymDiaryApp
import ru.arifhusnain.gymdiary.ui.theme.GymDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GymDiaryTheme {
                GymDiaryApp()
            }
        }
    }
}
