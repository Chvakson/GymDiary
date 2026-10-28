package ru.arifhusnain.gymdiary.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _barWeightKg = MutableStateFlow(prefs.getFloat(KEY_BAR_KG, DEFAULT_BAR_KG).toDouble())
    val barWeightKg: StateFlow<Double> = _barWeightKg.asStateFlow()

    fun setBarWeightKg(value: Double) {
        val clamped = value.coerceAtLeast(0.0)
        prefs.edit().putFloat(KEY_BAR_KG, clamped.toFloat()).apply()
        _barWeightKg.value = clamped
    }

    fun isNotesImported(): Boolean = prefs.getBoolean(KEY_NOTES_IMPORT, false)

    fun setNotesImported(value: Boolean) {
        prefs.edit().putBoolean(KEY_NOTES_IMPORT, value).apply()
    }

    companion object {
        const val DEFAULT_BAR_KG = 20f
        private const val PREFS = "gymdiary_settings"
        private const val KEY_BAR_KG = "bar_weight_kg"
        /** Clear this (or app storage) to re-run Vivo notes import on next launch. */
        const val KEY_NOTES_IMPORT = "notes_import_v1"
    }
}
