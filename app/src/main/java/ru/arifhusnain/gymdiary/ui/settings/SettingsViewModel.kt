package ru.arifhusnain.gymdiary.ui.settings

import androidx.lifecycle.ViewModel
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class SettingsViewModel(
    private val settings: SettingsStore,
) : ViewModel() {
    val barWeightKg = settings.barWeightKg

    fun setBarWeightKg(value: Double) {
        settings.setBarWeightKg(value)
    }
}
